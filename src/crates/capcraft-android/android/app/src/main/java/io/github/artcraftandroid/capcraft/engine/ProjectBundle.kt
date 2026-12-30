package io.github.artcraftandroid.capcraft.engine

import android.content.Context
import android.net.Uri
import android.os.StatFs
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import org.json.JSONArray
import org.json.JSONObject

/**
 * A project as one shareable file (`.capcraft.zip`): the document, its media,
 * its cover and the cache copies clips point at, zipped. Paths inside the
 * document that name the project folder travel as [PLACEHOLDER] paths, and
 * media or fonts living outside the folder are copied in, so the file opens
 * on another phone. Importing always lands in a fresh folder under a name no
 * existing project uses: nothing is ever overwritten.
 */
object ProjectBundle {
    /** Stands for the project folder itself inside a bundled document. */
    private const val PLACEHOLDER = "@capcraft-project@"

    /** What the bundle says it is, in its `bundle.json`. */
    private const val FORMAT = "capcraft-project"
    private const val VERSION = 1

    /** Cache copies clips show instead of their media; the rest is remade. */
    private val KEPT = listOf("reverse-", "enhance-", "stabilize-")

    /** A bundle with more entries than this is not one of ours. */
    private const val MAX_ENTRIES = 20_000

    /** The file written, and how many referenced files were not there to pack. */
    class Exported(val file: File, val missing: Int)

    /** Where the import landed, its (possibly de-duplicated) title, and how
     *  many of its media files are still missing afterwards. */
    class Imported(val path: String, val name: String, val missing: Int)

    /**
     * Packs the project at [projectPath] into the cache's exports folder,
     * ready to hand to another app. A referenced file that no longer exists
     * is left pointing where it was (the missing-media repair can find it
     * later) and counted in [Exported.missing].
     */
    fun export(context: Context, projectPath: String, projectName: String): Exported {
        val folder = File(projectPath)
        val manifest = listOf("concat.json", "wolfcut.json")
            .map { File(folder, it) }
            .firstOrNull { it.isFile }
            ?: throw IllegalArgumentException("This is not a CapCraft project file")
        val document = JSONObject(manifest.readText(Charsets.UTF_8))
        validate(document)

        // Everything that goes in, by its name inside the zip.
        val entries = sortedMapOf<String, File>()
        fun add(relative: String, file: File) {
            if (file.isFile && !entries.containsKey(relative)) entries[relative] = file
        }
        File(folder, "media").walkTopDown().filter { it.isFile }.forEach { file ->
            add(file.relativeTo(folder).invariantSeparatorsPath, file)
        }
        listOf("cover.jpg", "photo.txt", "cover-time.txt").forEach { add(it, File(folder, it)) }
        File(folder, "cache").listFiles().orEmpty()
            .filter { file -> KEPT.any { file.name.startsWith(it) } && !file.name.contains(".part.") }
            .forEach { add("cache/${it.name}", it) }

        // Media and fonts outside the folder are copied in under media/, so
        // the bundle is self-contained; ones inside just need their file
        // packed even when they live outside media/ (a kept cache copy).
        var missing = 0
        val roots = listOf(folder.absolutePath, folder.canonicalPath).distinct()
        val canonicalFolder = folder.canonicalPath
        fun packReference(item: JSONObject, tag: String) {
            val path = item.optString("path")
            if (path.isBlank()) return
            // Resolved first, so "folder/../../x" is never taken for a file
            // inside the folder and packed under a "../.." entry name.
            val canonical = runCatching { File(path).canonicalPath }.getOrNull()
            if (canonical == null) {
                missing++
                return
            }
            if (canonical.startsWith("$canonicalFolder/")) {
                val relative = canonical.removePrefix("$canonicalFolder/")
                if (File(canonical).isFile) add(relative, File(canonical)) else missing++
                item.put("path", "$PLACEHOLDER/$relative")
                return
            }
            val source = File(path)
            if (!source.isFile) {
                missing++
                return
            }
            val base = source.name.replace(Regex("[^A-Za-z0-9._ -]"), "_").ifBlank { "file" }
            var relative = "media/bundled-$tag-$base"
            var n = 2
            while (entries.containsKey(relative) && entries[relative] != source) {
                relative = "media/bundled-$tag-${n++}-$base"
            }
            add(relative, source)
            item.put("path", "$PLACEHOLDER/$relative")
        }
        document.optJSONArray("media")?.let { media ->
            for (i in 0 until media.length()) {
                media.optJSONObject(i)?.let { packReference(it, it.optString("id").ifBlank { "m$i" }) }
            }
        }
        document.optJSONArray("fonts")?.let { fonts ->
            for (i in 0 until fonts.length()) {
                fonts.optJSONObject(i)?.let { packReference(it, "font$i") }
            }
        }

        // Every other mention of the folder (kept copies, backgrounds...)
        // travels as a placeholder path the import points at the new folder.
        val packed = rewrite(document, roots.map { "$it/" to "$PLACEHOLDER/" }) as JSONObject

        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val stem = projectName.replace(Regex("[\\\\/:*?\"<>|]"), "_").trim().ifBlank { "project" }
        val out = File(dir, "$stem.capcraft.zip")
        val tmp = File(dir, "$stem.capcraft.zip.part")
        try {
            ZipOutputStream(FileOutputStream(tmp).buffered()).use { zip ->
                // Media is already compressed; level 1 keeps packing fast.
                zip.setLevel(1)
                val bundle = JSONObject()
                    .put("format", FORMAT)
                    .put("version", VERSION)
                    .put("name", projectName)
                zip.putNextEntry(ZipEntry("bundle.json"))
                zip.write(bundle.toString(2).toByteArray(Charsets.UTF_8))
                zip.closeEntry()
                zip.putNextEntry(ZipEntry("concat.json"))
                zip.write(packed.toString(2).toByteArray(Charsets.UTF_8))
                zip.closeEntry()
                for ((relative, file) in entries) {
                    zip.putNextEntry(ZipEntry(relative))
                    FileInputStream(file).use { it.copyTo(zip, 1 shl 16) }
                    zip.closeEntry()
                }
            }
            if (out.exists()) out.delete()
            check(tmp.renameTo(out)) { "Could not export the project file" }
        } catch (error: Exception) {
            tmp.delete()
            throw error
        }
        return Exported(out, missing)
    }

    /**
     * Unpacks the bundle at [uri] into a fresh project folder. The title is
     * kept unless another project already uses it, when [copyName] makes the
     * copy's title ("%s (copy)", then "%s (copy) 2"...). Any failure removes
     * the half-unpacked folder and leaves every existing project untouched.
     */
    fun import(
        context: Context,
        uri: Uri,
        existingNames: Set<String>,
        copyName: (String) -> String,
    ): Imported {
        val root = File(context.filesDir, "projects").apply { mkdirs() }
        val folder = freshFolder(root)
        try {
            unpack(context, uri, root, folder)
            val manifest = File(folder, "concat.json")
            if (!manifest.isFile) {
                throw IllegalArgumentException("This is not a CapCraft project file")
            }
            val document = JSONObject(manifest.readText(Charsets.UTF_8))
            validate(document)

            val title = document.optString("name").ifBlank { "Untitled" }
            var name = title
            if (name in existingNames) {
                name = copyName(title)
                var n = 2
                while (name in existingNames) name = "${copyName(title)} ${n++}"
            }
            document.put("name", name)

            // Placeholder and bundle-relative paths land in the new folder.
            val landed = rewrite(document, listOf("$PLACEHOLDER/" to "${folder.absolutePath}/")) as JSONObject
            var missing = 0
            landed.optJSONArray("media")?.let { media ->
                for (i in 0 until media.length()) {
                    val item = media.optJSONObject(i) ?: continue
                    val path = item.optString("path")
                    if (path.isBlank()) continue
                    val inside = contained(folder, path)
                    if (inside == null) {
                        // A bundle only carries its own files: a path that
                        // leaves the folder ("../..", or an absolute path to
                        // this app's other files) is dropped as missing
                        // media, so a later export can never pack it.
                        item.put("path", File(folder, "media/missing-$i").absolutePath)
                        missing++
                        continue
                    }
                    item.put("path", inside)
                    if (!File(inside).isFile) missing++
                }
            }
            landed.optJSONArray("fonts")?.let { fonts ->
                for (i in 0 until fonts.length()) {
                    val item = fonts.optJSONObject(i) ?: continue
                    val path = item.optString("path")
                    if (path.isBlank()) continue
                    item.put("path", contained(folder, path) ?: File(folder, "media/missing-font$i").absolutePath)
                }
            }

            val tmp = File(folder, "concat.json.part")
            tmp.writeText(landed.toString(2), Charsets.UTF_8)
            check(tmp.renameTo(manifest)) { "Could not import the project file" }
            return Imported(folder.absolutePath, name, missing)
        } catch (error: Exception) {
            folder.deleteRecursively()
            throw error
        }
    }

    /** Streams the zip into [folder], refusing anything that is not part of
     *  a project bundle or that would land outside it. */
    private fun unpack(context: Context, uri: Uri, root: File, folder: File) {
        val input = context.contentResolver.openInputStream(uri)
            ?: throw IllegalArgumentException("This is not a CapCraft project file")
        val space = runCatching { StatFs(root.absolutePath).availableBytes }.getOrDefault(Long.MAX_VALUE)
        var total = 0L
        var count = 0
        var sawManifest = false
        ZipInputStream(input.buffered()).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (++count > MAX_ENTRIES) {
                    throw IllegalArgumentException("This is not a CapCraft project file")
                }
                val name = entry.name.replace('\\', '/')
                if (name.split('/').any { it == ".." }) {
                    throw IllegalArgumentException("This is not a CapCraft project file")
                }
                if (entry.isDirectory) continue
                val relative = when {
                    name == "concat.json" || name == "wolfcut.json" -> {
                        sawManifest = true
                        "concat.json"
                    }
                    name == "bundle.json" -> null // checked below, not kept
                    name in listOf("cover.jpg", "photo.txt", "cover-time.txt") -> name
                    name.startsWith("media/") && name.length > "media/".length -> name
                    name.startsWith("cache/") &&
                        KEPT.any { name.removePrefix("cache/").startsWith(it) } &&
                        !name.contains(".part.") &&
                        !name.removePrefix("cache/").contains("/") -> name
                    else -> throw IllegalArgumentException("This is not a CapCraft project file")
                }
                if (name == "bundle.json") {
                    val bytes = ByteArray(64 * 1024)
                    var read = 0
                    while (read < bytes.size) {
                        val n = zip.read(bytes, read, bytes.size - read)
                        if (n < 0) break
                        read += n
                    }
                    val bundle = JSONObject(String(bytes, 0, read, Charsets.UTF_8))
                    if (bundle.optString("format") != FORMAT) {
                        throw IllegalArgumentException("This is not a CapCraft project file")
                    }
                    continue
                }
                val target = File(folder, relative!!)
                // Zip-slip guard: the entry must stay inside the new folder.
                if (!target.canonicalPath.startsWith(folder.canonicalPath + File.separator)) {
                    throw IllegalArgumentException("This is not a CapCraft project file")
                }
                target.parentFile?.mkdirs()
                FileOutputStream(target).use { out ->
                    val buffer = ByteArray(1 shl 16)
                    while (true) {
                        val read = zip.read(buffer)
                        if (read < 0) break
                        total += read
                        if (total > space) {
                            throw IllegalStateException("Not enough free space to import this project")
                        }
                        out.write(buffer, 0, read)
                    }
                }
            }
        }
        if (!sawManifest) throw IllegalArgumentException("This is not a CapCraft project file")
    }

    /** [path], relative to [folder] or absolute, resolved; null when it
     *  lands outside [folder]. */
    private fun contained(folder: File, path: String): String? {
        val file = if (path.startsWith("/")) File(path) else File(folder, path)
        val canonical = runCatching { file.canonicalPath }.getOrNull() ?: return null
        return canonical.takeIf { it.startsWith(folder.canonicalPath + File.separator) }
    }

    /** A document this build can open: a frame size and at least one timeline. */
    private fun validate(document: JSONObject) {
        val video = document.optJSONObject("video")
        val timelines = document.optJSONArray("timelines")
        if (video == null || video.optInt("width") <= 0 || video.optInt("height") <= 0 ||
            timelines == null || timelines.length() == 0
        ) {
            throw IllegalArgumentException("This is not a CapCraft project file")
        }
    }

    /** A new folder no project has, claimed by creating it. */
    private fun freshFolder(root: File): File {
        val now = System.currentTimeMillis()
        for (stamp in now until now + 1000) {
            val candidate = File(root, "p$stamp")
            if (candidate.mkdir()) return candidate
        }
        throw IllegalStateException("Could not import the project file")
    }

    /** [value] with every string starting with a [pairs] prefix re-prefixed. */
    private fun rewrite(value: Any?, pairs: List<Pair<String, String>>): Any? = when (value) {
        is JSONObject -> {
            val out = JSONObject()
            for (key in value.keys()) out.put(key, rewrite(value.opt(key), pairs))
            out
        }
        is JSONArray -> {
            val out = JSONArray()
            for (i in 0 until value.length()) out.put(rewrite(value.opt(i), pairs))
            out
        }
        is String -> pairs.firstOrNull { value.startsWith(it.first) }
            ?.let { it.second + value.removePrefix(it.first) } ?: value
        else -> value
    }
}

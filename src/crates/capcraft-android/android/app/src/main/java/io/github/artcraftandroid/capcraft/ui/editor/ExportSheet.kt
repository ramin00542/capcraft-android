package io.github.artcraftandroid.capcraft.ui.editor

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.artcraftandroid.capcraft.core.exportSize
import io.github.artcraftandroid.capcraft.core.suggestedBitrateKbps
import io.github.artcraftandroid.capcraft.ui.Glyph
import io.github.artcraftandroid.capcraft.ui.MaterialIcons
import io.github.artcraftandroid.capcraft.ui.Palette
import io.github.artcraftandroid.capcraft.ui.Type
import io.github.artcraftandroid.capcraft.ui.editor.panels.Tabs
import io.github.artcraftandroid.capcraft.ui.i18n.tr
import io.github.artcraftandroid.capcraft.ui.i18n.trf
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private val RESOLUTIONS = listOf(480, 720, 1080, 1440, 2160)
private val RESOLUTION_LABELS = listOf("480p", "720p", "1080p", "2k", "4k")
private val FRAME_RATES = listOf(24, 25, 30, 50, 60)
/** The bitrate stops, megabits a second. */
private val MBPS = listOf(0.5, 1.0, 2.0, 5.0, 10.0, 20.0, 50.0, 100.0)
private val GIF_SIZES = listOf(240, 320, 480)
private val GIF_RATES = listOf(8, 10, 15)

/** The resolution an export uses: the one chosen, or the canvas's own up to 4K. */
fun exportResolutionOf(vm: EditorViewModel): Int {
    val t = vm.timeline
    val short = t?.let { min(it.width.toInt(), it.height.toInt()) } ?: 1080
    return vm.exportResolution ?: RESOLUTIONS.lastOrNull { it <= max(short, 480) } ?: 1080
}

/** The bitrate an export uses, kilobits a second: the one chosen, or the one suggested for its size. */
fun exportKbps(vm: EditorViewModel, width: Int, height: Int): Int =
    vm.exportMbps?.let { (it * 1000).roundToInt() } ?: suggestedBitrateKbps(width.toUInt(), height.toUInt(), vm.exportFps.toUInt()).toInt()

/**
 * The export settings, dropped down from the top over the dimmed editor: Video or GIF, then the
 * resolution, frame rate and bitrate on stepped sliders, and the size the file will come to.
 */
@Composable
fun ExportSheet(vm: EditorViewModel, onExport: () -> Unit) {
    val t = vm.timeline ?: return
    BackHandler { vm.exportSheet = false }
    Box(
        Modifier.fillMaxSize().background(Color(0xAA000000))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { vm.exportSheet = false },
    ) {
        Column(
            Modifier.fillMaxWidth().background(Palette.Timeline)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 16.dp),
        ) {
            Row(Modifier.fillMaxWidth().height(50.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) {
                    Tabs(if (vm.photoTab) listOf("Video", "GIF", "Photo") else listOf("Video", "GIF"), if (vm.exportPhoto) 2 else if (vm.exportGif) 1 else 0) {
                        vm.exportGif = it == 1
                        vm.exportPhoto = it == 2
                    }
                }
                Row(
                    Modifier.height(32.dp).clip(RoundedCornerShape(6.dp)).background(Palette.Chip)
                        .clickable { vm.exportSheet = false }.padding(start = 12.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val label = when {
                        vm.exportGif -> "GIF"
                        else -> resolutionLabel(exportResolutionOf(vm))
                    }
                    Text(label, style = Type.BodyStrong.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold))
                    Glyph(MaterialIcons.ArrowDropUp, Palette.Text, size = 20.dp)
                }
                Spacer(Modifier.width(9.dp))
                Box(
                    Modifier.height(32.dp).defaultMinSize(minWidth = 65.dp).clip(RoundedCornerShape(6.dp)).background(Palette.Accent)
                        .clickable { vm.exportSheet = false; onExport() }.padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(tr("Export"), style = Type.BodyStrong.copy(color = Palette.OnAccent, fontSize = 15.sp, fontWeight = FontWeight.Medium), maxLines = 1)
                }
                Spacer(Modifier.width(16.dp))
            }
            if (vm.exportGif) {
                val size = GIF_SIZES.indexOf(vm.gifSize).coerceAtLeast(0)
                SettingSlider(tr("Resolution"), tr("Smaller files load faster"), GIF_SIZES.map { "${it}p" }, size.toFloat()) {
                    vm.gifSize = GIF_SIZES[it.roundToInt().coerceIn(0, GIF_SIZES.size - 1)]
                }
                val rate = GIF_RATES.indexOf(vm.gifFps).coerceAtLeast(0)
                SettingSlider(tr("Frame rate"), tr("More pictures, smoother motion"), GIF_RATES.map { "$it" }, rate.toFloat()) {
                    vm.gifFps = GIF_RATES[it.roundToInt().coerceIn(0, GIF_RATES.size - 1)]
                }
                Divider()
                Text(
                    tr("A looping picture without sound"),
                    style = Type.Small.copy(fontSize = 13.sp),
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
                return@Column
            }
            val res = exportResolutionOf(vm)
            val r = RESOLUTIONS.indexOf(res).coerceAtLeast(0)
            SettingSlider(tr("Resolution"), tr(RESOLUTION_HINTS[r]), RESOLUTION_LABELS, r.toFloat()) {
                vm.exportResolution = RESOLUTIONS[it.roundToInt().coerceIn(0, RESOLUTIONS.size - 1)]; vm.exportCompression = null
            }
            if (vm.exportPhoto) {
                Divider()
                Text(
                    tr("The picture under the playhead, saved as a photo"),
                    style = Type.Small.copy(fontSize = 13.sp),
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
                return@Column
            }
            val f = FRAME_RATES.indexOf(vm.exportFps).coerceAtLeast(2)
            SettingSlider(tr("Frame rate"), tr(if (vm.exportFps >= 50) "Very smooth motion" else "Steady, everyday motion"), FRAME_RATES.map { "$it" }, f.toFloat()) {
                vm.exportFps = FRAME_RATES[it.roundToInt().coerceIn(0, FRAME_RATES.size - 1)]; vm.exportCompression = null
            }
            val dims = exportSize(t.width, t.height, res.toUInt())
            val suggested = (suggestedBitrateKbps(dims[0], dims[1], vm.exportFps.toUInt()).toInt() / 1000.0).coerceAtLeast(0.5)
            val mbps = vm.exportMbps ?: suggested
            SettingSlider(tr("Bitrate (Mbps)"), trf("Suggested for this video: %s", if (suggested < 10) "%.1f".format(suggested) else "${suggested.roundToInt()}"), MBPS.map { if (it < 1) "$it" else "${it.toInt()}" }, mbpsToPosition(mbps), continuous = true) {
                val chosen = positionToMbps(it)
                // the suggestion is sticky, so it can be found again
                vm.exportCompression = null
                vm.exportMbps = if (abs(chosen - suggested) <= max(0.2, suggested / 10)) null else chosen
            }
            // one-tap presets (idea from CapCraft Pro): set resolution, frame rate
            // and bitrate together; the sliders above stay for fine-tuning
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
                val presets = listOf(
                    Triple("Reels 1080p", 1080, 30),
                    Triple("YouTube 60fps", 1080, 60),
                    Triple("4K 60fps", 2160, 60),
                    Triple("WhatsApp", 720, 30),
                )
                presets.forEachIndexed { i, (label, presetRes, presetFps) ->
                    if (i > 0) Spacer(Modifier.width(8.dp))
                    val active = vm.exportResolution == presetRes && vm.exportFps == presetFps
                    Box(
                        Modifier.weight(1f).height(36.dp).clip(RoundedCornerShape(8.dp))
                            .background(if (active) Palette.Accent else Palette.Chip)
                            .clickable {
                                vm.exportCompression = null
                                vm.exportResolution = presetRes
                                vm.exportFps = presetFps
                                vm.exportMbps = if (label == "WhatsApp") {
                                    // about 14 MB for the whole file, at least 1 Mbps
                                    val secs = (t.durationUs / 1e6).coerceAtLeast(1.0)
                                    (14.0 * 8 / secs).coerceIn(0.5, 10.0)
                                } else null
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            tr(label),
                            style = Type.Small.copy(fontSize = 13.sp, color = if (active) Palette.OnAccent else Palette.DockText),
                            maxLines = 1,
                        )
                    }
                }
            }
            // codec: H.264 plays everywhere; HEVC is smaller; AV1 (Concat's
            // engine) smallest where the phone has an encoder. The engine
            // retries with a safer codec if the chosen one fails.
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Codec"), style = Type.Body.copy(fontSize = 16.sp, color = Palette.DockText), modifier = Modifier.weight(1f))
                listOf("h264" to "H.264", "hevc" to "HEVC", "av1" to "AV1", "prores-4444" to "ProRes").forEach { (codec, label) ->
                    val active = vm.exportCodec == codec
                    Box(
                        Modifier.height(36.dp).clip(RoundedCornerShape(8.dp))
                            .background(if (active) Palette.Accent else Palette.Chip)
                            .clickable { vm.exportCodec = codec; if (codec == "prores-4444") { vm.exportHdr = false; vm.exportFullRange = false; vm.exportCompression = null } }.padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(label, style = Type.Small.copy(fontSize = 13.sp, color = if (active) Palette.OnAccent else Palette.DockText), maxLines = 1)
                    }
                    Spacer(Modifier.width(8.dp))
                }
            }
            if (vm.exportCodec == "prores-4444") {
                Text(
                    tr("ProRes 4444: transparent .mov for overlays. Very large file; the gallery may not play it."),
                    style = Type.Small.copy(fontSize = 13.sp, color = Color(0xFFFFB74D)),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                )
            }
            // Concat engine switches the sheet never offered: HDR (ten-bit,
            // for HDR footage) and full colour range (screen recordings)
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(tr("HDR export"), style = Type.Body.copy(fontSize = 16.sp, color = Palette.DockText), modifier = Modifier.weight(1f))
                listOf(false to "SDR", true to "HDR").forEach { (hdr, label) ->
                    val active = vm.exportHdr == hdr
                    Box(
                        Modifier.height(36.dp).clip(RoundedCornerShape(8.dp))
                            .background(if (active) Palette.Accent else Palette.Chip)
                            .clickable { vm.exportHdr = hdr; if (hdr && vm.exportCodec == "h264") vm.exportCodec = "hevc" }.padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(label, style = Type.Small.copy(fontSize = 13.sp, color = if (active) Palette.OnAccent else Palette.DockText), maxLines = 1)
                    }
                    Spacer(Modifier.width(8.dp))
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Full color range"), style = Type.Body.copy(fontSize = 16.sp, color = Palette.DockText), modifier = Modifier.weight(1f))
                listOf(false to tr("Off"), true to tr("On")).forEach { (full, label) ->
                    val active = vm.exportFullRange == full
                    Box(
                        Modifier.height(36.dp).clip(RoundedCornerShape(8.dp))
                            .background(if (active) Palette.Accent else Palette.Chip)
                            .clickable { vm.exportFullRange = full }.padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(label, style = Type.Small.copy(fontSize = 13.sp, color = if (active) Palette.OnAccent else Palette.DockText), maxLines = 1)
                    }
                    Spacer(Modifier.width(8.dp))
                }
            }
            // professional compression: HEVC + a bitrate well under the camera
            // suggestion, for long family videos joined from pieces
            Text(
                tr("Professional compression"),
                style = Type.Body.copy(fontSize = 16.sp, color = Palette.DockText),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            )
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp)) {
                val canvasShort = min(t.width.toInt(), t.height.toInt())
                val levels = listOf(
                    Triple("high", "High quality", 0.55),
                    Triple("balanced", "Balanced", 0.45),
                    Triple("small", "Very small file", 0.40),
                )
                levels.forEachIndexed { i, (key, label, factor) ->
                    if (i > 0) Spacer(Modifier.width(8.dp))
                    val active = vm.exportCompression == key
                    Box(
                        Modifier.weight(1f).height(36.dp).clip(RoundedCornerShape(8.dp))
                            .background(if (active) Palette.Accent else Palette.Chip)
                            .clickable {
                                val cap = when (key) { "high" -> 1080; "balanced" -> 720; else -> 480 }
                                val targetRes = min(cap, max(canvasShort, 480))
                                val targetFps = min(vm.exportFps, 30)
                                val d = exportSize(t.width, t.height, targetRes.toUInt())
                                val sugg = suggestedBitrateKbps(d[0], d[1], targetFps.toUInt()).toInt()
                                vm.exportResolution = targetRes
                                vm.exportFps = targetFps
                                vm.exportCodec = "hevc"
                                vm.exportMbps = ((sugg * factor).roundToInt().coerceAtLeast(300)) / 1000.0
                                vm.exportCompression = key
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(tr(label), style = Type.Small.copy(fontSize = 13.sp, color = if (active) Palette.OnAccent else Palette.DockText), maxLines = 1)
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Target size"), style = Type.Body.copy(fontSize = 16.sp, color = Palette.DockText), modifier = Modifier.weight(1f))
                listOf(50, 100, 200).forEach { targetMb ->
                    val key = "target$targetMb"
                    val active = vm.exportCompression == key
                    Box(
                        Modifier.height(36.dp).clip(RoundedCornerShape(8.dp))
                            .background(if (active) Palette.Accent else Palette.Chip)
                            .clickable {
                                val secs = (t.durationUs / 1e6).coerceAtLeast(1.0)
                                // total budget minus ~96 kbps of sound, never under
                                // 300 kbps of picture, never above the suggestion
                                val budget = (targetMb * 8.0 * 1000 / secs - 96).roundToInt()
                                val capRes = min(1080, max(min(t.width.toInt(), t.height.toInt()), 480))
                                val capFps = min(vm.exportFps, 30)
                                val d = exportSize(t.width, t.height, capRes.toUInt())
                                val sugg = suggestedBitrateKbps(d[0], d[1], capFps.toUInt()).toInt()
                                vm.exportResolution = capRes
                                vm.exportFps = capFps
                                vm.exportCodec = "hevc"
                                vm.exportMbps = budget.coerceIn(300, sugg) / 1000.0
                                vm.exportCompression = key
                            }
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(trf("Under %d MB", targetMb), style = Type.Small.copy(fontSize = 13.sp, color = if (active) Palette.OnAccent else Palette.DockText), maxLines = 1)
                    }
                    Spacer(Modifier.width(8.dp))
                }
            }
            val targetMb = vm.exportCompression?.removePrefix("target")?.toIntOrNull()
            if (targetMb != null) {
                val secs = (t.durationUs / 1e6).coerceAtLeast(1.0)
                val budget = (targetMb * 8.0 * 1000 / secs - 96).roundToInt()
                if (budget < 600) {
                    Text(
                        tr("This size is very small for this length: quality will drop a lot"),
                        style = Type.Small.copy(fontSize = 13.sp, color = Color(0xFFFFB74D)),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                    )
                }
            }
            Divider()
            val kbps = exportKbps(vm, dims[0].toInt(), dims[1].toInt())
            // ProRes 4444 is ~330 Mbps at 1080p30, scaling with pixels and fps
            val mb = if (vm.exportCodec == "prores-4444") {
                val px = dims[0].toDouble() * dims[1].toDouble()
                330.0 * (px / (1920.0 * 1080.0)) * (vm.exportFps / 30.0) / 8.0 * (t.durationUs / 1e6)
            } else {
                (kbps + 128) / 8.0 / 1000.0 * (t.durationUs / 1e6)
            }
            Text(
                trf("Estimated file size: %s MB", if (mb < 10) "%.1f".format(mb) else "${mb.roundToInt()}"),
                style = Type.Small.copy(fontSize = 13.sp),
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            // export check: warn before starting when the phone cannot hold
            // the file (the estimate plus working room), not halfway through
            val context = androidx.compose.ui.platform.LocalContext.current
            val freeMb = remember {
                runCatching {
                    val stat = android.os.StatFs(context.filesDir.absolutePath)
                    stat.availableBytes / 1024.0 / 1024.0
                }.getOrDefault(Double.MAX_VALUE)
            }
            if (freeMb < mb * (if (vm.exportCodec == "prores-4444") 2.5 else 1.5) + 100) {
                Text(
                    tr("Not enough free space for this export"),
                    style = Type.Small.copy(fontSize = 13.sp, color = Color(0xFFFF8A65)),
                    modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 4.dp),
                )
            }
        }
    }
}

private val RESOLUTION_HINTS = listOf(
    "Small file for quick sharing",
    "Good for most sharing",
    "Sharp on any phone",
    "Extra sharp on big screens",
    "The finest detail, the biggest file",
)

@Composable
private fun Divider() {
    Box(Modifier.padding(horizontal = 16.dp, vertical = 14.dp).fillMaxWidth().height(1.dp).background(Color(0xFF2E2E2E)))
}

/** Where [mbps] sits on the bitrate slider: between its stops, on a log scale. */
private fun mbpsToPosition(mbps: Double): Float {
    val v = mbps.coerceIn(MBPS.first(), MBPS.last())
    val i = MBPS.indexOfLast { it <= v }.coerceIn(0, MBPS.size - 2)
    val a = MBPS[i]
    val b = MBPS[i + 1]
    return (i + (ln(v) - ln(a)) / (ln(b) - ln(a))).toFloat()
}

private fun positionToMbps(position: Float): Double {
    val p = position.coerceIn(0f, (MBPS.size - 1).toFloat())
    val i = p.toInt().coerceIn(0, MBPS.size - 2)
    val f = p - i
    val v = exp(ln(MBPS[i]) + f * (ln(MBPS[i + 1]) - ln(MBPS[i])))
    // a tenth of a megabit matters at compression bitrates, not at 50
    return if (v < 5) (v * 10).roundToInt() / 10.0 else v.roundToInt().toDouble()
}

/**
 * A setting's row: its name with a hint at the right, a track with a tick at each stop and a white
 * thumb, and the stops' names under it. Stepped unless [continuous].
 */
@Composable
private fun SettingSlider(title: String, hint: String, labels: List<String>, position: Float, continuous: Boolean = false, onChange: (Float) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = Type.Body.copy(fontSize = 16.sp, color = Palette.DockText), modifier = Modifier.weight(1f))
            Text(hint, style = Type.Small.copy(fontSize = 13.sp))
        }
        Spacer(Modifier.height(12.dp))
        val last = (labels.size - 1).toFloat()
        // The track is drawn and touched left-to-right; its numeric labels
        // must sit under their stops the same way in RTL, or 480p reads at
        // the 4K end in Persian.
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr,
        ) {
        Column {
        BoxWithConstraints(Modifier.fillMaxWidth().height(28.dp)) {
            val widthPx = constraints.maxWidth.toFloat()
            fun at(x: Float): Float {
                val p = (x / widthPx * last).coerceIn(0f, last)
                return if (continuous) p else p.roundToInt().toFloat()
            }
            Canvas(
                Modifier.fillMaxSize()
                    .pointerInput(labels, continuous) { detectTapGestures { onChange(at(it.x)) } }
                    .pointerInput(labels, continuous) { detectDragGestures { change, _ -> onChange(at(change.position.x)) } },
            ) {
                val y = size.height / 2
                val x = size.width * (position / last)
                drawLine(Color(0xFF4A4A4A), Offset(0f, y), Offset(size.width, y), 2.dp.toPx(), StrokeCap.Round)
                for (i in 1 until labels.size - 1) {
                    val tx = size.width * i / last
                    drawLine(if (tx <= x) Palette.Accent else Color(0xFF5A5A5A), Offset(tx, y - 5.dp.toPx()), Offset(tx, y + 5.dp.toPx()), 2.dp.toPx())
                }
                drawLine(Palette.Accent, Offset(0f, y), Offset(x, y), 2.dp.toPx(), StrokeCap.Round)
                val r = 11.dp.toPx()
                drawCircle(Color.White, r, Offset(x.coerceIn(r, (size.width - r).coerceAtLeast(r)), y))
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth()) {
            labels.forEachIndexed { i, l ->
                Text(
                    l,
                    style = Type.Small.copy(fontSize = 13.sp, color = Palette.DockText),
                    textAlign = when (i) {
                        0 -> TextAlign.Start
                        labels.size - 1 -> TextAlign.End
                        else -> TextAlign.Center
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        }
        }
    }
}

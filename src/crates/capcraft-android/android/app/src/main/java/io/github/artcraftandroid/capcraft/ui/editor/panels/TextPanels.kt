package io.github.artcraftandroid.capcraft.ui.editor.panels

import androidx.compose.material3.minimumInteractiveComponentSize

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.Typeface
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.artcraftandroid.capcraft.engine.Threads
import io.github.artcraftandroid.capcraft.ui.Glyph
import io.github.artcraftandroid.capcraft.ui.LucideIcons
import io.github.artcraftandroid.capcraft.ui.Palette
import io.github.artcraftandroid.capcraft.ui.Type
import io.github.artcraftandroid.capcraft.ui.editor.EditorMetrics
import io.github.artcraftandroid.capcraft.ui.editor.EditorViewModel
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import io.github.artcraftandroid.capcraft.ui.i18n.tr

/**
 * Adding or editing a title: the words at the top with the keyboard, and the style below. A new
 * title is placed at the playhead with the first letter typed.
 */
@OptIn(ExperimentalLayoutApi::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun TextPanel(vm: EditorViewModel, clipId: String?, startTab: Int = 3) {
    var id by remember { mutableStateOf(clipId) }
    var style by remember { mutableStateOf(styleOf(vm, clipId)) }
    var text by remember { mutableStateOf(style.optString("content")) }
    // 0 is typing (the keyboard up, no tab chosen); 1 to 5 the tabs. A new title starts on the
    // templates with the keyboard down, as the reference opens it; a title being changed starts on
    // its styles, or the tab the tool that opened it names.
    var tab by remember { mutableIntStateOf(if (clipId == null) 1 else startTab) }
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    // on a tab the sheet towers over the lower part of the preview; while typing the keyboard has the room
    val body = maxOf(300.dp, vm.areaHeight + EditorMetrics.DockHeight - 277.dp - 120.dp)

    // A new title is made once, with the first letter; what is typed while it is being made
    // goes on it as soon as its id comes back.
    var creating by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<JSONObject?>(null) }
    // a caption's look goes on every caption, as the reference's sheet does unless this is unticked
    var toAll by remember { mutableStateOf(true) }
    val caption = clipId != null && clipId in vm.captions

    fun push(next: JSONObject, gesture: String?) {
        style = next
        val target = id
        when {
            target != null && caption && toAll -> {
                // each keeps its own words; one step for them all
                val batch = org.json.JSONArray()
                vm.captions.forEach { other ->
                    val look = if (other == target) {
                        next
                    } else {
                        val theirs = vm.clipJson(other)?.optJSONObject("text") ?: return@forEach
                        JSONObject(next.toString()).put("content", theirs.optString("content"))
                    }
                    batch.put(JSONObject().put("op", "updateClip").put("clipId", other).put("patch", JSONObject().put("text", look)))
                }
                vm.command(JSONObject().put("op", "batch").put("commands", batch), gesture)
            }
            target != null -> vm.patch(target, JSONObject().put("text", next), gesture)
            creating -> pending = next
            next.optString("content").isNotBlank() -> {
                creating = true
                vm.addText(next) { made ->
                    id = made
                    creating = false
                    pending?.let { vm.patch(made, JSONObject().put("text", it), gesture) }
                    pending = null
                }
            }
        }
    }

    fun change(gesture: String?, edit: JSONObject.() -> Unit) {
        val next = JSONObject(style.toString())
        next.edit()
        push(next, gesture)
    }

    // favourites: a long press on a template or a font keeps it under the bookmark
    val context = androidx.compose.ui.platform.LocalContext.current
    fun kept(on: Boolean) {
        vm.message = if (on) "Added to favorites" else "Removed from favorites"
    }

    // the words open in a full-screen editor from the field's expand button
    var expanded by remember { mutableStateOf(false) }
    if (expanded) {
        FullTextEditor(text, onBack = { expanded = false }) { words ->
            expanded = false
            text = words
            change(null) { put("content", words) }
        }
    }

    // a font file from the phone, added to the project and set on the title
    val importFont = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importFont(uri) { family -> change(null) { put("fontFamily", family) } }
    }

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
            .background(Palette.DockSelected)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
            .navigationBarsPadding()
            .imePadding(),
    ) {
        Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            BasicTextField(
                value = text,
                onValueChange = {
                    text = it
                    change("text-typing") { put("content", it) }
                },
                textStyle = Type.Body.copy(fontSize = 16.sp),
                cursorBrush = SolidColor(Palette.Accent),
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Palette.CardPressed)
                    .padding(horizontal = 12.dp, vertical = 11.dp)
                    .focusRequester(focus)
                    .onFocusChanged { if (it.isFocused) tab = 0 },
                decorationBox = { inner ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) {
                            if (text.isEmpty()) Text(tr("Enter text"), style = Type.Body.copy(fontSize = 16.sp, color = Palette.TextSecondary))
                            inner()
                        }
                        Glyph(
                            LucideIcons.Expand,
                            Palette.DockText,
                            Modifier.padding(start = 8.dp).clickable {
                                keyboard?.hide()
                                expanded = true
                            },
                            size = 18.dp,
                            description = "Expand",
                        )
                    }
                },
            )
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier.minimumInteractiveComponentSize().size(40.dp).clickable {
                    vm.endGesture()
                    keyboard?.hide()
                    vm.panel = null
                },
                contentAlignment = Alignment.Center,
            ) { Glyph(LucideIcons.Check, Palette.DockText, size = 26.dp, description = "Done") }
        }
        // the sheet's handle
        Box(Modifier.align(Alignment.CenterHorizontally).padding(vertical = 6.dp).size(36.dp, 4.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFF555555)))
        Tabs(listOf("Templates", "Fonts", "Styles", "Effects", "Animations", "Bubbles"), tab - 1) {
            tab = it + 1
            keyboard?.hide()
            focusManager.clearFocus()
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Palette.Timeline))
        // the look on every caption, on the tabs that set it
        if (caption && tab in setOf(1, 2, 3, 6)) {
            Row(
                Modifier.padding(start = 14.dp, top = 8.dp, bottom = 2.dp).clickable { toAll = !toAll }.padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(18.dp).clip(CircleShape)
                        .then(if (toAll) Modifier.background(Palette.Accent) else Modifier.border(1.5.dp, Palette.TextSecondary, CircleShape)),
                    contentAlignment = Alignment.Center,
                ) { if (toAll) Box(Modifier.size(7.dp).clip(CircleShape).background(Color.Black)) }
                Spacer(Modifier.width(8.dp))
                Text(tr("Apply to all captions"), style = Type.Small.copy(color = Palette.Text))
            }
        }
        if (tab != 0) {
            // a grid scrolls by itself; the other tabs scroll as a column
            Column(
                Modifier.fillMaxWidth().height(body)
                    .then(if (tab == 5) Modifier else Modifier.verticalScroll(rememberScrollState()))
                    .padding(horizontal = if (tab == 5) 0.dp else 12.dp),
            ) {
                when (tab) {
                    1 -> TemplatesTab(style, onKept = ::kept) { t ->
                        change(null) {
                            put("fontFamily", t.family)
                            put("fontWeight", t.weight)
                            put("italic", t.italic)
                            put("color", t.color)
                            if (t.stroke != null) {
                                put("strokeWidth", 0.005)
                                put("strokeColor", t.stroke)
                            } else {
                                put("strokeWidth", 0.0)
                            }
                            put("background", t.plate ?: "")
                            put("shadow", t.shadow)
                            t.size?.let { put("fontSize", it) }
                            if (t.centered) put("align", "center")
                            // an empty title takes the template's words, to be typed over
                            if (text.isBlank()) {
                                text = t.word
                                put("content", t.word)
                            }
                        }
                    }
                    // four across, each name in its own face, as the reference shows its fonts
                    2 -> Column(Modifier.padding(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        val bundled = rememberFontFaces()
                        val own = remember(vm.timeline?.revision) { projectFaces(vm) }
                        var fontKind by remember { mutableIntStateOf(0) }
                        var fontQuery by remember { mutableStateOf<String?>(null) }
                        var keptFonts by remember { mutableStateOf(false) }
                        val keptSet = remember(Favorites.version.intValue) { Favorites.of(context, "font") }
                        KindsRow(FONT_KINDS, fontKind, fontQuery, { fontKind = it; keptFonts = false }, { fontQuery = it }, "Search fonts", keptFonts) { keptFonts = true }
                        // the Import tile first (the empty name), then the project's own fonts, then everyone's;
                        // a kind shows its own families alone
                        val everyone = bundled.filter { b -> own.none { it.first == b.first } }
                        val fontWords = fontQuery?.trim().orEmpty()
                        val faces = when {
                            fontWords.isNotEmpty() -> (own + everyone).filter { it.first.contains(fontWords, ignoreCase = true) }
                            keptFonts -> (own + everyone).filter { it.first in keptSet }
                            fontKind == 0 -> listOf<Pair<String, androidx.compose.ui.text.font.FontFamily?>>("" to null) + own + everyone
                            else -> everyone.filter { FONT_KIND[it.first] == FONT_KINDS[fontKind] }
                        }
                        faces.chunked(4).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                row.forEach { (f, typeface) ->
                                    if (f.isEmpty()) {
                                        Column(
                                            Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(6.dp)).background(Palette.Card)
                                                .clickable { importFont.launch(FONT_TYPES) },
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center,
                                        ) {
                                            Glyph(LucideIcons.Plus, Palette.Text, size = 16.dp)
                                            Text(tr("Import"), style = Type.Small.copy(color = Palette.Text, fontSize = 11.sp))
                                        }
                                        return@forEach
                                    }
                                    val selected = style.optString("fontFamily").trim('"') == f
                                    Box(
                                        Modifier
                                            .weight(1f)
                                            .height(46.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Palette.Card)
                                            .then(if (selected) Modifier.border(2.dp, Color.White, RoundedCornerShape(6.dp)) else Modifier)
                                            .combinedClickable(
                                                onClick = { change(null) { put("fontFamily", f) } },
                                                onLongClick = { kept(Favorites.toggle(context, "font", f)) },
                                            )
                                            .padding(horizontal = 4.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            f,
                                            style = Type.Body.copy(color = Palette.Text, fontSize = 14.sp),
                                            fontFamily = typeface,
                                            maxLines = 1,
                                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                        )
                                        if (f in keptSet) {
                                            Glyph(LucideIcons.Bookmark, Color.White, Modifier.align(Alignment.TopEnd).padding(2.dp), size = 10.dp)
                                        }
                                    }
                                }
                                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                    3 -> StylesTab(vm, id, style, ::change) { words -> text = words }
                    4 -> WordArtTab(vm, id, style, ::change)
                    5 -> {
                        val made = id
                        if (made == null) {
                            Text(tr("Type the words first, then choose how they come and go."), style = Type.Small, modifier = Modifier.padding(top = 16.dp))
                        } else {
                            AnimationChoices(vm, made)
                        }
                    }
                    6 -> BubblesTab(style) { b ->
                        change(null) {
                            if (b == null) {
                                put("backgroundShape", "")
                                put("backgroundOutline", "")
                                put("background", "")
                            } else {
                                put("backgroundShape", b.shape)
                                put("backgroundOutline", b.outline)
                                put("background", b.plate)
                                put("color", b.words)
                                put("strokeWidth", 0.0)
                                put("backgroundPaddingX", 0.025)
                                put("backgroundPaddingY", 0.018)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * The words in a full-screen editor: back leaves them as they were, Done keeps them, and the arrows
 * step back and forth through what was typed here.
 */
@Composable
internal fun FullTextEditor(start: String, onBack: () -> Unit, onDone: (String) -> Unit) {
    var words by remember { mutableStateOf(start) }
    val back = remember { mutableStateListOf<String>() }
    val ahead = remember { mutableStateListOf<String>() }
    val focus = remember { FocusRequester() }
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onBack,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Column(Modifier.fillMaxSize().background(Palette.Panel).statusBarsPadding().navigationBarsPadding().imePadding()) {
            Row(Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.minimumInteractiveComponentSize().size(44.dp).clickable(onClick = onBack), contentAlignment = Alignment.Center) {
                    Glyph(LucideIcons.ChevronLeft, Palette.Text, size = 26.dp, description = "Back")
                }
                Spacer(Modifier.weight(1f))
                Box(
                    Modifier.minimumInteractiveComponentSize().size(40.dp).clickable(enabled = back.isNotEmpty()) {
                        ahead.add(words)
                        words = back.removeAt(back.lastIndex)
                    },
                    contentAlignment = Alignment.Center,
                ) { Glyph(LucideIcons.Undo2, if (back.isNotEmpty()) Palette.Text else Palette.Disabled, size = 22.dp, description = "Undo") }
                Box(
                    Modifier.minimumInteractiveComponentSize().size(40.dp).clickable(enabled = ahead.isNotEmpty()) {
                        back.add(words)
                        words = ahead.removeAt(ahead.lastIndex)
                    },
                    contentAlignment = Alignment.Center,
                ) { Glyph(LucideIcons.Redo2, if (ahead.isNotEmpty()) Palette.Text else Palette.Disabled, size = 22.dp, description = "Redo") }
                Spacer(Modifier.width(8.dp))
                Text(
                    "Done",
                    style = Type.BodyStrong.copy(fontSize = 14.sp, color = Color(0xFF111111)),
                    modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(Color.White).clickable { onDone(words) }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
            BasicTextField(
                value = words,
                onValueChange = {
                    // a step for each change of word, not each letter
                    if (back.isEmpty() || it.trimEnd().count { c -> c == ' ' || c == '\n' } != words.trimEnd().count { c -> c == ' ' || c == '\n' }) back.add(words)
                    ahead.clear()
                    words = it
                },
                textStyle = Type.Body.copy(fontSize = 17.sp, color = Palette.Text),
                cursorBrush = SolidColor(Palette.Accent),
                modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 20.dp, vertical = 12.dp).focusRequester(focus),
            )
        }
    }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
}

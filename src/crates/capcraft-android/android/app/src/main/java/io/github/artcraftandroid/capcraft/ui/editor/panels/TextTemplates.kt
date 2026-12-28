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

/** A ready-made title of our own: its sample words, a face and a look. */
internal class TextTemplate(
    val word: String,
    val family: String,
    val color: String,
    val weight: Int = 400,
    val italic: Boolean = false,
    val stroke: String? = null,
    val plate: String? = null,
    val shadow: Boolean = false,
    /** Which of [TEMPLATE_KINDS] it is shown under, besides the first. */
    val kinds: Set<String> = emptySet(),
    /** The size it sets, as a fraction of the frame's height; null keeps the title's own. */
    val size: Double? = null,
    /** Whether it centres the title, in the reels safe area, whatever it was. */
    val centered: Boolean = false,
) {
    /** What it is kept under among the favourites. */
    val key: String get() = "$word|$family"
}

/** The kinds the Templates tab sorts its titles into; the first shows them all. */
internal val TEMPLATE_KINDS = listOf("Trending", "Persian", "Bold", "Script", "Labels", "Fun", "Classic")

/** The plain title every other template departs from. */
internal val DEFAULT_TEMPLATE = TextTemplate("", "Inter", "#ffffff", weight = 700)

internal val TEMPLATES = listOf(
    DEFAULT_TEMPLATE,
    // Persian reels starters, our own words in Vazirmatn bold: short lines that
    // fit a 9:16 frame's safe area, centred, sized to read at a glance. The
    // engine shapes them right-to-left; the words are the user's to type over.
    TextTemplate("تولدت مبارک!", "Vazirmatn", "#ffffff", weight = 700, plate = "#ff2d55", kinds = setOf("Persian", "Fun"), size = 0.065, centered = true),
    TextTemplate("خانواده‌ی عزیزم", "Vazirmatn", "#ffffff", weight = 700, shadow = true, kinds = setOf("Persian", "Classic"), size = 0.06, centered = true),
    TextTemplate("خاطره‌های قشنگ", "Vazirmatn", "#ffd166", weight = 700, shadow = true, kinds = setOf("Persian", "Classic"), size = 0.06, centered = true),
    TextTemplate("فروش ویژه", "Vazirmatn", "#ffffff", weight = 700, plate = "#e53935", kinds = setOf("Persian", "Labels", "Bold"), size = 0.07, centered = true),
    TextTemplate("تخفیف امروز", "Vazirmatn", "#111111", weight = 700, plate = "#ffd600", kinds = setOf("Persian", "Labels"), size = 0.065, centered = true),
    TextTemplate("ادامه بده، می‌رسی", "Vazirmatn", "#ffcc00", weight = 700, stroke = "#000000", kinds = setOf("Persian", "Bold"), size = 0.06, centered = true),
    TextTemplate("امروز روز توست", "Vazirmatn", "#ffffff", weight = 700, plate = "#7c4dff", kinds = setOf("Persian", "Labels"), size = 0.06, centered = true),
    TextTemplate("ممنون که هستی", "Vazirmatn", "#ffffff", weight = 700, stroke = "#ff4081", kinds = setOf("Persian", "Fun"), size = 0.06, centered = true),
    TextTemplate("BIG NEWS", "Anton", "#ffffff", stroke = "#000000", kinds = setOf("Bold")),
    TextTemplate("Weekend", "Pacifico", "#ffd166", shadow = true, kinds = setOf("Script")),
    TextTemplate("SALE", "Bebas Neue", "#ffffff", plate = "#ff2d55", kinds = setOf("Labels", "Bold")),
    TextTemplate("Day One", "DM Serif Display", "#ffffff", italic = true, shadow = true, kinds = setOf("Classic")),
    TextTemplate("WOW!", "Bangers", "#ffcc00", stroke = "#000000", kinds = setOf("Fun", "Bold")),
    TextTemplate("Road trip", "Permanent Marker", "#ffffff", shadow = true, kinds = setOf("Fun")),
    TextTemplate("Cheers", "Lobster", "#ff8fab", stroke = "#ffffff", kinds = setOf("Script")),
    TextTemplate("LIVE", "Archivo Black", "#ffffff", plate = "#e53935", kinds = setOf("Labels")),
    TextTemplate("TOP 5", "Montserrat", "#00e5ff", weight = 900, stroke = "#000000", kinds = setOf("Bold")),
    TextTemplate("Sunday", "Caveat Brush", "#ffffff", shadow = true, kinds = setOf("Script")),
    TextTemplate("Oh no!", "Londrina Solid", "#ff5252", weight = 900, stroke = "#ffffff", kinds = setOf("Fun")),
    TextTemplate("Ready?", "Space Grotesk", "#000000", weight = 700, plate = "#ffd600", kinds = setOf("Labels")),
    TextTemplate("vibes", "Rubik Scribble", "#e1bee7", shadow = true, kinds = setOf("Fun", "Script")),
    TextTemplate("Chapter 1", "Abril Fatface", "#ffffff", plate = "#000000", kinds = setOf("Classic", "Labels")),
    TextTemplate("THE END", "Staatliches", "#ffffff", shadow = true, kinds = setOf("Classic", "Bold")),
    TextTemplate("Level up", "Pixelify Sans", "#69f0ae", stroke = "#000000", kinds = setOf("Fun")),
    TextTemplate("New post", "Montserrat", "#ffffff", weight = 900, plate = "#7c4dff", kinds = setOf("Labels")),
    TextTemplate("Thank you", "Pacifico", "#ffffff", stroke = "#ff4081", kinds = setOf("Script")),
    TextTemplate("SUMMER", "Anton", "#ffeb3b", shadow = true, kinds = setOf("Bold")),
    TextTemplate("Coming soon", "Space Grotesk", "#ffffff", weight = 700, plate = "#222222", kinds = setOf("Labels", "Classic")),
    TextTemplate("GAME OVER", "Pixelify Sans", "#ff5252", stroke = "#000000", kinds = setOf("Fun")),
    TextTemplate("hello", "Caveat Brush", "#80deea", shadow = true, kinds = setOf("Script")),
    TextTemplate("Episode 2", "DM Serif Display", "#ffffff", italic = true, plate = "#1a237e", kinds = setOf("Classic", "Labels")),
    TextTemplate("FOLLOW", "Archivo Black", "#ffffff", plate = "#ff1744", kinds = setOf("Labels", "Bold")),
    TextTemplate("BREAKING", "Black Ops One", "#ffffff", plate = "#d50000", kinds = setOf("Labels", "Bold")),
    TextTemplate("Pro tip", "Hanken Grotesk", "#111111", weight = 700, plate = "#b2ff59", kinds = setOf("Labels")),
    TextTemplate("Fun fact", "Kosugi Maru", "#ffffff", plate = "#2979ff", kinds = setOf("Labels", "Fun")),
    TextTemplate("STEP 1", "Secular One", "#ffffff", stroke = "#000000", kinds = setOf("Bold")),
    TextTemplate("Mission", "Hammersmith One", "#ffab00", shadow = true, kinds = setOf("Bold")),
    TextTemplate("Spooky", "Frijole", "#ff9100", stroke = "#000000", kinds = setOf("Fun")),
    TextTemplate("Sweet", "Emilys Candy", "#ff80ab", stroke = "#ffffff", kinds = setOf("Fun", "Script")),
    TextTemplate("Plot twist", "Mystery Quest", "#ffffff", shadow = true, kinds = setOf("Fun")),
    TextTemplate("NIGHT OUT", "Bungee Hairline", "#ffffff", shadow = true, kinds = setOf("Fun", "Classic")),
    TextTemplate("Kawaii", "Zen Tokyo Zoo", "#ffffff", plate = "#ff4081", kinds = setOf("Fun")),
    TextTemplate("Travel diary", "Shadows Into Light Two", "#ffffff", shadow = true, kinds = setOf("Script")),
    TextTemplate("RETRO", "Atomic Age", "#ffd740", stroke = "#d84315", kinds = setOf("Classic")),
    TextTemplate("WORKOUT", "Germania One", "#ffffff", plate = "#212121", kinds = setOf("Bold", "Labels")),
    TextTemplate("Happy birthday", "Lobster", "#ffeb3b", stroke = "#e91e63", kinds = setOf("Script", "Fun")),
    TextTemplate("Before", "Montserrat", "#ffffff", weight = 900, plate = "#424242", kinds = setOf("Labels")),
    TextTemplate("After", "Montserrat", "#111111", weight = 900, plate = "#ffffff", kinds = setOf("Labels")),
    TextTemplate("OMG", "Bangers", "#ffffff", stroke = "#d500f9", kinds = setOf("Fun", "Bold")),
    TextTemplate("Highlights", "Bebas Neue", "#00e676", shadow = true, kinds = setOf("Bold")),
    TextTemplate("Subscribe", "Archivo Black", "#ffffff", plate = "#e53935", kinds = setOf("Labels")),
    TextTemplate("Recipe", "DM Serif Display", "#ffe0b2", italic = true, shadow = true, kinds = setOf("Classic")),
    TextTemplate("Unboxing", "Space Grotesk", "#ffffff", weight = 700, stroke = "#304ffe", kinds = setOf("Bold")),
    TextTemplate("today", "Permanent Marker", "#ffee58", shadow = true, kinds = setOf("Script", "Fun")),
    TextTemplate("Q&A", "Abril Fatface", "#ffffff", plate = "#6200ea", kinds = setOf("Classic", "Labels")),
)

/**
 * The text panel's Templates tab: the kinds across the top as text, the chosen one white, and under
 * them our own ready-made titles of that kind, four across, each drawn as it looks; Default first.
 */
@Composable
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
internal fun TemplatesTab(style: JSONObject, onKept: (Boolean) -> Unit, onPick: (TextTemplate) -> Unit) {
    val faces = rememberFontFaces().toMap()
    var kind by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf<String?>(null) }
    val context = androidx.compose.ui.platform.LocalContext.current
    var keptTab by remember { mutableStateOf(false) }
    val kept = remember(Favorites.version.intValue) { Favorites.of(context, "template") }
    val words = query?.trim().orEmpty()
    val shown = if (words.isNotEmpty()) {
        TEMPLATES.filter { it !== DEFAULT_TEMPLATE && (it.word.contains(words, ignoreCase = true) || it.family.contains(words, ignoreCase = true)) }
    } else if (keptTab) {
        TEMPLATES.filter { it.key in kept }
    } else {
        TEMPLATES.filter { it === DEFAULT_TEMPLATE || kind == 0 || TEMPLATE_KINDS[kind] in it.kinds }
    }
    KindsRow(TEMPLATE_KINDS, kind, query, { kind = it; keptTab = false }, { query = it }, "Search templates", keptTab) { keptTab = true }
    if (keptTab && shown.isEmpty()) {
        Text(tr("Press and hold one to keep it here"), style = Type.Small, modifier = Modifier.padding(vertical = 24.dp))
    }
    Column(Modifier.padding(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        shown.chunked(4).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { t ->
                    val chosen = style.optString("fontFamily").trim('"') == t.family && style.optString("color").equals(t.color, true) &&
                        (style.optString("background").isNotEmpty() == (t.plate != null))
                    Box(
                        Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF2E2E2E))
                            .then(if (chosen) Modifier.border(2.dp, Color.White, RoundedCornerShape(6.dp)) else Modifier)
                            .combinedClickable(
                                onClick = { onPick(t) },
                                onLongClick = { if (t !== DEFAULT_TEMPLATE) onKept(Favorites.toggle(context, "template", t.key)) },
                            )
                            .padding(4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (t === DEFAULT_TEMPLATE) {
                            Text(tr("Default"), style = Type.Body.copy(color = Palette.Text, fontSize = 15.sp))
                            return@Box
                        }
                        if (t.key in kept) {
                            Glyph(LucideIcons.Bookmark, Color.White, Modifier.align(Alignment.TopEnd).padding(2.dp), size = 11.dp)
                        }
                        Box(
                            Modifier.clip(RoundedCornerShape(3.dp)).background(t.plate?.let(::color) ?: Color.Transparent)
                                .padding(horizontal = 5.dp, vertical = 2.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            // shrunk until no word is broken across lines
                            var size by remember(t) { mutableStateOf(21f) }
                            val base = Type.BodyStrong.copy(
                                fontSize = size.sp,
                                lineHeight = (size + 1f).sp,
                                fontWeight = FontWeight(t.weight),
                                fontStyle = if (t.italic) androidx.compose.ui.text.font.FontStyle.Italic else null,
                                fontFamily = faces[t.family],
                                shadow = if (t.shadow) androidx.compose.ui.graphics.Shadow(Color(0xAA000000), androidx.compose.ui.geometry.Offset(2f, 3f), 6f) else null,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            )
                            if (t.stroke != null) {
                                Text(t.word, style = base.copy(color = color(t.stroke), drawStyle = Stroke(width = 6f), shadow = null), maxLines = 2)
                            }
                            Text(
                                t.word,
                                style = base.copy(color = color(t.color)),
                                maxLines = 2,
                                onTextLayout = { layout ->
                                    val words = t.word.split(' ').count { it.isNotEmpty() }
                                    if ((layout.lineCount > minOf(words, 2) || layout.hasVisualOverflow) && size > 10f) size -= 1.5f
                                },
                            )
                        }
                    }
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/**
 * A row of kinds as the reference heads its shelves: a search at the start, then the kinds as words,
 * the chosen one white. With the search open ([query] not null) the row is a search field and a
 * Cancel.
 */
@Composable
internal fun KindsRow(
    kinds: List<String>,
    chosen: Int,
    query: String?,
    onKind: (Int) -> Unit,
    onQuery: (String?) -> Unit,
    hint: String,
    keptOn: Boolean = false,
    onKept: () -> Unit = {},
) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp).height(40.dp), verticalAlignment = Alignment.CenterVertically) {
        if (query != null) {
            Box(Modifier.weight(1f)) { SearchField(query, { onQuery(it) }, hint, autoFocus = true) }
            Text(
                "Cancel",
                style = Type.Body.copy(color = Palette.DockText, fontSize = 14.sp),
                modifier = Modifier.clickable { onQuery(null) }.padding(horizontal = 10.dp, vertical = 8.dp),
            )
            return@Row
        }
        Box(Modifier.size(30.dp).clickable { onQuery("") }, contentAlignment = Alignment.Center) {
            Glyph(LucideIcons.Search, Palette.DockText, size = 18.dp, description = hint)
        }
        Box(Modifier.padding(horizontal = 8.dp).size(1.dp, 16.dp).background(Color(0xFF444444)))
        // the ones kept by a long press
        Box(Modifier.padding(end = 10.dp).size(28.dp).clickable(onClick = onKept), contentAlignment = Alignment.Center) {
            Glyph(LucideIcons.Bookmark, if (keptOn) Palette.Text else Palette.TextSecondary, size = 17.dp, description = "Favorites")
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            kinds.forEachIndexed { i, name ->
                val on = i == chosen && !keptOn
                Text(
                    tr(name),
                    style = Type.Body.copy(fontSize = 14.sp, color = if (on) Palette.Text else Palette.TextSecondary, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal),
                    modifier = Modifier.clickable { onKind(i) }.padding(vertical = 4.dp),
                )
            }
        }
    }
}

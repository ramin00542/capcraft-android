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
 * A word-art look of our own for a title: its fill, its own outline, and any of a gradient over the
 * letters, a second outer line, a glow and a cast shadow (the engine's title packages).
 */
internal class WordArt(
    val name: String,
    val kind: String,
    val fill: String = "#ffffff",
    val stroke: String? = null,
    val gradient: Pair<String, String>? = null,
    val outline: String? = null,
    val glow: String? = null,
    val shadow: String? = null,
) {
    /** What the panel compares to tell which look a title wears. */
    val signature: String get() = listOf(gradient?.first ?: fill, stroke, gradient?.second, outline, glow, shadow).joinToString("|") { it.orEmpty().lowercase() }
}

/** The kinds the Effects tab sorts its looks into; the first shows them all. */
internal val WORD_ART_KINDS = listOf("Trending", "Glow", "Outline", "Gradient", "Comic")

internal val WORD_ART = listOf(
    WordArt("Outline", "Outline", stroke = "#000000"),
    WordArt("Neon Blue", "Glow", glow = "#00b4ff"),
    WordArt("Neon Pink", "Glow", glow = "#ff2fb9"),
    WordArt("Neon Green", "Glow", glow = "#39ff14"),
    WordArt("Halo", "Glow", glow = "#ffffff", stroke = "#9e9e9e"),
    WordArt("Double", "Outline", stroke = "#000000", outline = "#ffd400"),
    WordArt("Fire", "Gradient", gradient = "#ffe259" to "#ff3d00", stroke = "#7a1f00", glow = "#ff6a00"),
    WordArt("Gold", "Gradient", gradient = "#fff3b0" to "#d4a017", stroke = "#6b4e00", shadow = "#000000"),
    WordArt("Ice", "Gradient", gradient = "#ffffff" to "#7fd8ff", stroke = "#0a4c8c", glow = "#9be7ff"),
    WordArt("Candy", "Outline", fill = "#ff8fcf", stroke = "#ffffff", outline = "#ff2f92"),
    WordArt("Sunset", "Gradient", gradient = "#ffb347" to "#ff4e8a", stroke = "#ffffff"),
    WordArt("Ocean", "Gradient", gradient = "#6ee7f9" to "#2563eb", outline = "#ffffff"),
    WordArt("Comic", "Comic", fill = "#ffe600", stroke = "#000000", outline = "#ffffff", shadow = "#000000"),
    WordArt("Retro", "Comic", fill = "#ffd166", stroke = "#ef476f", shadow = "#073b4c"),
    WordArt("Pop", "Comic", fill = "#ff1744", stroke = "#ffffff", outline = "#000000"),
    WordArt("Violet", "Glow", fill = "#e1bee7", stroke = "#7b1fa2", glow = "#b388ff"),
    WordArt("Mint", "Glow", stroke = "#00bfa5", glow = "#64ffda"),
    WordArt("Drop Shadow", "Outline", shadow = "#000000"),
    WordArt("Ink", "Outline", fill = "#000000", stroke = "#ffffff", outline = "#000000"),
    WordArt("Lime", "Gradient", gradient = "#eeff41" to "#00e676", stroke = "#1b5e20"),
    WordArt("Prism", "Gradient", gradient = "#ff5acd" to "#5ad8ff", stroke = "#ffffff"),
    WordArt("Chrome", "Gradient", gradient = "#ffffff" to "#8e9eab", stroke = "#263238", shadow = "#000000"),
    WordArt("Lava", "Glow", gradient = "#ffc107" to "#d50000", glow = "#ff3d00"),
    WordArt("Night", "Glow", outline = "#1a237e", glow = "#3d5afe"),
    WordArt("Bubblegum", "Comic", fill = "#ffffff", stroke = "#ff4081", outline = "#ffffff", shadow = "#c51162"),
    WordArt("Toxic", "Comic", fill = "#b2ff59", stroke = "#000000", glow = "#76ff03"),
)

/** The look [style] and the title's packages add up to, as a [WordArt.signature]. */
internal fun wornSignature(vm: EditorViewModel, clipId: String, style: JSONObject): String {
    val stroke = if (style.optDouble("strokeWidth", 0.0) > 0.0) style.optString("strokeColor") else ""
    val outline = styleParams(vm, clipId, OUTLINE)?.let { hexColour(it.optDouble("color", 255.0)) }.orEmpty()
    val glow = styleParams(vm, clipId, GLOW)?.let { hexColour(it.optDouble("color", 255.0)) }.orEmpty()
    val shadow = styleParams(vm, clipId, SHADOW)?.let { hexColour(it.optDouble("color", 255.0)) }.orEmpty()
    return listOf(style.optString("color"), stroke, style.optString("gradient"), outline, glow, shadow).joinToString("|") { it.lowercase() }
}

/**
 * The text panel's Effects tab as the reference lays it out: the kinds over a grid of word-art
 * looks, each tile the word drawn in it; a tap puts it on the title (its fill and outline, and its
 * gradient, outer line, glow and shadow) in one step, None takes them all off. A long press keeps
 * one under the bookmark.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun WordArtTab(vm: EditorViewModel, clipId: String?, style: JSONObject, change: (String?, JSONObject.() -> Unit) -> Unit) {
    val made = clipId ?: run {
        Text(tr("Type the words first, then give them an effect."), style = Type.Small, modifier = Modifier.padding(16.dp))
        return
    }
    val context = androidx.compose.ui.platform.LocalContext.current
    val faces = rememberFontFaces().toMap()
    var kind by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf<String?>(null) }
    var keptTab by remember { mutableStateOf(false) }
    val kept = remember(Favorites.version.intValue) { Favorites.of(context, "wordart") }
    val words = query?.trim().orEmpty()
    val shown = when {
        words.isNotEmpty() -> WORD_ART.filter { it.name.contains(words, ignoreCase = true) }
        keptTab -> WORD_ART.filter { it.name in kept }
        kind == 0 -> WORD_ART
        else -> WORD_ART.filter { it.kind == WORD_ART_KINDS[kind] }
    }
    val worn = remember(style, vm.timeline?.revision) { wornSignature(vm, made, style) }

    fun wear(look: WordArt?) {
        change("word-art") {
            // a gradient is the words' own: the fill at the top, the second colour at the bottom
            put("color", look?.gradient?.first ?: look?.fill ?: "#ffffff")
            put("gradient", look?.gradient?.second ?: "")
            if (look?.stroke != null) {
                put("strokeWidth", 0.006)
                put("strokeColor", look.stroke)
            } else {
                put("strokeWidth", 0.0)
            }
            put("shadow", false)
        }
        setStyles(
            vm,
            made,
            mapOf(
                OUTLINE to look?.outline?.let { JSONObject().put("color", packedColour(it)).put("width", 35) },
                GLOW to look?.glow?.let { JSONObject().put("color", packedColour(it)).put("strength", 75).put("range", 45) },
                SHADOW to look?.shadow?.let { JSONObject().put("color", packedColour(it)).put("opacity", 80).put("blur", 10).put("distance", 25).put("angle", 45) },
            ),
            "word-art",
        )
        vm.endGesture()
    }

    KindsRow(WORD_ART_KINDS, kind, query, { kind = it; keptTab = false }, { query = it }, "Search effects", keptTab) { keptTab = true }
    if (keptTab && shown.isEmpty()) {
        Text(tr("Press and hold one to keep it here"), style = Type.Small, modifier = Modifier.padding(vertical = 24.dp))
    }
    val none = if (words.isEmpty() && !keptTab) 1 else 0
    Column(Modifier.padding(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        (List<WordArt?>(none) { null } + shown).chunked(4).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { look ->
                    val chosen = if (look == null) worn == WordArt("", "").signature else worn == look.signature
                    Box(
                        Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF2E2E2E))
                            .then(if (chosen) Modifier.border(2.dp, Color.White, RoundedCornerShape(6.dp)) else Modifier)
                            .combinedClickable(
                                onClick = { wear(look) },
                                onLongClick = {
                                    if (look != null) {
                                        vm.message = if (Favorites.toggle(context, "wordart", look.name)) "Added to favorites" else "Removed from favorites"
                                    }
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (look == null) {
                            Glyph(LucideIcons.CircleSlash, Palette.TextSecondary, size = 26.dp)
                        } else {
                            WordArtSample(look, faces["Archivo Black"])
                            if (look.name in kept) {
                                Glyph(LucideIcons.Bookmark, Color.White, Modifier.align(Alignment.TopEnd).padding(3.dp), size = 11.dp)
                            }
                        }
                    }
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** "ART" drawn in [look]: its glow and outer line under its outline, its fill or gradient on top. */
@Composable
internal fun WordArtSample(look: WordArt, face: androidx.compose.ui.text.font.FontFamily?) {
    val base = Type.BodyStrong.copy(fontSize = 29.sp, fontFamily = face, letterSpacing = 0.5.sp)
    Box(contentAlignment = Alignment.Center) {
        // the halo: a blurred shadow of the widest layer, in the glow's colour
        val under = look.glow?.let { androidx.compose.ui.graphics.Shadow(color(it), androidx.compose.ui.geometry.Offset.Zero, 30f) }
        val cast = look.shadow?.let { androidx.compose.ui.graphics.Shadow(color(it).copy(alpha = 0.85f), androidx.compose.ui.geometry.Offset(4f, 5f), 3f) }
        if (look.outline != null) {
            Text("ART", style = base.copy(color = color(look.outline), drawStyle = Stroke(width = 20f, join = androidx.compose.ui.graphics.StrokeJoin.Round), shadow = under ?: cast))
        }
        if (look.stroke != null) {
            Text("ART", style = base.copy(color = color(look.stroke), drawStyle = Stroke(width = 9f, join = androidx.compose.ui.graphics.StrokeJoin.Round), shadow = if (look.outline == null) under ?: cast else null))
        }
        val fill = look.gradient?.let { (a, b) -> base.copy(brush = androidx.compose.ui.graphics.Brush.verticalGradient(listOf(color(a), color(b)))) } ?: base.copy(color = color(look.fill))
        Text("ART", style = fill.copy(shadow = if (look.outline == null && look.stroke == null) under ?: cast else null))
    }
}

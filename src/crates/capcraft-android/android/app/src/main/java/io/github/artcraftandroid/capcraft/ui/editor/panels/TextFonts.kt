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

/** The fonts the engine draws titles in. */
val FONTS = listOf(
    "Vazirmatn", "Inter", "Montserrat", "Hanken Grotesk", "Space Grotesk", "Anton", "Bebas Neue", "Archivo Black",
    "Abril Fatface", "DM Serif Display", "Lobster", "Pacifico", "Permanent Marker", "Caveat Brush",
    "Bangers", "Staatliches", "Secular One", "Hammersmith One", "Londrina Solid", "Black Ops One",
    "Pixelify Sans", "Rubik Scribble", "Shadows Into Light Two", "Emilys Candy", "Frijole", "Mystery Quest",
    "Atomic Age", "Germania One", "Bungee Hairline", "Zen Tokyo Zoo", "Kosugi Maru",
)

/** The kinds the Fonts tab sorts the families into, the first showing them all. */
internal val FONT_KINDS = listOf("All", "Clean", "Bold", "Script", "Serif", "Fun")

/** Which kind each bundled family is shown under, besides All. */
internal val FONT_KIND = mapOf(
    "Vazirmatn" to "Clean", "Inter" to "Clean", "Montserrat" to "Clean", "Hanken Grotesk" to "Clean", "Space Grotesk" to "Clean", "Kosugi Maru" to "Clean",
    "Anton" to "Bold", "Bebas Neue" to "Bold", "Archivo Black" to "Bold", "Staatliches" to "Bold", "Secular One" to "Bold",
    "Hammersmith One" to "Bold", "Londrina Solid" to "Bold", "Black Ops One" to "Bold", "Germania One" to "Bold",
    "Lobster" to "Script", "Pacifico" to "Script", "Caveat Brush" to "Script", "Shadows Into Light Two" to "Script", "Permanent Marker" to "Script",
    "Abril Fatface" to "Serif", "DM Serif Display" to "Serif", "Atomic Age" to "Serif",
    "Bangers" to "Fun", "Pixelify Sans" to "Fun", "Rubik Scribble" to "Fun", "Emilys Candy" to "Fun", "Frijole" to "Fun",
    "Mystery Quest" to "Fun", "Bungee Hairline" to "Fun", "Zen Tokyo Zoo" to "Fun",
)

/** The engine's font families, each with a Compose font made from its file (null until loaded). */
@Composable
fun rememberFontFaces(): List<Pair<String, androidx.compose.ui.text.font.FontFamily?>> {
    val faces by androidx.compose.runtime.produceState(FontFaceCache.list) {
        if (FontFaceCache.list.isNotEmpty()) return@produceState
        value = withContext(Threads.thumbnails) {
            runCatching {
                io.github.artcraftandroid.capcraft.core.fontFaces().map { face ->
                    face.family to runCatching {
                        androidx.compose.ui.text.font.FontFamily(
                            androidx.compose.ui.text.font.Typeface(android.graphics.Typeface.createFromFile(face.path)),
                        )
                    }.getOrNull()
                }
            }.getOrDefault(FONTS.map { it to null })
        }.also { FontFaceCache.list = it }
    }
    return faces
}

/** What a font file can be offered as by the phone's file picker. */
internal val FONT_TYPES = arrayOf(
    "font/ttf", "font/otf", "font/sfnt", "application/x-font-ttf", "application/x-font-otf",
    "application/font-sfnt", "application/vnd.ms-opentype", "application/octet-stream",
)

/** The fonts added to this project, each with its face for drawing its name. */
internal fun projectFaces(vm: EditorViewModel): List<Pair<String, androidx.compose.ui.text.font.FontFamily?>> =
    runCatching { vm.session?.projectFonts() }.getOrNull().orEmpty().map { face ->
        face.family to runCatching {
            androidx.compose.ui.text.font.FontFamily(androidx.compose.ui.text.font.Typeface(android.graphics.Typeface.createFromFile(face.path)))
        }.getOrNull()
    }

internal object FontFaceCache {
    @Volatile var list: List<Pair<String, androidx.compose.ui.text.font.FontFamily?>> = emptyList()
}

/**
 * Colour swatches for text, strokes and backgrounds: the greys from white to black, then each hue
 * round the wheel in four shades from pale to deep, as a long palette to scroll.
 */
val SWATCHES: List<String> = buildList {
    addAll(listOf("#ffffff", "#d1d1d6", "#8e8e93", "#48484a", "#000000"))
    // hue in degrees and saturation, for each family
    val families = listOf(0f to 0.9f, 25f to 0.95f, 48f to 0.95f, 90f to 0.75f, 140f to 0.7f, 175f to 0.8f, 200f to 0.9f, 220f to 0.9f, 255f to 0.75f, 280f to 0.8f, 320f to 0.8f, 30f to 0.45f)
    for ((hue, saturation) in families) {
        for (lightness in listOf(0.85f, 0.68f, 0.52f, 0.36f)) add(hslHex(hue, saturation, lightness))
    }
}

/** `#rrggbb` for a hue in degrees and a saturation and lightness in 0..1. */
internal fun hslHex(h: Float, s: Float, l: Float): String {
    val c = (1 - kotlin.math.abs(2 * l - 1)) * s
    val x = c * (1 - kotlin.math.abs((h / 60f) % 2 - 1))
    val m = l - c / 2
    val (r, g, b) = when {
        h < 60 -> Triple(c, x, 0f)
        h < 120 -> Triple(x, c, 0f)
        h < 180 -> Triple(0f, c, x)
        h < 240 -> Triple(0f, x, c)
        h < 300 -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    fun byte(v: Float) = ((v + m).coerceIn(0f, 1f) * 255).toInt()
    return "#%02x%02x%02x".format(byte(r), byte(g), byte(b))
}

internal fun color(hex: String): Color = runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(Color.White)

/** A title's style as the engine holds it, with defaults for a new one. */
internal fun styleOf(vm: EditorViewModel, clipId: String?): JSONObject =
    clipId?.let { vm.clipJson(it)?.optJSONObject("text") }
        ?: JSONObject()
            .put("content", "")
            .put("fontFamily", "Inter")
            .put("fontSize", 0.06)
            .put("fontWeight", 700)
            .put("color", "#ffffff")
            .put("shadow", false)

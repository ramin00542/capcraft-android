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

/** A bubble: the plate's shape, its fill and outline (empty for none), and the words' colour inside it. */
internal class Bubble(val shape: String, val plate: String, val outline: String, val words: String)

/** Our bubbles: the engine's shapes in a few colourings each. */
internal val BUBBLES = listOf(
    Bubble("speech", "#ffffff", "#111111", "#111111"),
    Bubble("oval", "#ffffff", "#111111", "#111111"),
    Bubble("thought", "#ffffff", "#111111", "#111111"),
    Bubble("cloud", "#ffffff", "#111111", "#111111"),
    Bubble("burst", "#ffd84a", "#111111", "#111111"),
    Bubble("banner", "#e8443a", "", "#ffffff"),
    Bubble("tag", "#111111", "", "#ffffff"),
    Bubble("speech", "#111111", "#ffffff", "#ffffff"),
    Bubble("oval", "#ff8fc8", "#ffffff", "#ffffff"),
    Bubble("cloud", "#3b3f5c", "#ffffff", "#ffffff"),
    Bubble("burst", "#ff4d6d", "#ffffff", "#ffffff"),
    Bubble("banner", "#f2b33d", "", "#3a2600"),
    Bubble("thought", "#bfe8ff", "#1a4b66", "#1a4b66"),
    Bubble("tag", "#f6f1e7", "#3a3a3a", "#3a3a3a"),
    Bubble("speech", "#6be3a8", "", "#0d3322"),
    Bubble("oval", "#ffffff", "", "#111111"),
)

/** The Bubbles tab: None, then our bubbles four across, the title's own ringed. */
@Composable
internal fun BubblesTab(style: JSONObject, onPick: (Bubble?) -> Unit) {
    val shape = style.optString("backgroundShape")
    val plate = style.optString("background").lowercase()
    val outline = style.optString("backgroundOutline").lowercase()
    val tiles = listOf<Bubble?>(null) + BUBBLES
    Column(Modifier.padding(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        tiles.chunked(4).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { b ->
                    val selected = if (b == null) shape.isEmpty() else b.shape == shape && b.plate == plate && b.outline == outline
                    Box(
                        Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Palette.Card)
                            .then(if (selected) Modifier.border(2.dp, Color.White, RoundedCornerShape(8.dp)) else Modifier)
                            .clickable { onPick(b) },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (b == null) Glyph(LucideIcons.Ban, Palette.Text, size = 24.dp) else BubbleSample(b)
                    }
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** A colour the document keeps as #rrggbb, for drawing. */
internal fun hexColour(hex: String): Color? =
    runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrNull()

/** A bubble drawn as the engine draws it round a short word: its outline under its fill, then the word. */
@Composable
internal fun BubbleSample(b: Bubble) {
    val fill = hexColour(b.plate) ?: Color.White
    val edge = hexColour(b.outline)
    val ink = hexColour(b.words) ?: Color.Black
    Box(Modifier.fillMaxSize().padding(10.dp), contentAlignment = Alignment.Center) {
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
            // the words' box: as the engine grows the block round it, a rounder shape gets a smaller box
            val round = b.shape in setOf("oval", "thought", "cloud", "burst")
            val w = size.width * if (round) 0.58f else if (b.shape == "banner" || b.shape == "tag") 0.62f else 0.8f
            val h = size.height * if (round) 0.24f else 0.34f
            val l = (size.width - w) / 2 + if (b.shape == "tag") w * 0.08f else 0f
            val t = (size.height - h) / 2 - if (b.shape == "speech" || b.shape == "thought" || b.shape == "oval") size.height * 0.08f else 0f
            val outlines = bubbleOutlines(b.shape, l, t, w, h)
            if (edge != null) outlines.forEach { drawPath(it, edge, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.dp.toPx(), join = androidx.compose.ui.graphics.StrokeJoin.Round)) }
            outlines.forEach { drawPath(it, fill) }
        }
        Text("Hi!", style = Type.BodyStrong.copy(fontSize = 13.sp, color = ink), modifier = Modifier.offset(y = if (b.shape == "speech" || b.shape == "thought" || b.shape == "oval") (-6).dp else 0.dp))
    }
}

/** The oval round a [w] by [h] box, as far past it at the sides as above and below: its semi-axes, as the engine finds them. */
internal fun roundAxes(w: Float, h: Float): Pair<Float, Float> {
    val hw = w / 2
    val hh = h / 2
    var low = 0f
    var high = maxOf(hw, hh, 1f)
    repeat(24) {
        val mid = (low + high) / 2
        val reach = (hw / (hw + mid)).let { it * it } + (hh / (hh + mid)).let { it * it }
        if (reach > 1f) low = mid else high = mid
    }
    return (hw + high) to (hh + high)
}

/** The outlines whose union is the bubble round an [l], [t], [w] by [h] box: the engine's shapes, for a tile. */
internal fun bubbleOutlines(shape: String, l: Float, t: Float, w: Float, h: Float): List<androidx.compose.ui.graphics.Path> {
    val r = l + w
    val b = t + h
    val cx = l + w / 2
    val cy = t + h / 2
    val (a, bb) = roundAxes(w, h)
    fun path(build: androidx.compose.ui.graphics.Path.() -> Unit) = androidx.compose.ui.graphics.Path().apply(build)
    fun oval(sx: Float = 1f, sy: Float = 1f) = path { addOval(androidx.compose.ui.geometry.Rect(cx - a * sx, cy - bb * sy, cx + a * sx, cy + bb * sy)) }
    fun polygon(vararg points: Pair<Float, Float>) = path {
        points.forEachIndexed { i, (x, y) -> if (i == 0) moveTo(x, y) else lineTo(x, y) }
        close()
    }
    fun circle(x: Float, y: Float, radius: Float) = path { addOval(androidx.compose.ui.geometry.Rect(x - radius, y - radius, x + radius, y + radius)) }
    return when (shape) {
        "speech" -> {
            val corner = minOf(h, w) * 0.3f
            val base = minOf(w * 0.2f, h * 0.6f)
            val x0 = l + w * 0.16f
            listOf(
                path { addRoundRect(androidx.compose.ui.geometry.RoundRect(l, t, r, b, androidx.compose.ui.geometry.CornerRadius(corner))) },
                polygon(x0 to b - h * 0.2f, x0 + base to b - h * 0.2f, l + w * 0.08f to b + h * 0.5f),
            )
        }
        "oval" -> {
            fun at(turn: Float) = (cx + a * 0.85f * kotlin.math.cos(turn)) to (cy + bb * 0.85f * kotlin.math.sin(turn))
            listOf(oval(), polygon(at(0.75f), at(1.25f), cx + a * 0.8f to cy + bb * 1.5f))
        }
        "thought" -> {
            val small = minOf(a, bb) * 0.2f
            listOf(oval(), circle(cx - a * 0.5f, cy + bb * 1.12f, small), circle(cx - a * 0.68f, cy + bb * 1.38f, small * 0.55f))
        }
        "cloud" -> {
            val perimeter = Math.PI.toFloat() * (3 * (a + bb) - kotlin.math.sqrt((3 * a + bb) * (a + 3 * bb)))
            val count = (perimeter / maxOf(minOf(a, bb) * 1.1f, 1f)).roundToInt().coerceIn(8, 24)
            val bump = perimeter / count * 0.6f
            listOf(oval()) + (0 until count).map { i ->
                val turn = i.toFloat() / count * 2 * Math.PI.toFloat()
                circle(cx + a * kotlin.math.cos(turn), cy + bb * kotlin.math.sin(turn), bump)
            }
        }
        "burst" -> {
            val spikes = 14
            val points = (0 until spikes * 2).map { i ->
                val turn = i.toFloat() / (spikes * 2) * 2 * Math.PI.toFloat()
                val (sx, sy) = if (i % 2 == 0) 1.3f to 1.38f else 1.06f to 1.06f
                (cx + a * sx * kotlin.math.cos(turn)) to (cy + bb * sy * kotlin.math.sin(turn))
            }
            listOf(polygon(*points.toTypedArray()))
        }
        "banner" -> {
            val end = h * 0.6f
            val notch = h * 0.3f
            listOf(polygon(l - end to t, r + end to t, r + end - notch to cy, r + end to b, l - end to b, l - end + notch to cy))
        }
        "tag" -> listOf(polygon(l - h * 0.5f to cy, l to t, r to t, r to b, l to b))
        else -> listOf(path { addRect(androidx.compose.ui.geometry.Rect(l, t, r, b)) })
    }
}

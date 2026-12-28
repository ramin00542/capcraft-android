package io.github.artcraftandroid.capcraft.ui.editor.panels

import androidx.compose.material3.minimumInteractiveComponentSize

import io.github.artcraftandroid.capcraft.ui.i18n.trf

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.artcraftandroid.capcraft.core.ClipView
import io.github.artcraftandroid.capcraft.core.RowKind
import io.github.artcraftandroid.capcraft.engine.Threads
import io.github.artcraftandroid.capcraft.ui.Glyph
import io.github.artcraftandroid.capcraft.ui.LucideIcons
import io.github.artcraftandroid.capcraft.ui.Palette
import io.github.artcraftandroid.capcraft.ui.Type
import io.github.artcraftandroid.capcraft.ui.editor.EditorMetrics
import io.github.artcraftandroid.capcraft.ui.editor.EditorViewModel
import io.github.artcraftandroid.capcraft.ui.editor.Panel
import io.github.artcraftandroid.capcraft.ui.editor.Thumbs
import io.github.artcraftandroid.capcraft.ui.editor.isReelFrame
import io.github.artcraftandroid.capcraft.ui.i18n.tr
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * The blend modes in the reference's order and under its short names (its Filter is screen, its
 * Slide multiply), by the name the engine keeps; the engine's last three follow.
 */
internal val BLENDS = listOf(
    "normal" to "Normal", "screen" to "Filter", "darken" to "Darken", "overlay" to "Overlay", "multiply" to "Slide",
    "lighten" to "Lighten", "hardLight" to "Hard", "softLight" to "Soft", "linearBurn" to "Burn", "colorBurn" to "Color burn",
    "colorDodge" to "Dodge", "add" to "Add", "difference" to "Difference", "exclusion" to "Exclusion",
)

/** The phone's own drawing of each mode, for its tile's sample (linear burn has none; multiply is nearest). */
internal fun sampleMode(id: String) = when (id) {
    "darken" -> androidx.compose.ui.graphics.BlendMode.Darken
    "screen" -> androidx.compose.ui.graphics.BlendMode.Screen
    "overlay" -> androidx.compose.ui.graphics.BlendMode.Overlay
    "multiply", "linearBurn" -> androidx.compose.ui.graphics.BlendMode.Multiply
    "lighten" -> androidx.compose.ui.graphics.BlendMode.Lighten
    "hardLight" -> androidx.compose.ui.graphics.BlendMode.Hardlight
    "softLight" -> androidx.compose.ui.graphics.BlendMode.Softlight
    "colorBurn" -> androidx.compose.ui.graphics.BlendMode.ColorBurn
    "colorDodge" -> androidx.compose.ui.graphics.BlendMode.ColorDodge
    "add" -> androidx.compose.ui.graphics.BlendMode.Plus
    "difference" -> androidx.compose.ui.graphics.BlendMode.Difference
    "exclusion" -> androidx.compose.ui.graphics.BlendMode.Exclusion
    else -> androidx.compose.ui.graphics.BlendMode.SrcOver
}

/**
 * A mode's sample, filling its tile: an evening sky over a row of rooftops, and a figure in front
 * mixed into it the mode's way.
 */
@Composable
internal fun BlendSample(id: String) {
    androidx.compose.foundation.Canvas(
        Modifier.fillMaxSize().graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen },
    ) {
        val w = size.width
        val h = size.height
        drawRect(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xFFF7CDA8), Color(0xFFE48460))))
        val roofs = listOf(0.64f, 0.5f, 0.72f, 0.42f, 0.6f, 0.68f, 0.54f)
        val across = w / roofs.size
        roofs.forEachIndexed { i, top ->
            drawRect(
                Color(0xFF6E5853),
                androidx.compose.ui.geometry.Offset(i * across, h * top),
                androidx.compose.ui.geometry.Size(across * 0.86f, h * (1 - top)),
            )
        }
        val mode = sampleMode(id)
        val figure = Color(0xFF2D6A80)
        drawCircle(figure, w * 0.15f, androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.36f), blendMode = mode)
        drawRoundRect(
            figure,
            androidx.compose.ui.geometry.Offset(w * 0.22f, h * 0.56f),
            androidx.compose.ui.geometry.Size(w * 0.56f, h * 0.5f),
            androidx.compose.ui.geometry.CornerRadius(w * 0.2f),
            blendMode = mode,
        )
    }
}

/** How an overlay mixes with what is under it: the modes across, and how strongly under them. */
@Composable
internal fun BlendPanel(vm: EditorViewModel) {
    val clip = vm.selectedClip ?: run { vm.panel = null; return }
    val json = remember(clip.json) { vm.clipJson(clip.id) }
    val current = json?.optString("blend")?.ifEmpty { "normal" } ?: "normal"
    PanelFrame("Splice", vm, height = 190.dp) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(start = 6.dp, end = 6.dp, top = 10.dp)) {
            BLENDS.forEach { (id, label) ->
                ChoiceTile(label, current == id, onClick = {
                    vm.patch(clip.id, JSONObject().put("blend", if (id == "normal") "" else id))
                }, size = 52.dp) {
                    BlendSample(id)
                }
            }
        }
        OpacitySlider(vm, clip, "blend-opacity")
    }
}

/** [clip]'s opacity at the playhead on a slider; where it is keyframed, moving it sets the key there. */
@Composable
internal fun OpacitySlider(vm: EditorViewModel, clip: ClipView, gesture: String) {
    val opacity = opacityHere(vm, clip)
    var held by remember(clip.id) { mutableStateOf<Float?>(null) }
    var dragging by remember(clip.id) { mutableStateOf(false) }
    // the finger's value stays up until the engine's catches up with it
    LaunchedEffect(opacity, vm.playhead) { if (!dragging) held = null }
    ValueSlider(
        value = held ?: opacity,
        range = 0f..100f,
        label = { "${it.roundToInt()}" },
        onChange = {
            dragging = true
            held = it
            vm.setOpacity(clip, it / 100.0, gesture)
        },
        onDone = {
            dragging = false
            vm.endGesture()
        },
    )
}

/** The opacity [clip] shows at the playhead, per cent: its keys' where it has them, and its own otherwise. */
@Composable
internal fun opacityHere(vm: EditorViewModel, clip: ClipView): Float {
    val session = vm.session
    val playhead = vm.playhead
    val own = remember(clip.json) { vm.clipJson(clip.id)?.optDouble("opacity", 1.0) ?: 1.0 }
    val shown by produceState<Double?>(null, session, vm.timeline?.revision, playhead, clip.id) {
        val s = session ?: return@produceState
        value = withContext(Threads.commands) { runCatching { s.clipBoxes(playhead) }.getOrDefault(emptyList()) }
            .firstOrNull { it.clipId == clip.id }?.opacity
    }
    return ((shown ?: own) * 100).toFloat()
}

// ── Volume, opacity, fade ──

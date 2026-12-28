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

internal data class Ratio(val label: String, val w: Int, val h: Int)

private val RATIOS = listOf(
    Ratio("Original", 0, 0),
    Ratio("9:16", 9, 16),
    Ratio("16:9", 16, 9),
    Ratio("1:1", 1, 1),
    Ratio("4:3", 4, 3),
    Ratio("3:4", 3, 4),
    Ratio("5.8\"", 18, 39),
    Ratio("4:5", 4, 5),
    Ratio("2:1", 2, 1),
    Ratio("2.35:1", 235, 100),
    Ratio("1.85:1", 185, 100),
    Ratio("21:9", 21, 9),
    Ratio("1:2", 1, 2),
)

/** A frame of shape [w]:[h], 1080 on its short side. */
fun frameFor(w: Int, h: Int): Pair<Int, Int> =
    if (w >= h) ((1080.0 * w / h).roundToInt() / 2 * 2) to 1080 else 1080 to ((1080.0 * h / w).roundToInt() / 2 * 2)

@Composable
internal fun RatioPanel(vm: EditorViewModel) {
    val t = vm.timeline ?: return
    val fills = remember(t.revision, vm.fillChosen) { vm.fills }
    val collage = remember(t.revision) { vm.session?.collage() != null }
    val reel = isReelFrame(t.width.toInt(), t.height.toInt())
    PanelFrame(
        "Ratio",
        vm,
        height = if (reel) 220.dp else 180.dp,
        // a collage's pictures are sized to their cells instead
        left = if (collage) null else {
            { FitOrFill(fills) { vm.setFraming(t.width.toInt(), t.height.toInt(), it) } }
        },
    ) {
        if (reel) {
            val on = vm.safeAreaOn
            Text(
                "Reels safe area",
                style = Type.Small.copy(fontSize = 13.sp, color = if (on) Color.Black else Palette.DockText),
                modifier = Modifier
                    .padding(start = 12.dp, top = 12.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (on) Color.White else Palette.CardPressed)
                    .clickable { vm.toggleSafeArea() }
                    .padding(horizontal = 14.dp, vertical = 7.dp),
            )
        }
        Row(
            Modifier.fillMaxWidth().weight(1f).horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            // the frame's own shape counts as Original first, as the reference marks it
            val chosen = RATIOS.indexOfFirst { r ->
                val (fw, fh) = if (r.w == 0) originalFrame(vm) else frameFor(r.w, r.h)
                fw * t.height.toInt() == fh * t.width.toInt()
            }
            RATIOS.forEachIndexed { index, r ->
                val (fw, fh) = if (r.w == 0) originalFrame(vm) else frameFor(r.w, r.h)
                val selected = index == chosen
                // each tile in its ratio's shape, about the same area, standing on one line
                val aspect = if (r.w == 0) 1f else r.w.toFloat() / r.h
                val h = (45f / kotlin.math.sqrt(aspect)).coerceIn(37f, 64f)
                val w = (h * aspect).coerceAtMost(92f)
                Column(
                    Modifier.padding(end = 12.dp, bottom = 14.dp).clickable {
                        if (fills == true && !collage) {
                            // pictures that covered the old frame cover the new one
                            vm.setFraming(fw, fh, true)
                        } else {
                            // a collage is laid out again in the new frame
                            vm.edit {
                                val view = setCanvas(fw.toUInt(), fh.toUInt())
                                collage()?.let { layCollage(view, it.ids, it.layout) } ?: view
                            }
                        }
                    },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier.size(w.dp, h.dp).clip(RoundedCornerShape(6.dp)).background(Palette.CardPressed)
                            .then(if (selected) Modifier.border(2.dp, Color.White, RoundedCornerShape(6.dp)) else Modifier),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (r.w == 0) {
                            Glyph(LucideIcons.Maximize, Palette.DockText, size = 18.dp)
                        } else {
                            // a small outline of the shape
                            val ow = (w * 0.42f).coerceAtMost(30f)
                            val oh = (ow / aspect).coerceAtMost(h * 0.5f)
                            Box(Modifier.size((oh * aspect).dp, oh.dp).border(1.5.dp, Palette.DockText, RoundedCornerShape(2.dp)))
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(r.label, style = Type.Small.copy(fontSize = 12.sp, color = if (selected) Palette.Text else Palette.DockText))
                }
            }
        }
    }
}

/** The two ways the pictures sit in the frame, side by side, the one they sit in now lit; neither when [fills] is null. */
@Composable
internal fun FitOrFill(fills: Boolean?, onChoose: (Boolean) -> Unit) {
    Row(Modifier.clip(RoundedCornerShape(6.dp)).background(Palette.CardPressed)) {
        listOf("Fit" to false, "Fill" to true).forEach { (label, fill) ->
            val on = fills == fill
            Text(
                label,
                style = Type.Small.copy(fontSize = 13.sp, color = if (on) Color.Black else Palette.DockText),
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (on) Color.White else Color.Transparent)
                    .clickable { onChoose(fill) }
                    .padding(horizontal = 14.dp, vertical = 7.dp),
            )
        }
    }
}

/** The name of a [w] by [h] frame's ratio among those offered, such as "9:16"; "Ratio" for any other. */
internal fun ratioLabel(w: Int, h: Int): String =
    RATIOS.firstOrNull { r -> r.w > 0 && frameFor(r.w, r.h).let { (fw, fh) -> abs(fw.toDouble() / fh - w.toDouble() / h) < 0.005 } }?.label ?: "Ratio"

/** The first main-track picture's frame, or the current one. */
internal fun originalFrame(vm: EditorViewModel): Pair<Int, Int> {
    val t = vm.timeline
    return vm.originalSize ?: ((t?.width?.toInt() ?: 1080) to (t?.height?.toInt() ?: 1920))
}

// ── Transitions ──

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

internal data class Curve(val name: String, val points: List<Pair<Double, Double>>?)

private val CURVES = listOf(
    Curve("None", null),
    Curve("Custom", listOf(0.0 to 1.0, 0.25 to 1.0, 0.5 to 1.0, 0.75 to 1.0, 1.0 to 1.0)),
    Curve("Montage", listOf(0.0 to 1.5, 0.25 to 1.0, 0.5 to 0.4, 0.75 to 1.0, 1.0 to 1.5)),
    Curve("Hero", listOf(0.0 to 1.0, 0.35 to 1.0, 0.5 to 0.2, 0.65 to 1.0, 1.0 to 1.0)),
    Curve("Bullet", listOf(0.0 to 2.0, 0.4 to 0.25, 0.6 to 0.25, 1.0 to 2.0)),
    Curve("Jump cut", listOf(0.0 to 1.0, 0.45 to 1.0, 0.5 to 6.0, 0.55 to 1.0, 1.0 to 1.0)),
    Curve("Flash in", listOf(0.0 to 6.0, 0.3 to 1.0, 1.0 to 1.0)),
    Curve("Flash out", listOf(0.0 to 1.0, 0.7 to 1.0, 1.0 to 6.0)),
)

internal const val MIN_SPEED = 0.1f
internal const val MAX_SPEED = 16f

internal fun speedToPos(s: Float) = ((ln(s) - ln(MIN_SPEED)) / (ln(MAX_SPEED) - ln(MIN_SPEED))).coerceIn(0f, 1f)
internal fun posToSpeed(p: Float) = exp(ln(MIN_SPEED) + p * (ln(MAX_SPEED) - ln(MIN_SPEED)))

@Composable
internal fun SpeedPanel(vm: EditorViewModel, curve: Boolean) {
    val clip = vm.selectedClip ?: run { vm.panel = null; return }
    val tab = if (curve) 1 else 0
    // the pitch choice sits in the bar, at the left of the title, as the reference has it; a sound's
    // speed has it at the top right instead, with no durations
    val pitchFollows = remember(clip.json) { vm.clipJson(clip.id)?.optBoolean("preservePitch", true) == false }
    val sound = clip.kind == "audio"
    val pitch: @Composable () -> Unit = {
        Row(
            Modifier.clickable { vm.patch(clip.id, JSONObject().put("preservePitch", pitchFollows)) }.padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(18.dp).clip(CircleShape)
                    .then(if (pitchFollows) Modifier.background(Palette.Accent) else Modifier.border(1.5.dp, Palette.TextSecondary, CircleShape)),
                contentAlignment = Alignment.Center,
            ) { if (pitchFollows) Box(Modifier.size(7.dp).clip(CircleShape).background(Palette.OnAccent)) }
            Spacer(Modifier.width(8.dp))
            Text(tr("Change audio pitch"), style = Type.Small.copy(color = Palette.DockText, fontSize = 13.sp), maxLines = 1)
        }
    }
    PanelFrame(if (curve) "Curve" else "Speed", vm, height = if (sound) 200.dp else 230.dp, left = if (curve || !clip.audible || sound) null else pitch) {
        if (tab == 0) {
            var speed by remember(clip.id) { mutableFloatStateOf(clip.speed.toFloat()) }
            val sourceUs = (clip.durationUs * clip.speed).toLong()
            if (sound) {
                Row(Modifier.fillMaxWidth().padding(end = 16.dp, top = 6.dp), horizontalArrangement = Arrangement.End) { pitch() }
                Spacer(Modifier.height(20.dp))
            } else {
                // the lengths before and after, heading the sheet
                Row(Modifier.padding(start = 16.dp, top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(trf("Duration:  %.1fs", sourceUs / 1e6), style = Type.Small.copy(fontSize = 14.sp, color = Palette.TextSecondary))
                    Text("  →  ", style = Type.Small.copy(fontSize = 14.sp, color = Color(0xFFFFC94D)))
                    Text("%.1fs".format(sourceUs / 1e6 / speed), style = Type.Small.copy(fontSize = 14.sp, color = Palette.Text))
                }
                Spacer(Modifier.height(18.dp))
            }
            SpeedRuler(
                position = speedToPos(speed),
                onChange = {
                    var s = posToSpeed(it)
                    // stick to 1x and the round marks
                    for (mark in floatArrayOf(1f, 2f, 5f, 10f)) if (abs(s - mark) / mark < 0.04f) s = mark
                    speed = (s * 10).roundToInt() / 10f
                    vm.command(
                        JSONObject().put("op", "setClipSpeed").put("clipId", clip.id).put("speed", speed.toDouble()),
                        gesture = "speed",
                    )
                },
                onDone = { vm.endGesture() },
                label = "%.1fx".format(speed),
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr) {
            androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(18.dp)) {
                val travel = maxWidth - 20.dp
                for ((mark, text) in listOf(0.1f to "0.1x", 1f to "1x", 2f to "2x", 5f to "5x", 10f to "10x", 16f to "16x")) {
                    Text(
                        text,
                        style = Type.Small.copy(fontSize = 12.sp, color = Palette.DockText),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier.padding(start = (travel * speedToPos(mark) + 10.dp - 16.dp).coerceAtLeast(0.dp)).width(32.dp),
                    )
                }
            }
            }
        } else {
            val current: List<Pair<Double, Double>>? = remember(clip.json) {
                runCatching { JSONObject(clip.json).optJSONArray("speedCurve") }.getOrNull()?.let { a ->
                    (0 until a.length()).map { a.getJSONObject(it).let { p -> p.optDouble("at") to p.optDouble("speed") } }
                }
            }
            var editing by remember(clip.id) { mutableStateOf(false) }
            if (editing && current != null) {
                SpeedCurveEditor(vm, clip, current, onBack = { editing = false })
            } else {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 12.dp)) {
                    CURVES.forEach { c ->
                        val selected = if (c.points == null) current == null else current != null && sameCurve(current, c.points)
                        ChoiceTile(if (selected && c.points != null) "Edit" else c.name, selected, onClick = {
                            // a second tap on the chosen curve opens it for editing
                            if (selected && c.points != null) {
                                editing = true
                                return@ChoiceTile
                            }
                            val curve: Any = c.points?.let { pts ->
                                JSONArray().apply { pts.forEach { (at, s) -> put(JSONObject().put("at", at).put("speed", s)) } }
                            } ?: JSONObject.NULL
                            vm.command(JSONObject().put("op", "setClipSpeedCurve").put("clipId", clip.id).put("curve", curve))
                            if (c.name == "Custom") editing = true
                        }) {
                            CurveGlyph(c.points)
                        }
                    }
                    // a curve edited away from every preset still shows, and opens
                    if (current != null && CURVES.none { it.points != null && sameCurve(current, it.points) }) {
                        ChoiceTile("Edit", true, onClick = { editing = true }) { CurveGlyph(current) }
                    }
                }
            }
        }
    }
}

/** Whether two curves are the same points, to within rounding. */
internal fun sameCurve(a: List<Pair<Double, Double>>, b: List<Pair<Double, Double>>) =
    a.size == b.size && a.indices.all { abs(a[it].first - b[it].first) < 0.005 && abs(a[it].second - b[it].second) < 0.05 }

@Composable
internal fun CurveGlyph(points: List<Pair<Double, Double>>?) {
    androidx.compose.foundation.Canvas(Modifier.size(44.dp)) {
        if (points == null) {
            drawLine(Palette.TextSecondary, androidx.compose.ui.geometry.Offset(6f, size.height - 6f), androidx.compose.ui.geometry.Offset(size.width - 6f, 6f), 2.dp.toPx())
            return@Canvas
        }
        val max = points.maxOf { it.second }.coerceAtLeast(1.0)
        val path = androidx.compose.ui.graphics.Path()
        points.forEachIndexed { i, (at, s) ->
            val x = (at * size.width).toFloat()
            val y = (size.height - (s / max) * size.height * 0.85 - size.height * 0.05).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, Color.White, style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx()))
    }
}

// ── Blend ──

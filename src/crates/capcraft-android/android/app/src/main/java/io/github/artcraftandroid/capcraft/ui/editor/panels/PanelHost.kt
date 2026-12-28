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

/** The open tool panel, sliding up over the timeline and the bottom bar. */
@Composable
fun PanelHost(vm: EditorViewModel) {
    val panel = vm.panel
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        AnimatedVisibility(
            visible = panel != null,
            enter = slideInVertically(tween(200)) { it },
            exit = slideOutVertically(tween(160)) { it },
        ) {
            val p = remember(panel) { panel } ?: return@AnimatedVisibility
            when (p) {
                is Panel.Speed -> SpeedPanel(vm, p.curve)
                Panel.Volume -> VolumePanel(vm)
                Panel.Opacity -> OpacityPanel(vm)
                Panel.Fade -> FadePanel(vm)
                Panel.Ratio -> RatioPanel(vm)
                is Panel.Transition -> TransitionPanel(vm, p.clipId)
                is Panel.Packages -> PackagesPanel(vm, p.kind, p.target)
                Panel.Adjust -> AdjustPanel(vm)
                Panel.Quality -> LookPanel(vm, startTab = 2, target = Panel.Target.Clip)
                // the text sheet's sliders have solid thumbs, as the reference's do
                is Panel.Text -> androidx.compose.runtime.CompositionLocalProvider(LocalSolidThumbs provides true) { TextPanel(vm, p.clipId, p.tab) }
                Panel.Stickers -> StickersPanel(vm)
                Panel.Animation -> AnimationPanel(vm)
                Panel.Crop -> CropPanel(vm)
                is Panel.Background -> BackgroundPanel(vm, p.tab)
                Panel.Voiceover -> VoiceoverPanel(vm)
                Panel.SoundFx -> SoundFxPanel(vm)
                Panel.Transcript -> TranscriptPanel(vm)
                Panel.Draw -> DrawPanel(vm)
                Panel.Tracking -> TrackingPanel(vm)
                Panel.Enhance -> EnhancePanel(vm)
                Panel.Captions -> AutoCaptionsSheet(vm)
                Panel.Lyrics -> AutoCaptionsSheet(vm, lyrics = true)
                is Panel.Speech -> SpeechPanel(vm, captions = false, clipId = p.clipId)
                Panel.RemoveBg -> RemoveBgPanel(vm)
                Panel.Chroma -> ChromaPanel(vm)
                Panel.Blend -> BlendPanel(vm)
                Panel.Mask -> MaskPanel(vm)
                Panel.Basic -> BasicPanel(vm)
                Panel.CustomCutout -> CustomCutoutPanel(vm)
                Panel.ShapeStyle -> ShapeStylePanel(vm)
                Panel.CaptionTemplates -> CaptionTemplatesPanel(vm)
                Panel.Collage -> CollagePanel(vm)
                Panel.Relight -> RelightPanel(vm)
                Panel.Sounds -> SoundsPage(vm)
                Panel.CameraTracking -> CameraTrackingPanel(vm)
                Panel.MotionBlur -> MotionBlurPanel(vm)
                Panel.BodyEffects -> BodyEffectsPanel(vm)
                Panel.IsolateVoice -> IsolateVoicePanel(vm)
                Panel.AutoReframe -> AutoReframePanel(vm)
                Panel.Retouch -> RetouchPanel(vm)
                Panel.Graphs -> GraphsPanel(vm)
                Panel.Layer -> LayerPanel(vm)
                Panel.EffectObject -> EffectObjectPanel(vm)
                Panel.LayerAdjust -> LayerAdjustPanel(vm)
                Panel.EnterCaptions -> EnterCaptionsPage(vm)
                Panel.BatchEdit -> BatchEditPanel(vm)
                Panel.Beats -> BeatsPanel(vm)
                Panel.Silence -> SilencePanel(vm)
                Panel.Stabilize -> StabilizePanel(vm)
            }
        }
    }
}

/**
 * A panel's frame: a sheet with rounded top corners, its title and a confirm tick in a bar (under
 * the content, or over it with [titleOnTop]). Compact by default, so the timeline stays in sight;
 * [tall] for shelves of choices, which cover the timeline up to the play bar; [towering] for a
 * library to browse, which also covers the lower part of the preview.
 */
@Composable
fun PanelFrame(
    title: String,
    vm: EditorViewModel,
    height: Dp = 230.dp,
    tall: Boolean = false,
    towering: Boolean = false,
    titleOnTop: Boolean = false,
    left: (@Composable () -> Unit)? = null,
    /** In place of the title: the panel's own tabs, in the bar beside the tick. */
    header: (@Composable () -> Unit)? = null,
    onDone: () -> Unit = { vm.panel = null },
    content: @Composable ColumnScope.() -> Unit,
) {
    val tallHeight = vm.timelineHeight + EditorMetrics.DockHeight
    val target = when {
        // the top of the preview stays in sight over the sheet
        towering -> maxOf(tallHeight, vm.areaHeight + EditorMetrics.DockHeight - 235.dp)
        tall -> tallHeight
        else -> height
    }
    val full = androidx.compose.animation.core.animateDpAsState(target, label = "sheet").value
    val bar: @Composable () -> Unit = {
        Row(
            Modifier.fillMaxWidth().height(50.dp).padding(horizontal = if (header != null) 0.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (header != null) {
                Box(Modifier.weight(1f)) { header() }
            } else {
                Box(Modifier.weight(1f)) { left?.invoke() }
                Text(tr(title), style = Type.BodyStrong.copy(fontSize = 16.sp, color = Palette.DockText))
            }
            Box(Modifier.then(if (header != null) Modifier.padding(end = 12.dp) else Modifier.weight(1f)), contentAlignment = Alignment.CenterEnd) {
                Box(Modifier.minimumInteractiveComponentSize().size(44.dp).clickable(onClick = onDone), contentAlignment = Alignment.Center) {
                    Glyph(LucideIcons.Check, Palette.DockText, size = 26.dp, description = "Done")
                }
            }
        }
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
        if (titleOnTop) {
            bar()
            Box(Modifier.fillMaxWidth().height(1.dp).background(Palette.Timeline))
            Column(Modifier.fillMaxWidth().height(full - 51.dp)) { content() }
        } else {
            // a hairline sets the title bar apart from what it closes
            Column(Modifier.fillMaxWidth().height(full - 50.5.dp)) { content() }
            Box(Modifier.fillMaxWidth().height(0.5.dp).background(Color(0xFF3C3C3C)))
            bar()
        }
    }
}

/**
 * The speed ruler: ticks across the track, taller at the marked speeds, and a ring for a thumb with
 * the speed riding above it while it moves. [position] is 0..1 along the track.
 */
@Composable
internal fun SpeedRuler(position: Float, onChange: (Float) -> Unit, onDone: () -> Unit, label: String, modifier: Modifier = Modifier) {
    var held by remember { mutableStateOf(false) }
    val marks = remember { listOf(0.1f, 1f, 2f, 5f, 10f, 16f).map(::speedToPos) }
    androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr) {
    androidx.compose.foundation.layout.BoxWithConstraints(modifier.fillMaxWidth().height(44.dp)) {
        val thumb = 20.dp
        val travel = maxWidth - thumb
        if (held) {
            Text(
                label,
                style = Type.Small.copy(color = Palette.Text, fontSize = 12.sp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.padding(start = (travel * position - 10.dp).coerceAtLeast(0.dp)).width(40.dp),
            )
        }
        androidx.compose.foundation.Canvas(
            Modifier.fillMaxWidth().height(28.dp).align(Alignment.BottomStart)
                .pointerInput(Unit) {
                    val pad = thumb.toPx() / 2
                    val span = size.width - thumb.toPx()
                    fun at(x: Float) = ((x - pad) / span).coerceIn(0f, 1f)
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        held = true
                        onChange(at(down.position.x))
                        while (true) {
                            val e = awaitPointerEvent()
                            val c = e.changes.first()
                            if (!c.pressed) break
                            onChange(at(c.position.x))
                            c.consume()
                        }
                        held = false
                        onDone()
                    }
                },
        ) {
            val pad = thumb.toPx() / 2
            val span = size.width - thumb.toPx()
            val cy = size.height / 2
            val ticks = 36
            for (i in 0..ticks) {
                val f = i / ticks.toFloat()
                val major = marks.any { abs(it - f) < 0.5f / ticks }
                val h = if (major) 12.dp.toPx() else 6.dp.toPx()
                drawLine(
                    Color(if (major) 0xFFB0B0B0 else 0xFF6E6E6E),
                    Offset(pad + span * f, cy - h / 2),
                    Offset(pad + span * f, cy + h / 2),
                    1.dp.toPx(),
                )
            }
            val tx = pad + span * position
            drawCircle(Palette.DockSelected, thumb.toPx() / 2 - 1.dp.toPx(), Offset(tx, cy))
            drawCircle(Palette.Accent, thumb.toPx() / 2 - 1.5f.dp.toPx(), Offset(tx, cy), style = androidx.compose.ui.graphics.drawscope.Stroke(2.5f.dp.toPx()))
        }
    }
}
}

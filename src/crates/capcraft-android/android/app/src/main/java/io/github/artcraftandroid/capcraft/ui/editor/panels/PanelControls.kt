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

/** A labelled slider: a thin white track, a round thumb, and the value riding above the thumb. */
@Composable
fun ValueSlider(
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    label: (Float) -> String,
    onChange: (Float) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    track: androidx.compose.ui.graphics.Brush? = null,
    filled: Boolean = LocalSolidThumbs.current,
) {
    Row(modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        title?.let {
            Text(tr(it), style = Type.Small, modifier = Modifier.width(72.dp))
        }
        CapSlider(value, range, label, onChange, onDone, Modifier.weight(1f), track, filled)
    }
}

/** Whether the sliders inside have solid thumbs rather than rings; a sheet that wants them provides true. */
val LocalSolidThumbs = androidx.compose.runtime.staticCompositionLocalOf { false }

/**
 * CapCraft's slider: a 2dp track, cyan where it is set, a ring for a thumb, and the value above it
 * while a finger is on it, fading a moment after it lifts.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun CapSlider(
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    label: ((Float) -> String)?,
    onChange: (Float) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    /** A track drawn whole in this, as the colour sliders show what they move through, instead of the filled line. */
    track: androidx.compose.ui.graphics.Brush? = null,
    /** A solid white thumb rather than a ring, as the reference's Adjust and text sliders have. */
    filled: Boolean = LocalSolidThumbs.current,
) {
    val span = (range.endInclusive - range.start).takeIf { it > 0f } ?: 1f
    val fraction = ((value - range.start) / span).coerceIn(0f, 1f)
    // a range either side of zero fills from zero, marked, as the reference's centred sliders do
    val centred = range.start < 0f && range.endInclusive > 0f
    val zero = if (centred) -range.start / span else 0f
    val touch = remember { MutableInteractionSource() }
    val pressed by touch.collectIsPressedAsState()
    val dragged by touch.collectIsDraggedAsState()
    val held = pressed || dragged
    val shown by androidx.compose.animation.core.animateFloatAsState(
        if (held) 1f else 0f,
        if (held) tween(80) else tween(400, delayMillis = 700),
        label = "slider-value",
    )
    androidx.compose.foundation.layout.BoxWithConstraints(modifier.fillMaxWidth()) {
        val thumb = 18.dp
        val travel = maxWidth - thumb
        Column(Modifier.fillMaxWidth()) {
            if (label != null) {
                Box(Modifier.fillMaxWidth().height(20.dp)) {
                    Text(
                        label(value),
                        style = Type.Small.copy(color = Palette.Text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                        modifier = Modifier
                            .padding(start = (travel * fraction + thumb / 2 - 16.dp).coerceAtLeast(0.dp))
                            .width(32.dp)
                            .graphicsLayer { alpha = shown },
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
            Slider(
                value = value,
                onValueChange = onChange,
                onValueChangeFinished = onDone,
                valueRange = range,
                interactionSource = touch,
                modifier = Modifier.fillMaxWidth().height(32.dp),
                thumb = {
                    Box(
                        Modifier
                            .size(thumb)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .background(if (filled) Color.White else Palette.DockSelected)
                            .border(2.dp, Color.White, androidx.compose.foundation.shape.CircleShape),
                    )
                },
                track = { _ ->
                    androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(2.dp)) {
                        val y = size.height / 2
                        if (track != null) {
                            drawLine(track, androidx.compose.ui.geometry.Offset(0f, y), androidx.compose.ui.geometry.Offset(size.width, y), 3.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                            return@Canvas
                        }
                        drawLine(Color(0xFF4A4A4A), androidx.compose.ui.geometry.Offset(0f, y), androidx.compose.ui.geometry.Offset(size.width, y), size.height, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                        // The Material slider mirrors in RTL (minimum at the
                        // right); the canvas does not, so map fractions to
                        // physical x the same way or the fill runs opposite
                        // the thumb in Persian.
                        val rtl = layoutDirection == androidx.compose.ui.unit.LayoutDirection.Rtl
                        fun xOf(f: Float) = size.width * if (rtl) 1f - f else f
                        drawLine(Palette.Accent, androidx.compose.ui.geometry.Offset(xOf(zero), y), androidx.compose.ui.geometry.Offset(xOf(fraction), y), size.height, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                        if (centred) {
                            val x = xOf(zero)
                            drawLine(Palette.Accent, androidx.compose.ui.geometry.Offset(x, y - 5.dp.toPx()), androidx.compose.ui.geometry.Offset(x, y + 5.dp.toPx()), 1.5.dp.toPx())
                        }
                    }
                },
            )
        }
    }
}

/** A row of text tabs, the selected one white and underlined. */
@Composable
fun Tabs(labels: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        labels.forEachIndexed { i, label ->
            Column(
                Modifier.clickable { onSelect(i) }.padding(horizontal = 10.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    tr(label),
                    style = Type.Body.copy(
                        color = if (i == selected) Palette.Text else Palette.TextSecondary,
                        fontWeight = if (i == selected) FontWeight.SemiBold else FontWeight.Normal,
                    ),
                )
                Spacer(Modifier.height(4.dp))
                Box(Modifier.size(24.dp, 2.dp).background(if (i == selected) Palette.Accent else Color.Transparent))
            }
        }
    }
}

/** A shelf of choices four across, the way the reference lays out its libraries. */
@Composable
fun ChoiceGrid(count: Int, modifier: Modifier = Modifier, item: @Composable (Int) -> Unit) {
    androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
        columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(4),
        modifier = modifier.fillMaxWidth(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(count) { item(it) }
    }
}

/** One square of a [ChoiceGrid]: the picture, ringed white when chosen, the name under it. */
@Composable
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
fun GridTile(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    Column(
        Modifier.fillMaxWidth().then(
            if (onLongClick != null) {
                Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
            } else {
                Modifier.clickable(onClick = onClick)
            },
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(8.dp))
                .background(Palette.Card)
                .then(if (selected) Modifier.border(2.dp, Color.White, RoundedCornerShape(8.dp)) else Modifier),
            contentAlignment = Alignment.Center,
        ) { content() }
        Spacer(Modifier.height(6.dp))
        Text(
            tr(label),
            style = Type.Small.copy(fontSize = 12.sp, color = if (selected) Palette.Text else Palette.TextSecondary),
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        )
    }
}

/** A square choice tile with a label under it. */
@Composable
fun ChoiceTile(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    size: Dp = 60.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    Column(Modifier.width(size + 12.dp).clickable(onClick = onClick).padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(size)
                .clip(RoundedCornerShape(6.dp))
                .background(Palette.Card)
                .then(if (selected) Modifier.background(Color(0x22FFFFFF)) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            content()
            if (selected) {
                Box(Modifier.fillMaxSize().clip(RoundedCornerShape(6.dp)).background(Color.Transparent)) {
                    androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                        drawRoundRect(
                            Color.White,
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx()),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx()),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(tr(label), style = Type.Tiny.copy(color = if (selected) Palette.Text else Palette.TextSecondary), maxLines = 1)
    }
}

// ── Speed ──

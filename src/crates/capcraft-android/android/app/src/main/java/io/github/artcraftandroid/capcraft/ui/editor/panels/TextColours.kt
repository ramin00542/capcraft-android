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

/** The spectrum's hues, round the wheel and back to red. */
internal val HUES = listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red)

/** An RGB colour as `#rrggbb`. */
internal fun hexOf(rgb: Int): String = "#" + Integer.toHexString(rgb and 0xFFFFFF).padStart(6, '0')

/**
 * A row of colours: none (when allowed), the eyedropper (the next tap on the preview gives its
 * colour), a colour of one's own from the spectrum, then the ready ones. The chosen one is ringed.
 */
@Composable
internal fun SwatchRow(selected: String?, allowNone: Boolean = false, vm: EditorViewModel? = null, onPick: (String?) -> Unit) {
    var mixing by remember { mutableStateOf(false) }
    val own = selected != null && SWATCHES.none { it.equals(selected, ignoreCase = true) }
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (allowNone) {
            Box(
                Modifier.size(28.dp).clip(CircleShape).background(Palette.Card)
                    .then(if (selected == null) Modifier.border(2.dp, Palette.Text, CircleShape) else Modifier)
                    .clickable { onPick(null) },
                contentAlignment = Alignment.Center,
            ) { Glyph(LucideIcons.CircleX, Palette.TextSecondary, size = 16.dp) }
        }
        if (vm != null) {
            val picking = vm.pickColor != null
            Box(
                Modifier.size(28.dp).clip(CircleShape).background(if (picking) Palette.Text else Palette.Card).clickable {
                    if (picking) {
                        vm.pickColor = null
                    } else {
                        vm.pickColor = { rgb -> onPick(hexOf(rgb)) }
                        vm.message = "Tap the picture to take a colour from it"
                    }
                },
                contentAlignment = Alignment.Center,
            ) { Glyph(LucideIcons.Pipette, if (picking) Palette.Black else Palette.Text, size = 15.dp, description = "Pick a colour") }
        }
        Box(
            Modifier.size(28.dp).clip(CircleShape).background(androidx.compose.ui.graphics.Brush.sweepGradient(HUES))
                .then(if (own || mixing) Modifier.border(2.dp, Palette.Text, CircleShape) else Modifier)
                .clickable { mixing = !mixing },
        )
        Box(Modifier.size(1.dp, 20.dp).background(Color(0x44FFFFFF)))
        SWATCHES.forEach { hex ->
            val on = selected?.equals(hex, ignoreCase = true) == true
            Box(
                Modifier.size(28.dp).clip(CircleShape).background(color(hex))
                    .border(if (on) 2.dp else 0.5.dp, if (on) Palette.Accent else Color(0x55FFFFFF), CircleShape)
                    .clickable { onPick(hex) },
            )
        }
    }
    if (mixing) ColourMixer(selected ?: "#ffffff") { hex -> onPick(hex) }
}

/**
 * A colour of one's own: saturation across and brightness down a square of the hue, the hue on a
 * bar below it. The colour is taken as the finger lifts, so one drag is one change.
 */
@Composable
internal fun ColourMixer(start: String, onPick: (String) -> Unit) {
    val hsv = remember(start) {
        FloatArray(3).also { android.graphics.Color.colorToHSV(runCatching { android.graphics.Color.parseColor(start) }.getOrDefault(-1), it) }
    }
    var hue by remember(start) { mutableFloatStateOf(hsv[0]) }
    var saturation by remember(start) { mutableFloatStateOf(hsv[1]) }
    var brightness by remember(start) { mutableFloatStateOf(hsv[2]) }
    val pick by androidx.compose.runtime.rememberUpdatedState(onPick)
    fun hex() = hexOf(android.graphics.Color.HSVToColor(floatArrayOf(hue, saturation, brightness)))

    /** Follows one finger, handing each place to [at] as fractions of the area, and the colour on as it lifts. */
    fun Modifier.follow(at: (Float, Float) -> Unit) = pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown()
            at((down.position.x / size.width).coerceIn(0f, 1f), (down.position.y / size.height).coerceIn(0f, 1f))
            while (true) {
                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) break
                at((change.position.x / size.width).coerceIn(0f, 1f), (change.position.y / size.height).coerceIn(0f, 1f))
                change.consume()
            }
            pick(hex())
        }
    }
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        androidx.compose.foundation.Canvas(
            Modifier.weight(1f).height(110.dp).clip(RoundedCornerShape(6.dp)).follow { x, y ->
                saturation = x
                brightness = 1f - y
            },
        ) {
            drawRect(androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(Color.White, Color.hsv(hue, 1f, 1f))))
            drawRect(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
            val at = androidx.compose.ui.geometry.Offset(saturation * size.width, (1f - brightness) * size.height)
            drawCircle(Color.White, 7.dp.toPx(), at, style = Stroke(2.dp.toPx()))
        }
        Spacer(Modifier.width(12.dp))
        Box(Modifier.size(36.dp).clip(CircleShape).background(Color.hsv(hue, saturation, brightness)).border(1.dp, Color(0x55FFFFFF), CircleShape))
    }
    androidx.compose.foundation.Canvas(
        Modifier.fillMaxWidth().height(22.dp).clip(RoundedCornerShape(11.dp)).follow { x, _ -> hue = (x * 360f).coerceIn(0f, 359.9f) },
    ) {
        drawRect(androidx.compose.ui.graphics.Brush.horizontalGradient(HUES))
        drawCircle(
            Color.White,
            size.height / 2 - 2.dp.toPx(),
            androidx.compose.ui.geometry.Offset(hue / 360f * size.width, size.height / 2),
            style = Stroke(2.dp.toPx()),
        )
    }
}

@Composable
private fun Toggle(label: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(6.dp)).background(if (on) Palette.Text else Palette.Card).clickable { onChange(!on) }
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) { Text(label, style = Type.Small.copy(color = if (on) Palette.Black else Palette.Text, fontWeight = FontWeight.Medium)) }
}

// ── Stickers ──

/** Emoji the sticker panel offers, drawn by the phone's own emoji font. */

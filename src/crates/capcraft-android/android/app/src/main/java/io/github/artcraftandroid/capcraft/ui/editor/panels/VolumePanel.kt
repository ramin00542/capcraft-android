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

@Composable
internal fun VolumePanel(vm: EditorViewModel) {
    val clip = vm.selectedClip ?: run { vm.panel = null; return }
    // the slider's middle is 100%: the left half runs to silence, the right half up to 1000%.
    // It stands at the volume under the playhead, the keys' where the clip has them.
    val volume = volumeHere(vm, clip)
    var held by remember(clip.id) { mutableStateOf<Float?>(null) }
    var dragging by remember(clip.id) { mutableStateOf(false) }
    // the finger's value stays up until the engine's catches up with it
    LaunchedEffect(volume, vm.playhead) { if (!dragging) held = null }
    val at = held ?: volumeToSlider((volume * 100).toFloat())
    val chain = remember(clip.json) {
        vm.clipJson(clip.id)?.optJSONArray("filters")?.let { c -> (0 until c.length()).map { c.getJSONObject(it).optString("id") } }.orEmpty()
    }

    /** Puts the cleaning package [id] on the clip's sound, or takes it off. */
    fun toggle(id: String) {
        val j = vm.clipJson(clip.id) ?: return
        val old = j.optJSONArray("filters") ?: JSONArray()
        val next = JSONArray()
        var had = false
        for (i in 0 until old.length()) {
            val link = old.getJSONObject(i)
            if (link.optString("id") == id) had = true else next.put(link)
        }
        // cleaning runs before any voice effect, so the effect gets the clean sound
        if (!had) {
            val all = JSONArray().put(JSONObject().put("id", id).put("params", JSONObject()))
            for (i in 0 until next.length()) all.put(next.getJSONObject(i))
            vm.patch(clip.id, JSONObject().put("filters", all))
        } else {
            vm.patch(clip.id, JSONObject().put("filters", next))
        }
    }

    // a sound's volume has its title below and only the noise switch, as the reference's has
    val sound = clip.kind == "audio"
    PanelFrame("Volume", vm, height = if (sound) 320.dp else if (clip.audible) 400.dp else 170.dp, titleOnTop = !sound) {
        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.Bottom) {
            Text("0", style = Type.Body.copy(color = Palette.TextSecondary), modifier = Modifier.padding(bottom = 6.dp))
            Spacer(Modifier.width(12.dp))
            CapSlider(
                value = at,
                range = 0f..1000f,
                label = { "${sliderToVolume(it).roundToInt()}" },
                onChange = {
                    dragging = true
                    val set = if (abs(it - 500f) < 15f) 500f else it
                    held = set
                    vm.setVolume(clip, sliderToVolume(set) / 100.0, gesture = "volume")
                },
                onDone = {
                    dragging = false
                    vm.endGesture()
                },
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(12.dp))
            Text("1000", style = Type.Body.copy(color = Palette.TextSecondary), modifier = Modifier.padding(bottom = 6.dp))
        }
        if (clip.audible) {
            Spacer(Modifier.height(10.dp))
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                CLEANERS.forEachIndexed { i, (id, label, about) ->
                    if (i > 0) Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(1.dp).background(Palette.Card))
                    SwitchRow(label, about, id in chain) { toggle(id) }
                }
                Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(1.dp).background(Palette.Card))
                // loudness presets for every clip with sound: social, podcast, broadcast
                Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp)) {
                    Text(tr("Loudness preset"), style = Type.Body.copy(fontSize = 15.sp, color = Palette.DockText))
                    Spacer(Modifier.height(2.dp))
                    Text(tr("Brings every clip with sound to one loudness."), style = Type.Small.copy(fontSize = 13.sp))
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth()) {
                        listOf(-14.0 to "-14", -16.0 to "-16", -23.0 to "-23").forEachIndexed { i, (target, label) ->
                            if (i > 0) Spacer(Modifier.width(8.dp))
                            Box(
                                Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(Palette.Card)
                                    .clickable { vm.edit { setLoudnessPreset(target, true) } }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("$label LUFS", style = Type.Small.copy(color = Palette.DockText, fontSize = 13.sp))
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Box(
                            Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(Palette.Card)
                                .clickable { vm.edit { setLoudnessPreset(-14.0, false) } }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(tr("Off"), style = Type.Small.copy(color = Palette.DockText, fontSize = 13.sp))
                        }
                    }
                }
                if (sound) {
                    Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(1.dp).background(Palette.Card))
                    // music sits under the voice while someone speaks, and comes back after
                    Row(
                        Modifier.fillMaxWidth().clickable { vm.duckUnderSpeech(clip) }.padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(tr("Lower under speech"), style = Type.Body.copy(fontSize = 15.sp, color = Palette.DockText))
                            Spacer(Modifier.height(2.dp))
                            Text(tr("Quiets this clip while captions or the main video play."), style = Type.Small.copy(fontSize = 13.sp))
                        }
                    }
                }
                if (!sound) {
                    Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(1.dp).background(Palette.Card))
                    // every clip with sound brought to this one's loudness, or the adjustment off them all
                    SwitchRow("Loudness adjustment", "Brings the other clips' sound to this clip's loudness.", LOUDNESS in chain) {
                        val want = LOUDNESS !in chain
                        vm.edit { matchLoudness(clip.id, want) }
                    }
                }
            }
        }
    }
}

/** An option with a line saying what it does, and a switch for it. */
@Composable
fun SwitchRow(label: String, about: String, on: Boolean, onToggle: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(tr(label), style = Type.Body.copy(fontSize = 15.sp, color = Palette.DockText))
            Spacer(Modifier.height(2.dp))
            Text(tr(about), style = Type.Small.copy(fontSize = 13.sp))
        }
        Spacer(Modifier.width(12.dp))
        androidx.compose.material3.Switch(
            checked = on,
            onCheckedChange = { onToggle() },
            colors = androidx.compose.material3.SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Palette.Accent,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = Palette.CardPressed,
                uncheckedBorderColor = Color.Transparent,
            ),
        )
    }
}

/** The sound cleaners the Volume panel offers, in the engine's packages. */
internal val CLEANERS = listOf(
    Triple("concat.denoise", "Reduce noise", "Takes the hum and hiss out from behind the sound."),
)

/** The engine's loudness package, which Loudness adjustment sets on every clip with sound. */
internal const val LOUDNESS = "concat.loudness"

/** The sound cleaners, kept off the audio effects shelf: the panel's, loudness, and Enhance voice, a tool of its own. */
val CLEANER_IDS = CLEANERS.map { it.first }.toSet() + LOUDNESS + "concat.enhance-voice"

internal fun sliderToVolume(at: Float): Float = if (at <= 500f) at / 5f else 100f + (at - 500f) * 1.8f

internal fun volumeToSlider(v: Float): Float = (if (v <= 100f) v * 5f else 500f + (v - 100f) / 1.8f).coerceIn(0f, 1000f)

/**
 * The volume [clip] plays at the playhead, 1 being unity: its keys' where it has them (the first
 * key's before it, the last's after it, eased between neighbours, as the engine's track has it),
 * and its own otherwise.
 */
@Composable
internal fun volumeHere(vm: EditorViewModel, clip: ClipView): Double {
    val keys = remember(clip.json) {
        vm.clipJson(clip.id)?.optJSONArray("keys")?.let { k -> (0 until k.length()).map { k.getJSONObject(it) } }.orEmpty()
            .filter { it.optString("property") == "volume" }
            .sortedBy { it.optDouble("at") }
    }
    if (keys.isEmpty()) return clip.volume
    val at = ((vm.playhead - clip.startUs).toDouble() / clip.durationUs.coerceAtLeast(1)).coerceIn(0.0, 1.0)
    val first = keys.first()
    if (at <= first.optDouble("at")) return first.optDouble("value").coerceAtLeast(0.0)
    for (i in 0 until keys.size - 1) {
        val a = keys[i]
        val b = keys[i + 1]
        if (at <= b.optDouble("at")) {
            if (b.optDouble("at") <= a.optDouble("at")) return b.optDouble("value").coerceAtLeast(0.0)
            val t = eased(easeOf(b), (at - a.optDouble("at")) / (b.optDouble("at") - a.optDouble("at")))
            return (a.optDouble("value") + (b.optDouble("value") - a.optDouble("value")) * t).coerceAtLeast(0.0)
        }
    }
    return keys.last().optDouble("value").coerceAtLeast(0.0)
}

/** The eased fraction for a linear one, [ease] being a CSS timing function's control points. */
internal fun eased(ease: DoubleArray, t: Double): Double {
    val x1 = ease[0].coerceIn(0.0, 1.0)
    val x2 = ease[2].coerceIn(0.0, 1.0)
    if (abs(x1 - ease[1]) < 1e-6 && abs(x2 - ease[3]) < 1e-6) return t.coerceIn(0.0, 1.0)
    fun axis(p1: Double, p2: Double, u: Double): Double {
        val v = 1.0 - u
        return 3.0 * v * v * u * p1 + 3.0 * v * u * u * p2 + u * u * u
    }
    // the x axis only rises, so bisection finds where it crosses t
    var lo = 0.0
    var hi = 1.0
    var u = t.coerceIn(0.0, 1.0)
    repeat(40) {
        val x = axis(x1, x2, u)
        if (abs(x - t) < 1e-7) return axis(ease[1], ease[3], u)
        if (x > t) hi = u else lo = u
        u = (lo + hi) / 2.0
    }
    return axis(ease[1], ease[3], u)
}

/** A tick box with its label, for an on/off choice in a panel. */
@Composable
fun CheckChip(label: String, on: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(6.dp)).clickable(onClick = onClick).padding(horizontal = 6.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(18.dp).clip(RoundedCornerShape(4.dp))
                .background(if (on) Palette.Accent else Color.Transparent)
                .then(if (on) Modifier else Modifier.border(1.5.dp, Palette.TextSecondary, RoundedCornerShape(4.dp))),
            contentAlignment = Alignment.Center,
        ) {
            if (on) Glyph(LucideIcons.Check, Palette.Black, size = 14.dp)
        }
        Spacer(Modifier.width(6.dp))
        Text(label, style = Type.Small.copy(color = Palette.Text))
        Spacer(Modifier.width(10.dp))
    }
}

@Composable
internal fun OpacityPanel(vm: EditorViewModel) {
    val clip = vm.selectedClip ?: run { vm.panel = null; return }
    PanelFrame("Opacity", vm, height = 170.dp) {
        Spacer(Modifier.height(40.dp))
        OpacitySlider(vm, clip, "opacity")
    }
}

@Composable
internal fun FadePanel(vm: EditorViewModel) {
    val clip = vm.selectedClip ?: run { vm.panel = null; return }
    val json = remember(clip.id) { vm.clipJson(clip.id) }
    val max = (clip.durationUs / 2e6).toFloat().coerceAtMost(10f).coerceAtLeast(0.1f)
    var fadeIn by remember(clip.id) { mutableFloatStateOf((json?.optDouble("fadeIn", 0.0) ?: 0.0).toFloat().coerceAtMost(max)) }
    var fadeOut by remember(clip.id) { mutableFloatStateOf((json?.optDouble("fadeOut", 0.0) ?: 0.0).toFloat().coerceAtMost(max)) }
    // a short sheet, the names indented and the sliders stopping short of the edge, as the reference's
    PanelFrame("Fade", vm, height = 168.dp) {
        val inset = Modifier.padding(start = 34.dp, end = 50.dp)
        Spacer(Modifier.height(10.dp))
        ValueSlider(fadeIn, 0f..max, { "%.1fs".format(it) }, {
            fadeIn = it
            vm.patch(clip.id, JSONObject().put("fadeIn", it.toDouble()), gesture = "fadein")
        }, { vm.endGesture() }, inset, title = "Fade in")
        ValueSlider(fadeOut, 0f..max, { "%.1fs".format(it) }, {
            fadeOut = it
            vm.patch(clip.id, JSONObject().put("fadeOut", it.toDouble()), gesture = "fadeout")
        }, { vm.endGesture() }, inset, title = "Fade out")
    }
}

// ── Aspect ratio ──

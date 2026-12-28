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

/** A ready-made look for a title: fill, outline, plate and shadow. */
internal class TextLook(val color: String, val stroke: String? = null, val plate: String? = null, val shadow: Boolean = false) {
    /** Whether the title's [style] is this look: its colour, outline, plate and shadow. */
    fun worn(style: JSONObject): Boolean {
        fun rgb(s: String?) = s.orEmpty().lowercase().take(7)
        val outlined = style.optDouble("strokeWidth", 0.0) > 0.0
        return rgb(style.optString("color", "#ffffff")) == rgb(color) &&
            outlined == (stroke != null) && (!outlined || rgb(style.optString("strokeColor")) == rgb(stroke)) &&
            rgb(style.optString("background")) == rgb(plate) &&
            style.optBoolean("shadow", false) == shadow
    }
}

private val LOOKS = listOf(
    TextLook("#ffffff", shadow = true),
    TextLook("#ffffff", stroke = "#000000"),
    TextLook("#000000", stroke = "#ffffff"),
    TextLook("#ffcc00", stroke = "#000000"),
    TextLook("#ff3b30", stroke = "#ffffff"),
    TextLook("#30b0ff", stroke = "#000000"),
    TextLook("#ffffff", plate = "#000000"),
    TextLook("#000000", plate = "#ffffff"),
    TextLook("#ffffff", plate = "#ff2d55"),
    TextLook("#000000", plate = "#ffcc00"),
    TextLook("#ffffff", plate = "#5856d6"),
    TextLook("#ffe600", stroke = "#ff2d55"),
    TextLook("#00e5ff", stroke = "#002b5c"),
    TextLook("#ffffff", stroke = "#ff2d55"),
    TextLook("#ff9f0a", shadow = true),
    TextLook("#a6ff00", stroke = "#000000"),
    TextLook("#ff6ec7", stroke = "#ffffff"),
    TextLook("#ffffff", plate = "#34c759"),
    TextLook("#ffffff", plate = "#007aff"),
    TextLook("#ff2d55", plate = "#ffffff"),
    TextLook("#ffd60a", plate = "#000000"),
    TextLook("#5ac8fa", shadow = true),
)

/** The thickest outline the Stroke slider reaches, as a fraction of the frame's height. */
internal const val MAX_STROKE = 0.012

/** The roundest plate corner the Background slider reaches. */
internal const val MAX_RADIUS = 0.05

/** The most air the Background's Width and Height sliders put round the words, as fractions of the frame's height. */
internal const val MAX_PAD_X = 0.1
internal const val MAX_PAD_Y = 0.06

/**
 * The title's own packages, first to last on its chain: its words brought in (an In animation's),
 * then bent, lit and shadowed, so a word not yet in casts no glow and the curve bends what shows.
 */
private const val WORDS = "capcraft.word-reveal"
internal const val CURVE = "capcraft.text-curve"
internal const val GLOW = "capcraft.text-glow"
internal const val SHADOW = "capcraft.text-shadow"
internal const val OUTLINE = "capcraft.text-outline"

/** The letters bent first, then lined, lit and shadowed. */
internal val STYLE_ORDER = listOf(WORDS, CURVE, OUTLINE, GLOW, SHADOW)

/** The params on the title's [pkg] link, or null when it has none. */
internal fun styleParams(vm: EditorViewModel, clipId: String?, pkg: String): JSONObject? {
    val chain = clipId?.let { vm.clipJson(it) }?.optJSONArray("videoEffects") ?: return null
    for (i in 0 until chain.length()) {
        val link = chain.getJSONObject(i)
        if (link.optString("id") == pkg) return link.optJSONObject("params") ?: JSONObject()
    }
    return null
}

/**
 * Puts [params] on the title's [pkg] link, or takes the link off (null). The style packages lead
 * the chain in [STYLE_ORDER], so the letters are bent before they glow and cast a shadow; the
 * title's other effects follow as they were.
 */
internal fun setStyle(vm: EditorViewModel, clipId: String, pkg: String, params: JSONObject?, gesture: String? = null) {
    val old = vm.clipJson(clipId)?.optJSONArray("videoEffects") ?: JSONArray()
    val styles = HashMap<String, Any>()
    val rest = JSONArray()
    for (i in 0 until old.length()) {
        val link = old.getJSONObject(i)
        if (link.optString("id") in STYLE_ORDER) styles[link.optString("id")] = link else rest.put(link)
    }
    if (params == null) styles.remove(pkg) else styles[pkg] = JSONObject().put("id", pkg).put("params", params)
    val next = JSONArray()
    STYLE_ORDER.forEach { id -> styles[id]?.let(next::put) }
    for (i in 0 until rest.length()) next.put(rest.get(i))
    vm.patch(clipId, JSONObject().put("videoEffects", next), gesture)
}

/** [setStyle] for several packages at once, in one change of the chain (null takes one off). */
internal fun setStyles(vm: EditorViewModel, clipId: String, params: Map<String, JSONObject?>, gesture: String? = null) {
    val old = vm.clipJson(clipId)?.optJSONArray("videoEffects") ?: JSONArray()
    val styles = HashMap<String, Any>()
    val rest = JSONArray()
    for (i in 0 until old.length()) {
        val link = old.getJSONObject(i)
        if (link.optString("id") in STYLE_ORDER) styles[link.optString("id")] = link else rest.put(link)
    }
    params.forEach { (pkg, value) -> if (value == null) styles.remove(pkg) else styles[pkg] = JSONObject().put("id", pkg).put("params", value) }
    val next = JSONArray()
    STYLE_ORDER.forEach { id -> styles[id]?.let(next::put) }
    for (i in 0 until rest.length()) next.put(rest.get(i))
    vm.patch(clipId, JSONObject().put("videoEffects", next), gesture)
}

/** A `#rrggbb` colour as a package's colour knob holds it: red, green, blue and alpha in one number. */
internal fun packedColour(hex: String): Double =
    runCatching { ((android.graphics.Color.parseColor(hex).toLong() and 0xFFFFFF) shl 8 or 0xFF).toDouble() }.getOrDefault(255.0)

/** A package's colour knob back as `#rrggbb`. */
internal fun hexColour(packed: Double): String = "#%06x".format((packed.toLong() shr 8) and 0xFFFFFF)

/** The words in capitals, in small letters, or each word capitalised: the Case tab's three. */
internal val CASES = listOf<(String) -> String>(
    { it.uppercase() },
    { it.lowercase() },
    { s -> Regex("(^|\\s)(\\p{L})").replace(s.lowercase()) { it.groupValues[1] + it.groupValues[2].uppercase() } },
)

/** The style tab's parts, in the reference's order. */
internal val STYLE_PARTS = listOf("Text", "Stroke", "Glow", "Background", "Shadow", "Curve", "Spacing", "Bold italic", "Case")

/**
 * The text panel's Styles tab: ready-made looks, then one part of the look at a time. Glow,
 * Shadow and Curve are packages on the title's own chain, so they need the title made first.
 */
@Composable
internal fun StylesTab(
    vm: EditorViewModel,
    clipId: String?,
    style: JSONObject,
    change: (String?, JSONObject.() -> Unit) -> Unit,
    onWords: (String) -> Unit,
) {
    var part by remember { mutableIntStateOf(0) }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            Modifier.minimumInteractiveComponentSize().size(44.dp).clip(RoundedCornerShape(6.dp)).background(Palette.Card).clickable {
                change(null) { put("color", "#ffffff"); put("strokeWidth", 0.0); put("background", ""); put("shadow", false) }
            },
            contentAlignment = Alignment.Center,
        ) { Glyph(LucideIcons.CircleX, Palette.TextSecondary, size = 20.dp) }
        LOOKS.forEach { look ->
            LookTile(look, look.worn(style)) {
                change(null) {
                    put("color", look.color)
                    if (look.stroke != null) {
                        put("strokeWidth", 0.004)
                        put("strokeColor", look.stroke)
                    } else {
                        put("strokeWidth", 0.0)
                    }
                    put("background", look.plate ?: "")
                    put("shadow", look.shadow)
                }
            }
        }
    }
    // the parts as plain words, the chosen one white, as the reference lists them
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        STYLE_PARTS.forEachIndexed { i, label ->
            Text(
                label,
                style = Type.Small.copy(
                    color = if (i == part) Palette.Text else Palette.TextSecondary,
                    fontWeight = if (i == part) FontWeight.SemiBold else FontWeight.Normal,
                    fontSize = 14.sp,
                ),
                modifier = Modifier.clickable { part = i }.padding(horizontal = 8.dp, vertical = 8.dp),
            )
        }
    }
    Spacer(Modifier.height(4.dp))
    if (part in setOf(2, 4, 5) && clipId == null) {
        Text(tr("Type the words first, then give them this."), style = Type.Small, modifier = Modifier.padding(top = 12.dp))
        return
    }
    when (part) {
        0 -> {
            SwatchRow(style.optString("color", "#ffffff"), vm = vm) { c -> change(null) { put("color", c) } }
            ValueSlider(
                value = (style.optDouble("fontSize", 0.06) * 1000).toFloat(),
                range = 20f..200f,
                label = { "${it.toInt()}" },
                onChange = { v -> change("text-size") { put("fontSize", v / 1000.0) } },
                onDone = { vm.endGesture() },
                title = "Size",
            )
            ValueSlider(
                value = (style.optDouble("opacity", 1.0) * 100).toFloat(),
                range = 0f..100f,
                label = { "${it.toInt()}" },
                onChange = { v -> change("text-opacity") { put("opacity", v / 100.0) } },
                onDone = { vm.endGesture() },
                title = "Opacity",
            )
        }
        1 -> {
            val width = style.optDouble("strokeWidth", 0.0)
            SwatchRow(if (width > 0) style.optString("strokeColor", "#000000") else null, allowNone = true, vm = vm) { c ->
                change(null) {
                    if (c == null) {
                        put("strokeWidth", 0.0)
                    } else {
                        put("strokeColor", c)
                        if (width <= 0) put("strokeWidth", 0.004)
                    }
                }
            }
            ValueSlider(
                value = (width / MAX_STROKE * 100).toFloat().coerceIn(0f, 100f),
                range = 0f..100f,
                label = { "${it.toInt()}" },
                onChange = { v -> change("text-stroke") { put("strokeWidth", v / 100.0 * MAX_STROKE) } },
                onDone = { vm.endGesture() },
                title = "Thickness",
            )
        }
        2 -> GlowPart(vm, clipId ?: return)
        3 -> {
            val plate = style.optString("background")
            val hex = plate.take(7).takeIf { it.length == 7 }
            val alpha = if (plate.length == 9) plate.substring(7).toIntOrNull(16) ?: 255 else 255
            SwatchRow(hex, allowNone = true, vm = vm) { c ->
                change(null) { put("background", if (c == null) "" else c + if (alpha < 255) "%02x".format(alpha) else "") }
            }
            if (hex != null) {
                ValueSlider(
                    value = alpha / 255f * 100f,
                    range = 0f..100f,
                    label = { "${it.toInt()}" },
                    onChange = { v ->
                        change("text-plate-opacity") { put("background", hex + "%02x".format((v / 100f * 255).toInt().coerceIn(0, 255))) }
                    },
                    onDone = { vm.endGesture() },
                    title = "Opacity",
                )
                ValueSlider(
                    value = (style.optDouble("backgroundRadius", 0.0135) / MAX_RADIUS * 100).toFloat().coerceIn(0f, 100f),
                    range = 0f..100f,
                    label = { "${it.toInt()}" },
                    onChange = { v -> change("text-plate-radius") { put("backgroundRadius", v / 100.0 * MAX_RADIUS) } },
                    onDone = { vm.endGesture() },
                    title = "Round",
                )
                // the air between the words and the plate's sides, and above and below them
                ValueSlider(
                    value = (style.optDouble("backgroundPaddingX", 0.0315) / MAX_PAD_X * 100).toFloat().coerceIn(0f, 100f),
                    range = 0f..100f,
                    label = { "${it.toInt()}" },
                    onChange = { v -> change("text-plate-width") { put("backgroundPaddingX", v / 100.0 * MAX_PAD_X) } },
                    onDone = { vm.endGesture() },
                    title = "Width",
                )
                ValueSlider(
                    value = (style.optDouble("backgroundPaddingY", 0.018) / MAX_PAD_Y * 100).toFloat().coerceIn(0f, 100f),
                    range = 0f..100f,
                    label = { "${it.toInt()}" },
                    onChange = { v -> change("text-plate-height") { put("backgroundPaddingY", v / 100.0 * MAX_PAD_Y) } },
                    onDone = { vm.endGesture() },
                    title = "Height",
                )
            }
        }
        4 -> ShadowPart(vm, clipId ?: return, style, change)
        5 -> CurvePart(vm, clipId ?: return)
        6 -> {
            // across: left, centre and right; down, a column per line: the same three read top to bottom
            val vertical = style.optBoolean("vertical", false)
            val align = style.optString("align", "center")
            Row(Modifier.padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(false, true).forEach { down ->
                    listOf("left" to LucideIcons.AlignLeft, "center" to LucideIcons.AlignCenter, "right" to LucideIcons.AlignRight).forEach { (a, icon) ->
                        StyleTile(vertical == down && align == a, {
                            change(null) {
                                put("align", a)
                                put("vertical", down)
                            }
                        }, Modifier.weight(1f)) {
                            Glyph(icon, Palette.Text, if (down) Modifier.rotate(90f) else Modifier, size = 20.dp)
                        }
                    }
                }
            }
            ValueSlider(
                value = (style.optDouble("tracking", 0.0) * 1000).toFloat().coerceIn(-10f, 50f),
                range = -10f..50f,
                label = { "${it.toInt()}" },
                onChange = { v -> change("text-tracking") { put("tracking", v / 1000.0) } },
                onDone = { vm.endGesture() },
                title = "Character",
            )
            ValueSlider(
                value = (style.optDouble("lineHeight", 1.2) * 10).toFloat().coerceIn(6f, 30f),
                range = 6f..30f,
                label = { "%.1f".format(it / 10f) },
                onChange = { v -> change("text-leading") { put("lineHeight", v / 10.0) } },
                onDone = { vm.endGesture() },
                title = "Line",
            )
        }
        7 -> Row(Modifier.padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val bold = style.optDouble("fontWeight", 700.0) >= 600
            val italic = style.optBoolean("italic", false)
            StyleTile(bold, { change(null) { put("fontWeight", if (bold) 400 else 700) } }, Modifier.weight(1f)) {
                Text("B", style = Type.BodyStrong.copy(fontSize = 18.sp, color = Palette.Text, fontWeight = FontWeight.Bold))
            }
            StyleTile(italic, { change(null) { put("italic", !italic) } }, Modifier.weight(1f)) {
                Text("I", style = Type.Body.copy(fontSize = 18.sp, color = Palette.Text, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic))
            }
            val underline = style.optBoolean("underline", false)
            StyleTile(underline, { change(null) { put("underline", !underline) } }, Modifier.weight(1f)) {
                Text("U", style = Type.Body.copy(fontSize = 18.sp, color = Palette.Text, textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline))
            }
        }
        else -> Row(Modifier.padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val words = style.optString("content")
            listOf("TT", "tt", "Tt").forEachIndexed { i, label ->
                // the first of the three the words already are, so "OK" reads as capitals, not as each word capitalised
                val now = words.isNotBlank() && CASES.indexOfFirst { it(words) == words } == i
                StyleTile(now, {
                    val next = CASES[i](words)
                    if (next != words) {
                        onWords(next)
                        change(null) { put("content", next) }
                    }
                }, Modifier.weight(1f)) {
                    Text(label, style = Type.BodyStrong.copy(fontSize = 17.sp, color = Palette.Text))
                }
            }
        }
    }
}

/** The Glow part: none or a soft light, then its colour, how strong and how far it spreads. */
@Composable
internal fun GlowPart(vm: EditorViewModel, clipId: String) {
    val glow = styleParams(vm, clipId, GLOW)
    fun glowWith(gesture: String?, edit: JSONObject.() -> Unit) {
        val next = JSONObject((glow ?: JSONObject().put("color", packedColour("#ffffff")).put("strength", 60).put("range", 50)).toString())
        next.edit()
        setStyle(vm, clipId, GLOW, next, gesture)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StyleTile(glow == null, { setStyle(vm, clipId, GLOW, null) }) { Glyph(LucideIcons.CircleSlash, Palette.TextSecondary, size = 20.dp) }
        StyleTile(glow != null, { if (glow == null) glowWith(null) {} }) {
            Text(
                "Aa",
                style = Type.BodyStrong.copy(
                    fontSize = 20.sp,
                    color = Color.White,
                    shadow = androidx.compose.ui.graphics.Shadow(Color.White, androidx.compose.ui.geometry.Offset.Zero, 18f),
                ),
            )
        }
    }
    if (glow == null) return
    SwatchRow(hexColour(glow.optDouble("color", packedColour("#ffffff"))), vm = vm) { c -> glowWith(null) { put("color", packedColour(c ?: "#ffffff")) } }
    ValueSlider(
        value = glow.optDouble("strength", 60.0).toFloat(),
        range = 0f..100f,
        label = { "${it.toInt()}" },
        onChange = { v -> glowWith("text-glow-strength") { put("strength", v.toInt()) } },
        onDone = { vm.endGesture() },
        title = "Intensity",
    )
    ValueSlider(
        value = glow.optDouble("range", 50.0).toFloat(),
        range = 0f..100f,
        label = { "${it.toInt()}" },
        onChange = { v -> glowWith("text-glow-range") { put("range", v.toInt()) } },
        onDone = { vm.endGesture() },
        title = "Range",
    )
}

/**
 * The Shadow part: none or a colour, then how dark, soft, far and which way. The engine's own
 * plain shadow, which the ready-made looks wear, shows here as a black one and gives way to the
 * package's when anything is changed.
 */
@Composable
internal fun ShadowPart(vm: EditorViewModel, clipId: String, style: JSONObject, change: (String?, JSONObject.() -> Unit) -> Unit) {
    val shadow = styleParams(vm, clipId, SHADOW)
    val plain = style.optBoolean("shadow", false)
    fun shadowWith(gesture: String?, edit: JSONObject.() -> Unit) {
        val next = JSONObject(
            (shadow ?: JSONObject().put("color", packedColour("#000000")).put("opacity", 80).put("blur", 20).put("distance", 20).put("angle", 45)).toString(),
        )
        next.edit()
        // one shadow at a time, and the two changes one undo step
        val fold = gesture ?: "text-shadow"
        if (plain) change(fold) { put("shadow", false) }
        setStyle(vm, clipId, SHADOW, next, fold)
        if (gesture == null) vm.endGesture()
    }
    val chosen = shadow?.let { hexColour(it.optDouble("color", 255.0)) } ?: if (plain) "#000000" else null
    SwatchRow(chosen, allowNone = true, vm = vm) { c ->
        if (c == null) {
            if (plain) change("text-shadow") { put("shadow", false) }
            setStyle(vm, clipId, SHADOW, null, "text-shadow")
            vm.endGesture()
        } else {
            shadowWith(null) { put("color", packedColour(c)) }
        }
    }
    if (chosen == null) return
    val now = shadow ?: JSONObject()
    ValueSlider(
        value = now.optDouble("opacity", 80.0).toFloat(),
        range = 0f..100f,
        label = { "${it.toInt()}" },
        onChange = { v -> shadowWith("text-shadow-opacity") { put("opacity", v.toInt()) } },
        onDone = { vm.endGesture() },
        title = "Opacity",
    )
    ValueSlider(
        value = now.optDouble("blur", 20.0).toFloat(),
        range = 0f..100f,
        label = { "${it.toInt()}" },
        onChange = { v -> shadowWith("text-shadow-blur") { put("blur", v.toInt()) } },
        onDone = { vm.endGesture() },
        title = "Blur",
    )
    ValueSlider(
        value = now.optDouble("distance", 20.0).toFloat(),
        range = 0f..100f,
        label = { "${it.toInt()}" },
        onChange = { v -> shadowWith("text-shadow-distance") { put("distance", v.toInt()) } },
        onDone = { vm.endGesture() },
        title = "Distance",
    )
    ValueSlider(
        value = now.optDouble("angle", 45.0).toFloat(),
        range = -180f..180f,
        label = { "${it.toInt()}°" },
        onChange = { v -> shadowWith("text-shadow-angle") { put("angle", v.toInt()) } },
        onDone = { vm.endGesture() },
        title = "Angle",
    )
}

/** The Curve part: straight or on an arc, then how far it bends either way. */
@Composable
internal fun CurvePart(vm: EditorViewModel, clipId: String) {
    val curve = styleParams(vm, clipId, CURVE)
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StyleTile(curve == null, { setStyle(vm, clipId, CURVE, null) }) { Glyph(LucideIcons.CircleSlash, Palette.TextSecondary, size = 20.dp) }
        StyleTile(curve != null, { if (curve == null) setStyle(vm, clipId, CURVE, JSONObject().put("bend", 50)) }) { ArcWord("ABCDE") }
    }
    if (curve == null) return
    ValueSlider(
        value = curve.optDouble("bend", 50.0).toFloat(),
        range = -100f..100f,
        label = { "${it.toInt()}" },
        onChange = { v -> setStyle(vm, clipId, CURVE, JSONObject().put("bend", v.toInt()), "text-curve") },
        onDone = { vm.endGesture() },
        title = "Intensity",
    )
}

/** One of a style part's wide tiles: a dark box, outlined in white when it is the one chosen. */
@Composable
internal fun StyleTile(selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier.width(110.dp), content: @Composable () -> Unit) {
    Box(
        modifier.height(40.dp).clip(RoundedCornerShape(8.dp)).background(Palette.CardPressed)
            .then(if (selected) Modifier.border(1.5.dp, Color.White, RoundedCornerShape(8.dp)) else Modifier)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

/** A short word set on an arc, each letter turned to the curve: the Curve part's sample. */
@Composable
internal fun ArcWord(word: String) {
    Box(Modifier.size(80.dp, 34.dp)) {
        val middle = (word.length - 1) / 2f
        word.forEachIndexed { i, ch ->
            val turn = (i - middle) * 18f
            val rad = Math.toRadians(turn.toDouble())
            Text(
                ch.toString(),
                style = Type.Small.copy(fontSize = 11.sp, color = Palette.Text, fontWeight = FontWeight.SemiBold),
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(x = (40 * kotlin.math.sin(rad)).toFloat().dp, y = (40 * (1 - kotlin.math.cos(rad)) - 4).toFloat().dp)
                    .graphicsLayer { rotationZ = turn },
            )
        }
    }
}

/** A look's tile: "Aa" drawn the way the look would draw the title. */
@Composable
internal fun LookTile(look: TextLook, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(44.dp).clip(RoundedCornerShape(6.dp)).background(Palette.Card)
            .then(if (selected) Modifier.border(2.dp, Color.White, RoundedCornerShape(6.dp)) else Modifier)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.clip(RoundedCornerShape(3.dp)).background(look.plate?.let(::color) ?: Color.Transparent)
                .padding(horizontal = 4.dp, vertical = 1.dp),
            contentAlignment = Alignment.Center,
        ) {
            val base = Type.BodyStrong.copy(fontSize = 17.sp, fontWeight = FontWeight.Bold)
            if (look.stroke != null) {
                Text("Aa", style = base.copy(color = color(look.stroke), drawStyle = Stroke(width = 5f)))
            }
            Text("Aa", style = base.copy(color = color(look.color)))
        }
    }
}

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

/** The tab order for the engine's transition categories; any others follow. */
internal val TRANSITION_ORDER = listOf("Basic", "Dissolve", "Slide", "Wipe", "Zoom", "Spin", "Light", "Glitch")

/** A frame of a clip for a transition tile: its last when [end], else its first. */
internal fun cutFrame(c: io.github.artcraftandroid.capcraft.core.ClipView, end: Boolean): android.graphics.Bitmap? = when (c.kind) {
    "video" -> {
        val at = if (end) c.sourceStartUs + (c.durationUs * c.speed).toLong() - 50_000 else c.sourceStartUs
        Thumbs.still(c.path, at.coerceIn(c.sourceStartUs, maxOf(c.sourceStartUs, c.mediaDurationUs - 50_000)), 240)
    }
    "image" -> Thumbs.still(c.path, 0, 240)
    else -> null
}

@Composable
internal fun TransitionPanel(vm: EditorViewModel, clipId: String) {
    val clip = vm.clip(clipId) ?: run { vm.panel = null; return }
    val packages = rememberPackages("transition")
    val json = remember(clip.json) { vm.clipJson(clip.id)?.optJSONObject("transitionIn") }
    val main = vm.timeline?.rows?.firstOrNull { it.kind == RowKind.MAIN }
    val at = main?.clips?.indexOfFirst { it.id == clipId } ?: -1
    val before = main?.clips?.getOrNull(at - 1)
    val after = main?.clips?.getOrNull(at)
    // as long as half the shorter side, to a tenth of a second
    val shorter = listOfNotNull(before?.durationUs, after?.durationUs).minOrNull() ?: 6_000_000L
    val longest = ((shorter / 2 / 100_000L) / 10f).coerceIn(0.2f, 3f)
    var duration by remember(clipId) { mutableFloatStateOf((json?.optDouble("duration", 0.5) ?: 0.5).toFloat().coerceIn(0.1f, longest)) }
    var chosen by remember(clipId) { mutableStateOf(json?.optString("id")?.takeIf { it.isNotEmpty() }) }
    // the sheet stands tall for browsing and sinks once one is chosen, to show it on the picture
    var browsing by remember(clipId) { mutableStateOf(chosen == null) }
    var query by remember { mutableStateOf("") }
    var tab by remember { mutableIntStateOf(0) }
    val categories = remember(packages) {
        listOf("All") + packages.map { it.category }.distinct().sortedBy { TRANSITION_ORDER.indexOf(it).let { i -> if (i < 0) 99 else i } }
    }
    // the bookmark ahead of the tabs: the transitions kept by a long press
    val context = androidx.compose.ui.platform.LocalContext.current
    var keptTab by remember { mutableStateOf(false) }
    val kept = remember(Favorites.version.intValue) { Favorites.of(context, "transition") }
    val shown = remember(packages, query, tab, categories, keptTab, kept) {
        when {
            query.isNotBlank() -> packages.filter { it.name.contains(query.trim(), ignoreCase = true) }
            keptTab -> packages.filter { it.id in kept }
            tab == 0 -> packages
            else -> packages.filter { it.category == categories.getOrNull(tab) }
        }
    }
    // the frames either side of the cut, once they are made
    @Suppress("UNUSED_VARIABLE") val thumbs = Thumbs.version.intValue
    val fromBitmap = before?.let { cutFrame(it, end = true) }
    val toBitmap = after?.let { cutFrame(it, end = false) }
    val from = remember(fromBitmap) { fromBitmap?.asImageBitmap() }
    val to = remember(toBitmap) { toBitmap?.asImageBitmap() }
    fun applyTo(id: String?, d: Float, all: Boolean) {
        val value: Any = if (id == null) JSONObject.NULL else JSONObject().put("id", id).put("duration", d.toDouble())
        val targets = if (all) main?.clips?.drop(1)?.map { it.id } ?: return else listOf(clipId)
        val batch = JSONArray()
        targets.forEach { batch.put(JSONObject().put("op", "updateClip").put("clipId", it).put("patch", JSONObject().put("transitionIn", value))) }
        vm.edit { applyBatch(batch.toString()) }
    }
    PanelFrame("Transitions", vm, tall = !browsing, towering = browsing, titleOnTop = true, header = {
        SearchField(query, { query = it }, "Search transitions")
    }) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.padding(start = 10.dp).size(36.dp).clickable { keptTab = true; query = "" }, contentAlignment = Alignment.Center) {
                Glyph(LucideIcons.Bookmark, if (keptTab && query.isBlank()) Palette.Text else Palette.TextSecondary, size = 19.dp, description = "Favorites")
            }
            Box(Modifier.weight(1f)) {
                Tabs(categories, if (query.isBlank() && !keptTab) tab else -1) {
                    tab = it
                    keptTab = false
                    query = ""
                }
            }
        }
        Box(Modifier.align(Alignment.CenterHorizontally).padding(top = 2.dp).size(24.dp, 3.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFF4A4A4A)))
        Box(Modifier.weight(1f).fillMaxWidth()) {
            val none = if (query.isBlank() && !keptTab) 1 else 0
            if (keptTab && query.isBlank() && shown.isEmpty()) {
                Text("Press and hold one to keep it here", style = Type.Small, modifier = Modifier.align(Alignment.Center))
            }
            ChoiceGrid(shown.size + none, Modifier.fillMaxSize()) { i ->
                if (i < none) {
                    GridTile("None", chosen == null, onClick = { chosen = null; applyTo(null, duration, false) }) {
                        Glyph(LucideIcons.CircleSlash, Palette.TextSecondary, size = 26.dp)
                    }
                } else {
                    val p = shown[i - none]
                    GridTile(
                        p.name,
                        chosen == p.id,
                        onClick = {
                            chosen = p.id
                            browsing = false
                            applyTo(p.id, duration, false)
                        },
                        onLongClick = { vm.message = if (Favorites.toggle(context, "transition", p.id)) "Added to favorites" else "Removed from favorites" },
                    ) {
                        TransitionGlyph(p.id, playing = true, from = from, to = to, modifier = Modifier.fillMaxSize())
                        if (p.id in kept) {
                            Box(Modifier.align(Alignment.TopEnd).padding(4.dp).size(18.dp).clip(CircleShape).background(Color(0x99000000)), contentAlignment = Alignment.Center) {
                                Glyph(LucideIcons.Bookmark, Color.White, size = 11.dp)
                            }
                        }
                    }
                }
            }
            if (chosen != null) {
                Row(
                    Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xF2333333))
                        .clickable {
                            applyTo(chosen, duration, true)
                            vm.message = "Applied to all"
                        }
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Glyph(LucideIcons.Layers, Palette.Text, size = 16.dp)
                    Spacer(Modifier.width(6.dp))
                    Text(tr("Apply to all"), style = Type.Body.copy(color = Palette.Text))
                }
            }
        }
        if (chosen != null) {
            Row(
                Modifier.fillMaxWidth().background(Color(0xFF2C2C2C)).padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("0.1s", style = Type.Small.copy(color = Palette.TextSecondary))
                CapSlider(duration, 0.1f..longest, { "%.1fs".format(it) }, { duration = it }, { applyTo(chosen, duration, false) }, Modifier.weight(1f).padding(horizontal = 12.dp))
                Text("%.1fs".format(longest), style = Type.Small.copy(color = Palette.TextSecondary))
            }
        }
    }
}

/** A search field for a panel's bar: a rounded box with a magnifier, and a cross to clear it. */
@Composable
internal fun SearchField(value: String, onChange: (String) -> Unit, hint: String, autoFocus: Boolean = false) {
    val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    // a box opened from a magnifier takes the keyboard at once
    val focus = remember { androidx.compose.ui.focus.FocusRequester() }
    if (autoFocus) LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    Row(
        Modifier.padding(start = 12.dp, end = 4.dp).fillMaxWidth().height(44.dp).clip(RoundedCornerShape(8.dp))
            .background(Palette.CardPressed).padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Glyph(LucideIcons.Search, Palette.TextSecondary, size = 16.dp)
        Spacer(Modifier.width(8.dp))
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) Text(tr(hint), style = Type.Body.copy(color = Palette.TextSecondary), maxLines = 1)
            androidx.compose.foundation.text.BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = true,
                textStyle = Type.Body.copy(color = Palette.Text),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(Palette.Accent),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { keyboard?.hide() }),
                modifier = Modifier.fillMaxWidth().then(Modifier.focusRequester(focus)),
            )
        }
        if (value.isNotEmpty()) {
            Box(Modifier.size(28.dp).clickable { onChange("") }, contentAlignment = Alignment.Center) {
                Glyph(LucideIcons.X, Palette.TextSecondary, size = 16.dp)
            }
        }
    }
}

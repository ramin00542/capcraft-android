package io.github.artcraftandroid.capcraft.ui.home

import androidx.compose.material3.minimumInteractiveComponentSize

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.artcraftandroid.capcraft.core.ProjectSummary
import io.github.artcraftandroid.capcraft.core.createProject
import io.github.artcraftandroid.capcraft.core.deleteProject
import io.github.artcraftandroid.capcraft.core.listTrash
import io.github.artcraftandroid.capcraft.core.restoreProject
import io.github.artcraftandroid.capcraft.core.trashProject
import io.github.artcraftandroid.capcraft.core.duplicateProject
import io.github.artcraftandroid.capcraft.core.listProjects
import io.github.artcraftandroid.capcraft.core.renameProject
import io.github.artcraftandroid.capcraft.engine.ProjectBundle
import io.github.artcraftandroid.capcraft.engine.Threads
import io.github.artcraftandroid.capcraft.engine.clock
import io.github.artcraftandroid.capcraft.engine.userMessage
import io.github.artcraftandroid.capcraft.ui.Glyph
import io.github.artcraftandroid.capcraft.ui.LucideIcons
import io.github.artcraftandroid.capcraft.ui.MaterialIcons
import io.github.artcraftandroid.capcraft.ui.Palette
import io.github.artcraftandroid.capcraft.ui.Type
import io.github.artcraftandroid.capcraft.ui.UiFont
import io.github.artcraftandroid.capcraft.ui.i18n.AppLanguage
import io.github.artcraftandroid.capcraft.ui.i18n.LanguagePack
import io.github.artcraftandroid.capcraft.ui.i18n.LocalLanguagePack
import io.github.artcraftandroid.capcraft.ui.i18n.tr
import io.github.artcraftandroid.capcraft.ui.i18n.trf
import io.github.artcraftandroid.capcraft.ui.common.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** A new project's title: the date and a count for the day, as phone editors name new drafts ("1016-02"). */
internal fun newProjectName(existing: List<ProjectSummary>): String {
    val day = SimpleDateFormat("MMdd", Locale.US).format(Date())
    val used = existing.mapNotNull { Regex("^$day-(\\d+)$").find(it.name)?.groupValues?.get(1)?.toIntOrNull() }
    return "%s-%02d".format(Locale.US, day, (used.maxOrNull() ?: 0) + 1)
}

/** A home shortcut: the tool that opens on the media picked for it. */
internal class Shortcut(val id: String, val label: String, val icon: ImageVector, val videoOnly: Boolean = true, val tint: Color = Color(0xFF27B9D9))

/**
 * The home tools, in the order the reference lists the ones that work on the phone alone. Shoot and
 * record hands over to the phone's camera; Audio tools opens a list of its own.
 */
internal val SHORTCUTS = listOf(
    Shortcut("autocut", "AutoCut", LucideIcons.Clapperboard, videoOnly = false, tint = Color(0xFF7E61EE)),
    Shortcut("retouch", "Retouch", LucideIcons.Smile, videoOnly = false, tint = Color(0xFFE36BBF)),
    Shortcut("phototools", "Photo tools", LucideIcons.Image, videoOnly = false, tint = Color(0xFF27B9D9)),
    Shortcut("camera", "Shoot and record", LucideIcons.Camera, tint = Color(0xFF2FBF71)),
    Shortcut("enhance", "Auto enhance", LucideIcons.WandSparkles, videoOnly = false, tint = Color(0xFFF2A93B)),
    Shortcut("cover", "Cover maker", LucideIcons.ImagePlay, tint = Color(0xFF5C9CF0)),
    Shortcut("captions", "Auto captions", LucideIcons.Captions, tint = Color(0xFFE67300)),
    Shortcut("removebg", "Remove background", LucideIcons.UserRoundX, videoOnly = false, tint = Color(0xFF00B2C2)),
    Shortcut("speed", "Adjust speed", LucideIcons.Gauge, tint = Color(0xFFDA3B3B)),
    Shortcut("audiotools", "Audio tools", LucideIcons.AudioLines, tint = Color(0xFF8B7CF2)),
)

/** A Persian starter project: pick media and the editor builds the first cut. */
internal class StarterTemplate(val id: String, val label: String, val tint: Color)
internal val STARTERS = listOf(
    StarterTemplate("reels", "Persian Reels", Color(0xFFE36BBF)),
    StarterTemplate("family", "Family memories", Color(0xFF2FBF71)),
    StarterTemplate("shop", "Shop video", Color(0xFFF2A93B)),
)

/** Photo tools' list: each a tool, with what it does in a line. */
internal val PHOTO_TOOLS = listOf(
    Triple("collage", "Collage", "Lay two to nine photos or videos out together."),
    Triple("lighting", "Smart lighting", "Brighten a dark photo in one tap."),
    Triple("framecapture", "Frame capture", "Keep a still from a video as a photo."),
)

/** Audio tools' list: each a tool the picked video opens on, with what it does in a line. */
internal val AUDIO_TOOLS = listOf(
    Triple("record", "Record", "Speak over a video as it plays."),
    Triple("noise", "Reduce noise", "Quiet the hiss and hum behind a voice."),
    Triple("enhancevoice", "Enhance voice", "Make a voice clearer and closer."),
    Triple("extract", "Extract audio", "Take a video's sound out as a clip of its own."),
)

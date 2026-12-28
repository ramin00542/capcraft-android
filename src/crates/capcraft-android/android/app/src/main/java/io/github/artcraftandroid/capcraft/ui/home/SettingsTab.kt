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

/** The app's settings: one tall row a setting, its value or a chevron at the right. */
@Composable
internal fun SettingsTab(
    onLanguage: () -> Unit,
    onLicences: () -> Unit,
    onAbout: () -> Unit,
    onCleared: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val version = remember { appVersion(context) }
    val activePack = LocalLanguagePack.current
    val langValue = if (AppLanguage.selectedId == AppLanguage.SYSTEM_ID) {
        trf("System default (%s)", activePack.nativeName)
    } else {
        activePack.nativeName
    }
    var cache by remember { mutableStateOf<Long?>(null) }
    var proxies by remember { mutableStateOf<Long?>(null) }
    var clearing by remember { mutableStateOf(false) }
    var clearingProxies by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        cache = withContext(Threads.commands) { cacheSize(context) }
        proxies = withContext(Threads.commands) { proxySize(context) }
    }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Settings"), style = ink(22f, FontWeight.Bold))
        }
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
            SettingSection(tr("General"))
            SettingRow(tr("Language"), langValue, showChevron = true, onClick = onLanguage)
            var previewQuality by remember { mutableStateOf(io.github.artcraftandroid.capcraft.ui.PreviewQuality.selected(context)) }
            var themeMode by remember { mutableStateOf(io.github.artcraftandroid.capcraft.ui.AppTheme.mode) }
            SettingRow(
                tr("Appearance"),
                tr(when (themeMode) { "light" -> "Light theme"; "dark" -> "Dark theme"; else -> "System theme" }),
                showChevron = true,
            ) { themeMode = io.github.artcraftandroid.capcraft.ui.AppTheme.next(context) }
            SettingRow(tr("Preview quality"), if (previewQuality == "auto") tr("Auto") else previewQuality + "p", showChevron = true) {
                previewQuality = io.github.artcraftandroid.capcraft.ui.PreviewQuality.next(context)
            }
            SettingSection(tr("Storage"))
            SettingRow(tr("Preview proxies"), proxies?.let(::size) ?: "") { clearingProxies = true }
            SettingRow(tr("Clear cache"), cache?.let(::size) ?: "") { clearing = true }
            SettingSection(tr("About"))
            SettingRow(tr("Licences"), null, onClick = onLicences)
            SettingRow(tr("About CapCraft"), null, onClick = onAbout)
            SettingRow(tr("Version"), version, onClick = null)
        }
    }
    if (clearingProxies) {
        HomeConfirm(
            text = tr("Clear preview proxies? Playback may lag until they are made again; projects are kept."),
            confirm = tr("Clear"),
            onDismiss = { clearingProxies = false },
        ) {
            clearingProxies = false
            scope.launch {
                val freed = withContext(Threads.commands) { clearProxies(context) }
                proxies = withContext(Threads.commands) { proxySize(context) }
                cache = withContext(Threads.commands) { cacheSize(context) }
                onCleared(AppLanguage.translate("Cleared %s", size(freed)))
            }
        }
    }
    if (clearing) {
        HomeConfirm(
            text = tr("Clear the cache? Previews and waveforms are made again when needed; projects are kept."),
            confirm = tr("Clear"),
            onDismiss = { clearing = false },
        ) {
            clearing = false
            scope.launch {
                val freed = withContext(Threads.commands) { clearCaches(context) }
                cache = withContext(Threads.commands) { cacheSize(context) }
                onCleared(AppLanguage.translate("Cleared %s", size(freed)))
            }
        }
    }
}

internal fun appVersion(context: android.content.Context): String =
    runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: ""

/** A settings section heading. */
@Composable
internal fun SettingSection(title: String) {
    Text(
        title,
        style = ink(13f, FontWeight.Bold, color = Home.Muted),
        modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 4.dp),
    )
}

/** One settings row: the label, then a value or (when it opens something) a chevron. */
@Composable
internal fun SettingRow(
    label: String,
    value: String?,
    showChevron: Boolean = false,
    onClick: (() -> Unit)?,
) {
    Column(Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)) {
        Row(Modifier.fillMaxWidth().height(60.dp).padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = ink(16f), modifier = Modifier.weight(1f))
            if (!value.isNullOrEmpty()) Text(value, style = ink(15f, color = Home.Muted))
            if (onClick != null && (value == null || showChevron)) {
                if (!value.isNullOrEmpty()) Spacer(Modifier.width(4.dp))
                Glyph(LucideIcons.ChevronRight, Home.Muted, size = 20.dp)
            }
        }
        Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(1.dp).background(Home.Hairline))
    }
}

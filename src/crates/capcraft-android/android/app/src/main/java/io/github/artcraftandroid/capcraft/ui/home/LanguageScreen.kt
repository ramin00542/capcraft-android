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

/**
 * Language picker and modular custom JSON language pack manager (#2, #14, #22).
 * Supports System default, built-in packs (`en`, `ja`, `ar` with RTL), importing custom `.json`
 * community packs into `filesDir/lang-packs/`, exporting the English `.json` template, and removing
 * custom packs.
 */
@Composable
internal fun LanguageScreen(onBack: () -> Unit, onNotice: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    AppLanguage.ensureLoaded(context)
    val selectedId = AppLanguage.selectedId
    val builtIns = AppLanguage.builtInPacks
    val customs = AppLanguage.customPacks
    val systemResolved = AppLanguage.resolveActive(AppLanguage.SYSTEM_ID, builtIns, customs)
    var removing by remember { mutableStateOf<LanguagePack?>(null) }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = withContext(Threads.commands) {
                runCatching {
                    val raw = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                        ?: error("Empty file")
                    AppLanguage.importPack(context, raw, uri.lastPathSegment).getOrThrow()
                }
            }
            result.onSuccess { pack ->
                onNotice(AppLanguage.translate("Imported %s (%d strings)", pack.nativeName, pack.strings.size))
            }.onFailure { err ->
                onNotice(AppLanguage.translate("Could not read language pack: %s", err.message ?: "invalid JSON"))
            }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val saved = withContext(Threads.commands) {
                runCatching {
                    val template = AppLanguage.templateJson(context)
                    context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { it.write(template) }
                        ?: error("Cannot write destination")
                }.isSuccess
            }
            if (saved) onNotice(AppLanguage.translate("Template saved")) else onNotice(AppLanguage.translate("Could not save the template"))
        }
    }

    Page(tr("Language"), onBack) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
            LanguageChoiceRow(
                title = tr("System default"),
                subtitle = systemResolved.nativeName,
                selected = selectedId == AppLanguage.SYSTEM_ID,
                onSelect = { AppLanguage.select(context, AppLanguage.SYSTEM_ID) },
            )
            SectionTitle(tr("Built-in languages"))
            builtIns.forEach { pack ->
                LanguageChoiceRow(
                    title = pack.nativeName,
                    subtitle = if (pack.nativeName != pack.name) "${pack.name} (${pack.code})" else pack.code,
                    selected = selectedId == pack.id,
                    onSelect = { AppLanguage.select(context, pack.id) },
                )
            }
            SectionTitle(tr("Custom language packs"))
            if (customs.isEmpty()) {
                Text(
                    tr("No custom language packs installed."),
                    style = ink(13f, color = Home.Muted),
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                )
            } else {
                customs.forEach { pack ->
                    LanguageChoiceRow(
                        title = pack.nativeName,
                        subtitle = "${pack.name} (${pack.code}) · ${pack.strings.size}",
                        selected = selectedId == pack.id,
                        onSelect = { AppLanguage.select(context, pack.id) },
                        onRemove = { removing = pack },
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            LanguageActionRow(LucideIcons.Upload, tr("Import language pack (.json)")) {
                importLauncher.launch(arrayOf("application/json", "text/*", "*/*"))
            }
            LanguageActionRow(LucideIcons.Download, tr("Export template (.json)")) {
                exportLauncher.launch("capcraft-lang-template.json")
            }
            removing?.let { pack ->
                HomeConfirm(
                    text = trf("Remove the %s language pack?", pack.nativeName),
                    confirm = tr("Delete"),
                    onDismiss = { removing = null },
                ) {
                    removing = null
                    AppLanguage.removeCustomPack(context, pack)
                    onNotice(AppLanguage.translate("Removed %s", pack.nativeName))
                }
            }
            Text(
                tr("Community translations use plain JSON files. Export the template, translate its strings, and import the file here."),
                style = ink(12.5f, color = Home.Muted),
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            )
        }
    }
}

@Composable
internal fun SectionTitle(title: String) {
    Text(
        title,
        style = ink(12.5f, FontWeight.SemiBold, Home.Muted),
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 6.dp),
    )
}

@Composable
internal fun LanguageChoiceRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onSelect: () -> Unit,
    onRemove: (() -> Unit)? = null,
) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onSelect)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = ink(16f, if (selected) FontWeight.SemiBold else FontWeight.Normal))
                if (subtitle.isNotEmpty()) {
                    Spacer(Modifier.height(2.dp))
                    Text(subtitle, style = ink(13f, color = Home.Muted))
                }
            }
            if (selected) {
                Glyph(LucideIcons.Check, Palette.Accent, size = 20.dp)
            }
            if (onRemove != null) {
                Spacer(Modifier.width(8.dp))
                Box(Modifier.minimumInteractiveComponentSize().size(44.dp).clickable(onClick = onRemove), contentAlignment = Alignment.Center) {
                    Glyph(LucideIcons.Trash2, Home.Muted, size = 18.dp, description = tr("Delete"))
                }
            }
        }
        Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(1.dp).background(Home.Hairline))
    }
}

@Composable
internal fun LanguageActionRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.fillMaxWidth().height(54.dp).padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            Glyph(icon, Palette.Accent, size = 20.dp)
            Spacer(Modifier.width(12.dp))
            Text(label, style = ink(15f, FontWeight.Medium, Palette.Accent))
        }
        Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(1.dp).background(Home.Hairline))
    }
}

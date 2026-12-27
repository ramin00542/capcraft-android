package io.github.artcraftandroid.capcraft.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import io.github.artcraftandroid.capcraft.ui.i18n.AppLanguage
import io.github.artcraftandroid.capcraft.ui.i18n.LocalLanguagePack

/** CapCraft's palette: a black editor with one cyan accent. */
object Palette {
    val Black = Color(0xFF000000)
    /** The editor's chrome: top bar, timeline and dock. */
    val Chrome = Color(0xFF0D0D0D)
    /** Panels and sheets over the editor. */
    val Panel = Color(0xFF1A1A1A)
    /** Cards and raised rows. */
    val Card = Color(0xFF242424)
    val CardPressed = Color(0xFF2E2E2E)
    val Divider = Color(0xFF2A2A2A)
    val Accent = Color(0xFF00CAE0)
    /** Words on the accent: the Export button's dark ink. */
    val OnAccent = Color(0xFF1E2129)
    /** The editor's top part: top bar, preview surround and play bar. */
    val EditorTop = Color(0xFF141414)
    /** The timeline and the bottom bar under it. */
    val Timeline = Color(0xFF1C1C1C)
    /** The bottom bar while a clip is selected, and the panels. */
    val DockSelected = Color(0xFF262626)
    /** The back button of a bottom bar level. */
    val DockBack = Color(0xFF3C3C3C)
    /** Labels and icons in the bottom bar. */
    val DockText = Color(0xFFD4D4D4)
    /** The resolution chip in the top bar. */
    val Chip = Color(0xFF292A2C)
    /** The "add audio" / "add text" rows and their tiles. */
    val HintRow = Color(0xFF262626)
    /** Was 6B6B70 (2.86:1 on HintRow, under the 3:1 non-text floor); 8C8C8C is AA-safe. */
    val HintIcon = Color(0xFF8C8C8C)
    val Text = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFFA3A3A3)
    /** Was 6B6B6B, which fails AA text contrast on every chrome surface. */
    val TextTertiary = Color(0xFF8C8C8C)
    /** Was 4D4D4D (barely perceptible); still clearly subordinate to DockText. */
    val Disabled = Color(0xFF6B6B6B)
    /** Timeline clip colours by row. */
    val TextClip = Color(0xFFE67300)
    /** Captions, a lighter amber than titles. */
    val CaptionClip = Color(0xFFDA9208)
    val EffectClip = Color(0xFF7E61EE)
    val FilterClip = Color(0xFFE36BBF)
    val StickerClip = Color(0xFFDCB108)
    val AudioClip = Color(0xFF14424A)
    /** Beat marks on sound clips. */
    val Beat = Color(0xFFFFD60A)
    val AudioWave = Color(0xFF2FD4E8)
    val OverlayClip = Color(0xFF2B2B2B)
    val Danger = Color(0xFFFF4D4F)
}

/**
 * Vazirmatn (SIL OFL 1.1, see licences/LICENSE-Vazirmatn.txt): the Persian/Arabic UI face.
 * The system font renders Persian poorly and inconsistently across phones; bundling one
 * proper face makes the flagship RTL UI look the same everywhere. Latin UI keeps the
 * system font, so English/Japanese metrics do not change.
 */
/**
 * The variable font ships base64-encoded in assets (decoded once into filesDir):
 * the fork's contribution tooling cannot push binary files, and one variable file
 * (241 KB, weights 100-900) is smaller than four static instances anyway.
 * Source: vazirmatn v33.003 release, Vazirmatn[wght].ttf,
 * sha256 696249a2c74b39ffdef55de4df2809c5b639d3ff80d618d8160a095d2fd49dca.
 */
@OptIn(ExperimentalTextApi::class)
private fun loadVazirmatn(context: android.content.Context): FontFamily? = runCatching {
    val file = java.io.File(context.filesDir, "fonts/vazirmatn-variable.ttf")
    if (file.length() != 241328L) {
        file.parentFile?.mkdirs()
        val encoded = context.assets.open("fonts/vazirmatn-variable.ttf.b64")
            .bufferedReader().use { it.readText() }
        file.writeBytes(android.util.Base64.decode(encoded, android.util.Base64.DEFAULT))
    }
    FontFamily(
        listOf(400, 500, 600, 700).map { weight ->
            Font(
                file = file,
                weight = FontWeight(weight),
                style = FontStyle.Normal,
                variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
            )
        },
    )
}.getOrNull()

private var vazirmatnCache: FontFamily? = null
private var vazirmatnTried = false

private fun vazirmatn(context: android.content.Context): FontFamily? {
    if (!vazirmatnTried) {
        vazirmatnTried = true
        vazirmatnCache = loadVazirmatn(context)
    }
    return vazirmatnCache
}

/** The active UI font, set by [CapCraftTheme] from the language pack. Null = system font. */
object UiFont {
    var family by mutableStateOf<FontFamily?>(null)
        internal set
}

object Type {
    val Title get() = TextStyle(color = Palette.Text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, fontFamily = UiFont.family)
    val Body get() = TextStyle(color = Palette.Text, fontSize = 14.sp, fontFamily = UiFont.family)
    val BodyStrong get() = TextStyle(color = Palette.Text, fontSize = 14.sp, fontWeight = FontWeight.Medium, fontFamily = UiFont.family)
    val Small get() = TextStyle(color = Palette.TextSecondary, fontSize = 12.sp, fontFamily = UiFont.family)
    val Tiny get() = TextStyle(color = Palette.TextSecondary, fontSize = 11.sp, fontFamily = UiFont.family)
    val DockLabel get() = TextStyle(color = Palette.Text, fontSize = 11.sp, fontFamily = UiFont.family)
}

/** Material defaults (bare Text, dialogs, buttons) in the same face as [Type]. */
private fun typographyWith(family: FontFamily?): Typography {
    val base = Typography()
    if (family == null) return base
    return Typography(
        displayLarge = base.displayLarge.copy(fontFamily = family),
        displayMedium = base.displayMedium.copy(fontFamily = family),
        displaySmall = base.displaySmall.copy(fontFamily = family),
        headlineLarge = base.headlineLarge.copy(fontFamily = family),
        headlineMedium = base.headlineMedium.copy(fontFamily = family),
        headlineSmall = base.headlineSmall.copy(fontFamily = family),
        titleLarge = base.titleLarge.copy(fontFamily = family),
        titleMedium = base.titleMedium.copy(fontFamily = family),
        titleSmall = base.titleSmall.copy(fontFamily = family),
        bodyLarge = base.bodyLarge.copy(fontFamily = family),
        bodyMedium = base.bodyMedium.copy(fontFamily = family),
        bodySmall = base.bodySmall.copy(fontFamily = family),
        labelLarge = base.labelLarge.copy(fontFamily = family),
        labelMedium = base.labelMedium.copy(fontFamily = family),
        labelSmall = base.labelSmall.copy(fontFamily = family),
    )
}

@Composable
fun CapCraftTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    AppLanguage.ensureLoaded(context)
    val pack = AppLanguage.resolveActive(
        id = AppLanguage.selectedId,
        builtIns = AppLanguage.builtInPacks,
        customs = AppLanguage.customPacks,
    )
    val direction = if (pack.rtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    val arabicScript = pack.code.substringBefore('-').lowercase() in
        setOf("fa", "ar", "ur", "ps", "sd", "ug")
    val uiFont = if (arabicScript) vazirmatn(context) else null
    UiFont.family = uiFont
    CompositionLocalProvider(
        LocalLanguagePack provides pack,
        LocalLayoutDirection provides direction,
    ) {
        MaterialTheme(
            typography = typographyWith(uiFont),
            colorScheme = darkColorScheme(
                primary = Palette.Accent,
                onPrimary = Palette.OnAccent,
                background = Palette.Black,
                surface = Palette.Panel,
                onSurface = Palette.Text,
                onBackground = Palette.Text,
            ),
            content = content,
        )
    }
}

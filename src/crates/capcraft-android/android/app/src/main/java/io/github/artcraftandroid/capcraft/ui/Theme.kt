package io.github.artcraftandroid.capcraft.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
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

/** CapCraft's palette: dark editor by default, light when the theme says so. */
class PaletteColors(
    val Black: Color, val Chrome: Color, val Panel: Color, val Card: Color,
    val CardPressed: Color, val Divider: Color, val Accent: Color, val OnAccent: Color,
    val EditorTop: Color, val Timeline: Color, val DockSelected: Color, val DockBack: Color,
    val DockText: Color, val Chip: Color, val HintRow: Color, val HintIcon: Color,
    val Text: Color, val TextSecondary: Color, val TextTertiary: Color, val Disabled: Color,
)
private val DarkPalette = PaletteColors(
    Black = Color(0xFF000000), Chrome = Color(0xFF0D0D0D), Panel = Color(0xFF1A1A1A),
    Card = Color(0xFF242424), CardPressed = Color(0xFF2E2E2E), Divider = Color(0xFF2A2A2A),
    Accent = Color(0xFF00CAE0), OnAccent = Color(0xFF1E2129), EditorTop = Color(0xFF141414),
    Timeline = Color(0xFF1C1C1C), DockSelected = Color(0xFF262626), DockBack = Color(0xFF3C3C3C),
    DockText = Color(0xFFD4D4D4), Chip = Color(0xFF292A2C), HintRow = Color(0xFF262626),
    HintIcon = Color(0xFF8C8C8C), Text = Color(0xFFFFFFFF), TextSecondary = Color(0xFFA3A3A3),
    TextTertiary = Color(0xFF8C8C8C), Disabled = Color(0xFF6B6B6B),
)
private val LightPalette = PaletteColors(
    Black = Color(0xFFFFFFFF), Chrome = Color(0xFFF2F2F4), Panel = Color(0xFFFFFFFF),
    Card = Color(0xFFF1F1F3), CardPressed = Color(0xFFE4E4E8), Divider = Color(0xFFDDDDE1),
    Accent = Color(0xFF00879A), OnAccent = Color(0xFFFFFFFF), EditorTop = Color(0xFFECECF0),
    Timeline = Color(0xFFF7F7F9), DockSelected = Color(0xFFE8E8EC), DockBack = Color(0xFFD8D8DE),
    DockText = Color(0xFF2A2A30), Chip = Color(0xFFE8E8EC), HintRow = Color(0xFFF1F1F3),
    HintIcon = Color(0xFF5F5F66), Text = Color(0xFF141418), TextSecondary = Color(0xFF55555E),
    TextTertiary = Color(0xFF5F5F66), Disabled = Color(0xFF9A9AA2),
)

object Palette {
    var current by mutableStateOf(DarkPalette)
        internal set
    val Black get() = current.Black
    val Chrome get() = current.Chrome
    val Panel get() = current.Panel
    val Card get() = current.Card
    val CardPressed get() = current.CardPressed
    val Divider get() = current.Divider
    val Accent get() = current.Accent
    val OnAccent get() = current.OnAccent
    val EditorTop get() = current.EditorTop
    val Timeline get() = current.Timeline
    val DockSelected get() = current.DockSelected
    val DockBack get() = current.DockBack
    val DockText get() = current.DockText
    val Chip get() = current.Chip
    val HintRow get() = current.HintRow
    val HintIcon get() = current.HintIcon
    val Text get() = current.Text
    val TextSecondary get() = current.TextSecondary
    val TextTertiary get() = current.TextTertiary
    val Disabled get() = current.Disabled
    /** Timeline clip colours by row (same in both themes). */
    val TextClip = Color(0xFFE67300)
    val CaptionClip = Color(0xFFDA9208)
    val EffectClip = Color(0xFF7E61EE)
    val FilterClip = Color(0xFFE36BBF)
    val StickerClip = Color(0xFFDCB108)
    val AudioClip = Color(0xFF14424A)
    val Beat = Color(0xFFFFD60A)
    val AudioWave = Color(0xFF2FD4E8)
    val OverlayClip = Color(0xFF2B2B2B)
    val Danger = Color(0xFFFF4D4F)
}

/** Appearance: system / light / dark, kept in settings. Default system. */
object AppTheme {
    var mode by mutableStateOf("system")
        private set
    private var loaded = false
    fun ensureLoaded(context: android.content.Context) {
        if (loaded) return
        loaded = true
        mode = context.getSharedPreferences("capcraft-settings", android.content.Context.MODE_PRIVATE)
            .getString("theme-mode", "system") ?: "system"
    }
    fun next(context: android.content.Context): String {
        val options = listOf("system", "light", "dark")
        mode = options[(options.indexOf(mode) + 1) % options.size]
        context.getSharedPreferences("capcraft-settings", android.content.Context.MODE_PRIVATE)
            .edit().putString("theme-mode", mode).apply()
        return mode
    }
    @Composable @ReadOnlyComposable fun dark(): Boolean = when (mode) {
        "light" -> false
        "dark" -> true
        else -> isSystemInDarkTheme()
    }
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
    AppTheme.ensureLoaded(context)
    val dark = AppTheme.dark()
    Palette.current = if (dark) DarkPalette else LightPalette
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
            colorScheme = if (dark) {
                darkColorScheme(
                    primary = Palette.Accent, onPrimary = Palette.OnAccent,
                    background = Palette.Black, surface = Palette.Panel,
                    onSurface = Palette.Text, onBackground = Palette.Text,
                )
            } else {
                lightColorScheme(
                    primary = Palette.Accent, onPrimary = Palette.OnAccent,
                    background = Palette.Black, surface = Palette.Panel,
                    onSurface = Palette.Text, onBackground = Palette.Text,
                )
            },
            content = content,
        )
    }
}

package com.ankursingh.postdocfunding.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import com.ankursingh.postdocfunding.data.ThemeMode

data class AppColorPalette(
    val bgObsidian: Color,
    val bgElevated: Color,
    val bgCard: Color,
    val bgHeader: Color,
    val border: Color,
    val borderBright: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val cyan: Color,
    val cyanDim: Color,
    val emerald: Color,
    val emeraldDim: Color,
    val amber: Color,
    val amberDim: Color,
    val coral: Color,
    val coralDim: Color,
    val violet: Color,
    val violetDim: Color,
    val sky: Color,
    val skyDim: Color,
    val isDark: Boolean,
)

private val DarkPalette = AppColorPalette(
    bgObsidian = Color(0xFF0E1320),
    bgElevated = Color(0xFF151B2C),
    bgCard = Color(0xFF1B2235),
    bgHeader = Color(0xFF232C44),
    border = Color(0xFF2F3B58),
    borderBright = Color(0xFF425072),
    textPrimary = Color(0xFFEEF1F8),
    textSecondary = Color(0xFFB8C3D9),
    textMuted = Color(0xFF98A6C2),
    cyan = Color(0xFF8AD8F5),
    cyanDim = Color(0xFF1A3544),
    emerald = Color(0xFF93E2C5),
    emeraldDim = Color(0xFF17362D),
    amber = Color(0xFFF6DC96),
    amberDim = Color(0xFF38301B),
    coral = Color(0xFFF4A7BA),
    coralDim = Color(0xFF3E222E),
    violet = Color(0xFFC8B8F8),
    violetDim = Color(0xFF2A2444),
    sky = Color(0xFF9EC5FA),
    skyDim = Color(0xFF1B2E4B),
    isDark = true,
)

private val LightPalette = AppColorPalette(
    bgObsidian = Color(0xFFF6F8FC),
    bgElevated = Color(0xFFFFFFFF),
    bgCard = Color(0xFFFBFBFD),
    bgHeader = Color(0xFFECEFF7),
    border = Color(0xFFD8DFEC),
    borderBright = Color(0xFFB3BFD4),
    textPrimary = Color(0xFF1C2538),
    textSecondary = Color(0xFF3E4A63),
    textMuted = Color(0xFF52607A),
    cyan = Color(0xFF2B82A8),
    cyanDim = Color(0xFFE3F4FB),
    emerald = Color(0xFF2A8F6B),
    emeraldDim = Color(0xFFE1F6EE),
    amber = Color(0xFFA87A1E),
    amberDim = Color(0xFFFCF4DD),
    coral = Color(0xFFB84D6B),
    coralDim = Color(0xFFFCE8EE),
    violet = Color(0xFF6A50B5),
    violetDim = Color(0xFFF0ECFC),
    sky = Color(0xFF3D6EC2),
    skyDim = Color(0xFFE6EEFC),
    isDark = false,
)

val LocalAppPalette = compositionLocalOf { DarkPalette }

/** Backwards-compatible dynamic accessor that resolves to active Dark or Light palette! */
object ScientificColors {
    var active: AppColorPalette = DarkPalette

    val BgObsidian: Color get() = active.bgObsidian
    val BgElevated: Color get() = active.bgElevated
    val BgCard: Color get() = active.bgCard
    val BgHeader: Color get() = active.bgHeader
    val Border: Color get() = active.border
    val BorderBright: Color get() = active.borderBright
    val TextPrimary: Color get() = active.textPrimary
    val TextSecondary: Color get() = active.textSecondary
    val TextMuted: Color get() = active.textMuted
    val Cyan: Color get() = active.cyan
    val CyanDim: Color get() = active.cyanDim
    val Emerald: Color get() = active.emerald
    val EmeraldDim: Color get() = active.emeraldDim
    val Amber: Color get() = active.amber
    val AmberDim: Color get() = active.amberDim
    val Coral: Color get() = active.coral
    val CoralDim: Color get() = active.coralDim
    val Violet: Color get() = active.violet
    val VioletDim: Color get() = active.violetDim
    val Sky: Color get() = active.sky
    val SkyDim: Color get() = active.skyDim
}

@Composable
fun GlobalPostdocFundingTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    fontScale: Float = 1.0f,
    isRtl: Boolean = false,
    content: @Composable () -> Unit,
) {
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val palette = if (useDark) DarkPalette else LightPalette
    ScientificColors.active = palette

    val scheme = if (useDark) {
        darkColorScheme(
            primary = palette.cyan,
            onPrimary = Color(0xFF062029),
            primaryContainer = palette.cyanDim,
            secondary = palette.emerald,
            tertiary = palette.violet,
            background = palette.bgObsidian,
            onBackground = palette.textPrimary,
            surface = palette.bgElevated,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.bgCard,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.border,
            error = palette.coral,
        )
    } else {
        lightColorScheme(
            primary = palette.cyan,
            onPrimary = Color.White,
            primaryContainer = palette.cyanDim,
            secondary = palette.emerald,
            tertiary = palette.violet,
            background = palette.bgObsidian,
            onBackground = palette.textPrimary,
            surface = palette.bgElevated,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.bgCard,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.border,
            error = palette.coral,
        )
    }

    val typo = Typography(
        headlineSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 26.sp, color = palette.textPrimary),
        titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp, color = palette.textPrimary),
        bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp, color = palette.textPrimary),
        bodySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 11.sp, lineHeight = 15.sp, color = palette.textSecondary),
        labelSmall = TextStyle(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Medium, fontSize = 10.sp, lineHeight = 13.sp),
    )

    val curDensity = LocalDensity.current
    val scaledDensity = Density(density = curDensity.density, fontScale = (curDensity.fontScale * fontScale).coerceIn(0.875f, 2.0f))
    val layoutDir = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalAppPalette provides palette,
        LocalDensity provides scaledDensity,
        LocalLayoutDirection provides layoutDir,
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = typo,
            content = content,
        )
    }
}

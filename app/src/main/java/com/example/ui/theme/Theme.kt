package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.util.AppLanguage
import com.example.util.LocalAppLanguage
import com.example.util.LocalAppStrings
import com.example.util.stringsForLanguage

val LocalSemanticColors = staticCompositionLocalOf {
    buildSemanticColors(isDark = true)
}

val LocalIsDarkTheme = staticCompositionLocalOf { true }
val LocalIsAmoledTheme = staticCompositionLocalOf { false }
val LocalAccentPalette = staticCompositionLocalOf { AccentPalette.OCEAN }

private val OgExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

private data class PaletteTokens(
    val darkPrimary: Color,
    val darkOnPrimary: Color,
    val darkPrimaryContainer: Color,
    val darkOnPrimaryContainer: Color,
    val darkSecondary: Color,
    val darkOnSecondary: Color,
    val darkSecondaryContainer: Color,
    val darkOnSecondaryContainer: Color,
    val darkTertiary: Color,
    val lightPrimary: Color,
    val lightOnPrimary: Color,
    val lightPrimaryContainer: Color,
    val lightOnPrimaryContainer: Color,
    val lightSecondary: Color,
    val lightOnSecondary: Color,
    val lightSecondaryContainer: Color,
    val lightOnSecondaryContainer: Color,
    val lightTertiary: Color,
)

private fun tokensForPalette(palette: AccentPalette): PaletteTokens = when (palette) {
    AccentPalette.OCEAN -> PaletteTokens(
        darkPrimary = Color(0xFF5CC8FF),
        darkOnPrimary = Color(0xFF00273B),
        darkPrimaryContainer = Color(0xFF0E3D59),
        darkOnPrimaryContainer = Color(0xFFD4F1FF),
        darkSecondary = Color(0xFF2DD4BF),
        darkOnSecondary = Color(0xFF00332C),
        darkSecondaryContainer = Color(0xFF0B3E37),
        darkOnSecondaryContainer = Color(0xFFBDFCF2),
        darkTertiary = Color(0xFF818CF8),
        lightPrimary = Color(0xFF026AA7),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightPrimaryContainer = Color(0xFFD6EEFF),
        lightOnPrimaryContainer = Color(0xFF00243E),
        lightSecondary = Color(0xFF0F766E),
        lightOnSecondary = Color(0xFFFFFFFF),
        lightSecondaryContainer = Color(0xFFCCFBF1),
        lightOnSecondaryContainer = Color(0xFF042F2E),
        lightTertiary = Color(0xFF4F46E5),
    )
    AccentPalette.FOREST -> PaletteTokens(
        darkPrimary = Color(0xFF34D399),
        darkOnPrimary = Color(0xFF00311F),
        darkPrimaryContainer = Color(0xFF0A402B),
        darkOnPrimaryContainer = Color(0xFFBBFCE3),
        darkSecondary = Color(0xFFA3E635),
        darkOnSecondary = Color(0xFF1F3300),
        darkSecondaryContainer = Color(0xFF2C420A),
        darkOnSecondaryContainer = Color(0xFFE7FDBB),
        darkTertiary = Color(0xFF2DD4BF),
        lightPrimary = Color(0xFF0F7B54),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightPrimaryContainer = Color(0xFFD1FAE5),
        lightOnPrimaryContainer = Color(0xFF022C1D),
        lightSecondary = Color(0xFF4D7C0F),
        lightOnSecondary = Color(0xFFFFFFFF),
        lightSecondaryContainer = Color(0xFFECFCCB),
        lightOnSecondaryContainer = Color(0xFF1A2E05),
        lightTertiary = Color(0xFF0D9488),
    )
    AccentPalette.SUNSET -> PaletteTokens(
        darkPrimary = Color(0xFFFB923C),
        darkOnPrimary = Color(0xFF421A00),
        darkPrimaryContainer = Color(0xFF55260A),
        darkOnPrimaryContainer = Color(0xFFFFE3CC),
        darkSecondary = Color(0xFFF472B6),
        darkOnSecondary = Color(0xFF4A082A),
        darkSecondaryContainer = Color(0xFF571739),
        darkOnSecondaryContainer = Color(0xFFFFD9EC),
        darkTertiary = Color(0xFFFBBF24),
        lightPrimary = Color(0xFFC2410C),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightPrimaryContainer = Color(0xFFFFEDD5),
        lightOnPrimaryContainer = Color(0xFF431407),
        lightSecondary = Color(0xFFBE185D),
        lightOnSecondary = Color(0xFFFFFFFF),
        lightSecondaryContainer = Color(0xFFFCE7F3),
        lightOnSecondaryContainer = Color(0xFF500724),
        lightTertiary = Color(0xFFD97706),
    )
    AccentPalette.LAVENDER -> PaletteTokens(
        darkPrimary = Color(0xFFA78BFA),
        darkOnPrimary = Color(0xFF241059),
        darkPrimaryContainer = Color(0xFF33206A),
        darkOnPrimaryContainer = Color(0xFFEAE2FF),
        darkSecondary = Color(0xFFF472B6),
        darkOnSecondary = Color(0xFF480929),
        darkSecondaryContainer = Color(0xFF521736),
        darkOnSecondaryContainer = Color(0xFFFFDBE9),
        darkTertiary = Color(0xFF60A5FA),
        lightPrimary = Color(0xFF6D28D9),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightPrimaryContainer = Color(0xFFEDE9FE),
        lightOnPrimaryContainer = Color(0xFF2E1065),
        lightSecondary = Color(0xFFDB2777),
        lightOnSecondary = Color(0xFFFFFFFF),
        lightSecondaryContainer = Color(0xFFFCE7F3),
        lightOnSecondaryContainer = Color(0xFF500724),
        lightTertiary = Color(0xFF2563EB),
    )
    AccentPalette.HOLIDAY -> PaletteTokens(
        darkPrimary = Color(0xFFF87171),
        darkOnPrimary = Color(0xFF470808),
        darkPrimaryContainer = Color(0xFF5A161A),
        darkOnPrimaryContainer = Color(0xFFFFDCDC),
        darkSecondary = Color(0xFF34D399),
        darkOnSecondary = Color(0xFF003320),
        darkSecondaryContainer = Color(0xFF0B3F2C),
        darkOnSecondaryContainer = Color(0xFFC4FBE5),
        darkTertiary = Color(0xFFFBBF24),
        lightPrimary = Color(0xFFB91C1C),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightPrimaryContainer = Color(0xFFFEE2E2),
        lightOnPrimaryContainer = Color(0xFF450A0A),
        lightSecondary = Color(0xFF047857),
        lightOnSecondary = Color(0xFFFFFFFF),
        lightSecondaryContainer = Color(0xFFD1FAE5),
        lightOnSecondaryContainer = Color(0xFF064E3B),
        lightTertiary = Color(0xFFD97706),
    )
}

private fun buildColorScheme(
    isDark: Boolean,
    isAmoled: Boolean,
    palette: AccentPalette,
): ColorScheme {
    val t = tokensForPalette(palette)
    if (!isDark) {
        return lightColorScheme(
            primary = t.lightPrimary,
            onPrimary = t.lightOnPrimary,
            primaryContainer = t.lightPrimaryContainer,
            onPrimaryContainer = t.lightOnPrimaryContainer,
            secondary = t.lightSecondary,
            onSecondary = t.lightOnSecondary,
            secondaryContainer = t.lightSecondaryContainer,
            onSecondaryContainer = t.lightOnSecondaryContainer,
            tertiary = t.lightTertiary,
            onTertiary = Color.White,
            tertiaryContainer = Color(0xFFE0E7FF),
            onTertiaryContainer = Color(0xFF1E1B4B),
            background = Color(0xFFF6F8FC),
            onBackground = Color(0xFF0F172A),
            surface = Color(0xFFF6F8FC),
            onSurface = Color(0xFF0F172A),
            surfaceVariant = Color(0xFFE2E8F0),
            onSurfaceVariant = Color(0xFF475569),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFFFFFFF),
            surfaceContainer = Color(0xFFEEF2F8),
            surfaceContainerHigh = Color(0xFFE4EBF5),
            surfaceContainerHighest = Color(0xFFD9E2EF),
            outline = Color(0xFF7B8BA5),
            outlineVariant = Color(0xFFCFD8E6),
            error = Color(0xFFDC2626),
            onError = Color.White,
            errorContainer = Color(0xFFFEE2E2),
            onErrorContainer = Color(0xFF450A0A),
        )
    }

    val bg = if (isAmoled) Color(0xFF000000) else Color(0xFF0B111E)
    val surfLowest = if (isAmoled) Color(0xFF000000) else Color(0xFF070B14)
    val surfLow = if (isAmoled) Color(0xFF0A0D12) else Color(0xFF121A2B)
    val surf = if (isAmoled) Color(0xFF0F141C) else Color(0xFF162035)
    val surfHigh = if (isAmoled) Color(0xFF161D27) else Color(0xFF1E2B45)
    val surfHighest = if (isAmoled) Color(0xFF1F2836) else Color(0xFF283959)
    val outline = if (isAmoled) Color(0xFF334155) else Color(0xFF3C5076)
    val outlineVar = if (isAmoled) Color(0xFF1E293B) else Color(0xFF263552)

    return darkColorScheme(
        primary = t.darkPrimary,
        onPrimary = t.darkOnPrimary,
        primaryContainer = t.darkPrimaryContainer,
        onPrimaryContainer = t.darkOnPrimaryContainer,
        secondary = t.darkSecondary,
        onSecondary = t.darkOnSecondary,
        secondaryContainer = t.darkSecondaryContainer,
        onSecondaryContainer = t.darkOnSecondaryContainer,
        tertiary = t.darkTertiary,
        onTertiary = Color(0xFF0E1629),
        tertiaryContainer = Color(0xFF1E2949),
        onTertiaryContainer = Color(0xFFE0E7FF),
        background = bg,
        onBackground = Color(0xFFF1F5F9),
        surface = bg,
        onSurface = Color(0xFFF1F5F9),
        surfaceVariant = surfHigh,
        onSurfaceVariant = Color(0xFFA0B1CE),
        surfaceContainerLowest = surfLowest,
        surfaceContainerLow = surfLow,
        surfaceContainer = surf,
        surfaceContainerHigh = surfHigh,
        surfaceContainerHighest = surfHighest,
        outline = outline,
        outlineVariant = outlineVar,
        error = Color(0xFFF87171),
        onError = Color(0xFF450A0A),
        errorContainer = Color(0xFF4C1419),
        onErrorContainer = Color(0xFFFFD8DC),
    )
}

private fun buildSemanticColors(isDark: Boolean): SemanticColors = if (isDark) {
    SemanticColors(
        allowed = Color(0xFF34D399),
        allowedContainer = Color(0xFF0B3B2B),
        onAllowedContainer = Color(0xFFBBFCE3),
        held = Color(0xFFFB7185),
        heldContainer = Color(0xFF4C1524),
        onHeldContainer = Color(0xFFFFD9E0),
        warning = Color(0xFFFBBF24),
        warningContainer = Color(0xFF452E00),
        onWarningContainer = Color(0xFFFFECC2),
        exception = Color(0xFF38BDF8),
        exceptionContainer = Color(0xFF0A3950),
        onExceptionContainer = Color(0xFFCDEFFF),
        coinGold = Color(0xFFFACC15),
    )
} else {
    SemanticColors(
        allowed = Color(0xFF059669),
        allowedContainer = Color(0xFFD1FAE5),
        onAllowedContainer = Color(0xFF022C22),
        held = Color(0xFFE11D48),
        heldContainer = Color(0xFFFFE4E6),
        onHeldContainer = Color(0xFF4C0519),
        warning = Color(0xFFD97706),
        warningContainer = Color(0xFFFEF3C7),
        onWarningContainer = Color(0xFF451A03),
        exception = Color(0xFF0284C7),
        exceptionContainer = Color(0xFFE0F2FE),
        onExceptionContainer = Color(0xFF082F49),
        coinGold = Color(0xFFCA8A04),
    )
}

@Composable
fun NotiCapTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    accentPalette: AccentPalette = AccentPalette.OCEAN,
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    fontStyle: AppFontStyle = AppFontStyle.DEFAULT,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.AMOLED -> true
    }
    val useAmoled = themeMode == ThemeMode.AMOLED

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !useDark
                isAppearanceLightNavigationBars = !useDark
            }
        }
    }

    val colorScheme = remember(useDark, useAmoled, accentPalette) {
        buildColorScheme(isDark = useDark, isAmoled = useAmoled, palette = accentPalette)
    }
    val semanticColors = remember(useDark) { buildSemanticColors(isDark = useDark) }
    val localizedStrings = remember(appLanguage) { stringsForLanguage(appLanguage) }
    val typography = remember(fontStyle) { buildTypography(fontStyle) }
    val layoutDirection = if (appLanguage == AppLanguage.ARABIC) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalSemanticColors provides semanticColors,
        LocalIsDarkTheme provides useDark,
        LocalIsAmoledTheme provides useAmoled,
        LocalAccentPalette provides accentPalette,
        LocalAppLanguage provides appLanguage,
        LocalAppStrings provides localizedStrings,
        LocalLayoutDirection provides layoutDirection,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = OgExpressiveShapes,
            content = content,
        )
    }
}

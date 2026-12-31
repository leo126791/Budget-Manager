package com.example.debit.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import com.example.debit.data.AppThemeColor

/**
 * Material 3 Expressive Shape Scale:
 * Intentional contrast between crisp micro-badges (6.dp), ergonomic inputs (14.dp),
 * grouped list cards (20.dp), architectural vaults (26.dp), and bottom sheets (32.dp).
 */
val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

/**
 * Centralized Semantic & Surface Depth Tokens so zero screens need hardcoded hex values.
 */
@Immutable
data class DebitExtendedColors(
    val isDark: Boolean,
    val cardSurface: Color,
    val cardElevated: Color,
    val cardSubtle: Color,
    val cardBorder: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val heroCardSubtle: Color,
    val heroCardBorder: Color,
    val heroOnSurface: Color,
    val heroOnSurfaceMuted: Color,
    val heroAccent: Color,
    val income: Color,
    val incomeContainer: Color,
    val expense: Color,
    val expenseContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val transfer: Color,
    val transferContainer: Color,
    val chartPalette: List<Color>
)

val LocalDebitExtendedColors = staticCompositionLocalOf {
    DebitExtendedColors(
        isDark = false,
        cardSurface = Color.White,
        cardElevated = Color(0xFFF3F6F4),
        cardSubtle = Color(0xFFEEF2F0),
        cardBorder = Color(0xFFDDE5E0),
        heroStart = ForestDeep,
        heroEnd = Color(0xFF145338),
        heroCardSubtle = Color(0xFF1B5E41),
        heroCardBorder = Color(0xFF2B7A57),
        heroOnSurface = Color.White,
        heroOnSurfaceMuted = Color(0xFFC6EBD5),
        heroAccent = Color(0xFF6EE7B7),
        income = IncomeLight,
        incomeContainer = IncomeContainerLight,
        expense = ExpenseLight,
        expenseContainer = ExpenseContainerLight,
        warning = WarningLight,
        warningContainer = WarningContainerLight,
        transfer = TransferLight,
        transferContainer = TransferContainerLight,
        chartPalette = LedgerChartPaletteLight
    )
}

object DebitDesign {
    val colors: DebitExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalDebitExtendedColors.current
}

private fun shiftHsl(seed: Color, satScale: Float = 1f, lightness: Float): Color {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(seed.toArgb(), hsl)
    hsl[1] = (hsl[1] * satScale).coerceIn(0.08f, 0.92f)
    hsl[2] = lightness.coerceIn(0.04f, 0.98f)
    return Color(ColorUtils.HSLToColor(hsl))
}

private fun blendWithBase(tint: Color, alpha: Float, base: Color): Color {
    return Color(
        ColorUtils.compositeColors(
            tint.copy(alpha = alpha).toArgb(),
            base.toArgb()
        )
    )
}

@Composable
fun DebitTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    themeColor: AppThemeColor = AppThemeColor.EMERALD,
    customColorHex: String? = null,
    content: @Composable () -> Unit
) {
    val isCustom = !customColorHex.isNullOrBlank() || themeColor == AppThemeColor.CUSTOM
    val seedColor = if (isCustom && !customColorHex.isNullOrBlank()) {
        try {
            Color(android.graphics.Color.parseColor(customColorHex))
        } catch (_: Exception) {
            Color(0xFF145338)
        }
    } else {
        when (themeColor) {
            AppThemeColor.EMERALD -> Color(0xFF145338)
            AppThemeColor.INDIGO -> Color(0xFF4338CA)
            AppThemeColor.TEAL -> Color(0xFF0369A1)
            AppThemeColor.ROSE -> Color(0xFFBE123C)
            AppThemeColor.AMBER -> Color(0xFFB45309)
            AppThemeColor.PURPLE -> Color(0xFF6D28D9)
            AppThemeColor.CYAN -> Color(0xFF0F766E)
            AppThemeColor.CORAL -> Color(0xFFC2410C)
            AppThemeColor.SLATE -> Color(0xFF334155)
            AppThemeColor.CUSTOM -> Color(0xFF4338CA)
        }
    }

    // Ensure WCAG AA legible primary in Light Mode (dark enough against white)
    val lightPrimary = run {
        val lum = ColorUtils.calculateLuminance(seedColor.toArgb())
        if (lum > 0.30) shiftHsl(seedColor, satScale = 1.0f, lightness = 0.32f) else seedColor
    }
    val lightPrimaryContainer = blendWithBase(lightPrimary, 0.12f, Color.White)
    val lightSecondary = shiftHsl(lightPrimary, satScale = 0.85f, lightness = 0.28f)
    val lightSecondaryContainer = blendWithBase(lightPrimary, 0.16f, Color.White)

    // Stepped Light Surfaces subtly tinted by brand hue (Solid Layered Surfaces)
    val lightBg = blendWithBase(lightPrimary, 0.03f, Color(0xFFF6F8F7))
    val lightSurfLow = blendWithBase(lightPrimary, 0.055f, Color(0xFFF3F5F4))
    val lightSurfContainer = blendWithBase(lightPrimary, 0.085f, Color(0xFFEDF1EF))
    val lightSurfHigh = blendWithBase(lightPrimary, 0.12f, Color(0xFFE6ECE9))
    val lightSurfHighest = blendWithBase(lightPrimary, 0.16f, Color(0xFFDDE5E1))
    val lightOutlineVariant = blendWithBase(lightPrimary, 0.14f, Color(0xFFD8E0DC))

    val lightScheme = lightColorScheme(
        primary = lightPrimary,
        onPrimary = Color.White,
        primaryContainer = lightPrimaryContainer,
        onPrimaryContainer = shiftHsl(lightPrimary, satScale = 1f, lightness = 0.18f),
        secondary = lightSecondary,
        onSecondary = Color.White,
        secondaryContainer = lightSecondaryContainer,
        onSecondaryContainer = shiftHsl(lightPrimary, satScale = 1f, lightness = 0.16f),
        tertiary = WarningLight,
        onTertiary = Color.White,
        tertiaryContainer = WarningContainerLight,
        onTertiaryContainer = Color(0xFF78350F),
        background = lightBg,
        onBackground = Color(0xFF0F1714),
        surface = Color.White,
        onSurface = Color(0xFF0F1714),
        surfaceVariant = lightSurfContainer,
        onSurfaceVariant = Color(0xFF4A5751),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = lightSurfLow,
        surfaceContainer = lightSurfContainer,
        surfaceContainerHigh = lightSurfHigh,
        surfaceContainerHighest = lightSurfHighest,
        outline = Color(0xFF6E7D76),
        outlineVariant = lightOutlineVariant,
        error = ExpenseLight,
        onError = Color.White,
        errorContainer = ExpenseContainerLight,
        onErrorContainer = Color(0xFF881337)
    )

    // Ensure luminous, readable Dark Mode primary (WCAG AA against dark surfaces)
    val darkPrimary = if (themeColor == AppThemeColor.EMERALD && !isCustom) {
        Color(0xFF5EEAD4).let { Color(0xFF4ADE80) }.let { Color(0xFF52E5A8) }
    } else {
        shiftHsl(seedColor, satScale = 0.88f, lightness = 0.70f)
    }
    val darkOnPrimary = shiftHsl(seedColor, satScale = 0.9f, lightness = 0.10f)
    val darkPrimaryContainer = shiftHsl(seedColor, satScale = 0.72f, lightness = 0.22f)
    val darkOnPrimaryContainer = shiftHsl(seedColor, satScale = 0.90f, lightness = 0.86f)

    // Stepped Obsidian Dark Surfaces subtly harmonized with seed hue
    val darkBase = blendWithBase(seedColor, 0.04f, Color(0xFF0B0E0D))
    val darkSurfLowest = blendWithBase(seedColor, 0.05f, Color(0xFF0E1211))
    val darkSurfLow = blendWithBase(seedColor, 0.07f, Color(0xFF131816))
    val darkSurf = blendWithBase(seedColor, 0.09f, Color(0xFF171E1B))
    val darkSurfHigh = blendWithBase(seedColor, 0.12f, Color(0xFF1E2723))
    val darkSurfHighest = blendWithBase(seedColor, 0.16f, Color(0xFF26312D))
    val darkOutlineVar = blendWithBase(seedColor, 0.18f, Color(0xFF28332E))

    val darkScheme = darkColorScheme(
        primary = darkPrimary,
        onPrimary = darkOnPrimary,
        primaryContainer = darkPrimaryContainer,
        onPrimaryContainer = darkOnPrimaryContainer,
        secondary = shiftHsl(seedColor, satScale = 0.75f, lightness = 0.74f),
        onSecondary = darkOnPrimary,
        secondaryContainer = shiftHsl(seedColor, satScale = 0.60f, lightness = 0.20f),
        onSecondaryContainer = darkOnPrimaryContainer,
        tertiary = WarningDark,
        onTertiary = Color(0xFF3D2500),
        tertiaryContainer = WarningContainerDark,
        onTertiaryContainer = Color(0xFFFDE68A),
        background = darkBase,
        onBackground = Color(0xFFECF2EE),
        surface = darkSurfLow,
        onSurface = Color(0xFFECF2EE),
        surfaceVariant = darkSurfHigh,
        onSurfaceVariant = Color(0xFF9AA8A1),
        surfaceContainerLowest = darkSurfLowest,
        surfaceContainerLow = darkSurfLow,
        surfaceContainer = darkSurf,
        surfaceContainerHigh = darkSurfHigh,
        surfaceContainerHighest = darkSurfHighest,
        outline = Color(0xFF6D7C75),
        outlineVariant = darkOutlineVar,
        error = ExpenseDark,
        onError = Color(0xFF4C0519),
        errorContainer = ExpenseContainerDark,
        onErrorContainer = Color(0xFFFFCDD5)
    )

    val extendedColors = if (darkTheme) {
        val heroStart = shiftHsl(seedColor, satScale = 0.68f, lightness = 0.15f)
        val heroEnd = blendWithBase(seedColor, 0.12f, Color(0xFF111715))
        DebitExtendedColors(
            isDark = true,
            cardSurface = darkSurfLow,
            cardElevated = darkSurf,
            cardSubtle = darkSurfHigh,
            cardBorder = darkOutlineVar,
            heroStart = heroStart,
            heroEnd = heroEnd,
            heroCardSubtle = shiftHsl(seedColor, satScale = 0.50f, lightness = 0.19f),
            heroCardBorder = shiftHsl(seedColor, satScale = 0.62f, lightness = 0.27f),
            heroOnSurface = Color(0xFFF4F8F6),
            heroOnSurfaceMuted = shiftHsl(seedColor, satScale = 0.40f, lightness = 0.76f),
            heroAccent = darkPrimary,
            income = IncomeDark,
            incomeContainer = IncomeContainerDark,
            expense = ExpenseDark,
            expenseContainer = ExpenseContainerDark,
            warning = WarningDark,
            warningContainer = WarningContainerDark,
            transfer = TransferDark,
            transferContainer = TransferContainerDark,
            chartPalette = listOf(darkPrimary) + LedgerChartPaletteDark.drop(1)
        )
    } else {
        val heroStart = shiftHsl(lightPrimary, satScale = 0.85f, lightness = 0.20f)
        val heroEnd = shiftHsl(lightPrimary, satScale = 0.78f, lightness = 0.28f)
        DebitExtendedColors(
            isDark = false,
            cardSurface = Color.White,
            cardElevated = lightSurfLow,
            cardSubtle = lightSurfContainer,
            cardBorder = lightOutlineVariant,
            heroStart = heroStart,
            heroEnd = heroEnd,
            heroCardSubtle = shiftHsl(lightPrimary, satScale = 0.72f, lightness = 0.25f),
            heroCardBorder = shiftHsl(lightPrimary, satScale = 0.65f, lightness = 0.34f),
            heroOnSurface = Color.White,
            heroOnSurfaceMuted = shiftHsl(lightPrimary, satScale = 0.55f, lightness = 0.86f),
            heroAccent = shiftHsl(lightPrimary, satScale = 0.85f, lightness = 0.78f),
            income = IncomeLight,
            incomeContainer = IncomeContainerLight,
            expense = ExpenseLight,
            expenseContainer = ExpenseContainerLight,
            warning = WarningLight,
            warningContainer = WarningContainerLight,
            transfer = TransferLight,
            transferContainer = TransferContainerLight,
            chartPalette = listOf(lightPrimary) + LedgerChartPaletteLight.drop(1)
        )
    }

    val colorScheme = if (darkTheme) darkScheme else lightScheme

    CompositionLocalProvider(LocalDebitExtendedColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = AppShapes,
            content = content
        )
    }
}

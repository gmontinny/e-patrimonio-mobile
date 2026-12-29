package br.gov.mt.saude.cuiaba.e_patrimonio.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Paleta institucional configurável (preparada para arquitetura Multi-UF).
 * Padrão oficial: Governo do Estado de Mato Grosso (MT).
 */
data class InstitutionalPalette(
    val uf: String,
    val institutionalName: String,
    val appTitle: String,
    val brandGradientStart: Color,
    val brandGradientEnd: Color,
    val accentGold: Color,
    val accentGreen: Color,
    val lightColorScheme: ColorScheme,
    val darkColorScheme: ColorScheme
)

val MatoGrossoLightColorScheme = lightColorScheme(
    primary = MtBluePrimary,
    onPrimary = Color.White,
    primaryContainer = MtBlueContainerLight,
    onPrimaryContainer = MtBlueOnContainerLight,
    secondary = MtGreenSecondary,
    onSecondary = Color.White,
    secondaryContainer = MtGreenContainerLight,
    onSecondaryContainer = MtGreenOnContainerLight,
    tertiary = MtGoldTertiary,
    onTertiary = MtGoldOnTertiaryLight,
    tertiaryContainer = MtGoldContainerLight,
    onTertiaryContainer = MtGoldOnContainerLight,
    background = MtBackgroundLight,
    onBackground = MtGraphite,
    surface = MtSurfaceLight,
    onSurface = MtGraphite,
    surfaceVariant = MtSurfaceVariantLight,
    onSurfaceVariant = MtOnSurfaceVariantLight,
    outline = MtOutlineLight,
    error = MtErrorLight,
    onError = Color.White,
    errorContainer = MtErrorContainerLight,
    onErrorContainer = MtOnErrorContainerLight
)

val MatoGrossoDarkColorScheme = darkColorScheme(
    primary = MtBlueLight,
    onPrimary = MtBlueOnPrimaryDark,
    primaryContainer = MtBlueDark,
    onPrimaryContainer = MtBlueContainerLight,
    secondary = MtGreenSecondaryDark,
    onSecondary = MtGreenOnSecondaryDark,
    secondaryContainer = MtGreenContainerDark,
    onSecondaryContainer = MtGreenContainerLight,
    tertiary = MtGoldTertiaryDark,
    onTertiary = MtGoldOnTertiaryDark,
    tertiaryContainer = MtGoldContainerDark,
    onTertiaryContainer = MtGoldOnContainerDark,
    background = MtBackgroundDark,
    onBackground = MtOnSurfaceDark,
    surface = MtSurfaceDark,
    onSurface = MtOnSurfaceDark,
    surfaceVariant = MtSurfaceVariantDark,
    onSurfaceVariant = MtOnSurfaceVariantDark,
    outline = MtOutlineDark,
    error = MtErrorDark,
    onError = MtOnErrorDark,
    errorContainer = MtErrorContainerDark,
    onErrorContainer = MtOnErrorContainerDark
)

val MatoGrossoPalette = InstitutionalPalette(
    uf = "MT",
    institutionalName = "Governo do Estado de Mato Grosso",
    appTitle = "e-Patrimônio",
    brandGradientStart = MtBluePrimary,
    brandGradientEnd = MtBlueDark,
    accentGold = MtGoldTertiary,
    accentGreen = MtGreenSecondary,
    lightColorScheme = MatoGrossoLightColorScheme,
    darkColorScheme = MatoGrossoDarkColorScheme
)

val LocalInstitutionalPalette = staticCompositionLocalOf { MatoGrossoPalette }

@Composable
fun EPatrimonioTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    palette: InstitutionalPalette = MatoGrossoPalette,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) palette.darkColorScheme else palette.lightColorScheme

    CompositionLocalProvider(LocalInstitutionalPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = EPatrimonioTypography,
            content = content
        )
    }
}

package br.com.leorvergani.escalasoc.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Typography

// ─────────────────────────────────────────────────────────────
//  ColorScheme — exclusivamente escuro SOC Premium
// ─────────────────────────────────────────────────────────────
private val SocDarkColorScheme = darkColorScheme(
    primary                = SocPrimary,
    onPrimary              = SocOnPrimary,
    primaryContainer       = SocPrimaryContainer,
    onPrimaryContainer     = SocOnPrimaryContainer,
    secondary              = SocSecondary,
    onSecondary            = SocOnSecondary,
    secondaryContainer     = SocSurfaceElevated,
    onSecondaryContainer   = SocOnSurfaceVariant,
    tertiary               = SocTertiary,
    onTertiary             = SocOnTertiary,
    tertiaryContainer      = SocTertiaryContainer,
    onTertiaryContainer    = SocOnTertiaryContainer,
    background             = SocBackground,
    onBackground           = SocOnBackground,
    surface                = SocSurface,
    onSurface              = SocOnSurface,
    surfaceVariant         = SocSurfaceElevated,
    onSurfaceVariant       = SocOnSurfaceVariant,
    outline                = SocOutline,
    error                  = SocError,
    onError                = SocOnError,
    errorContainer         = SocErrorContainer,
    onErrorContainer       = SocOnErrorContainer,
    inverseSurface         = SocOnBackground,
    inverseOnSurface       = SocBackground,
    inversePrimary         = SocPrimaryContainer,
    surfaceTint            = SocPrimary,
    outlineVariant         = SocOutline,
    scrim                  = SocBackground,
)

// ─────────────────────────────────────────────────────────────
//  Tipografia — Premium e Moderna
// ─────────────────────────────────────────────────────────────
private val SocTypography = Typography(
    displayLarge   = TextStyle(fontWeight = FontWeight.Bold,   fontSize = 57.sp, lineHeight = 64.sp),
    displayMedium  = TextStyle(fontWeight = FontWeight.Bold,   fontSize = 45.sp, lineHeight = 52.sp),
    headlineLarge  = TextStyle(fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 40.sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 36.sp),
    headlineSmall  = TextStyle(fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 32.sp),
    titleLarge     = TextStyle(fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 28.sp),
    titleMedium    = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 24.sp),
    titleSmall     = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    bodyLarge      = TextStyle(fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium     = TextStyle(fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall      = TextStyle(fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge     = TextStyle(fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium    = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall     = TextStyle(fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 16.sp),
)

// ─────────────────────────────────────────────────────────────
//  Tema público
// ─────────────────────────────────────────────────────────────
@Composable
fun EscalaSocTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SocDarkColorScheme,
        typography  = SocTypography,
        content     = content
    )
}

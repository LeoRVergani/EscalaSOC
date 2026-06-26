package br.com.leorvergani.escalasoc.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Composable
fun EscalaSocTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            background = SocBackground,
            surface = SocSurface,
            primary = SocBlue,
            onPrimary = Color.White,
            onBackground = SocText,
            onSurface = SocText
        ),
        typography = Typography,
        content = content
    )
}

package pt.guimagua.interna.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val GuimaguaColors = lightColorScheme(
    primary = GuimaguaPrimary,
    onPrimary = Color.White,
    primaryContainer = GuimaguaPrimaryContainer,
    onPrimaryContainer = GuimaguaPrimaryDark,
    secondary = GuimaguaPrimaryDark,
    onSecondary = Color.White,
    secondaryContainer = GuimaguaPrimaryContainer,
    onSecondaryContainer = GuimaguaPrimaryDark,
    background = GuimaguaBackground,
    onBackground = GuimaguaText,
    surface = GuimaguaSurface,
    onSurface = GuimaguaText,
    surfaceContainer = GuimaguaSurface,
    onSurfaceVariant = GuimaguaTextMuted,
    outline = GuimaguaOutline,
    outlineVariant = GuimaguaOutline,
    error = GuimaguaError,
    onError = Color.White,
)

/** Tema da app. Para já só existe o tema claro, com as cores da marca (sem cores dinâmicas do sistema). */
@Composable
fun GuimaguaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = GuimaguaColors,
        typography = Typography(),
        content = content,
    )
}

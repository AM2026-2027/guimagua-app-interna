package pt.guimagua.interna.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColors = lightColorScheme(
    primary = GuimaguaBlue,
    secondary = GuimaguaTeal,
)

private val DarkColors = darkColorScheme(
    primary = GuimaguaBlueDark,
    secondary = GuimaguaTeal,
)

@Composable
fun GuimaguaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}

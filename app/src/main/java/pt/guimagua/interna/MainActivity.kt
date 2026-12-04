package pt.guimagua.interna

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dagger.hilt.android.AndroidEntryPoint
import pt.guimagua.interna.ui.navigation.GuimaguaNavHost
import pt.guimagua.interna.ui.theme.GuimaguaTheme

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GuimaguaTheme {
                GuimaguaNavHost()
            }
        }
    }
}

package pt.guimagua.interna.ui.auth

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import pt.guimagua.interna.R
import pt.guimagua.interna.ui.components.PlaceholderContent

/** Ecrã provisório da palavra-passe obrigatória no primeiro acesso (D-16), feito no módulo auth-rbac. */
@Composable
fun ChangePasswordScreen(modifier: Modifier = Modifier) {
    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        PlaceholderContent(
            title = stringResource(R.string.change_password_title),
            message = stringResource(R.string.change_password_placeholder),
            modifier = Modifier.padding(innerPadding),
        )
    }
}

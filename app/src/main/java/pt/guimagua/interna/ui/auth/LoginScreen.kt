package pt.guimagua.interna.ui.auth

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import pt.guimagua.interna.R
import pt.guimagua.interna.ui.components.PlaceholderContent
import pt.guimagua.interna.ui.theme.GuimaguaTheme

/** Ecrã provisório: o formulário de início de sessão com `username` chega no módulo auth-rbac (#110). */
@Composable
fun LoginScreen(modifier: Modifier = Modifier) {
    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        PlaceholderContent(
            title = stringResource(R.string.app_name),
            message = stringResource(R.string.login_placeholder),
            modifier = Modifier.padding(innerPadding),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun LoginScreenPreview() {
    GuimaguaTheme {
        LoginScreen()
    }
}

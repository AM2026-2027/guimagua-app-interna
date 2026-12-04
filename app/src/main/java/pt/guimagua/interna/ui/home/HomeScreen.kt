package pt.guimagua.interna.ui.home

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import pt.guimagua.interna.R
import pt.guimagua.interna.domain.model.UserRole
import pt.guimagua.interna.ui.components.PlaceholderContent
import pt.guimagua.interna.ui.theme.GuimaguaTheme

/**
 * Ecrã inicial com a navegação inferior. As abas dependem do perfil (técnico ou comercial).
 * O conteúdo do Perfil vem por parâmetro, para o ecrã continuar a funcionar nas pré-visualizações.
 */
@Composable
fun HomeScreen(
    role: UserRole,
    profileContent: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tabs = tabsFor(role)
    var selectedTab by rememberSaveable(role) { mutableStateOf(tabs.first()) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = {
            NavigationBar {
                tabs.forEach { tab ->
                    NavigationBarItem(
                        selected = tab == selectedTab,
                        onClick = { selectedTab = tab },
                        // O rótulo já descreve a aba para os leitores de ecrã.
                        icon = { Icon(painterResource(tab.iconRes), contentDescription = null) },
                        label = { Text(stringResource(tab.labelRes)) },
                    )
                }
            }
        },
    ) { innerPadding ->
        val contentModifier = Modifier.padding(innerPadding)
        when (selectedTab) {
            HomeTab.TODAY -> PlaceholderContent(
                title = stringResource(R.string.tab_today),
                message = stringResource(R.string.today_placeholder),
                modifier = contentModifier,
            )
            HomeTab.SURVEYS -> PlaceholderContent(
                title = stringResource(R.string.tab_surveys),
                message = stringResource(R.string.surveys_placeholder),
                modifier = contentModifier,
            )
            HomeTab.PROFILE -> profileContent(contentModifier)
        }
    }
}

@Preview(name = "Técnico", showBackground = true)
@Composable
private fun HomeScreenTechnicianPreview() {
    GuimaguaTheme {
        HomeScreen(role = UserRole.TECHNICIAN, profileContent = {})
    }
}

@Preview(name = "Comercial", showBackground = true)
@Composable
private fun HomeScreenCommercialPreview() {
    GuimaguaTheme {
        HomeScreen(role = UserRole.COMMERCIAL, profileContent = {})
    }
}

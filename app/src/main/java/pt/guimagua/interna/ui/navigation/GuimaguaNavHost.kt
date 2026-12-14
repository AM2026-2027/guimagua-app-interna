package pt.guimagua.interna.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import pt.guimagua.interna.domain.model.UserRole
import pt.guimagua.interna.ui.agenda.AgendaRoute
import pt.guimagua.interna.ui.auth.ChangePasswordRoute
import pt.guimagua.interna.ui.auth.LoginRoute
import pt.guimagua.interna.ui.auth.SessionDestination
import pt.guimagua.interna.ui.auth.StartRoute
import pt.guimagua.interna.ui.home.HomeScreen
import pt.guimagua.interna.ui.intervention.InterventionRoute
import pt.guimagua.interna.ui.profile.ProfileRoute
import pt.guimagua.interna.ui.survey.SurveyRoute

/**
 * Grafo de navegação: arranque → login → (palavra-passe nova, D-16) → início por perfil (D-18).
 * Cada mudança de sessão limpa o histórico, para o botão "voltar" não regressar ao login nem ao início.
 */
@Composable
fun GuimaguaNavHost(navController: NavHostController = rememberNavController()) {
    val navigate: (SessionDestination) -> Unit = { destination -> navController.navigateClearingBackStack(destination) }

    NavHost(navController = navController, startDestination = Routes.START) {
        composable(Routes.START) {
            StartRoute(onNavigate = navigate)
        }
        composable(
            route = Routes.LOGIN,
            arguments = listOf(
                navArgument(Routes.LOGIN_NOTICE_ARG) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
        ) {
            LoginRoute(onNavigate = navigate)
        }
        composable(Routes.CHANGE_PASSWORD) {
            ChangePasswordRoute(onNavigate = navigate)
        }
        composable(
            route = Routes.HOME,
            arguments = listOf(navArgument(Routes.HOME_ROLE_ARG) { type = NavType.StringType }),
        ) { entry ->
            // Um perfil desconhecido nunca chega aqui (o login só aceita técnico e comercial, D-18).
            val role = UserRole.fromFirestore(entry.arguments?.getString(Routes.HOME_ROLE_ARG))
                ?: UserRole.TECHNICIAN
            HomeScreen(
                role = role,
                todayContent = { modifier ->
                    AgendaRoute(
                        onOpenIntervention = { id -> navController.navigate(Routes.intervention(id)) },
                        modifier = modifier,
                    )
                },
                // O comercial vê a mesma agenda, mas cada visita abre a vistoria (RF-COM01).
                surveysContent = { modifier ->
                    AgendaRoute(
                        onOpenIntervention = { id -> navController.navigate(Routes.survey(id)) },
                        modifier = modifier,
                    )
                },
                profileContent = { modifier ->
                    ProfileRoute(
                        onSignedOut = { navigate(SessionDestination.Login()) },
                        modifier = modifier,
                    )
                },
            )
        }
        composable(
            route = Routes.INTERVENTION,
            arguments = listOf(navArgument(Routes.INTERVENTION_ID_ARG) { type = NavType.StringType }),
        ) {
            InterventionRoute(onBack = { navController.popBackStack() })
        }
        composable(
            route = Routes.SURVEY,
            arguments = listOf(navArgument(Routes.SURVEY_ID_ARG) { type = NavType.StringType }),
        ) {
            SurveyRoute(onBack = { navController.popBackStack() })
        }
    }
}

private fun NavHostController.navigateClearingBackStack(destination: SessionDestination) {
    navigate(Routes.of(destination)) {
        popUpTo(graph.id) { inclusive = true }
        launchSingleTop = true
    }
}

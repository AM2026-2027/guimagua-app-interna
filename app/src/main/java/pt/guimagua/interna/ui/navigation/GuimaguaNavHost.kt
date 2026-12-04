package pt.guimagua.interna.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import pt.guimagua.interna.domain.model.UserRole
import pt.guimagua.interna.ui.auth.ChangePasswordScreen
import pt.guimagua.interna.ui.auth.LoginScreen
import pt.guimagua.interna.ui.home.HomeScreen

/**
 * Grafo de navegação: login → (mudar palavra-passe, D-16) → início por perfil.
 * O módulo auth-rbac liga o login real a estas rotas.
 */
@Composable
fun GuimaguaNavHost(navController: NavHostController = rememberNavController()) {
    NavHost(navController = navController, startDestination = Routes.LOGIN) {
        composable(Routes.LOGIN) {
            LoginScreen()
        }
        composable(Routes.CHANGE_PASSWORD) {
            ChangePasswordScreen()
        }
        composable(
            route = Routes.HOME,
            arguments = listOf(navArgument(Routes.HOME_ROLE_ARG) { type = NavType.StringType }),
        ) { entry ->
            // Um perfil desconhecido nunca chega aqui (o login só aceita técnico e comercial, D-18).
            val role = UserRole.fromFirestore(entry.arguments?.getString(Routes.HOME_ROLE_ARG))
                ?: UserRole.TECHNICIAN
            HomeScreen(role = role)
        }
    }
}

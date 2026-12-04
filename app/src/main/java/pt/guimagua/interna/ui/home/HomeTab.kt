package pt.guimagua.interna.ui.home

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import pt.guimagua.interna.R
import pt.guimagua.interna.domain.model.UserRole

/** Abas do ecrã inicial. */
enum class HomeTab(
    @param:StringRes val labelRes: Int,
    @param:DrawableRes val iconRes: Int,
) {
    TODAY(R.string.tab_today, R.drawable.ic_tab_today),
    SURVEYS(R.string.tab_surveys, R.drawable.ic_tab_surveys),
    PROFILE(R.string.tab_profile, R.drawable.ic_tab_profile),
}

/**
 * Abas por perfil (#110): o técnico vê "Serviços do dia", o comercial vê "Vistorias".
 * Os dois têm "Perfil". Outros perfis não entram na app (D-18), por isso só veem o perfil.
 */
fun tabsFor(role: UserRole): List<HomeTab> = when (role) {
    UserRole.TECHNICIAN -> listOf(HomeTab.TODAY, HomeTab.PROFILE)
    UserRole.COMMERCIAL -> listOf(HomeTab.SURVEYS, HomeTab.PROFILE)
    UserRole.ADMIN, UserRole.CLIENT -> listOf(HomeTab.PROFILE)
}

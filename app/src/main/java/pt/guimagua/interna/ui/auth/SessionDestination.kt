package pt.guimagua.interna.ui.auth

import pt.guimagua.interna.domain.auth.AccessFailure
import pt.guimagua.interna.domain.auth.StaffSession
import pt.guimagua.interna.domain.model.UserRole

/** Para onde a navegação segue depois de decidir o estado da sessão. */
sealed interface SessionDestination {
    /** `notice` é o aviso a mostrar no login (ex.: conta inativa). */
    data class Login(val notice: AccessFailure? = null) : SessionDestination
    data object ChangePassword : SessionDestination
    data class Home(val role: UserRole) : SessionDestination
}

/** Com `must_change_password`, a pessoa tem de escolher palavra-passe antes de entrar (D-16). */
fun StaffSession.toDestination(): SessionDestination =
    if (mustChangePassword) SessionDestination.ChangePassword else SessionDestination.Home(role)

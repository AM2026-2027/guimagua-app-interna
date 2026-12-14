package pt.guimagua.interna.ui.navigation

import pt.guimagua.interna.domain.auth.AccessFailure
import pt.guimagua.interna.domain.model.UserRole
import pt.guimagua.interna.ui.auth.SessionDestination

/** Rotas da navegação principal. */
object Routes {
    const val START = "start"

    const val LOGIN_NOTICE_ARG = "notice"
    const val LOGIN = "login?$LOGIN_NOTICE_ARG={$LOGIN_NOTICE_ARG}"

    const val CHANGE_PASSWORD = "change_password"

    const val HOME_ROLE_ARG = "role"
    const val HOME = "home/{$HOME_ROLE_ARG}"

    const val INTERVENTION_ID_ARG = "appointmentId"
    const val INTERVENTION = "intervention/{$INTERVENTION_ID_ARG}"

    const val SURVEY_ID_ARG = "appointmentId"
    const val SURVEY = "survey/{$SURVEY_ID_ARG}"

    /** O aviso (ex.: conta inativa) vai na rota para o login o mostrar. */
    fun login(notice: AccessFailure? = null): String =
        if (notice == null) "login" else "login?$LOGIN_NOTICE_ARG=${notice.name}"

    /** O perfil vai na rota para o início mostrar as abas certas (técnico ou comercial). */
    fun home(role: UserRole): String = "home/${role.firestoreValue}"

    /** Ecrã da intervenção de um agendamento (check-in, checklist, leituras e notas). */
    fun intervention(appointmentId: String): String = "intervention/$appointmentId"

    /** Ecrã da vistoria comercial de um agendamento (RF-COM01–03). */
    fun survey(appointmentId: String): String = "survey/$appointmentId"

    fun of(destination: SessionDestination): String = when (destination) {
        is SessionDestination.Login -> login(destination.notice)
        SessionDestination.ChangePassword -> CHANGE_PASSWORD
        is SessionDestination.Home -> home(destination.role)
    }
}

package pt.guimagua.interna.ui.navigation

import pt.guimagua.interna.domain.model.UserRole

/** Rotas da navegação principal. */
object Routes {
    const val LOGIN = "login"
    const val CHANGE_PASSWORD = "change_password"
    const val HOME_ROLE_ARG = "role"
    const val HOME = "home/{$HOME_ROLE_ARG}"

    /** O perfil vai na rota para o início mostrar as abas certas (técnico ou comercial). */
    fun home(role: UserRole): String = "home/${role.firestoreValue}"
}

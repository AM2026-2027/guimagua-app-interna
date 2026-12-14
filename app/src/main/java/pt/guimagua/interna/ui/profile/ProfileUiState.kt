package pt.guimagua.interna.ui.profile

import pt.guimagua.interna.domain.auth.AccessFailure
import pt.guimagua.interna.domain.model.StaffUser

data class ProfileUiState(
    val isLoading: Boolean = true,
    val user: StaffUser? = null,
    val failure: AccessFailure? = null,
    val isSignedOut: Boolean = false,
)

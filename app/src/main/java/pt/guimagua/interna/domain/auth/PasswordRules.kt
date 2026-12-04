package pt.guimagua.interna.domain.auth

/** Erros da palavra-passe nova. */
enum class NewPasswordError { TOO_SHORT, MISSING_LETTER, MISSING_DIGIT, CONFIRMATION_MISMATCH }

/** Regras da palavra-passe escolhida no primeiro acesso (D-16). O Firebase só exige 6 caracteres. */
object PasswordRules {
    const val MIN_LENGTH = 8

    fun validate(password: String, confirmation: String): NewPasswordError? = when {
        password.length < MIN_LENGTH -> NewPasswordError.TOO_SHORT
        password.none { it.isLetter() } -> NewPasswordError.MISSING_LETTER
        password.none { it.isDigit() } -> NewPasswordError.MISSING_DIGIT
        password != confirmation -> NewPasswordError.CONFIRMATION_MISMATCH
        else -> null
    }
}

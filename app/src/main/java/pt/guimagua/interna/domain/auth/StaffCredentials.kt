package pt.guimagua.interna.domain.auth

/** Erros do campo "nome de utilizador". */
enum class UsernameError { REQUIRED, CONTAINS_AT, INVALID }

/**
 * Credenciais da equipa (D-16): o técnico escreve só o `username` e a app monta o email
 * `<local>+<username>@<domínio>` com a mesma base e as mesmas regras do backoffice
 * (`src/features/team/utils/username.js`).
 */
object StaffCredentials {
    private val USERNAME_REGEX = Regex("^[a-z0-9]+(\\.[a-z0-9]+)*$")
    private val EMAIL_BASE_REGEX = Regex("^[a-zA-Z0-9._%-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$")

    /** O username é guardado em minúsculas; aceita-se o que a pessoa escrever com maiúsculas ou espaços à volta. */
    fun normalizeUsername(input: String): String = input.trim().lowercase()

    fun validateUsername(username: String): UsernameError? = when {
        username.isEmpty() -> UsernameError.REQUIRED
        '@' in username -> UsernameError.CONTAINS_AT
        !USERNAME_REGEX.matches(username) -> UsernameError.INVALID
        else -> null
    }

    /** Tolera aspas e espaços à volta da base, como o backoffice. */
    fun normalizeEmailBase(raw: String): String = raw.trim().trim('"', '\'').trim()

    /** "empresa@gmail.com" + "bruno.castro" → "empresa+bruno.castro@gmail.com". `null` se a base for inválida. */
    fun staffEmailFor(username: String, emailBase: String): String? {
        val base = normalizeEmailBase(emailBase)
        if (username.isEmpty() || !EMAIL_BASE_REGEX.matches(base)) return null
        val (local, domain) = base.split('@', limit = 2)
        return "$local+$username@$domain".lowercase()
    }
}

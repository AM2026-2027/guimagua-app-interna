package pt.guimagua.interna.domain.auth

/** Configuração da app que vem da build (ver `app/build.gradle.kts`). */
data class AppConfig(
    /** Base dos emails da equipa (D-16), igual ao `VITE_STAFF_EMAIL_BASE` do backoffice. */
    val staffEmailBase: String,
)

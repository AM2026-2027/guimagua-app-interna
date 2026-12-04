package pt.guimagua.interna.domain.model

/** Falhas ao ler dados do Firestore, sem expor tipos do Firebase às outras camadas. */
enum class DataError {
    /** As regras de segurança não deixam ler (regras por publicar ou conta sem acesso). */
    PERMISSION_DENIED,

    /** A consulta precisa de um índice composto que ainda não foi criado na consola. */
    MISSING_INDEX,

    /** Sem ligação e sem dados na cache. */
    UNAVAILABLE,
    UNKNOWN,
}

class DataException(val error: DataError, cause: Throwable? = null) : Exception(error.name, cause)

fun Throwable.toDataError(): DataError = (this as? DataException)?.error ?: DataError.UNKNOWN

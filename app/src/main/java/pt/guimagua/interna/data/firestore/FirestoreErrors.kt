package pt.guimagua.interna.data.firestore

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.firestore.FirebaseFirestoreException
import pt.guimagua.interna.domain.model.DataError
import pt.guimagua.interna.domain.model.DataException
import kotlin.coroutines.cancellation.CancellationException

/** Converte as exceções do Firestore em erros do domínio. */
internal fun Throwable.toDataException(): DataException = when (this) {
    is DataException -> this
    is FirebaseFirestoreException -> DataException(
        when (code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED -> DataError.PERMISSION_DENIED
            // Uma consulta com igualdade e intervalo em campos diferentes exige um índice composto.
            FirebaseFirestoreException.Code.FAILED_PRECONDITION -> DataError.MISSING_INDEX
            FirebaseFirestoreException.Code.UNAVAILABLE -> DataError.UNAVAILABLE
            else -> DataError.UNKNOWN
        },
        this,
    )
    is FirebaseNetworkException -> DataException(DataError.UNAVAILABLE, this)
    else -> DataException(DataError.UNKNOWN, this)
}

/** Como `runCatching`, mas devolve erros do domínio e não engole o cancelamento das coroutines. */
internal inline fun <T> runCatchingData(block: () -> T): Result<T> = try {
    Result.success(block())
} catch (error: CancellationException) {
    throw error
} catch (error: Throwable) {
    Result.failure(error.toDataException())
}

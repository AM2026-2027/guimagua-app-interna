package pt.guimagua.interna.data.storage

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.storage.StorageException
import pt.guimagua.interna.domain.model.DataError
import java.io.IOException

/** Converte as exceções do Storage (e da preparação da foto) em erros do domínio. */
internal fun Throwable.toStorageError(): DataError = when (this) {
    is StorageException -> when (errorCode) {
        StorageException.ERROR_NOT_AUTHORIZED, StorageException.ERROR_NOT_AUTHENTICATED -> DataError.PERMISSION_DENIED
        StorageException.ERROR_RETRY_LIMIT_EXCEEDED -> DataError.UNAVAILABLE
        else -> if (cause is IOException || cause is FirebaseNetworkException) DataError.UNAVAILABLE else DataError.UNKNOWN
    }
    is FirebaseNetworkException -> DataError.UNAVAILABLE
    else -> DataError.UNKNOWN
}

package pt.guimagua.interna.data.auth

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import pt.guimagua.interna.data.firestore.FirestoreCollections
import pt.guimagua.interna.data.firestore.UserDto
import pt.guimagua.interna.domain.auth.AuthError
import pt.guimagua.interna.domain.auth.AuthException
import pt.guimagua.interna.domain.model.StaffUser
import pt.guimagua.interna.domain.repository.AuthRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException

/** Firebase Auth + documento `users/{uid}`. */
@Singleton
class FirebaseAuthRepository @Inject constructor(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
) : AuthRepository {

    override val isSignedIn: Boolean
        get() = auth.currentUser != null

    override suspend fun signIn(email: String, password: String): Result<Unit> = runCatchingAuth {
        auth.signInWithEmailAndPassword(email, password).await()
        Unit
    }

    override suspend fun currentStaffUser(): Result<StaffUser?> = runCatchingAuth {
        val uid = auth.currentUser?.uid ?: return@runCatchingAuth null
        // 1 leitura. Sem rede, o Firestore responde com a cache persistente (RNF-TEC01).
        val snapshot = firestore.collection(FirestoreCollections.USERS).document(uid).get().await()
        snapshot.toObject(UserDto::class.java)?.toDomain()
    }

    override suspend fun changePassword(newPassword: String): Result<Unit> = runCatchingAuth {
        val user = auth.currentUser ?: throw AuthException(AuthError.REQUIRES_RECENT_LOGIN)
        user.updatePassword(newPassword).await()
        // As regras do Firestore só deixam o próprio utilizador mudar estes dois campos (D-16).
        firestore.collection(FirestoreCollections.USERS).document(user.uid)
            .update(
                mapOf(
                    "must_change_password" to false,
                    "updated_at" to FieldValue.serverTimestamp(),
                ),
            )
            .await()
    }

    override fun signOut() {
        auth.signOut()
    }

    private suspend fun <T> runCatchingAuth(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (error: Exception) {
        Result.failure(AuthErrorMapper.toAuthException(error))
    }
}

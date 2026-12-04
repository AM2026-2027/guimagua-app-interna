package pt.guimagua.interna.data.firestore

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

/** O Firestore aceita no máximo 30 valores num filtro `in`. */
private const val MAX_IN_VALUES = 30

/**
 * Documentos de uma coleção pelos ids, em blocos de 30. Sem ligação, a leitura usa a cache do dispositivo.
 * Os ids que não existem ficam de fora.
 */
internal suspend fun FirebaseFirestore.documentsByIds(collection: String, ids: Collection<String>): List<DocumentSnapshot> =
    ids.distinct().chunked(MAX_IN_VALUES).flatMap { chunk ->
        collection(collection).whereIn(FieldPath.documentId(), chunk).get().await().documents
    }

/** Converte um documento sem rebentar a app quando um campo tem um tipo inesperado. */
internal inline fun <reified T : Any> DocumentSnapshot.toObjectOrNull(): T? =
    runCatching { toObject(T::class.java) }.getOrNull()

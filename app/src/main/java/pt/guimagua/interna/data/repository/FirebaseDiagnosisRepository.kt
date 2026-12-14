package pt.guimagua.interna.data.repository

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.callbackFlow
import pt.guimagua.interna.data.firestore.FirestoreCollections
import pt.guimagua.interna.data.firestore.toDataException
import pt.guimagua.interna.domain.diagnosis.QuoteItem
import pt.guimagua.interna.domain.intervention.AnomalyTicket
import pt.guimagua.interna.domain.intervention.QuoteStatus
import pt.guimagua.interna.domain.intervention.TicketStatus
import pt.guimagua.interna.domain.model.DataError
import pt.guimagua.interna.domain.repository.DiagnosisRepository
import pt.guimagua.interna.domain.repository.DiagnosisWrite
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirebaseDiagnosisRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
) : DiagnosisRepository {

    private val tickets get() = firestore.collection(FirestoreCollections.TICKETS)
    private val failures = MutableSharedFlow<DataError>(extraBufferCapacity = 4)

    override fun observeTicket(ticketId: String): Flow<AnomalyTicket?> = callbackFlow {
        val registration = tickets.document(ticketId).addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error.toDataException())
                return@addSnapshotListener
            }
            if (snapshot == null) return@addSnapshotListener
            trySend(if (snapshot.exists()) snapshot.toTicket() else null)
        }
        awaitClose { registration.remove() }
    }

    override fun register(write: DiagnosisWrite) {
        val now = FieldValue.serverTimestamp()
        val updates = mutableMapOf<String, Any>(
            "diagnosis" to mapOf(
                "confirmed" to write.confirmed,
                "notes" to write.notes,
                "appointment_id" to write.appointmentId,
                "diagnosed_by" to write.techId,
                "diagnosed_at" to now,
            ),
            "quote_items" to write.items.map { it.toFirestore() },
            "quote_status" to write.quoteStatus.firestoreValue,
            "updated_at" to now,
        )
        // 3a: avaria não confirmada → o pedido fica respondido com as notas do técnico.
        if (write.quoteStatus == QuoteStatus.NOT_CONFIRMED) {
            updates["status"] = TicketStatus.RESPONDED.firestoreValue
            updates["response_message"] = write.notes
            updates["responded_at"] = now
        }
        tickets.document(write.ticketId).update(updates)
            .addOnFailureListener { error -> failures.tryEmit(error.toDataException().error) }
    }

    override fun writeFailures(): Flow<DataError> = failures.asSharedFlow()

    /** Só os campos com valor: as linhas sem preço não levam `unit_price`. */
    private fun QuoteItem.toFirestore(): Map<String, Any> = buildMap {
        put("kind", kind.firestoreValue)
        put("description", description)
        put("quantity", quantity)
        unitPrice?.let { put("unit_price", it) }
        consumableId?.let { put("consumable_id", it) }
        serviceId?.let { put("service_id", it) }
    }
}

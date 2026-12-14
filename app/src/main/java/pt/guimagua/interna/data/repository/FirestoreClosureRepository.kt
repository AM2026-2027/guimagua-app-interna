package pt.guimagua.interna.data.repository

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import pt.guimagua.interna.data.firestore.FirestoreCollections
import pt.guimagua.interna.data.firestore.toDataException
import pt.guimagua.interna.domain.intervention.StockMovement
import pt.guimagua.interna.domain.model.AppointmentStatus
import pt.guimagua.interna.domain.model.DataError
import pt.guimagua.interna.domain.repository.ClosureRepository
import pt.guimagua.interna.domain.repository.ClosureRequest
import pt.guimagua.interna.domain.telemetry.SensorCheck
import pt.guimagua.interna.domain.telemetry.SensorCheckRules
import java.util.Date
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Fecho da intervenção numa única `WriteBatch` (RNF-TEC02, D-10). Uma transação precisa de rede para ler;
 * o batch não lê nada, por isso funciona offline (RNF-TEC01): fica na fila e é enviado quando a rede voltar.
 * O stock usa `increment`, como o backoffice, para não perder escritas feitas ao mesmo tempo.
 */
@Singleton
class FirestoreClosureRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
) : ClosureRepository {

    private val failures = MutableSharedFlow<DataError>(extraBufferCapacity = 4)

    override fun complete(request: ClosureRequest) {
        val batch = firestore.batch()
        val now = FieldValue.serverTimestamp()

        batch.update(
            firestore.collection(FirestoreCollections.APPOINTMENTS).document(request.appointmentId),
            mapOf(
                "status" to AppointmentStatus.COMPLETED.firestoreValue,
                "checkout_timestamp" to now,
                "tech_notes" to request.techNotes,
                "consumables_used" to request.usageRecords.map { usage ->
                    buildMap {
                        put("consumable_id", usage.consumableId)
                        put("quantity_used", usage.quantityUsed.asFirestoreNumber())
                        // Campos novos (RF-CLI03): o produto e o preço no momento, para o relatório do cliente.
                        usage.name?.let { put("name", it) }
                        usage.unit?.let { put("unit", it) }
                        usage.unitPrice?.let { put("unit_price", it) }
                    }
                },
                "updated_at" to now,
            ),
        )

        // Só no fecho: cada pool_reading conta para os alertas do dashboard (D-12).
        batch.set(
            firestore.collection(FirestoreCollections.POOL_READINGS).document(),
            mapOf(
                "appointment_id" to request.appointmentId,
                "pool_id" to request.poolId,
                "ph_level" to request.readings.ph,
                "chlorine_ppm" to request.readings.chlorine,
                "temperature_c" to request.readings.temperature,
                "salinity_gl" to request.readings.salinity,
                "timestamp" to now,
                "source" to SOURCE_MANUAL,
                // Quem fez a leitura, para o backoffice mostrar "Manual · técnico" sem ler o agendamento (D-22).
                "tech_id" to request.techId,
                "telemetry_check" to request.sensorCheck.toFirestore(),
            ),
        )

        request.stockChanges.forEach { change ->
            val updates = mutableMapOf<String, Any>("updated_at" to now)
            if (change.physicalDelta != 0.0) updates["stock_quantity"] = change.physicalDelta.asIncrement()
            if (change.projectedDelta != 0.0) updates["projected_stock"] = change.projectedDelta.asIncrement()
            batch.update(firestore.collection(FirestoreCollections.CONSUMABLES).document(change.consumableId), updates)
        }

        request.movements.forEach { movement ->
            batch.set(firestore.collection(STOCK_MOVEMENTS).document(), movement.toFirestore(request))
        }

        batch.commit().addOnFailureListener { error -> failures.tryEmit(error.toDataException().error) }
    }

    override fun writeFailures(): Flow<DataError> = failures.asSharedFlow()

    /** Mesmo formato do `movementData` do backoffice (`inventoryService.js`), com `source: 'appointment'`. */
    private fun StockMovement.toFirestore(request: ClosureRequest): Map<String, Any?> = mapOf(
        "consumable_id" to consumableId,
        "consumable_sku" to sku,
        "consumable_name" to name,
        "unit" to unit,
        "type" to "out",
        "quantity" to quantity.asFirestoreNumber(),
        "stock_before" to stockBefore?.asFirestoreNumber(),
        "stock_after" to stockAfter?.asFirestoreNumber(),
        "source" to SOURCE_APPOINTMENT,
        "reason" to null,
        // Campo novo: liga o movimento à intervenção.
        "appointment_id" to request.appointmentId,
        "created_by" to request.techId,
        "created_at" to FieldValue.serverTimestamp(),
    )

    /** `pool_readings.telemetry_check` (D-22): resultado, valores do sensor nesse momento e tolerâncias usadas. */
    private fun SensorCheck.toFirestore(): Map<String, Any?> = mapOf(
        "status" to status.firestoreValue,
        "metrics" to mismatches.map(SensorCheckRules::metricName),
        "telemetry" to telemetry?.let { sensor ->
            mapOf(
                "ph_level" to sensor.phLevel,
                "chlorine_ppm" to sensor.chlorinePpm,
                "temperature_c" to sensor.temperatureC,
                "salinity_gl" to sensor.salinityGl,
                "source" to sensor.source,
                "updated_at" to sensor.updatedAt?.let { Timestamp(Date.from(it)) },
            )
        },
        "tolerances" to mapOf(
            "ph" to tolerances.ph,
            "chlorine" to tolerances.chlorine,
            "temperature" to tolerances.temperature,
            "salinity" to tolerances.salinity,
        ),
    )

    /** Inteiros ficam inteiros no Firestore (o stock físico é Integer ≥ 0 no dicionário de dados). */
    private fun Double.asFirestoreNumber(): Number = if (this % 1.0 == 0.0) toLong() else this

    private fun Double.asIncrement(): FieldValue =
        if (this % 1.0 == 0.0) FieldValue.increment(toLong()) else FieldValue.increment(this)

    private companion object {
        /** Coleção do backoffice (movimentos de stock), ainda não descrita no modelo-dados.md. */
        const val STOCK_MOVEMENTS = "stock_movements"

        /** Leitura feita pelo técnico (D-22); a telemetria tem `simulator` ou `sensor`. */
        const val SOURCE_MANUAL = "manual"

        const val SOURCE_APPOINTMENT = "appointment"
    }
}

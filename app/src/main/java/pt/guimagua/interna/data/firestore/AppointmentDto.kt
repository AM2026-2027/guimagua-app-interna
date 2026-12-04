package pt.guimagua.interna.data.firestore

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import pt.guimagua.interna.domain.model.Appointment
import pt.guimagua.interna.domain.model.AppointmentStatus
import pt.guimagua.interna.domain.model.ConsumableUsage

/** Documento `appointments/{id}`. */
@IgnoreExtraProperties
data class AppointmentDto(
    @DocumentId var id: String = "",
    @get:PropertyName("pool_id") @set:PropertyName("pool_id")
    var poolId: String = "",
    @get:PropertyName("client_id") @set:PropertyName("client_id")
    var clientId: String = "",
    @get:PropertyName("tech_id") @set:PropertyName("tech_id")
    var techId: String = "",
    @get:PropertyName("service_id") @set:PropertyName("service_id")
    var serviceId: String = "",
    var date: Timestamp? = null,
    @get:PropertyName("end_date") @set:PropertyName("end_date")
    var endDate: Timestamp? = null,
    @get:PropertyName("checkin_timestamp") @set:PropertyName("checkin_timestamp")
    var checkinTimestamp: Timestamp? = null,
    var status: String? = null,
    @get:PropertyName("checklist_results") @set:PropertyName("checklist_results")
    var checklistResults: Map<String, Boolean> = emptyMap(),
    var notes: String = "",
    @get:PropertyName("anomaly_reported") @set:PropertyName("anomaly_reported")
    var anomalyReported: Boolean = false,
    @get:PropertyName("photo_paths") @set:PropertyName("photo_paths")
    var photoPaths: List<String> = emptyList(),
    @get:PropertyName("report_pdf_path") @set:PropertyName("report_pdf_path")
    var reportPdfPath: String? = null,
    @get:PropertyName("consumables_used") @set:PropertyName("consumables_used")
    var consumablesUsed: List<ConsumableUsageDto> = emptyList(),
    @get:PropertyName("ticket_id") @set:PropertyName("ticket_id")
    var ticketId: String? = null,
    @get:PropertyName("client_name") @set:PropertyName("client_name")
    var clientName: String = "",
    @get:PropertyName("tech_name") @set:PropertyName("tech_name")
    var techName: String = "",
    /** Campo novo (app, checkin-execucao): notas do técnico para o relatório. */
    @get:PropertyName("tech_notes") @set:PropertyName("tech_notes")
    var techNotes: String = "",
    /** Campo novo (app, finalizacao-evidencias): caminho da assinatura do cliente no Storage. */
    @get:PropertyName("signature_path") @set:PropertyName("signature_path")
    var signaturePath: String? = null,
    /** Campo novo (app, finalizacao-evidencias): hora em que a intervenção foi concluída. */
    @get:PropertyName("checkout_timestamp") @set:PropertyName("checkout_timestamp")
    var checkoutTimestamp: Timestamp? = null,
) {
    fun toDomain(): Appointment = Appointment(
        id = id,
        poolId = poolId,
        clientId = clientId,
        techId = techId,
        serviceId = serviceId,
        date = date?.toInstant(),
        endDate = endDate?.toInstant(),
        checkinTimestamp = checkinTimestamp?.toInstant(),
        status = AppointmentStatus.fromFirestore(status),
        checklistResults = checklistResults,
        notes = notes,
        anomalyReported = anomalyReported,
        photoPaths = photoPaths,
        reportPdfPath = reportPdfPath,
        consumablesUsed = consumablesUsed.map { it.toDomain() },
        ticketId = ticketId,
        clientName = clientName,
        techName = techName,
        techNotes = techNotes,
        signaturePath = signaturePath?.takeIf { it.isNotBlank() },
        checkoutTimestamp = checkoutTimestamp?.toInstant(),
    )
}

/** Elemento de `appointments.consumables_used`. */
@IgnoreExtraProperties
data class ConsumableUsageDto(
    @get:PropertyName("consumable_id") @set:PropertyName("consumable_id")
    var consumableId: String = "",
    @get:PropertyName("quantity_used") @set:PropertyName("quantity_used")
    var quantityUsed: Double = 0.0,
) {
    fun toDomain(): ConsumableUsage = ConsumableUsage(consumableId = consumableId, quantityUsed = quantityUsed)
}

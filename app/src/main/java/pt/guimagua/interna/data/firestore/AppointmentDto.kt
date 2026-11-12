package pt.guimagua.interna.data.firestore

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.PropertyName
import pt.guimagua.interna.domain.model.Appointment
import pt.guimagua.interna.domain.model.AppointmentOutcome
import pt.guimagua.interna.domain.model.AppointmentStatus
import pt.guimagua.interna.domain.model.ConsumableUsed
import pt.guimagua.interna.domain.model.PoolReading
import pt.guimagua.interna.domain.model.SiteSurvey

/**
 * Documento appointments/{id}, em snake_case.
 * Só leitura: as escritas são updates parciais (mapas) feitos pelos repositórios,
 * com created_at/updated_at sempre via FieldValue.serverTimestamp().
 */
data class AppointmentDto(
    @DocumentId val id: String = "",

    @get:PropertyName("pool_id") @set:PropertyName("pool_id")
    var poolId: String = "",

    @get:PropertyName("tech_id") @set:PropertyName("tech_id")
    var assignedUserId: String = "",

    @get:PropertyName("service_id") @set:PropertyName("service_id")
    var serviceId: String = "",

    @get:PropertyName("client_id") @set:PropertyName("client_id")
    var clientId: String = "",

    @get:PropertyName("client_name") @set:PropertyName("client_name")
    var clientName: String? = null,

    @get:PropertyName("tech_name") @set:PropertyName("tech_name")
    var techName: String? = null,

    @get:PropertyName("ticket_id") @set:PropertyName("ticket_id")
    var ticketId: String? = null,

    var date: Timestamp? = null,

    @get:PropertyName("end_date") @set:PropertyName("end_date")
    var endDate: Timestamp? = null,

    var status: String = "",

    @get:PropertyName("checkin_timestamp") @set:PropertyName("checkin_timestamp")
    var checkinTimestamp: Timestamp? = null,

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
    var consumablesUsed: List<ConsumableUsedDto> = emptyList(),

    @get:PropertyName("checkout_timestamp") @set:PropertyName("checkout_timestamp")
    var checkoutTimestamp: Timestamp? = null,

    var outcome: String? = null,

    @get:PropertyName("completed_by") @set:PropertyName("completed_by")
    var completedBy: String? = null,

    @get:PropertyName("decline_reason") @set:PropertyName("decline_reason")
    var declineReason: String? = null,

    @get:PropertyName("budget_id") @set:PropertyName("budget_id")
    var budgetId: String? = null,

    var survey: SiteSurveyDto? = null
)

data class ConsumableUsedDto(
    @get:PropertyName("consumable_id") @set:PropertyName("consumable_id")
    var consumableId: String = "",

    @get:PropertyName("quantity_used") @set:PropertyName("quantity_used")
    var quantityUsed: Double = 0.0
)

data class SiteSurveyDto(
    @get:PropertyName("length_m") @set:PropertyName("length_m")
    var lengthM: Double? = null,

    @get:PropertyName("width_m") @set:PropertyName("width_m")
    var widthM: Double? = null,

    @get:PropertyName("shallow_depth_m") @set:PropertyName("shallow_depth_m")
    var shallowDepthM: Double? = null,

    @get:PropertyName("deep_depth_m") @set:PropertyName("deep_depth_m")
    var deepDepthM: Double? = null,

    @get:PropertyName("estimated_volume_m3") @set:PropertyName("estimated_volume_m3")
    var estimatedVolumeM3: Double? = null,

    @get:PropertyName("viability_checklist") @set:PropertyName("viability_checklist")
    var viabilityChecklist: Map<String, Boolean> = emptyMap(),

    @get:PropertyName("field_notes") @set:PropertyName("field_notes")
    var fieldNotes: String = "",

    @get:PropertyName("project_tags") @set:PropertyName("project_tags")
    var projectTags: List<String> = emptyList()
)

/** Coleção de topo pool_readings. */
data class PoolReadingDto(
    @DocumentId val id: String = "",

    @get:PropertyName("appointment_id") @set:PropertyName("appointment_id")
    var appointmentId: String = "",

    @get:PropertyName("pool_id") @set:PropertyName("pool_id")
    var poolId: String = "",

    @get:PropertyName("ph_level") @set:PropertyName("ph_level")
    var phLevel: Double? = null,

    @get:PropertyName("chlorine_ppm") @set:PropertyName("chlorine_ppm")
    var chlorinePpm: Double? = null,

    @get:PropertyName("temperature_c") @set:PropertyName("temperature_c")
    var temperatureC: Double? = null,

    @get:PropertyName("salinity_gl") @set:PropertyName("salinity_gl")
    var salinityGl: Double? = null,

    var timestamp: Timestamp? = null
)

/** Devolve null se faltar a data ou o estado for desconhecido (o repositório ignora o documento). */
internal fun AppointmentDto.toDomain(): Appointment? {
    val appointmentStatus = AppointmentStatus.fromValue(status) ?: return null
    val appointmentDate = date ?: return null
    return Appointment(
        id = id,
        poolId = poolId,
        assignedUserId = assignedUserId,
        serviceId = serviceId,
        clientId = clientId,
        clientName = clientName,
        techName = techName,
        ticketId = ticketId,
        date = appointmentDate.toInstantCompat(),
        endDate = endDate?.toInstantCompat(),
        status = appointmentStatus,
        checkinAt = checkinTimestamp?.toInstantCompat(),
        checklistResults = checklistResults,
        notes = notes,
        anomalyReported = anomalyReported,
        photoPaths = photoPaths,
        reportPdfPath = reportPdfPath,
        consumablesUsed = consumablesUsed.map { ConsumableUsed(it.consumableId, it.quantityUsed) },
        checkoutAt = checkoutTimestamp?.toInstantCompat(),
        outcome = AppointmentOutcome.fromValue(outcome),
        completedBy = completedBy,
        declineReason = declineReason,
        budgetId = budgetId,
        survey = survey?.toDomain()
    )
}

internal fun SiteSurveyDto.toDomain() = SiteSurvey(
    lengthM = lengthM,
    widthM = widthM,
    shallowDepthM = shallowDepthM,
    deepDepthM = deepDepthM,
    estimatedVolumeM3 = estimatedVolumeM3,
    viabilityChecklist = viabilityChecklist,
    fieldNotes = fieldNotes,
    projectTags = projectTags
)

internal fun PoolReadingDto.toDomain() = PoolReading(
    id = id,
    appointmentId = appointmentId,
    poolId = poolId,
    phLevel = phLevel,
    chlorinePpm = chlorinePpm,
    temperatureC = temperatureC,
    salinityGl = salinityGl,
    timestamp = timestamp?.toInstantCompat()
)

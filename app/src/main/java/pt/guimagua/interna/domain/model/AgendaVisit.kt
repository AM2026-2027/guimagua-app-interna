package pt.guimagua.interna.domain.model

import java.time.Instant

/**
 * Visita da agenda do técnico, já com os dados da piscina, do cliente e do serviço.
 * Os campos opcionais ficam a `null` quando o documento ligado não existe ou não foi possível lê-lo.
 */
data class AgendaVisit(
    val appointmentId: String,
    val start: Instant,
    /** Fim previsto (ver [pt.guimagua.interna.domain.agenda.AgendaRules.expectedEnd]). */
    val end: Instant,
    /** `null` quando o valor guardado não é um estado conhecido. */
    val status: AppointmentStatus?,
    val serviceType: ServiceType?,
    val serviceName: String?,
    val clientName: String?,
    val clientPhone: String?,
    val poolName: String?,
    val poolVolumeM3: Double?,
    val treatmentType: String?,
    /** Morada da piscina (`pools.local_address`), não a morada de faturação do cliente. */
    val address: String?,
    val notes: String,
)

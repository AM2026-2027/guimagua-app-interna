package pt.guimagua.interna.domain.intervention

import pt.guimagua.interna.domain.diagnosis.Diagnosis
import pt.guimagua.interna.domain.diagnosis.QuoteItem
import java.time.Instant

/**
 * Equipamento avariado (`tickets.anomalies[].equipment`, D-20). O [summaryLabel] vai para o texto
 * `tickets.description`, que é o que o backoffice mostra; por isso fica em PT-PT, como dado e não como UI.
 */
enum class Equipment(val firestoreValue: String, val summaryLabel: String) {
    FILTRATION_PUMP("filtration_pump", "Bomba de filtração"),
    FILTER("filter", "Filtro"),
    SALT_CHLORINATOR("salt_chlorinator", "Eletrólise de sal"),
    HEATING("heating", "Aquecimento"),
    LIGHTING("lighting", "Iluminação"),
    ELECTRICAL_PANEL("electrical_panel", "Quadro elétrico"),
    CLEANING_ROBOT("cleaning_robot", "Robot de limpeza"),
    STRUCTURE("structure", "Estrutura/revestimento"),
    OTHER("other", "Outro");

    companion object {
        fun fromFirestore(value: String?): Equipment? = entries.firstOrNull { it.firestoreValue == value }
    }
}

/** Urgência da avaria e prioridade do ticket (`low`, `normal`, `high`). */
enum class AnomalyPriority(val firestoreValue: String) {
    LOW("low"),
    NORMAL("normal"),
    HIGH("high");

    companion object {
        fun fromFirestore(value: String?): AnomalyPriority? = entries.firstOrNull { it.firestoreValue == value }
    }
}

/** Quem reportou a avaria (`anomalies[].reported_by_role`). */
enum class ReporterRole(val firestoreValue: String) {
    TECHNICIAN("technician"),
    CLIENT("client");

    companion object {
        fun fromFirestore(value: String?): ReporterRole? = entries.firstOrNull { it.firestoreValue == value }
    }
}

/** Estado base do ticket (`tickets.status`). */
enum class TicketStatus(val firestoreValue: String) {
    PENDING("pending"),
    IN_ANALYSIS("in_analysis"),
    RESPONDED("responded");

    companion object {
        fun fromFirestore(value: String?): TicketStatus? = entries.firstOrNull { it.firestoreValue == value }
    }
}

/** Progresso do orçamento técnico (`tickets.quote_status`, D-20). */
enum class QuoteStatus(val firestoreValue: String) {
    AWAITING_DIAGNOSIS("awaiting_diagnosis"),
    NOT_CONFIRMED("not_confirmed"),
    AWAITING_SUPPLIER_PRICES("awaiting_supplier_prices"),
    READY("ready"),
    SENT_TO_CLIENT("sent_to_client"),
    ACCEPTED("accepted"),
    REJECTED("rejected"),
    PAID("paid"),
    REPAIR_SCHEDULED("repair_scheduled");

    companion object {
        fun fromFirestore(value: String?): QuoteStatus? = entries.firstOrNull { it.firestoreValue == value }
    }
}

/** Uma avaria dentro do ticket (`tickets.anomalies[]`). */
data class Anomaly(
    /** Opcional nos pedidos do cliente. */
    val equipment: Equipment?,
    val description: String,
    val priority: AnomalyPriority,
    /** `uid` de quem reportou; `null` nos pedidos antigos, anteriores ao agrupamento. */
    val reportedBy: String?,
    val reporterRole: ReporterRole?,
    /** Visita onde o técnico encontrou a avaria. */
    val appointmentId: String?,
    /** Caminhos no Storage (`tickets/{id}/anomaly_<epoch>.jpg`). */
    val photoPaths: List<String>,
    val reportedAt: Instant?,
)

/** Ticket de avaria (`tickets`, `category: 'breakdown'`) com as avarias agrupadas (D-20). */
data class AnomalyTicket(
    val id: String,
    val clientId: String,
    val poolId: String,
    /** `null` quando o valor guardado não é um estado conhecido. */
    val status: TicketStatus?,
    /** `null` quando não há valor (tickets antigos) ou o valor não é conhecido. */
    val quoteStatus: QuoteStatus?,
    /** Texto guardado no Firestore, mesmo que o valor não seja conhecido. */
    val rawQuoteStatus: String?,
    val priority: AnomalyPriority?,
    val description: String,
    val anomalies: List<Anomaly>,
    val photoPaths: List<String>,
    val createdAt: Instant?,
    /** `tickets.category`; nas consultas de avarias é sempre `breakdown`. */
    val category: String? = null,
    /** Diagnóstico da visita (D-20), quando já foi registado. */
    val diagnosis: Diagnosis? = null,
    val quoteItems: List<QuoteItem> = emptyList(),
)

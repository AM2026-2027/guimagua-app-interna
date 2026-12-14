package pt.guimagua.interna.data.repository

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import pt.guimagua.interna.domain.diagnosis.Diagnosis
import pt.guimagua.interna.domain.diagnosis.QuoteItem
import pt.guimagua.interna.domain.diagnosis.QuoteItemKind
import pt.guimagua.interna.domain.intervention.Anomaly
import pt.guimagua.interna.domain.intervention.AnomalyPriority
import pt.guimagua.interna.domain.intervention.AnomalyTicket
import pt.guimagua.interna.domain.intervention.Equipment
import pt.guimagua.interna.domain.intervention.QuoteStatus
import pt.guimagua.interna.domain.intervention.ReporterRole
import pt.guimagua.interna.domain.intervention.TicketStatus

/**
 * Leitura de um ticket de avaria (D-20), comum às anomalias e ao diagnóstico. Mapeamento manual: `anomalies`,
 * `diagnosis` e `quote_items` são mapas e listas de mapas, e os tickets antigos não os têm.
 */
internal fun DocumentSnapshot.toTicket(): AnomalyTicket? = runCatching {
    val rawQuoteStatus = getString("quote_status")
    AnomalyTicket(
        id = id,
        clientId = getString("client_id").orEmpty(),
        poolId = getString("pool_id").orEmpty(),
        status = TicketStatus.fromFirestore(getString("status")),
        quoteStatus = QuoteStatus.fromFirestore(rawQuoteStatus),
        rawQuoteStatus = rawQuoteStatus,
        priority = AnomalyPriority.fromFirestore(getString("priority")),
        description = getString("description").orEmpty(),
        anomalies = (get("anomalies") as? List<*>).orEmpty().mapNotNull { (it as? Map<*, *>)?.toAnomaly() },
        photoPaths = (get("photo_paths") as? List<*>).orEmpty().filterIsInstance<String>(),
        createdAt = getTimestamp("created_at")?.toDate()?.toInstant(),
        category = getString("category"),
        diagnosis = (get("diagnosis") as? Map<*, *>)?.toDiagnosis(),
        quoteItems = (get("quote_items") as? List<*>).orEmpty().mapNotNull { (it as? Map<*, *>)?.toQuoteItem() },
    )
}.getOrNull()

private fun Map<*, *>.toAnomaly(): Anomaly? {
    val description = (this["description"] as? String)?.takeIf { it.isNotBlank() } ?: return null
    return Anomaly(
        equipment = Equipment.fromFirestore(this["equipment"] as? String),
        description = description,
        priority = AnomalyPriority.fromFirestore(this["priority"] as? String) ?: AnomalyPriority.NORMAL,
        reportedBy = this["reported_by"] as? String,
        reporterRole = ReporterRole.fromFirestore(this["reported_by_role"] as? String),
        appointmentId = this["appointment_id"] as? String,
        photoPaths = (this["photo_paths"] as? List<*>).orEmpty().filterIsInstance<String>(),
        reportedAt = (this["reported_at"] as? Timestamp)?.toDate()?.toInstant(),
    )
}

private fun Map<*, *>.toDiagnosis(): Diagnosis? {
    val confirmed = this["confirmed"] as? Boolean ?: return null
    return Diagnosis(
        confirmed = confirmed,
        notes = (this["notes"] as? String).orEmpty(),
        appointmentId = this["appointment_id"] as? String,
        diagnosedBy = this["diagnosed_by"] as? String,
        diagnosedAt = (this["diagnosed_at"] as? Timestamp)?.toDate()?.toInstant(),
    )
}

/** Linhas com um `kind` desconhecido contam como "sem preço" para não se perderem. */
private fun Map<*, *>.toQuoteItem(): QuoteItem? {
    val description = (this["description"] as? String)?.takeIf { it.isNotBlank() } ?: return null
    return QuoteItem(
        kind = QuoteItemKind.fromFirestore(this["kind"] as? String) ?: QuoteItemKind.UNPRICED,
        description = description,
        quantity = (this["quantity"] as? Number)?.toDouble() ?: 1.0,
        unitPrice = (this["unit_price"] as? Number)?.toDouble(),
        consumableId = this["consumable_id"] as? String,
        serviceId = this["service_id"] as? String,
    )
}

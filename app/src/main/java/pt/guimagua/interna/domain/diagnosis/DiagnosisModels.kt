package pt.guimagua.interna.domain.diagnosis

import java.time.Instant

/**
 * Tipo de linha do orçamento técnico (`tickets.quote_items[].kind`, D-20):
 * - [PART]: peça do inventário com preço tabelado;
 * - [SERVICE]: serviço tabelado do catálogo (ex.: limpeza, manutenção preventiva);
 * - [LABOUR]: mão de obra escrita pelo técnico, com a descrição do trabalho e o valor;
 * - [UNPRICED]: artigo sem preço, que o backoffice pede ao fornecedor.
 */
enum class QuoteItemKind(val firestoreValue: String) {
    PART("part"),
    SERVICE("service"),
    LABOUR("labour"),
    UNPRICED("unpriced");

    companion object {
        fun fromFirestore(value: String?): QuoteItemKind? = entries.firstOrNull { it.firestoreValue == value }
    }
}

/** Linha do orçamento técnico. [unitPrice] em euros, com IVA incluído; `null` nas linhas sem preço. */
data class QuoteItem(
    val kind: QuoteItemKind,
    val description: String,
    val quantity: Double,
    val unitPrice: Double?,
    val consumableId: String? = null,
    val serviceId: String? = null,
)

/** Diagnóstico registado pelo técnico na visita (`tickets.diagnosis`, D-20). */
data class Diagnosis(
    val confirmed: Boolean,
    val notes: String,
    val appointmentId: String?,
    val diagnosedBy: String?,
    val diagnosedAt: Instant?,
)

/** Diagnóstico a ser preenchido no ecrã. [confirmed] fica `null` até o técnico escolher. */
data class DiagnosisDraft(
    val confirmed: Boolean? = null,
    val notes: String = "",
    val items: List<QuoteItem> = emptyList(),
)

/** Motivos para não deixar registar o diagnóstico. */
enum class DiagnosisError {
    NOT_IN_PROGRESS,

    /** O ticket já foi diagnosticado (ou não é uma avaria à espera de diagnóstico). */
    NOT_AWAITING,
    CONFIRMATION_MISSING,
    NOTES_TOO_SHORT,
    NOTES_TOO_LONG,

    /** Avaria confirmada sem nenhuma linha no orçamento. */
    ITEMS_MISSING,
    TOO_MANY_ITEMS,
}

/** Motivos para não aceitar uma linha de mão de obra ou de artigo sem preço. */
enum class QuoteLineError {
    DESCRIPTION_TOO_SHORT,
    DESCRIPTION_TOO_LONG,
    PRICE_INVALID,
    QUANTITY_INVALID,
}

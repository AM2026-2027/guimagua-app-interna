package pt.guimagua.interna.ui.intervention

import androidx.annotation.StringRes
import pt.guimagua.interna.R
import pt.guimagua.interna.domain.diagnosis.DiagnosisError
import pt.guimagua.interna.domain.diagnosis.QuoteItemKind
import pt.guimagua.interna.domain.diagnosis.QuoteLineError
import pt.guimagua.interna.domain.intervention.QuoteStatus
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

private val PT_PT: Locale = Locale.forLanguageTag("pt-PT")

/** Euros em PT-PT (ex.: "1 234,50 €"). Os valores do orçamento já incluem IVA (D-20). */
fun formatEuros(value: Double): String =
    NumberFormat.getCurrencyInstance(PT_PT).apply { currency = Currency.getInstance("EUR") }.format(value)

fun formatQuantity(value: Double): String =
    NumberFormat.getNumberInstance(PT_PT).apply { maximumFractionDigits = 2 }.format(value)

@StringRes
fun QuoteItemKind.labelRes(): Int = when (this) {
    QuoteItemKind.PART -> R.string.diagnosis_kind_part
    QuoteItemKind.SERVICE -> R.string.diagnosis_kind_service
    QuoteItemKind.LABOUR -> R.string.diagnosis_kind_labour
    QuoteItemKind.UNPRICED -> R.string.diagnosis_kind_unpriced
}

@StringRes
fun QuoteSheetMode.buttonRes(): Int = when (this) {
    QuoteSheetMode.PART -> R.string.diagnosis_add_part
    QuoteSheetMode.SERVICE -> R.string.diagnosis_add_service
    QuoteSheetMode.LABOUR -> R.string.diagnosis_add_labour
    QuoteSheetMode.UNPRICED -> R.string.diagnosis_add_unpriced
}

@StringRes
fun QuoteSheetMode.titleRes(): Int = when (this) {
    QuoteSheetMode.PART -> R.string.diagnosis_sheet_part
    QuoteSheetMode.SERVICE -> R.string.diagnosis_sheet_service
    QuoteSheetMode.LABOUR -> R.string.diagnosis_sheet_labour
    QuoteSheetMode.UNPRICED -> R.string.diagnosis_sheet_unpriced
}

fun DiagnosisError.isNotesError(): Boolean = this == DiagnosisError.NOTES_TOO_SHORT || this == DiagnosisError.NOTES_TOO_LONG

@StringRes
fun DiagnosisError.messageRes(): Int = when (this) {
    DiagnosisError.NOT_IN_PROGRESS -> R.string.diagnosis_error_not_in_progress
    DiagnosisError.NOT_AWAITING -> R.string.diagnosis_error_not_awaiting
    DiagnosisError.CONFIRMATION_MISSING -> R.string.diagnosis_error_confirmation
    DiagnosisError.NOTES_TOO_SHORT -> R.string.diagnosis_error_notes_short
    DiagnosisError.NOTES_TOO_LONG -> R.string.diagnosis_error_notes_long
    DiagnosisError.ITEMS_MISSING -> R.string.diagnosis_error_items
    DiagnosisError.TOO_MANY_ITEMS -> R.string.diagnosis_error_too_many
}

@StringRes
fun QuoteLineError.messageRes(): Int = when (this) {
    QuoteLineError.DESCRIPTION_TOO_SHORT -> R.string.diagnosis_line_error_short
    QuoteLineError.DESCRIPTION_TOO_LONG -> R.string.diagnosis_line_error_long
    QuoteLineError.PRICE_INVALID -> R.string.diagnosis_line_error_price
    QuoteLineError.QUANTITY_INVALID -> R.string.diagnosis_line_error_quantity
}

/** Onde o pedido ficou depois do diagnóstico. */
@StringRes
fun QuoteStatus.diagnosisStatusRes(): Int = when (this) {
    QuoteStatus.NOT_CONFIRMED -> R.string.diagnosis_status_not_confirmed
    QuoteStatus.AWAITING_SUPPLIER_PRICES -> R.string.diagnosis_status_awaiting_prices
    QuoteStatus.READY -> R.string.diagnosis_status_ready
    else -> R.string.diagnosis_status_backoffice
}

@StringRes
fun DiagnosisMessage.messageRes(): Int = when (this) {
    DiagnosisMessage.REGISTERED -> R.string.diagnosis_message_registered
    DiagnosisMessage.WRITE_DENIED -> R.string.diagnosis_message_denied
    DiagnosisMessage.WRITE_FAILED -> R.string.diagnosis_message_failed
    DiagnosisMessage.CATALOG_FAILED -> R.string.diagnosis_message_catalog
}

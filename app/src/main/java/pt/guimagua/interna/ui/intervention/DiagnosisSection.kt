package pt.guimagua.interna.ui.intervention

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import pt.guimagua.interna.R
import pt.guimagua.interna.domain.diagnosis.Diagnosis
import pt.guimagua.interna.domain.diagnosis.DiagnosisRules
import pt.guimagua.interna.domain.diagnosis.QuoteItem
import pt.guimagua.interna.domain.diagnosis.QuoteItemKind
import pt.guimagua.interna.domain.intervention.QuoteStatus
import pt.guimagua.interna.domain.model.AppointmentStatus
import pt.guimagua.interna.ui.components.FormErrorMessage

/** Ações do diagnóstico e do painel das linhas do orçamento. */
data class DiagnosisActions(
    val onConfirmedChange: (Boolean) -> Unit = {},
    val onNotesChange: (String) -> Unit = {},
    val onOpenSheet: (QuoteSheetMode) -> Unit = {},
    val onChangeQuantity: (Int, Int) -> Unit = { _, _ -> },
    val onRemoveItem: (Int) -> Unit = {},
    val onRegister: () -> Unit = {},
    val onConfirmRegister: () -> Unit = {},
    val onDismissConfirm: () -> Unit = {},
    val sheet: QuoteSheetActions = QuoteSheetActions(),
    val onMessageShown: () -> Unit = {},
)

/**
 * Diagnóstico da avaria (D-20, passos 3a–3c), na visita marcada a partir do pedido: confirmar a avaria,
 * escrever o diagnóstico e, se confirmada, montar o orçamento para mostrar ao cliente (valores com IVA).
 */
@Composable
fun DiagnosisSection(
    diagnosis: DiagnosisUiState,
    actions: DiagnosisActions,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
) {
    val registered = diagnosis.ticket?.diagnosis
    InterventionSection(
        title = stringResource(R.string.diagnosis_title),
        subtitle = stringResource(R.string.diagnosis_subtitle),
        badge = stringResource(if (registered != null) R.string.diagnosis_badge_done else R.string.diagnosis_badge_pending),
        expanded = expanded,
        onToggle = onToggleExpanded,
    ) {
        AnomalySummary(diagnosis)
        when {
            registered != null -> RegisteredSummary(registered, diagnosis.ticket?.quoteItems.orEmpty(), diagnosis.ticket?.quoteStatus)
            diagnosis.status != AppointmentStatus.IN_PROGRESS -> Hint(stringResource(R.string.diagnosis_after_checkin))
            else -> DiagnosisForm(diagnosis, actions)
        }
    }

    if (diagnosis.confirming) {
        RegisterDialog(diagnosis, onConfirm = actions.onConfirmRegister, onDismiss = actions.onDismissConfirm)
    }
}

/** As avarias do pedido, em texto; as fotografias estão na secção "Anomalias". */
@Composable
private fun AnomalySummary(diagnosis: DiagnosisUiState) {
    val anomalies = diagnosis.ticket?.anomalies.orEmpty()
    if (anomalies.isEmpty()) {
        diagnosis.ticket?.description?.takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        return
    }
    Text(
        text = pluralStringResource(R.plurals.diagnosis_anomalies, anomalies.size, anomalies.size),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
    )
    anomalies.forEach { anomaly ->
        val equipment = anomaly.equipment?.let { stringResource(it.labelRes()) + ": " }.orEmpty()
        Text(text = "• $equipment${anomaly.description}", style = MaterialTheme.typography.bodyMedium)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DiagnosisForm(diagnosis: DiagnosisUiState, actions: DiagnosisActions) {
    val draft = diagnosis.draft
    val errors = diagnosis.errors
    Text(text = stringResource(R.string.diagnosis_confirm_question), style = MaterialTheme.typography.titleSmall)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = draft.confirmed == true,
            onClick = { actions.onConfirmedChange(true) },
            label = { Text(stringResource(R.string.diagnosis_confirmed_yes)) },
            modifier = Modifier.heightIn(min = 48.dp),
        )
        FilterChip(
            selected = draft.confirmed == false,
            onClick = { actions.onConfirmedChange(false) },
            label = { Text(stringResource(R.string.diagnosis_confirmed_no)) },
            modifier = Modifier.heightIn(min = 48.dp),
        )
    }
    OutlinedTextField(
        value = draft.notes,
        onValueChange = actions.onNotesChange,
        modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp),
        label = { Text(stringResource(R.string.diagnosis_notes_label)) },
        placeholder = { Text(stringResource(R.string.diagnosis_notes_placeholder)) },
        isError = errors.any { it.isNotesError() },
        supportingText = {
            Text(stringResource(R.string.diagnosis_notes_counter, draft.notes.trim().length, DiagnosisRules.NOTES_MAX_LENGTH))
        },
    )

    if (draft.confirmed == true) {
        HorizontalDivider()
        Text(text = stringResource(R.string.diagnosis_quote_title), style = MaterialTheme.typography.titleSmall)
        if (draft.items.isEmpty()) Hint(stringResource(R.string.diagnosis_quote_empty))
        draft.items.forEachIndexed { index, item -> QuoteLine(index, item, actions) }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            QuoteSheetMode.entries.forEach { mode ->
                OutlinedButton(
                    onClick = { actions.onOpenSheet(mode) },
                    enabled = draft.items.size < DiagnosisRules.MAX_ITEMS,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text(stringResource(mode.buttonRes())) }
            }
        }
        if (draft.items.isNotEmpty()) QuoteTotal(diagnosis.total, diagnosis.unpriced)
    }

    errors.forEach { FormErrorMessage(stringResource(it.messageRes())) }
    Button(onClick = actions.onRegister, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
        Text(stringResource(R.string.diagnosis_register))
    }
    Hint(stringResource(R.string.diagnosis_register_note))
}

@Composable
private fun QuoteLine(index: Int, item: QuoteItem, actions: DiagnosisActions) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = item.description, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = stringResource(item.kind.labelRes()),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = { actions.onRemoveItem(index) }) {
                    Icon(
                        painterResource(R.drawable.ic_delete),
                        contentDescription = stringResource(R.string.diagnosis_remove_line, item.description),
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                // A mão de obra já é o valor total do trabalho: não tem quantidade.
                if (item.kind != QuoteItemKind.LABOUR) {
                    QuantityButton("−", stringResource(R.string.consumables_decrease_description, item.description)) {
                        actions.onChangeQuantity(index, -1)
                    }
                    Text(
                        text = formatQuantity(item.quantity),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    QuantityButton("+", stringResource(R.string.consumables_increase_description, item.description)) {
                        actions.onChangeQuantity(index, 1)
                    }
                }
                Text(
                    text = DiagnosisRules.lineTotal(item)?.let(::formatEuros) ?: stringResource(R.string.diagnosis_no_price),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.End,
                    color = if (item.unitPrice == null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
private fun QuoteTotal(total: Double, unpriced: Int) {
    HorizontalDivider()
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(if (unpriced > 0) R.string.diagnosis_total_partial else R.string.diagnosis_total),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = formatEuros(total),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )
    }
    Hint(stringResource(R.string.diagnosis_vat_note))
    if (unpriced > 0) {
        Text(
            text = pluralStringResource(R.plurals.diagnosis_unpriced_warning, unpriced, unpriced),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
        )
    }
}

/** Depois de registado: só leitura. */
@Composable
private fun RegisteredSummary(diagnosis: Diagnosis, items: List<QuoteItem>, quoteStatus: QuoteStatus?) {
    Text(
        text = stringResource(if (diagnosis.confirmed) R.string.diagnosis_result_confirmed else R.string.diagnosis_result_not_confirmed),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
    )
    Text(text = diagnosis.notes, style = MaterialTheme.typography.bodyMedium)
    items.forEach { item ->
        Row {
            Text(
                text = if (item.kind == QuoteItemKind.LABOUR) item.description else "${formatQuantity(item.quantity)} × ${item.description}",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = DiagnosisRules.lineTotal(item)?.let(::formatEuros) ?: stringResource(R.string.diagnosis_no_price),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
    if (items.isNotEmpty()) QuoteTotal(DiagnosisRules.total(items), DiagnosisRules.unpricedCount(items))
    quoteStatus?.let { Hint(stringResource(it.diagnosisStatusRes())) }
}

@Composable
private fun RegisterDialog(diagnosis: DiagnosisUiState, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val text = when (diagnosis.outcome) {
        QuoteStatus.NOT_CONFIRMED -> stringResource(R.string.diagnosis_dialog_not_confirmed)
        QuoteStatus.AWAITING_SUPPLIER_PRICES ->
            pluralStringResource(R.plurals.diagnosis_dialog_awaiting_prices, diagnosis.unpriced, diagnosis.unpriced)
        else -> stringResource(R.string.diagnosis_dialog_ready, formatEuros(diagnosis.total))
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.diagnosis_dialog_title)) },
        text = { Text(text) },
        confirmButton = {
            TextButton(onClick = onConfirm, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.diagnosis_dialog_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

@Composable
private fun Hint(text: String) {
    Text(text = text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

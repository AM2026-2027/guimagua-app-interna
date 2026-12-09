package pt.guimagua.interna.ui.intervention

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import pt.guimagua.interna.R
import pt.guimagua.interna.domain.diagnosis.QuoteLineError
import pt.guimagua.interna.ui.components.FormErrorMessage

/** Ações do painel "Acrescentar ao orçamento". */
data class QuoteSheetActions(
    val onQueryChange: (String) -> Unit = {},
    val onDescriptionChange: (String) -> Unit = {},
    val onPriceChange: (String) -> Unit = {},
    val onQuantityChange: (Int) -> Unit = {},
    val onPickPart: (String) -> Unit = {},
    val onPickService: (String) -> Unit = {},
    val onAddManual: () -> Unit = {},
    val onDismiss: () -> Unit = {},
)

/**
 * Painel para acrescentar uma linha ao orçamento técnico: peça do inventário, serviço tabelado (ex.: limpeza,
 * manutenção preventiva), mão de obra escrita pelo técnico, ou artigo sem preço para o backoffice completar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuoteItemSheet(diagnosis: DiagnosisUiState, sheet: QuoteSheetState, actions: QuoteSheetActions) {
    ModalBottomSheet(
        onDismissRequest = actions.onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(sheet.mode.titleRes()),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = actions.onDismiss) {
                    Icon(painterResource(R.drawable.ic_close), contentDescription = stringResource(R.string.close))
                }
            }
            when (sheet.mode) {
                QuoteSheetMode.PART -> CatalogPicker(
                    query = sheet.query,
                    loading = diagnosis.catalogLoading,
                    rows = diagnosis.partResults.map { CatalogRow(it.id, it.name, it.unitPrice) },
                    emptyRes = if (sheet.query.isBlank()) R.string.diagnosis_part_hint else R.string.diagnosis_catalog_empty,
                    showRows = sheet.query.isNotBlank(),
                    actions = actions,
                    onPick = actions.onPickPart,
                )
                QuoteSheetMode.SERVICE -> CatalogPicker(
                    query = sheet.query,
                    loading = diagnosis.catalogLoading,
                    rows = diagnosis.serviceResults.map { CatalogRow(it.id, it.name, it.basePrice) },
                    emptyRes = R.string.diagnosis_catalog_empty,
                    showRows = true,
                    actions = actions,
                    onPick = actions.onPickService,
                )
                QuoteSheetMode.LABOUR, QuoteSheetMode.UNPRICED -> ManualLine(sheet, diagnosis.sheetErrors, actions)
            }
        }
    }
}

private data class CatalogRow(val id: String, val name: String, val price: Double?)

@Composable
private fun CatalogPicker(
    query: String,
    loading: Boolean,
    rows: List<CatalogRow>,
    emptyRes: Int,
    showRows: Boolean,
    actions: QuoteSheetActions,
    onPick: (String) -> Unit,
) {
    OutlinedTextField(
        value = query,
        onValueChange = actions.onQueryChange,
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
        placeholder = { Text(stringResource(R.string.diagnosis_search_placeholder)) },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
    )
    when {
        loading -> CircularProgressIndicator()
        !showRows || rows.isEmpty() -> Text(
            text = stringResource(emptyRes),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        else -> rows.forEach { row ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clickable(role = Role.Button) { onPick(row.id) }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = row.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Text(
                    text = row.price?.let(::formatEuros) ?: stringResource(R.string.diagnosis_no_price),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (row.price == null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                )
            }
            HorizontalDivider()
        }
    }
    Text(
        text = stringResource(R.string.diagnosis_catalog_note),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun ManualLine(sheet: QuoteSheetState, errors: List<QuoteLineError>, actions: QuoteSheetActions) {
    val labour = sheet.mode == QuoteSheetMode.LABOUR
    OutlinedTextField(
        value = sheet.description,
        onValueChange = actions.onDescriptionChange,
        modifier = Modifier.fillMaxWidth().heightIn(min = if (labour) 120.dp else 56.dp),
        label = { Text(stringResource(if (labour) R.string.diagnosis_labour_description else R.string.diagnosis_unpriced_description)) },
        placeholder = { Text(stringResource(if (labour) R.string.diagnosis_labour_placeholder else R.string.diagnosis_unpriced_placeholder)) },
        isError = errors.any { it == QuoteLineError.DESCRIPTION_TOO_SHORT || it == QuoteLineError.DESCRIPTION_TOO_LONG },
        singleLine = !labour,
    )
    if (labour) {
        OutlinedTextField(
            value = sheet.price,
            onValueChange = actions.onPriceChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.diagnosis_labour_price)) },
            suffix = { Text("€") },
            singleLine = true,
            isError = QuoteLineError.PRICE_INVALID in errors,
            supportingText = { Text(stringResource(R.string.diagnosis_vat_note)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
        )
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(text = stringResource(R.string.diagnosis_quantity), style = MaterialTheme.typography.bodyMedium)
            QuantityButton("−", stringResource(R.string.diagnosis_quantity_decrease)) { actions.onQuantityChange(-1) }
            Text(text = sheet.quantity.toString(), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            QuantityButton("+", stringResource(R.string.diagnosis_quantity_increase)) { actions.onQuantityChange(1) }
        }
        Text(
            text = stringResource(R.string.diagnosis_unpriced_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    errors.forEach { FormErrorMessage(stringResource(it.messageRes())) }
    Button(onClick = actions.onAddManual, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
        Text(stringResource(R.string.diagnosis_add_line))
    }
}

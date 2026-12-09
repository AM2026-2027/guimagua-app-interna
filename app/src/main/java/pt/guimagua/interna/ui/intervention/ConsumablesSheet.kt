package pt.guimagua.interna.ui.intervention

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import pt.guimagua.interna.R
import pt.guimagua.interna.domain.consumables.ConsumableUsageRules
import pt.guimagua.interna.domain.consumables.DraftItem
import pt.guimagua.interna.domain.model.Consumable

/** Ações do painel "Registar consumo". */
data class ConsumablesSheetActions(
    val onQueryChange: (String) -> Unit = {},
    val onAdd: (String, Int) -> Unit = { _, _ -> },
    val onChange: (String, Int) -> Unit = { _, _ -> },
    val onRemove: (String) -> Unit = {},
    val onDismiss: () -> Unit = {},
    val onSave: () -> Unit = {},
)

/**
 * Painel inferior para registar os produtos gastos (protótipo `registo-consumiveis.png`).
 * O stock não é abatido aqui: só ao concluir a intervenção, num batch (D-10, RNF-TEC02).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConsumablesSheet(
    sheet: ConsumablesSheetState,
    catalog: Map<String, Consumable>,
    searchResults: List<Consumable>,
    suggestions: List<DraftItem>,
    actions: ConsumablesSheetActions,
) {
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
            SheetHeader(onDismiss = actions.onDismiss)
            OutlinedTextField(
                value = sheet.query,
                onValueChange = actions.onQueryChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
                placeholder = { Text(stringResource(R.string.consumables_search_placeholder)) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            )
            if (sheet.query.isNotBlank()) SearchResults(searchResults, actions.onAdd)

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.consumables_selected_title),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = pluralStringResource(R.plurals.consumables_products, sheet.items.size, sheet.items.size),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            if (sheet.items.isEmpty()) {
                Text(
                    text = stringResource(R.string.consumables_selected_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            sheet.items.forEach { item ->
                SelectedItem(
                    item = item,
                    consumable = catalog[item.consumableId],
                    showStockLimit = sheet.stockLimitFor == item.consumableId,
                    actions = actions,
                )
            }

            if (suggestions.isNotEmpty()) QuickAdd(suggestions, catalog, actions.onAdd)

            HorizontalDivider()
            val totals = sheet.totals
            Text(
                text = stringResource(
                    R.string.consumables_total,
                    pluralStringResource(R.plurals.consumables_products, totals.products, totals.products),
                    pluralStringResource(R.plurals.consumables_units, totals.units, totals.units),
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = stringResource(R.string.consumables_stock_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = actions.onDismiss, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.cancel))
                }
                Button(onClick = actions.onSave, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.save))
                }
            }
        }
    }
}

@Composable
private fun SheetHeader(onDismiss: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.consumables_sheet_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = stringResource(R.string.consumables_sheet_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onDismiss) {
            Icon(painterResource(R.drawable.ic_close), contentDescription = stringResource(R.string.close))
        }
    }
}

@Composable
private fun SearchResults(results: List<Consumable>, onAdd: (String, Int) -> Unit) {
    if (results.isEmpty()) {
        Text(
            text = stringResource(R.string.consumables_search_empty),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    Column {
        results.forEach { consumable ->
            val label = stringResource(R.string.consumables_add_description, consumable.name)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(role = Role.Button, onClickLabel = label) { onAdd(consumable.id, 1) }
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = consumable.name, style = MaterialTheme.typography.bodyMedium)
                    StockLine(consumable)
                }
                Text(text = "+", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun SelectedItem(
    item: DraftItem,
    consumable: Consumable?,
    showStockLimit: Boolean,
    actions: ConsumablesSheetActions,
) {
    val name = consumable?.name ?: stringResource(R.string.consumables_unknown)
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    consumable?.let { StockLine(it) }
                }
                IconButton(onClick = { actions.onRemove(item.consumableId) }) {
                    Icon(
                        painterResource(R.drawable.ic_delete),
                        contentDescription = stringResource(R.string.consumables_remove_description, name),
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                QuantityButton("−", stringResource(R.string.consumables_decrease_description, name)) {
                    actions.onChange(item.consumableId, -1)
                }
                Text(
                    text = quantityWithUnit(item.quantity, consumable?.unit),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                QuantityButton("+", stringResource(R.string.consumables_increase_description, name)) {
                    actions.onChange(item.consumableId, 1)
                }
            }
            if (showStockLimit && consumable != null) {
                Text(
                    text = stringResource(
                        R.string.consumables_stock_limit,
                        quantityWithUnit(ConsumableUsageRules.maxQuantity(consumable) ?: 0, consumable.unit),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuickAdd(suggestions: List<DraftItem>, catalog: Map<String, Consumable>, onAdd: (String, Int) -> Unit) {
    Text(
        text = stringResource(R.string.consumables_quick_add),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        suggestions.forEach { suggestion ->
            val consumable = catalog[suggestion.consumableId] ?: return@forEach
            AssistChip(
                onClick = { onAdd(suggestion.consumableId, suggestion.quantity) },
                label = { Text("+ ${quantityWithUnit(suggestion.quantity, consumable.unit)} ${consumable.name}") },
            )
        }
    }
}

@Composable
private fun StockLine(consumable: Consumable) {
    Text(
        text = stringResource(
            R.string.consumables_stock,
            quantityWithUnit(ConsumableUsageRules.formatQuantity(consumable.stockQuantity), consumable.unit),
        ),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
internal fun QuantityButton(symbol: String, description: String, onClick: () -> Unit) {
    OutlinedIconButton(
        onClick = onClick,
        modifier = Modifier.semantics { contentDescription = description },
    ) {
        Text(text = symbol, style = MaterialTheme.typography.titleLarge, modifier = Modifier.clearAndSetSemantics { })
    }
}

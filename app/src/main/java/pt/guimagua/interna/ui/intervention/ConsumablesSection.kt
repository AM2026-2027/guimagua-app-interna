package pt.guimagua.interna.ui.intervention

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pt.guimagua.interna.R

/** Bloco "Produtos aplicados" (card #100): o que já foi registado e o botão para abrir o painel. */
@Composable
fun ConsumablesSection(
    lines: List<UsedLine>,
    enabled: Boolean,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onOpen: () -> Unit,
) {
    InterventionSection(
        title = stringResource(R.string.consumables_title),
        subtitle = stringResource(R.string.consumables_subtitle),
        badge = if (lines.isEmpty()) null else pluralStringResource(R.plurals.consumables_products, lines.size, lines.size),
        expanded = expanded,
        onToggle = onToggleExpanded,
    ) {
        if (lines.isEmpty()) {
            Text(
                text = stringResource(R.string.consumables_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        lines.forEach { line ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = line.consumable?.name ?: stringResource(R.string.consumables_unknown),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = quantityWithUnit(line.quantity, line.consumable?.unit),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        OutlinedButton(
            onClick = onOpen,
            enabled = enabled,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
        ) {
            Text(stringResource(R.string.consumables_open))
        }
    }
}

/** Ex.: "2 L"; sem unidade conhecida, só o número. */
internal fun quantityWithUnit(quantity: Any, unit: String?): String =
    if (unit.isNullOrBlank()) quantity.toString() else "$quantity $unit"

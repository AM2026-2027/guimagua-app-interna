package pt.guimagua.interna.ui.intervention

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import pt.guimagua.interna.R
import pt.guimagua.interna.domain.intervention.ChecklistItem
import pt.guimagua.interna.domain.intervention.InterventionRules

/** Bloco 1: checklist do serviço. Cada toque é gravado logo (o backoffice vê o progresso ao vivo). */
@Composable
fun ChecklistSection(
    items: List<ChecklistItem>,
    enabled: Boolean,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onToggleItem: (String, Boolean) -> Unit,
) {
    InterventionSection(
        title = stringResource(R.string.intervention_checklist_title),
        subtitle = stringResource(R.string.intervention_checklist_subtitle),
        badge = if (items.isEmpty()) null else stringResource(
            R.string.intervention_checklist_badge,
            InterventionRules.completedCount(items),
            items.size,
        ),
        expanded = expanded,
        onToggle = onToggleExpanded,
    ) {
        if (items.isEmpty()) {
            Text(
                text = stringResource(R.string.intervention_checklist_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@InterventionSection
        }
        val percent = InterventionRules.progressPercent(items)
        Text(
            text = stringResource(R.string.intervention_checklist_progress, percent),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LinearProgressIndicator(progress = { percent / 100f }, modifier = Modifier.fillMaxWidth())
        items.forEach { item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .toggleable(
                        value = item.done,
                        enabled = enabled,
                        role = Role.Checkbox,
                        onValueChange = { onToggleItem(item.task, it) },
                    ),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(checked = item.done, onCheckedChange = null, enabled = enabled)
                Text(text = item.task, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            }
        }
    }
}

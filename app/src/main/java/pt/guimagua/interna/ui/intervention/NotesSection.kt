package pt.guimagua.interna.ui.intervention

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import pt.guimagua.interna.R
import pt.guimagua.interna.domain.intervention.InterventionRules

/** Bloco 3: notas do técnico para o relatório (`appointments.tech_notes`), gravadas automaticamente. */
@Composable
fun NotesSection(
    notes: String,
    enabled: Boolean,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onNotesChange: (String) -> Unit,
) {
    InterventionSection(
        title = stringResource(R.string.intervention_notes_title),
        subtitle = stringResource(R.string.intervention_notes_subtitle),
        expanded = expanded,
        onToggle = onToggleExpanded,
    ) {
        OutlinedTextField(
            value = notes,
            onValueChange = onNotesChange,
            enabled = enabled,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 120.dp),
            label = { Text(stringResource(R.string.intervention_notes_label)) },
            placeholder = { Text(stringResource(R.string.intervention_notes_placeholder)) },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            supportingText = {
                Text(stringResource(R.string.intervention_notes_counter, notes.length, InterventionRules.NOTES_MAX_LENGTH))
            },
        )
    }
}

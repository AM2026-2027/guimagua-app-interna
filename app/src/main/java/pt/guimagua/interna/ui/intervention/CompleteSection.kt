package pt.guimagua.interna.ui.intervention

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import pt.guimagua.interna.R
import pt.guimagua.interna.domain.intervention.ClosureBlocker
import pt.guimagua.interna.domain.intervention.InterventionRules
import pt.guimagua.interna.domain.intervention.PhotoRules
import pt.guimagua.interna.domain.intervention.ReadingKind
import pt.guimagua.interna.ui.components.FormErrorMessage

/** O que falta para concluir (depois da primeira tentativa) e o botão "Concluir intervenção". */
@Composable
fun CompleteSection(blockers: List<ClosureBlocker>, showBlockers: Boolean, onComplete: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (showBlockers) blockers.forEach { FormErrorMessage(stringResource(it.messageRes())) }
        Button(onClick = onComplete, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
            Text(stringResource(R.string.complete_button))
        }
        Text(
            text = stringResource(R.string.complete_autosave_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Confirmação com o resumo do que vai ser gravado. */
@Composable
fun CompleteDialog(uiState: InterventionUiState, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val details = uiState.details ?: return
    val checklist = details.checklist
    val pending = checklist.count { !it.done }
    val readings = ReadingKind.entries
        .filter { uiState.readings.valueOf(it).isNotBlank() }
        // map é inline, por isso pode chamar stringResource; o joinToString não.
        .map { kind ->
            val unit = kind.unitRes()?.let { " " + stringResource(it) }.orEmpty()
            "${stringResource(kind.labelRes())} ${uiState.readings.valueOf(kind)}$unit"
        }
        .joinToString(" · ")
    val products = uiState.usedLines.size
    val photos = PhotoRules.evidence(details.appointment.photoPaths).size
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.complete_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    stringResource(
                        R.string.complete_summary_tasks,
                        InterventionRules.completedCount(checklist),
                        checklist.size,
                    ),
                )
                if (pending > 0) {
                    Text(
                        text = pluralStringResource(R.plurals.complete_pending_tasks, pending, pending),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Text(stringResource(R.string.complete_summary_readings, readings))
                Text(pluralStringResource(R.plurals.complete_summary_products, products, products))
                Text(pluralStringResource(R.plurals.complete_summary_photos, photos, photos))
                Text(
                    text = stringResource(R.string.complete_stock_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.complete_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

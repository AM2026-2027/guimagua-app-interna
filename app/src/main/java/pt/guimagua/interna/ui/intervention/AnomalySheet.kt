package pt.guimagua.interna.ui.intervention

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import pt.guimagua.interna.R
import pt.guimagua.interna.domain.intervention.AnomalyError
import pt.guimagua.interna.domain.intervention.AnomalyPriority
import pt.guimagua.interna.domain.intervention.AnomalyRules
import pt.guimagua.interna.domain.intervention.Equipment

/**
 * Painel "Reportar anomalia" (RF-TEC04): equipamento, descrição, urgência e fotografias.
 * O pedido junta-se ao ticket de avaria aberto da piscina, se existir (D-20).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AnomalySheet(
    sheet: AnomalySheetState,
    errors: Set<AnomalyError>,
    actions: AnomalyActions,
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.anomaly_sheet_title),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = actions.onDismiss) {
                    Icon(painterResource(R.drawable.ic_close), contentDescription = stringResource(R.string.close))
                }
            }

            Text(text = stringResource(R.string.anomaly_equipment_label), style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Equipment.entries.forEach { equipment ->
                    FilterChip(
                        selected = sheet.equipment == equipment,
                        onClick = { actions.onEquipmentChange(equipment) },
                        label = { Text(stringResource(equipment.labelRes())) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
            if (AnomalyError.EQUIPMENT_MISSING in errors) ErrorText(stringResource(R.string.anomaly_equipment_missing))

            val descriptionError = when {
                AnomalyError.DESCRIPTION_TOO_SHORT in errors -> stringResource(R.string.anomaly_description_short, AnomalyRules.MIN_DESCRIPTION)
                AnomalyError.DESCRIPTION_TOO_LONG in errors -> stringResource(R.string.anomaly_description_long, AnomalyRules.MAX_DESCRIPTION)
                else -> null
            }
            OutlinedTextField(
                value = sheet.description,
                onValueChange = actions.onDescriptionChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.anomaly_description_label)) },
                placeholder = { Text(stringResource(R.string.anomaly_description_placeholder)) },
                minLines = 3,
                isError = descriptionError != null,
                supportingText = {
                    Text(
                        descriptionError ?: stringResource(
                            R.string.anomaly_description_counter,
                            sheet.description.trim().length,
                            AnomalyRules.MAX_DESCRIPTION,
                        ),
                    )
                },
            )

            Text(text = stringResource(R.string.anomaly_priority_label), style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AnomalyPriority.entries.forEach { priority ->
                    FilterChip(
                        selected = sheet.priority == priority,
                        onClick = { actions.onPriorityChange(priority) },
                        label = { Text(stringResource(priority.labelRes())) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }

            Text(
                text = stringResource(R.string.anomaly_photos_label, sheet.photos.size, AnomalyRules.MAX_PHOTOS),
                style = MaterialTheme.typography.titleSmall,
            )
            if (sheet.photos.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    sheet.photos.forEachIndexed { index, photo ->
                        DraftPhoto(photo, index + 1, onRemove = { actions.onRemovePhoto(photo.path) })
                    }
                }
            }
            OutlinedButton(
                onClick = actions.onTakePhoto,
                enabled = sheet.canAddPhoto,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Icon(painterResource(R.drawable.ic_photo_camera), contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text(stringResource(R.string.anomaly_add_photo))
            }

            Text(
                text = stringResource(R.string.anomaly_sheet_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = actions.onDismiss, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.cancel))
                }
                Button(onClick = actions.onSubmit, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.anomaly_submit))
                }
            }
            Spacer(Modifier.size(8.dp))
        }
    }
}

@Composable
private fun DraftPhoto(photo: LocalPreview, number: Int, onRemove: () -> Unit) {
    val description = stringResource(R.string.anomaly_photo_description, number)
    Box(modifier = Modifier.size(96.dp)) {
        LocalImage(photo, contentDescription = description, modifier = Modifier.fillMaxSize())
        IconButton(onClick = onRemove, modifier = Modifier.align(Alignment.TopEnd)) {
            Icon(
                painterResource(R.drawable.ic_delete),
                contentDescription = stringResource(R.string.anomaly_remove_photo, description),
                tint = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun ErrorText(text: String) {
    Text(text = text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
}

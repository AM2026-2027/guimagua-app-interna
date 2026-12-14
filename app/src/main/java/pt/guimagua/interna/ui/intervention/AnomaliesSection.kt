package pt.guimagua.interna.ui.intervention

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pt.guimagua.interna.R
import pt.guimagua.interna.domain.intervention.AnomalyPriority
import pt.guimagua.interna.domain.intervention.AnomalyRules
import pt.guimagua.interna.domain.intervention.Equipment
import pt.guimagua.interna.domain.intervention.TicketStatus
import pt.guimagua.interna.domain.model.AppointmentStatus
import pt.guimagua.interna.domain.model.DataError

/** Ações do bloco "Anomalias" e do painel "Reportar anomalia". */
data class AnomalyActions(
    val onReport: () -> Unit = {},
    val onRetryUpload: (String) -> Unit = {},
    val onEquipmentChange: (Equipment) -> Unit = {},
    val onDescriptionChange: (String) -> Unit = {},
    val onPriorityChange: (AnomalyPriority) -> Unit = {},
    val onTakePhoto: () -> Unit = {},
    val onRemovePhoto: (String) -> Unit = {},
    val onDismiss: () -> Unit = {},
    val onSubmit: () -> Unit = {},
    val onMessageShown: () -> Unit = {},
)

/**
 * Bloco "Anomalias" (RF-TEC04, D-20): o pedido de avaria aberto da piscina, com as avarias do técnico e do
 * cliente agrupadas, e o botão para reportar uma avaria nova.
 */
@Composable
fun AnomaliesSection(
    anomaly: AnomalyUiState,
    actions: AnomalyActions,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
) {
    val items = anomaly.items
    InterventionSection(
        title = stringResource(R.string.anomaly_title),
        subtitle = stringResource(R.string.anomaly_subtitle),
        badge = if (items.isEmpty()) null else pluralStringResource(R.plurals.anomaly_count, items.size, items.size),
        expanded = expanded,
        onToggle = onToggleExpanded,
    ) {
        anomaly.loadError?.let { error ->
            Text(
                text = stringResource(if (error == DataError.PERMISSION_DENIED) R.string.anomaly_load_denied else R.string.anomaly_load_failed),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
        val ticket = anomaly.ticket
        if (ticket == null) {
            Text(
                text = stringResource(R.string.anomaly_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Text(
                text = stringResource(R.string.anomaly_ticket_status, stringResource(ticket.status.labelRes())),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = stringResource(R.string.anomaly_grouped_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            items.forEach { item -> AnomalyCard(item, actions.onRetryUpload) }
        }
        if (anomaly.status == AppointmentStatus.IN_PROGRESS) {
            OutlinedButton(
                onClick = actions.onReport,
                enabled = anomaly.canReport,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Icon(painterResource(R.drawable.ic_report), contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text(stringResource(R.string.anomaly_report))
            }
            if (anomaly.limitReached) {
                Text(
                    text = stringResource(R.string.anomaly_limit_reached, AnomalyRules.MAX_PER_VISIT),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AnomalyCard(item: AnomalyItemView, onRetry: (String) -> Unit) {
    val anomaly = item.anomaly
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(anomaly.equipment?.labelRes() ?: R.string.anomaly_client_request),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                PriorityTag(anomaly.priority)
            }
            Text(text = anomaly.description, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = stringResource(item.origin.labelRes()),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (item.photos.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item.photos.forEachIndexed { index, photo -> AnomalyPhotoThumb(photo, index + 1, onRetry) }
                }
            }
        }
    }
}

@Composable
private fun PriorityTag(priority: AnomalyPriority) {
    val high = priority == AnomalyPriority.HIGH
    Surface(
        color = if (high) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
        contentColor = if (high) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer,
        shape = MaterialTheme.shapes.small,
    ) {
        Text(
            text = stringResource(R.string.anomaly_priority_tag, stringResource(priority.labelRes())),
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun AnomalyPhotoThumb(photo: AnomalyPhotoView, number: Int, onRetry: (String) -> Unit) {
    val description = stringResource(R.string.anomaly_photo_description, number)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier.size(88.dp).background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            val preview = photo.preview
            when {
                preview != null -> LocalImage(preview, contentDescription = description, modifier = Modifier.fillMaxSize())
                photo.unavailable -> Text(
                    text = stringResource(R.string.anomaly_photo_unavailable),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(4.dp),
                )
                else -> CircularProgressIndicator(modifier = Modifier.size(24.dp))
            }
            if (photo.isUploading) CircularProgressIndicator(modifier = Modifier.size(32.dp))
        }
        if (photo.hasFailed) {
            TextButton(onClick = { onRetry(photo.storagePath) }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.evidence_retry))
            }
        }
    }
}

@StringRes
fun Equipment.labelRes(): Int = when (this) {
    Equipment.FILTRATION_PUMP -> R.string.anomaly_equipment_filtration_pump
    Equipment.FILTER -> R.string.anomaly_equipment_filter
    Equipment.SALT_CHLORINATOR -> R.string.anomaly_equipment_salt_chlorinator
    Equipment.HEATING -> R.string.anomaly_equipment_heating
    Equipment.LIGHTING -> R.string.anomaly_equipment_lighting
    Equipment.ELECTRICAL_PANEL -> R.string.anomaly_equipment_electrical_panel
    Equipment.CLEANING_ROBOT -> R.string.anomaly_equipment_cleaning_robot
    Equipment.STRUCTURE -> R.string.anomaly_equipment_structure
    Equipment.OTHER -> R.string.anomaly_equipment_other
}

@StringRes
fun AnomalyPriority.labelRes(): Int = when (this) {
    AnomalyPriority.LOW -> R.string.anomaly_priority_low
    AnomalyPriority.NORMAL -> R.string.anomaly_priority_normal
    AnomalyPriority.HIGH -> R.string.anomaly_priority_high
}

@StringRes
private fun AnomalyOrigin.labelRes(): Int = when (this) {
    AnomalyOrigin.THIS_VISIT -> R.string.anomaly_origin_this_visit
    AnomalyOrigin.OTHER_VISIT -> R.string.anomaly_origin_other_visit
    AnomalyOrigin.CLIENT -> R.string.anomaly_origin_client
}

@StringRes
private fun TicketStatus?.labelRes(): Int = when (this) {
    TicketStatus.PENDING -> R.string.anomaly_status_pending
    TicketStatus.IN_ANALYSIS -> R.string.anomaly_status_in_analysis
    TicketStatus.RESPONDED -> R.string.anomaly_status_responded
    null -> R.string.anomaly_status_unknown
}

@StringRes
fun AnomalyMessage.messageRes(): Int = when (this) {
    AnomalyMessage.SENT -> R.string.anomaly_sent
    AnomalyMessage.NOT_IN_PROGRESS -> R.string.anomaly_not_in_progress
    AnomalyMessage.LIMIT_REACHED -> R.string.anomaly_limit_message
    AnomalyMessage.WRITE_DENIED -> R.string.anomaly_write_denied
    AnomalyMessage.WRITE_FAILED -> R.string.anomaly_write_failed
    AnomalyMessage.CAPTURE_FAILED -> R.string.evidence_capture_failed
    AnomalyMessage.CAMERA_UNAVAILABLE -> R.string.evidence_camera_unavailable
}

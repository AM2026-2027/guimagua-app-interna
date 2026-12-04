package pt.guimagua.interna.ui.agenda

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import pt.guimagua.interna.R
import pt.guimagua.interna.core.time.LisbonTime
import pt.guimagua.interna.domain.model.AgendaVisit
import pt.guimagua.interna.domain.model.AppointmentStatus
import pt.guimagua.interna.domain.model.ServiceType
import pt.guimagua.interna.ui.theme.GuimaguaTheme
import java.text.NumberFormat
import java.time.Instant
import java.util.Locale

/** Cartão de uma visita da agenda (protótipo `agenda-do-dia.png`). */
@Composable
fun VisitCard(
    visit: AgendaVisit,
    onOpenMaps: (String) -> Unit,
    onCall: (String) -> Unit,
    onOpenIntervention: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isCancelled = visit.status == AppointmentStatus.CANCELLED
    // Os atalhos só fazem sentido enquanto a visita está por fazer ou a decorrer.
    val showActions = visit.status != AppointmentStatus.COMPLETED && !isCancelled
    val clientName = visit.clientName ?: stringResource(R.string.agenda_client_unknown)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (isCancelled) 0.6f else 1f),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Tag(
                    text = stringResource(
                        R.string.agenda_time_range,
                        LisbonTime.formatTime(visit.start),
                        LisbonTime.formatTime(visit.end),
                    ),
                    container = MaterialTheme.colorScheme.background,
                    content = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Tag(
                    text = stringResource(visit.serviceType.labelRes()).uppercase(Locale.forLanguageTag("pt-PT")),
                    container = MaterialTheme.colorScheme.primaryContainer,
                    content = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Spacer(Modifier.weight(1f))
                StatusTag(visit.status)
            }

            Text(
                text = clientName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            poolLine(visit)?.let { line ->
                Text(text = line, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
            }
            visit.serviceName?.let { Text(text = it, style = MaterialTheme.typography.bodyMedium) }
            if (visit.notes.isNotEmpty()) {
                Text(
                    text = visit.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            visit.address?.let { address ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_location),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = address,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (showActions && (visit.address != null || visit.clientPhone != null)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    visit.address?.let { address ->
                        Button(
                            onClick = { onOpenMaps(address) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_navigation),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.size(8.dp))
                            Text(stringResource(R.string.agenda_open_maps))
                        }
                    }
                    visit.clientPhone?.let { phone ->
                        OutlinedIconButton(
                            onClick = { onCall(phone) },
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_phone),
                                contentDescription = stringResource(R.string.agenda_call_client, clientName),
                            )
                        }
                    }
                }
            }
            if (showActions) {
                val inProgress = visit.status == AppointmentStatus.IN_PROGRESS
                FilledTonalButton(
                    onClick = { onOpenIntervention(visit.appointmentId) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                ) {
                    Text(stringResource(if (inProgress) R.string.agenda_continue_intervention else R.string.agenda_start_intervention))
                }
            }
        }
    }
}

@Composable
private fun StatusTag(status: AppointmentStatus?) {
    val colors = MaterialTheme.colorScheme
    val (container, content) = when (status) {
        AppointmentStatus.IN_PROGRESS -> colors.primary to colors.onPrimary
        AppointmentStatus.COMPLETED -> colors.primaryContainer to colors.onPrimaryContainer
        AppointmentStatus.CANCELLED -> colors.background to colors.error
        AppointmentStatus.SCHEDULED, null -> colors.background to colors.onSurfaceVariant
    }
    Tag(text = stringResource(status.labelRes()), container = container, content = content)
}

@Composable
private fun Tag(text: String, container: Color, content: Color) {
    Surface(color = container, contentColor = content, shape = MaterialTheme.shapes.small) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

/** Ex.: "Piscina Exterior · 120 m³ · Sal". */
@Composable
private fun poolLine(visit: AgendaVisit): String? {
    val volume = visit.poolVolumeM3?.let { stringResource(R.string.agenda_volume, formatVolume(it)) }
    return listOfNotNull(visit.poolName, volume, visit.treatmentType)
        .takeIf { it.isNotEmpty() }
        ?.joinToString(" · ")
}

private fun formatVolume(volume: Double): String =
    NumberFormat.getNumberInstance(Locale.forLanguageTag("pt-PT"))
        .apply { maximumFractionDigits = 1 }
        .format(volume)

internal fun previewVisit(
    id: String,
    hour: Int,
    status: AppointmentStatus?,
    type: ServiceType? = ServiceType.MAINTENANCE,
) = AgendaVisit(
    appointmentId = id,
    start = Instant.parse("2026-10-24T${hour.toString().padStart(2, '0')}:00:00Z"),
    end = Instant.parse("2026-10-24T${(hour + 1).toString().padStart(2, '0')}:15:00Z"),
    status = status,
    serviceType = type,
    serviceName = "Manutenção semanal",
    clientName = "Quinta da Penha",
    clientPhone = "912345678",
    poolName = "Piscina Exterior",
    poolVolumeM3 = 120.0,
    treatmentType = "Sal",
    address = "Estrada da Penha, Encosta da Penha, Guimarães",
    notes = "Substituição da areia do filtro e revisão das válvulas.",
)

@Preview(showBackground = true)
@Composable
private fun VisitCardPreview() {
    GuimaguaTheme {
        VisitCard(visit = previewVisit("a", 9, AppointmentStatus.SCHEDULED), onOpenMaps = {}, onCall = {}, onOpenIntervention = {}, modifier = Modifier.padding(16.dp))
    }
}

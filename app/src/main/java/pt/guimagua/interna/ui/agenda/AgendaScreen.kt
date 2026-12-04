package pt.guimagua.interna.ui.agenda

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pt.guimagua.interna.R
import pt.guimagua.interna.core.time.LisbonTime
import pt.guimagua.interna.domain.agenda.AgendaRules
import pt.guimagua.interna.domain.agenda.DayAgenda
import pt.guimagua.interna.domain.agenda.DaySummary
import pt.guimagua.interna.domain.model.AppointmentStatus
import pt.guimagua.interna.domain.model.ServiceType
import pt.guimagua.interna.ui.components.FormErrorMessage
import pt.guimagua.interna.ui.theme.GuimaguaTheme
import java.time.LocalDate
import java.util.Locale

@Composable
fun AgendaRoute(
    onOpenIntervention: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AgendaViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    AgendaScreen(
        uiState = uiState,
        onDaySelected = viewModel::onDaySelected,
        onRetry = viewModel::onRetry,
        onOpenMaps = { address -> context.openInMaps(address) },
        onCall = { phone -> context.dialPhone(phone) },
        onOpenIntervention = onOpenIntervention,
        modifier = modifier,
    )
}

/** Agenda do técnico (card #98, RF-TEC01): visitas do dia por ordem cronológica. */
@Composable
fun AgendaScreen(
    uiState: AgendaUiState,
    onDaySelected: (LocalDate) -> Unit,
    onRetry: () -> Unit,
    onOpenMaps: (String) -> Unit,
    onCall: (String) -> Unit,
    onOpenIntervention: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { AgendaHeader(uiState) }
        item { WeekStrip(uiState, onDaySelected) }

        val agenda = uiState.agenda
        when {
            uiState.isLoading -> item {
                Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            uiState.failure != null -> item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    FormErrorMessage(stringResource(uiState.failure.messageRes()))
                    OutlinedButton(onClick = onRetry, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.agenda_retry))
                    }
                }
            }
            agenda != null -> {
                if (agenda.fromCache) item { Notice(stringResource(R.string.agenda_offline)) }
                if (agenda.detailsUnavailable) item { Notice(stringResource(R.string.agenda_details_unavailable)) }
                item { SummaryCard(agenda.summary) }
                item {
                    Text(
                        text = stringResource(R.string.agenda_route_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                if (agenda.visits.isEmpty()) {
                    item {
                        Text(
                            text = stringResource(R.string.agenda_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                        )
                    }
                } else {
                    items(agenda.visits, key = { it.appointmentId }) { visit ->
                        VisitCard(visit = visit, onOpenMaps = onOpenMaps, onCall = onCall, onOpenIntervention = onOpenIntervention)
                    }
                }
            }
        }
    }
}

@Composable
private fun AgendaHeader(uiState: AgendaUiState) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = uiState.staffName?.let { stringResource(R.string.agenda_greeting, it) }
                ?: stringResource(R.string.agenda_greeting_no_name),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            val dayHeader = LisbonTime.formatDayHeader(uiState.selectedDay)
            Text(
                text = if (uiState.isToday) stringResource(R.string.agenda_today_header, dayHeader) else dayHeader.capitalized(),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(R.string.agenda_week, uiState.weekNumber),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Dias da semana atual; tocar num dia mostra a agenda desse dia. */
@Composable
private fun WeekStrip(uiState: AgendaUiState, onDaySelected: (LocalDate) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        uiState.weekDays.forEach { day ->
            val selected = day == uiState.selectedDay
            val colors = MaterialTheme.colorScheme
            val description = LisbonTime.formatDayHeader(day)
            Surface(
                color = if (selected) colors.primary else colors.surface,
                contentColor = if (selected) colors.onPrimary else colors.onSurface,
                shape = MaterialTheme.shapes.medium,
                border = if (day == uiState.today && !selected) BorderStroke(1.dp, colors.primary) else BorderStroke(1.dp, colors.outline),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 56.dp)
                    .selectable(selected = selected, role = Role.Tab, onClick = { onDaySelected(day) })
                    .semantics(mergeDescendants = true) { contentDescription = description },
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(text = LisbonTime.formatWeekdayShort(day), style = MaterialTheme.typography.labelSmall)
                    Text(
                        text = day.dayOfMonth.toString(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(summary: DaySummary) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = pluralStringResource(R.plurals.agenda_visits_count, summary.total, summary.total),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(R.string.agenda_completed_percent, summary.completedPercent),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            LinearProgressIndicator(
                progress = { summary.completedPercent / 100f },
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = stringResource(R.string.agenda_summary_legend, summary.completed, summary.inProgress, summary.pending),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Notice(text: String) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(text = text, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
    }
}

private fun String.capitalized(): String =
    replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.forLanguageTag("pt-PT")) else it.toString() }

@Preview(name = "Com visitas", showBackground = true, heightDp = 1100)
@Composable
private fun AgendaScreenPreview() {
    val visits = listOf(
        previewVisit("a", 8, AppointmentStatus.COMPLETED),
        previewVisit("b", 10, AppointmentStatus.IN_PROGRESS, ServiceType.COMMERCIAL_SURVEY),
        previewVisit("c", 13, AppointmentStatus.SCHEDULED, ServiceType.REPAIR),
        previewVisit("d", 15, AppointmentStatus.CANCELLED),
    )
    GuimaguaTheme {
        AgendaScreen(
            uiState = AgendaUiState(
                today = LocalDate.of(2026, 10, 24),
                staffName = "João Pereira",
                isLoading = false,
                agenda = DayAgenda(visits, AgendaRules.summarize(visits), fromCache = true, detailsUnavailable = false),
            ),
            onDaySelected = {},
            onRetry = {},
            onOpenMaps = {},
            onCall = {},
            onOpenIntervention = {},
        )
    }
}

@Preview(name = "Sem visitas", showBackground = true)
@Composable
private fun AgendaScreenEmptyPreview() {
    GuimaguaTheme {
        AgendaScreen(
            uiState = AgendaUiState(
                today = LocalDate.of(2026, 10, 24),
                staffName = "João Pereira",
                isLoading = false,
                agenda = DayAgenda(emptyList(), AgendaRules.summarize(emptyList()), fromCache = false, detailsUnavailable = false),
            ),
            onDaySelected = {},
            onRetry = {},
            onOpenMaps = {},
            onCall = {},
            onOpenIntervention = {},
        )
    }
}

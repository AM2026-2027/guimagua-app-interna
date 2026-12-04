package pt.guimagua.interna.ui.intervention

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pt.guimagua.interna.R
import pt.guimagua.interna.core.time.LisbonTime
import pt.guimagua.interna.domain.intervention.InterventionDetails
import pt.guimagua.interna.domain.intervention.InterventionRules
import pt.guimagua.interna.domain.intervention.ReadingKind
import pt.guimagua.interna.domain.intervention.ReadingsInput
import pt.guimagua.interna.domain.model.Appointment
import pt.guimagua.interna.domain.model.AppointmentStatus
import pt.guimagua.interna.domain.model.Client
import pt.guimagua.interna.domain.model.DataError
import pt.guimagua.interna.domain.model.Pool
import pt.guimagua.interna.domain.model.Service
import pt.guimagua.interna.domain.model.ServiceType
import pt.guimagua.interna.ui.agenda.dialPhone
import pt.guimagua.interna.ui.agenda.labelRes
import pt.guimagua.interna.ui.agenda.openInMaps
import pt.guimagua.interna.ui.components.FormErrorMessage
import pt.guimagua.interna.ui.theme.GuimaguaTheme
import java.time.Instant

@Composable
fun InterventionRoute(
    onBack: () -> Unit,
    viewModel: InterventionViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    InterventionScreen(
        uiState = uiState,
        actions = InterventionActions(
            onBack = onBack,
            onStart = viewModel::onStart,
            onChecklistToggle = viewModel::onChecklistToggle,
            onReadingChange = viewModel::onReadingChange,
            onPhStep = viewModel::onPhStep,
            onNotesChange = viewModel::onNotesChange,
            onOpenConsumables = viewModel::onOpenConsumables,
            consumables = ConsumablesSheetActions(
                onQueryChange = viewModel::onConsumablesQueryChange,
                onAdd = viewModel::onAddConsumable,
                onChange = viewModel::onChangeConsumable,
                onRemove = viewModel::onRemoveConsumable,
                onDismiss = viewModel::onDismissConsumables,
                onSave = viewModel::onSaveConsumables,
            ),
            onCall = { context.dialPhone(it) },
            onOpenMaps = { context.openInMaps(it) },
            onMessageShown = viewModel::onMessageShown,
        ),
    )
}

/** Ações do ecrã, agrupadas para o Composable não ter uma lista enorme de parâmetros. */
data class InterventionActions(
    val onBack: () -> Unit = {},
    val onStart: () -> Unit = {},
    val onChecklistToggle: (String, Boolean) -> Unit = { _, _ -> },
    val onReadingChange: (ReadingKind, String) -> Unit = { _, _ -> },
    val onPhStep: (Int) -> Unit = {},
    val onNotesChange: (String) -> Unit = {},
    val onOpenConsumables: () -> Unit = {},
    val consumables: ConsumablesSheetActions = ConsumablesSheetActions(),
    val onCall: (String) -> Unit = {},
    val onOpenMaps: (String) -> Unit = {},
    val onMessageShown: () -> Unit = {},
)

/** Execução do serviço (card #99, RF-TEC01/RF-TEC02): check-in, checklist, leituras e notas. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InterventionScreen(
    uiState: InterventionUiState,
    actions: InterventionActions,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val message = uiState.message?.let { stringResource(it.messageRes()) }
    LaunchedEffect(message) {
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            actions.onMessageShown()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.intervention_title)) },
                navigationIcon = {
                    IconButton(onClick = actions.onBack) {
                        Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = stringResource(R.string.back))
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        val details = uiState.details
        when {
            uiState.isLoading -> Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            uiState.notFound -> CenteredMessage(stringResource(R.string.intervention_not_found), Modifier.padding(innerPadding))
            details == null -> CenteredMessage(
                stringResource((uiState.failure ?: DataError.UNKNOWN).interventionMessageRes()),
                Modifier.padding(innerPadding),
            )
            else -> InterventionContent(uiState, details, actions, Modifier.padding(innerPadding))
        }
    }
}

@Composable
private fun InterventionContent(
    uiState: InterventionUiState,
    details: InterventionDetails,
    actions: InterventionActions,
    modifier: Modifier = Modifier,
) {
    var checklistExpanded by rememberSaveable { mutableStateOf(true) }
    var readingsExpanded by rememberSaveable { mutableStateOf(true) }
    var notesExpanded by rememberSaveable { mutableStateOf(true) }
    var consumablesExpanded by rememberSaveable { mutableStateOf(true) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        InterventionHeader(details, actions)
        StatusPanel(uiState, actions.onStart)
        if (details.detailsUnavailable) Notice(stringResource(R.string.intervention_details_unavailable))
        ChecklistSection(
            items = details.checklist,
            enabled = uiState.isEditable,
            expanded = checklistExpanded,
            onToggleExpanded = { checklistExpanded = !checklistExpanded },
            onToggleItem = actions.onChecklistToggle,
        )
        ReadingsSection(
            uiState = uiState,
            expanded = readingsExpanded,
            onToggleExpanded = { readingsExpanded = !readingsExpanded },
            onReadingChange = actions.onReadingChange,
            onPhStep = actions.onPhStep,
        )
        ConsumablesSection(
            lines = uiState.usedLines,
            enabled = uiState.isEditable,
            expanded = consumablesExpanded,
            onToggleExpanded = { consumablesExpanded = !consumablesExpanded },
            onOpen = actions.onOpenConsumables,
        )
        NotesSection(
            notes = uiState.notes,
            enabled = uiState.isEditable,
            expanded = notesExpanded,
            onToggleExpanded = { notesExpanded = !notesExpanded },
            onNotesChange = actions.onNotesChange,
        )
    }

    uiState.consumablesSheet?.let { sheet ->
        ConsumablesSheet(
            sheet = sheet,
            catalog = uiState.catalog,
            searchResults = uiState.searchResults,
            suggestions = uiState.suggestions,
            actions = actions.consumables,
        )
    }
}

@Composable
private fun InterventionHeader(details: InterventionDetails, actions: InterventionActions) {
    val appointment = details.appointment
    val clientName = details.client?.name ?: stringResource(R.string.agenda_client_unknown)
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = stringResource(appointment.status.labelRes()).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
            )
            Text(text = clientName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            details.pool?.localAddress?.takeIf { it.isNotBlank() }?.let { address ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(painterResource(R.drawable.ic_location), contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(text = address, style = MaterialTheme.typography.bodySmall)
                }
            }
            val serviceLine = listOfNotNull(
                stringResource(details.service?.type.labelRes()),
                details.service?.name?.takeIf { it.isNotBlank() },
            ).distinct().joinToString(" · ")
            Text(text = serviceLine, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
            appointment.checkinTimestamp?.let {
                Text(
                    text = stringResource(R.string.intervention_checkin_at, LisbonTime.formatTime(it)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            appointment.notes.takeIf { it.isNotBlank() }?.let {
                Text(
                    text = stringResource(R.string.intervention_schedule_notes, it.trim()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            val phone = details.client?.phone?.takeIf { it.isNotBlank() }
            val address = details.pool?.localAddress?.takeIf { it.isNotBlank() }
            if (phone != null || address != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    phone?.let {
                        OutlinedButton(onClick = { actions.onCall(it) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Icon(painterResource(R.drawable.ic_phone), contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(8.dp))
                            Text(stringResource(R.string.intervention_call))
                        }
                    }
                    address?.let {
                        OutlinedButton(onClick = { actions.onOpenMaps(it) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Icon(painterResource(R.drawable.ic_navigation), contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(8.dp))
                            Text(stringResource(R.string.intervention_maps))
                        }
                    }
                }
            }
        }
    }
}

/** Check-in (visita agendada) ou aviso de visita concluída/cancelada. */
@Composable
private fun StatusPanel(uiState: InterventionUiState, onStart: () -> Unit) {
    when (uiState.status) {
        AppointmentStatus.SCHEDULED -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(
                    if (uiState.isToday) R.string.intervention_checkin_explanation else R.string.intervention_blocked_not_today,
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
            uiState.startBlocker?.let { blocker ->
                val text = stringResource(blocker.messageRes())
                FormErrorMessage(uiState.otherClientName?.let { "$text ${stringResource(R.string.intervention_blocked_client, it)}" } ?: text)
            }
            Button(
                onClick = onStart,
                enabled = uiState.canStart,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                if (uiState.isStarting) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text(stringResource(R.string.intervention_checkin))
                }
            }
        }
        AppointmentStatus.IN_PROGRESS -> Unit
        AppointmentStatus.COMPLETED -> Notice(stringResource(R.string.intervention_completed))
        AppointmentStatus.CANCELLED -> Notice(stringResource(R.string.intervention_cancelled))
        null -> Notice(stringResource(R.string.intervention_unknown_status))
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

@Composable
private fun CenteredMessage(text: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(text = text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun previewDetails(status: AppointmentStatus): InterventionDetails {
    val appointment = Appointment(
        id = "a1", poolId = "p1", clientId = "c1", techId = "t1", serviceId = "s1",
        date = Instant.parse("2026-10-24T09:00:00Z"), endDate = null,
        checkinTimestamp = if (status == AppointmentStatus.IN_PROGRESS) Instant.parse("2026-10-24T09:14:00Z") else null,
        status = status, checklistResults = mapOf("Inspeção visual" to true), notes = "Cliente pede atenção ao skimmer.",
        anomalyReported = false, photoPaths = emptyList(), reportPdfPath = null, consumablesUsed = emptyList(),
        ticketId = null, clientName = "", techName = "", techNotes = "",
    )
    val service = Service(
        id = "s1", name = "Manutenção periódica", type = ServiceType.MAINTENANCE, defaultDurationMin = 60,
        checklistTemplate = listOf("Inspeção visual", "Limpeza do fundo", "Contralavagem do filtro"),
        baseConsumables = emptyList(), description = null, isActive = true,
    )
    return InterventionDetails(
        appointment = appointment,
        pool = Pool("p1", "c1", "Piscina Exterior", "Rua do Souto 112, Silvares, Guimarães", "10x5", 60.0, "Cloro", emptyList(), null, true),
        client = Client("c1", null, "Família Moreira", "moreira@example.com", "912345678", "", true),
        service = service,
        checklist = InterventionRules.checklist(service.checklistTemplate, appointment.checklistResults),
        detailsUnavailable = false,
    )
}

@Preview(name = "Em curso", showBackground = true, heightDp = 1400)
@Composable
private fun InterventionInProgressPreview() {
    GuimaguaTheme {
        InterventionScreen(
            uiState = InterventionUiState(
                isLoading = false,
                details = previewDetails(AppointmentStatus.IN_PROGRESS),
                isToday = true,
                readings = ReadingsInput(ph = "7,8", chlorine = "1,2", temperature = "26,5"),
            ),
            actions = InterventionActions(),
        )
    }
}

@Preview(name = "Por iniciar", showBackground = true, heightDp = 900)
@Composable
private fun InterventionScheduledPreview() {
    GuimaguaTheme {
        InterventionScreen(
            uiState = InterventionUiState(isLoading = false, details = previewDetails(AppointmentStatus.SCHEDULED), isToday = true),
            actions = InterventionActions(),
        )
    }
}

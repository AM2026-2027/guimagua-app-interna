package pt.guimagua.interna.ui.survey

import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pt.guimagua.interna.R
import pt.guimagua.interna.core.time.LisbonTime
import pt.guimagua.interna.domain.intervention.InterventionDetails
import pt.guimagua.interna.domain.intervention.InterventionRules
import pt.guimagua.interna.domain.model.Appointment
import pt.guimagua.interna.domain.model.AppointmentStatus
import pt.guimagua.interna.domain.model.Client
import pt.guimagua.interna.domain.model.DataError
import pt.guimagua.interna.domain.model.Service
import pt.guimagua.interna.domain.model.ServiceType
import pt.guimagua.interna.domain.survey.PoolShape
import pt.guimagua.interna.domain.survey.ProjectType
import pt.guimagua.interna.domain.survey.Survey
import pt.guimagua.interna.ui.agenda.dialPhone
import pt.guimagua.interna.ui.agenda.labelRes
import pt.guimagua.interna.ui.agenda.openInMaps
import pt.guimagua.interna.ui.components.FormErrorMessage
import pt.guimagua.interna.ui.intervention.ChecklistSection
import pt.guimagua.interna.ui.intervention.interventionMessageRes
import pt.guimagua.interna.ui.theme.GuimaguaTheme
import java.time.Instant

@Composable
fun SurveyRoute(
    onBack: () -> Unit,
    viewModel: SurveyViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Câmara do sistema: não precisa da permissão CAMERA.
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        viewModel.onCaptureResult(saved)
    }
    val onTakeSitePhoto: () -> Unit = {
        viewModel.onCaptureRequested()?.let { uri ->
            try {
                cameraLauncher.launch(uri.toUri())
            } catch (_: ActivityNotFoundException) {
                viewModel.onCameraUnavailable()
            }
        }
    }

    SurveyScreen(
        uiState = uiState,
        actions = SurveyActions(
            onBack = onBack,
            onStart = viewModel::onStart,
            onCall = { context.dialPhone(it) },
            onOpenMaps = { context.openInMaps(it) },
            onChecklistToggle = viewModel::onChecklistToggle,
            onProjectTypeChange = viewModel::onProjectTypeChange,
            onTakeSitePhoto = onTakeSitePhoto,
            onRetryUpload = viewModel::onRetryUpload,
            onPoolShapeChange = viewModel::onPoolShapeChange,
            onLengthChange = viewModel::onLengthChange,
            onWidthChange = viewModel::onWidthChange,
            onClientWishesChange = viewModel::onClientWishesChange,
            onGenerateSimulation = viewModel::onGenerateSimulation,
            onSelectCandidate = viewModel::onSelectCandidate,
            onSaveSimulation = viewModel::onSaveSimulation,
            onShowBefore = viewModel::onShowBefore,
            onFullScreen = viewModel::onFullScreen,
            onCompleteRequested = viewModel::onCompleteRequested,
            onConfirmCompletion = viewModel::onConfirmCompletion,
            onDismissCompletion = viewModel::onDismissCompletion,
            onMessageShown = viewModel::onMessageShown,
        ),
    )
}

/** Ações do ecrã, agrupadas para o Composable não ter uma lista enorme de parâmetros. */
data class SurveyActions(
    val onBack: () -> Unit = {},
    val onStart: () -> Unit = {},
    val onCall: (String) -> Unit = {},
    val onOpenMaps: (String) -> Unit = {},
    val onChecklistToggle: (String, Boolean) -> Unit = { _, _ -> },
    val onProjectTypeChange: (ProjectType) -> Unit = {},
    val onTakeSitePhoto: () -> Unit = {},
    val onRetryUpload: (String) -> Unit = {},
    val onPoolShapeChange: (PoolShape) -> Unit = {},
    val onLengthChange: (String) -> Unit = {},
    val onWidthChange: (String) -> Unit = {},
    val onClientWishesChange: (String) -> Unit = {},
    val onGenerateSimulation: () -> Unit = {},
    val onSelectCandidate: (Int) -> Unit = {},
    val onSaveSimulation: () -> Unit = {},
    val onShowBefore: (Boolean) -> Unit = {},
    val onFullScreen: (Boolean) -> Unit = {},
    val onCompleteRequested: () -> Unit = {},
    val onConfirmCompletion: () -> Unit = {},
    val onDismissCompletion: () -> Unit = {},
    val onMessageShown: () -> Unit = {},
)

/** Vistoria comercial (RF-COM01–03, D-21): levantamento no local e simulação da piscina pretendida. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SurveyScreen(uiState: SurveyUiState, actions: SurveyActions) {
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
                title = { Text(stringResource(R.string.survey_title)) },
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
            else -> SurveyContent(uiState, details, actions, Modifier.padding(innerPadding))
        }
    }
}

@Composable
private fun SurveyContent(
    uiState: SurveyUiState,
    details: InterventionDetails,
    actions: SurveyActions,
    modifier: Modifier = Modifier,
) {
    var projectExpanded by rememberSaveable { mutableStateOf(true) }
    var checklistExpanded by rememberSaveable { mutableStateOf(true) }
    var siteExpanded by rememberSaveable { mutableStateOf(true) }
    var poolExpanded by rememberSaveable { mutableStateOf(true) }
    var simulationExpanded by rememberSaveable { mutableStateOf(true) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SurveyHeader(details, actions)
        StatusPanel(uiState, actions.onStart)
        if (details.detailsUnavailable) Notice(stringResource(R.string.intervention_details_unavailable))
        ProjectTypeSection(
            uiState = uiState,
            expanded = projectExpanded,
            onToggleExpanded = { projectExpanded = !projectExpanded },
            onChange = actions.onProjectTypeChange,
        )
        ChecklistSection(
            items = details.checklist,
            enabled = uiState.isEditable,
            expanded = checklistExpanded,
            onToggleExpanded = { checklistExpanded = !checklistExpanded },
            onToggleItem = actions.onChecklistToggle,
        )
        if (uiState.status == AppointmentStatus.IN_PROGRESS || uiState.status == AppointmentStatus.COMPLETED) {
            SitePhotoSection(
                uiState = uiState,
                expanded = siteExpanded,
                onToggleExpanded = { siteExpanded = !siteExpanded },
                actions = actions,
            )
        }
        DesiredPoolSection(
            uiState = uiState,
            expanded = poolExpanded,
            onToggleExpanded = { poolExpanded = !poolExpanded },
            actions = actions,
        )
        if (uiState.status == AppointmentStatus.IN_PROGRESS || uiState.status == AppointmentStatus.COMPLETED) {
            SimulationSection(
                uiState = uiState,
                expanded = simulationExpanded,
                onToggleExpanded = { simulationExpanded = !simulationExpanded },
                actions = actions,
            )
        }
        if (uiState.status == AppointmentStatus.IN_PROGRESS) {
            SurveyCompleteSection(
                blockers = uiState.blockers,
                showBlockers = uiState.completionAttempted,
                onComplete = actions.onCompleteRequested,
            )
        }
    }

    if (uiState.confirmingCompletion) {
        SurveyCompleteDialog(uiState, onConfirm = actions.onConfirmCompletion, onDismiss = actions.onDismissCompletion)
    }
    if (uiState.fullScreen) {
        SimulationFullScreen(uiState, actions)
    }
}

@Composable
private fun SurveyHeader(details: InterventionDetails, actions: SurveyActions) {
    val appointment = details.appointment
    val clientName = details.client?.name?.takeIf { it.isNotBlank() }
        ?: appointment.clientName.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.agenda_client_unknown)
    val address = details.pool?.localAddress?.takeIf { it.isNotBlank() }
    val phone = details.client?.phone?.takeIf { it.isNotBlank() }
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
            address?.let {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(painterResource(R.drawable.ic_location), contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(text = it, style = MaterialTheme.typography.bodySmall)
                }
            }
            val serviceLine = listOfNotNull(
                stringResource(details.service?.type.labelRes()),
                details.service?.name?.takeIf { it.isNotBlank() },
            ).distinct().joinToString(" · ")
            Text(text = serviceLine, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
            appointment.checkinTimestamp?.let {
                Text(
                    text = stringResource(R.string.survey_started_at, LisbonTime.formatTime(it)),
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

/** Início da vistoria (visita agendada) ou aviso de visita concluída/cancelada. */
@Composable
private fun StatusPanel(uiState: SurveyUiState, onStart: () -> Unit) {
    when (uiState.status) {
        AppointmentStatus.SCHEDULED -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(if (uiState.isToday) R.string.survey_start_explanation else R.string.survey_blocked_not_today),
                style = MaterialTheme.typography.bodyMedium,
            )
            uiState.startBlocker?.let { blocker ->
                val text = stringResource(blocker.surveyMessageRes())
                FormErrorMessage(uiState.otherClientName?.let { "$text ${stringResource(R.string.intervention_blocked_client, it)}" } ?: text)
            }
            Button(onClick = onStart, enabled = uiState.canStart, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                if (uiState.isStarting) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text(stringResource(R.string.survey_start))
                }
            }
        }
        AppointmentStatus.IN_PROGRESS -> Unit
        AppointmentStatus.COMPLETED -> Notice(stringResource(R.string.survey_completed))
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
        id = "a1", poolId = "", clientId = "c1", techId = "u1", serviceId = "s1",
        date = Instant.parse("2026-12-09T10:00:00Z"), endDate = null,
        checkinTimestamp = if (status == AppointmentStatus.IN_PROGRESS) Instant.parse("2026-12-09T10:05:00Z") else null,
        status = status, checklistResults = mapOf("Acesso para máquinas" to true), notes = "",
        anomalyReported = false, photoPaths = emptyList(), reportPdfPath = null, consumablesUsed = emptyList(),
        ticketId = null, clientName = "", techName = "", techNotes = "",
    )
    val service = Service(
        id = "s1", name = "Vistoria para orçamento", type = ServiceType.COMMERCIAL_SURVEY, defaultDurationMin = 60,
        checklistTemplate = listOf("Acesso para máquinas", "Ponto de água", "Ponto de luz"),
        baseConsumables = emptyList(), description = null, isActive = true,
    )
    return InterventionDetails(
        appointment = appointment,
        pool = null,
        client = Client("c1", null, "Família Moreira", "moreira@example.com", "912345678", "", true),
        service = service,
        checklist = InterventionRules.checklist(service.checklistTemplate, appointment.checklistResults),
        detailsUnavailable = false,
    )
}

@Preview(name = "Em curso", showBackground = true, heightDp = 1800)
@Composable
private fun SurveyInProgressPreview() {
    GuimaguaTheme {
        SurveyScreen(
            uiState = SurveyUiState(
                appointmentId = "a1",
                isLoading = false,
                details = previewDetails(AppointmentStatus.IN_PROGRESS),
                isToday = true,
                survey = Survey(projectType = ProjectType.NEW_BUILD, poolShape = PoolShape.RECTANGULAR),
                lengthInput = "8",
                widthInput = "4",
            ),
            actions = SurveyActions(),
        )
    }
}

@Preview(name = "Por iniciar", showBackground = true, heightDp = 900)
@Composable
private fun SurveyScheduledPreview() {
    GuimaguaTheme {
        SurveyScreen(
            uiState = SurveyUiState(appointmentId = "a1", isLoading = false, details = previewDetails(AppointmentStatus.SCHEDULED), isToday = true),
            actions = SurveyActions(),
        )
    }
}

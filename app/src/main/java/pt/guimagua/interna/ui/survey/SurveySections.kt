package pt.guimagua.interna.ui.survey

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import pt.guimagua.interna.R
import pt.guimagua.interna.domain.intervention.InterventionRules
import pt.guimagua.interna.domain.survey.PoolShape
import pt.guimagua.interna.domain.survey.ProjectType
import pt.guimagua.interna.domain.survey.SimulationBlocker
import pt.guimagua.interna.domain.survey.SurveyBlocker
import pt.guimagua.interna.domain.survey.SurveyRules
import pt.guimagua.interna.ui.components.FormErrorMessage
import pt.guimagua.interna.ui.intervention.InterventionSection
import pt.guimagua.interna.ui.intervention.LocalImage
import pt.guimagua.interna.ui.intervention.LocalPreview
import pt.guimagua.interna.ui.intervention.PhotoBox
import pt.guimagua.interna.ui.intervention.SlotStatus

/** Tipo de projeto (obrigatório para concluir). */
@Composable
fun ProjectTypeSection(
    uiState: SurveyUiState,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onChange: (ProjectType) -> Unit,
) {
    InterventionSection(
        title = stringResource(R.string.survey_project_title),
        subtitle = stringResource(R.string.survey_project_subtitle),
        expanded = expanded,
        onToggle = onToggleExpanded,
    ) {
        ProjectType.entries.forEach { type ->
            OptionRow(
                label = stringResource(type.labelRes()),
                selected = uiState.survey.projectType == type,
                enabled = uiState.isEditable,
                onClick = { onChange(type) },
            )
        }
    }
}

/** Foto do local: uma só, substituível; é a base da simulação (D-21). */
@Composable
fun SitePhotoSection(
    uiState: SurveyUiState,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    actions: SurveyActions,
) {
    val slot = uiState.siteSlot
    InterventionSection(
        title = stringResource(R.string.survey_site_title),
        subtitle = stringResource(R.string.survey_site_subtitle),
        expanded = expanded,
        onToggle = onToggleExpanded,
    ) {
        Text(
            text = stringResource(R.string.survey_site_tip),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        PhotoBox(slot = slot, description = stringResource(R.string.survey_site_title), label = null)
        SlotStatus(slot, actions.onRetryUpload)
        OutlinedButton(
            onClick = actions.onTakeSitePhoto,
            enabled = uiState.isEditable && !slot.isUploading,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Icon(painterResource(R.drawable.ic_photo_camera), contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(8.dp))
            Text(stringResource(if (slot.attached || slot.preview != null) R.string.evidence_replace else R.string.evidence_take))
        }
    }
}

/** Piscina pretendida: orienta a simulação e o orçamento. Tudo opcional. */
@Composable
fun DesiredPoolSection(
    uiState: SurveyUiState,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    actions: SurveyActions,
) {
    InterventionSection(
        title = stringResource(R.string.survey_pool_title),
        subtitle = stringResource(R.string.survey_pool_subtitle),
        expanded = expanded,
        onToggle = onToggleExpanded,
    ) {
        Text(text = stringResource(R.string.survey_pool_shape), style = MaterialTheme.typography.labelLarge)
        PoolShape.entries.forEach { shape ->
            OptionRow(
                label = stringResource(shape.labelRes()),
                selected = uiState.survey.poolShape == shape,
                enabled = uiState.isEditable,
                onClick = { actions.onPoolShapeChange(shape) },
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DimensionField(
                value = uiState.lengthInput,
                label = stringResource(R.string.survey_pool_length),
                valid = uiState.lengthValid(),
                enabled = uiState.isEditable,
                onChange = actions.onLengthChange,
                modifier = Modifier.weight(1f),
            )
            DimensionField(
                value = uiState.widthInput,
                label = stringResource(R.string.survey_pool_width),
                valid = uiState.widthValid(),
                enabled = uiState.isEditable,
                onChange = actions.onWidthChange,
                modifier = Modifier.weight(1f),
            )
        }
        OutlinedTextField(
            value = uiState.clientWishes,
            onValueChange = actions.onClientWishesChange,
            enabled = uiState.isEditable,
            label = { Text(stringResource(R.string.survey_pool_wishes)) },
            placeholder = { Text(stringResource(R.string.survey_pool_wishes_placeholder)) },
            supportingText = {
                Text(
                    stringResource(R.string.survey_pool_wishes_counter, uiState.clientWishes.length, SurveyRules.CLIENT_WISHES_MAX_LENGTH),
                )
            },
            minLines = 4,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun DimensionField(
    value: String,
    label: String,
    valid: Boolean,
    enabled: Boolean,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        enabled = enabled,
        label = { Text(label) },
        suffix = { Text(stringResource(R.string.survey_unit_meters)) },
        isError = !valid,
        supportingText = if (valid) null else ({ Text(stringResource(R.string.survey_pool_dimension_error)) }),
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier,
    )
}

/** Simulação por IA (D-21): gerar, comparar com a foto do local, escolher e guardar. */
@Composable
fun SimulationSection(
    uiState: SurveyUiState,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    actions: SurveyActions,
) {
    val view = uiState.simulationView
    InterventionSection(
        title = stringResource(R.string.survey_simulation_title),
        subtitle = stringResource(R.string.survey_simulation_subtitle),
        badge = stringResource(R.string.survey_simulation_badge, uiState.survey.simulationsGenerated, SurveyRules.MAX_SIMULATIONS),
        expanded = expanded,
        onToggle = onToggleExpanded,
    ) {
        if (view != null) {
            SimulationImage(uiState, view, onClick = { actions.onFullScreen(true) })
            BeforeAfterToggle(uiState, actions.onShowBefore)
            when (view) {
                is SimulationView.Candidate -> {
                    if (view.total > 1) CandidatePager(view, actions.onSelectCandidate)
                    Text(
                        text = stringResource(R.string.survey_simulation_unsaved),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = actions.onSaveSimulation,
                        enabled = uiState.isEditable && !uiState.simulationSlot.isUploading,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Text(stringResource(R.string.survey_simulation_save))
                    }
                }
                is SimulationView.Saved -> SlotStatus(uiState.simulationSlot, actions.onRetryUpload)
            }
        }
        if (uiState.isGenerating) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                Text(text = stringResource(R.string.survey_simulation_generating), style = MaterialTheme.typography.bodyMedium)
            }
        }
        uiState.simulationError?.let { FormErrorMessage(stringResource(it.messageRes())) }
        when (uiState.simulationBlocker) {
            SimulationBlocker.SITE_PHOTO_MISSING -> HintText(stringResource(R.string.survey_simulation_needs_photo))
            SimulationBlocker.LIMIT_REACHED -> HintText(stringResource(R.string.survey_simulation_limit, SurveyRules.MAX_SIMULATIONS))
            SimulationBlocker.NOT_IN_PROGRESS, null -> Unit
        }
        if (uiState.isEditable) {
            OutlinedButton(
                onClick = actions.onGenerateSimulation,
                enabled = uiState.canGenerate,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text(stringResource(if (view == null) R.string.survey_simulation_generate else R.string.survey_simulation_generate_another))
            }
            HintText(stringResource(R.string.survey_simulation_note))
        }
    }
}

/** A simulação (ou a foto do local, em "Antes"); tocar abre em ecrã inteiro para mostrar ao cliente. */
@Composable
private fun SimulationImage(uiState: SurveyUiState, view: SimulationView, onClick: () -> Unit) {
    val shown = shownPreview(uiState, view)
    val label = stringResource(if (uiState.showingBefore) R.string.survey_before else R.string.survey_after)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(4f / 3f)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(enabled = shown != null, role = Role.Image, onClickLabel = stringResource(R.string.survey_simulation_full_screen), onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (shown != null) {
            LocalImage(shown, contentDescription = label, modifier = Modifier.fillMaxSize(), maxDimension = INLINE_IMAGE_SIZE)
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(16.dp)) {
                Icon(painterResource(R.drawable.ic_check_circle), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    text = stringResource(R.string.survey_simulation_saved_elsewhere),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Surface(
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.align(Alignment.TopStart).padding(6.dp),
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }
    }
}

@Composable
private fun BeforeAfterToggle(uiState: SurveyUiState, onShowBefore: (Boolean) -> Unit) {
    if (uiState.siteSlot.preview == null) return
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = uiState.showingBefore,
            onClick = { onShowBefore(true) },
            label = { Text(stringResource(R.string.survey_before)) },
            modifier = Modifier.heightIn(min = 48.dp),
        )
        FilterChip(
            selected = !uiState.showingBefore,
            onClick = { onShowBefore(false) },
            label = { Text(stringResource(R.string.survey_after)) },
            modifier = Modifier.heightIn(min = 48.dp),
        )
    }
}

@Composable
private fun CandidatePager(view: SimulationView.Candidate, onSelect: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = { onSelect(view.index - 1) }, enabled = view.index > 0, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(R.string.survey_simulation_previous))
        }
        Text(
            text = stringResource(R.string.survey_simulation_position, view.index + 1, view.total),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = { onSelect(view.index + 1) }, enabled = view.index < view.total - 1, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(R.string.survey_simulation_next))
        }
    }
}

/** Ecrã inteiro, para mostrar ao cliente; "Antes/Depois" também aqui. */
@Composable
fun SimulationFullScreen(uiState: SurveyUiState, actions: SurveyActions) {
    val view = uiState.simulationView ?: return
    Dialog(
        onDismissRequest = { actions.onFullScreen(false) },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.scrim)) {
            shownPreview(uiState, view)?.let { preview ->
                LocalImage(
                    preview,
                    contentDescription = stringResource(if (uiState.showingBefore) R.string.survey_before else R.string.survey_after),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit,
                    maxDimension = FULL_SCREEN_IMAGE_SIZE,
                )
            }
            IconButton(
                onClick = { actions.onFullScreen(false) },
                modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
            ) {
                Icon(painterResource(R.drawable.ic_close), contentDescription = stringResource(R.string.survey_close), tint = MaterialTheme.colorScheme.inverseOnSurface)
            }
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
            ) {
                Box(Modifier.padding(horizontal = 8.dp)) { BeforeAfterToggle(uiState, actions.onShowBefore) }
            }
        }
    }
}

private fun shownPreview(uiState: SurveyUiState, view: SimulationView): LocalPreview? = when {
    uiState.showingBefore -> uiState.siteSlot.preview
    view is SimulationView.Candidate -> view.preview
    view is SimulationView.Saved -> view.preview
    else -> null
}

/** O que falta (depois da primeira tentativa) e o botão "Concluir vistoria". */
@Composable
fun SurveyCompleteSection(blockers: List<SurveyBlocker>, showBlockers: Boolean, onComplete: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (showBlockers) blockers.forEach { FormErrorMessage(stringResource(it.messageRes())) }
        Button(onClick = onComplete, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
            Text(stringResource(R.string.survey_complete))
        }
        HintText(stringResource(R.string.complete_autosave_note))
    }
}

/** Confirmação com o resumo do que vai ser gravado. */
@Composable
fun SurveyCompleteDialog(uiState: SurveyUiState, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val checklist = uiState.details?.checklist.orEmpty()
    val projectType = uiState.survey.projectType?.let { stringResource(it.labelRes()) }.orEmpty()
    val simulation = stringResource(
        if (uiState.simulationSlot.attached || uiState.savingCandidate != null) R.string.survey_summary_simulation_yes
        else R.string.survey_summary_simulation_no,
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.survey_complete_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.survey_summary_project, projectType))
                Text(stringResource(R.string.complete_summary_tasks, InterventionRules.completedCount(checklist), checklist.size))
                Text(stringResource(R.string.survey_summary_photo))
                Text(simulation)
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

@Composable
private fun OptionRow(label: String, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null, enabled = enabled)
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun HintText(text: String) {
    Text(text = text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

private const val INLINE_IMAGE_SIZE = 1080
private const val FULL_SCREEN_IMAGE_SIZE = 2048

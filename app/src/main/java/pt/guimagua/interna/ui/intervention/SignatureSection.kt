package pt.guimagua.interna.ui.intervention

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import pt.guimagua.interna.R
import pt.guimagua.interna.domain.intervention.SignaturePoint

/** Bloco "Validação e assinatura" (card #101): assinatura do cliente quando está presente. */
@Composable
fun SignatureSection(
    evidence: EvidenceUiState,
    actions: EvidenceActions,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
) {
    InterventionSection(
        title = stringResource(R.string.signature_title),
        subtitle = stringResource(R.string.signature_subtitle),
        expanded = expanded,
        onToggle = onToggleExpanded,
    ) {
        val presentLabel = stringResource(R.string.signature_client_present)
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(text = presentLabel, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Switch(
                checked = evidence.clientPresent,
                onCheckedChange = actions.onClientPresentChange,
                enabled = evidence.isEditable,
                modifier = Modifier.semantics { contentDescription = presentLabel },
            )
        }
        if (!evidence.clientPresent) {
            Text(
                text = stringResource(R.string.signature_not_needed),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@InterventionSection
        }
        val slot = evidence.signatureSlot
        if (evidence.showSignaturePad) {
            SignaturePad(evidence, actions)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = actions.onClearSignature,
                    enabled = evidence.strokes.isNotEmpty() && !slot.isUploading,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.signature_clear))
                }
                Button(
                    onClick = actions.onConfirmSignature,
                    enabled = evidence.strokes.isNotEmpty() && !slot.isUploading,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.signature_confirm))
                }
            }
        } else if (slot.attached) {
            slot.preview?.let {
                LocalImage(
                    preview = it,
                    contentDescription = stringResource(R.string.signature_saved),
                    modifier = Modifier.fillMaxWidth().height(120.dp).background(MaterialTheme.colorScheme.surface),
                    contentScale = ContentScale.Fit,
                )
            }
            Text(
                text = stringResource(R.string.signature_saved),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
            if (evidence.isEditable) {
                TextButton(onClick = actions.onResign, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.signature_resign))
                }
            }
        }
        when {
            slot.isUploading -> Text(
                text = stringResource(R.string.signature_uploading),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            slot.hasFailed -> Column {
                Text(
                    text = stringResource(slot.upload?.error.uploadErrorRes()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
                TextButton(onClick = { actions.onRetry(slot.storagePath) }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.evidence_retry))
                }
            }
        }
    }
}

/**
 * Quadro para assinar com o dedo. Consome os toques, para o ecrã não deslocar enquanto o cliente assina.
 */
@Composable
private fun SignaturePad(evidence: EvidenceUiState, actions: EvidenceActions) {
    val description = stringResource(R.string.signature_pad_description)
    val state = stringResource(if (evidence.strokes.isEmpty()) R.string.signature_pad_empty else R.string.signature_pad_signed)
    val lineColor = MaterialTheme.colorScheme.onSurface
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp)
            .background(MaterialTheme.colorScheme.surface, MaterialTheme.shapes.medium)
            .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outline), MaterialTheme.shapes.medium)
            .semantics {
                contentDescription = description
                stateDescription = state
            },
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { actions.onPadSizeChanged(it.width, it.height) }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        down.consume()
                        actions.onStrokeStart(down.position.toPoint())
                        do {
                            val event = awaitPointerEvent()
                            event.changes.forEach { change ->
                                if (change.pressed) {
                                    actions.onStrokeMove(change.position.toPoint())
                                    change.consume()
                                }
                            }
                        } while (event.changes.any { it.pressed })
                    }
                },
        ) {
            evidence.strokes.filter { it.isNotEmpty() }.forEach { stroke ->
                if (stroke.size == 1) {
                    drawCircle(lineColor, radius = SIGNATURE_STROKE / 2, center = Offset(stroke[0].x, stroke[0].y))
                } else {
                    val path = Path().apply {
                        moveTo(stroke[0].x, stroke[0].y)
                        stroke.drop(1).forEach { lineTo(it.x, it.y) }
                    }
                    drawPath(path, lineColor, style = Stroke(SIGNATURE_STROKE, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
            }
        }
        if (evidence.strokes.isEmpty()) {
            Text(
                text = stringResource(R.string.signature_pad_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.Center),
            )
        }
    }
}

private fun Offset.toPoint() = SignaturePoint(x, y)

private const val SIGNATURE_STROKE = 6f

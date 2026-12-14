package pt.guimagua.interna.ui.intervention

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pt.guimagua.interna.R
import pt.guimagua.interna.domain.intervention.PhotoKind
import pt.guimagua.interna.domain.intervention.SignaturePoint

/** Ações das evidências (fotos e assinatura). */
data class EvidenceActions(
    val onTakePhoto: (PhotoKind) -> Unit = {},
    val onRetry: (String) -> Unit = {},
    val onRemoveExtra: (String) -> Unit = {},
    val onClientPresentChange: (Boolean) -> Unit = {},
    val onStrokeStart: (SignaturePoint) -> Unit = {},
    val onStrokeMove: (SignaturePoint) -> Unit = {},
    val onPadSizeChanged: (Int, Int) -> Unit = { _, _ -> },
    val onClearSignature: () -> Unit = {},
    val onConfirmSignature: () -> Unit = {},
    val onResign: () -> Unit = {},
    val onMessageShown: () -> Unit = {},
)

/** Bloco "Evidência técnica (Antes / Depois)" (card #101): fotos obrigatórias e fotos extra. */
@Composable
fun EvidenceSection(
    evidence: EvidenceUiState,
    actions: EvidenceActions,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
) {
    InterventionSection(
        title = stringResource(R.string.evidence_title),
        subtitle = stringResource(R.string.evidence_subtitle),
        badge = stringResource(R.string.evidence_badge, evidence.requiredAttached, REQUIRED_PHOTOS),
        expanded = expanded,
        onToggle = onToggleExpanded,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf(PhotoKind.BEFORE, PhotoKind.AFTER).forEach { kind ->
                RequiredPhotoCard(
                    kind = kind,
                    slot = evidence.slot(kind),
                    enabled = evidence.isEditable,
                    onTakePhoto = { actions.onTakePhoto(kind) },
                    onRetry = actions.onRetry,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        evidence.extras.forEachIndexed { index, slot ->
            ExtraPhotoRow(index + 1, slot, evidence.isEditable, actions)
        }
        OutlinedButton(
            onClick = { actions.onTakePhoto(PhotoKind.EXTRA) },
            enabled = evidence.canAddExtra,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Icon(painterResource(R.drawable.ic_photo_camera), contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(8.dp))
            Text(stringResource(R.string.evidence_add_extra))
        }
        Text(
            text = stringResource(R.string.evidence_gps_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun RequiredPhotoCard(
    kind: PhotoKind,
    slot: PhotoSlot,
    enabled: Boolean,
    onTakePhoto: () -> Unit,
    onRetry: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = stringResource(if (kind == PhotoKind.BEFORE) R.string.evidence_before else R.string.evidence_after)
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column {
            PhotoBox(slot = slot, description = label, label = label)
            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SlotStatus(slot, onRetry)
                TextButton(
                    onClick = onTakePhoto,
                    enabled = enabled && !slot.isUploading,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Text(stringResource(if (slot.attached || slot.preview != null) R.string.evidence_replace else R.string.evidence_take))
                }
            }
        }
    }
}

@Composable
private fun ExtraPhotoRow(number: Int, slot: PhotoSlot, enabled: Boolean, actions: EvidenceActions) {
    val label = stringResource(R.string.evidence_extra_label, number)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(modifier = Modifier.size(72.dp)) {
            PhotoBox(slot = slot, description = label, label = null)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium)
            SlotStatus(slot, actions.onRetry)
        }
        IconButton(onClick = { actions.onRemoveExtra(slot.storagePath) }, enabled = enabled) {
            Icon(painterResource(R.drawable.ic_delete), contentDescription = stringResource(R.string.evidence_remove_extra, label))
        }
    }
}

/** Miniatura (cópia local), ou um marcador quando a foto foi enviada noutro dispositivo ou ainda não existe. */
@Composable
internal fun PhotoBox(slot: PhotoSlot, description: String, label: String?) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(4f / 3f)
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        val preview = slot.preview
        if (preview != null) {
            LocalImage(preview, contentDescription = description, modifier = Modifier.fillMaxSize())
        } else {
            Icon(
                painterResource(if (slot.attached) R.drawable.ic_check_circle else R.drawable.ic_photo_camera),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (slot.isUploading) CircularProgressIndicator(modifier = Modifier.size(32.dp))
        label?.let {
            Surface(
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.align(Alignment.TopStart).padding(6.dp),
            ) {
                Text(
                    text = it.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }
    }
}

@Composable
internal fun SlotStatus(slot: PhotoSlot, onRetry: (String) -> Unit) {
    when {
        slot.isUploading -> Text(
            text = stringResource(R.string.evidence_uploading),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        slot.hasFailed -> Column {
            Text(
                text = stringResource(slot.upload?.error.uploadErrorRes()),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
            TextButton(onClick = { onRetry(slot.storagePath) }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.evidence_retry))
            }
        }
        slot.attached -> Text(
            text = stringResource(R.string.evidence_sent),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
        )
        else -> Text(
            text = stringResource(R.string.evidence_missing),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private const val REQUIRED_PHOTOS = 2

package pt.guimagua.interna.ui.intervention

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import pt.guimagua.interna.R
import pt.guimagua.interna.core.time.LisbonTime
import pt.guimagua.interna.domain.intervention.ReadingError
import pt.guimagua.interna.domain.intervention.ReadingKind
import pt.guimagua.interna.domain.intervention.ReadingRules
import pt.guimagua.interna.domain.model.PoolReading
import java.time.Duration
import java.time.Instant

/** Bloco 2: leituras da água (RF-TEC02). Ficam no ecrã até ao fecho da intervenção. */
@Composable
fun ReadingsSection(
    uiState: InterventionUiState,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onReadingChange: (ReadingKind, String) -> Unit,
    onPhStep: (Int) -> Unit,
) {
    InterventionSection(
        title = stringResource(R.string.intervention_readings_title),
        subtitle = stringResource(R.string.intervention_readings_subtitle),
        expanded = expanded,
        onToggle = onToggleExpanded,
    ) {
        Text(
            text = uiState.lastReading?.let { lastReadingText(it) } ?: stringResource(R.string.intervention_no_last_reading),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        // Hora atual, a cada minuto: a telemetria deixa de contar ao fim de 30 minutos sem envios (D-22).
        val now by produceState(Instant.now()) {
            while (true) {
                delay(CLOCK_TICK_MS)
                value = Instant.now()
            }
        }
        val telemetry = uiState.freshTelemetry(now)
        Text(
            text = when {
                telemetry?.updatedAt == null -> stringResource(R.string.sensor_unavailable)
                else -> Duration.between(telemetry.updatedAt, now).toMinutes().let { minutes ->
                    if (minutes < 1) stringResource(R.string.sensor_values_now) else stringResource(R.string.sensor_values_age, minutes.toInt())
                }
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        ReadingKind.entries.forEach { kind ->
            val field = @Composable { modifier: Modifier ->
                ReadingField(
                    kind = kind,
                    uiState = uiState,
                    sensorValue = telemetry?.valueOf(kind),
                    sensorDifference = uiState.sensorDifference(kind, now),
                    onValueChange = { onReadingChange(kind, it) },
                    imeAction = if (kind == ReadingKind.entries.last()) ImeAction.Done else ImeAction.Next,
                    modifier = modifier,
                )
            }
            if (kind == ReadingKind.PH) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    StepButton(symbol = "−", description = stringResource(R.string.reading_ph_decrease), enabled = uiState.isEditable) { onPhStep(-1) }
                    field(Modifier.weight(1f))
                    StepButton(symbol = "+", description = stringResource(R.string.reading_ph_increase), enabled = uiState.isEditable) { onPhStep(1) }
                }
            } else {
                field(Modifier)
            }
        }
    }
}

@Composable
private fun ReadingField(
    kind: ReadingKind,
    uiState: InterventionUiState,
    sensorValue: Double?,
    sensorDifference: Double?,
    onValueChange: (String) -> Unit,
    imeAction: ImeAction,
    modifier: Modifier = Modifier,
) {
    val error = uiState.readingError(kind)
    val ideal = ReadingRules.idealRange(kind, uiState.thresholds)
    val label = stringResource(kind.labelRes())
    OutlinedTextField(
        value = uiState.readings.valueOf(kind),
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = uiState.isEditable,
        singleLine = true,
        label = { Text(if (kind.required) label else stringResource(R.string.reading_optional, label)) },
        suffix = kind.unitRes()?.let { unit -> @Composable { Text(stringResource(unit)) } },
        isError = error != null,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = imeAction),
        supportingText = {
            Column {
                ReadingHint(kind, uiState, error, ideal)
                // Comparação com o sensor (D-22): aviso que não bloqueia o fecho.
                when {
                    sensorDifference != null -> Text(
                        text = stringResource(R.string.sensor_difference, ReadingRules.format(sensorDifference)),
                        color = MaterialTheme.colorScheme.error,
                    )
                    sensorValue != null -> Text(stringResource(R.string.sensor_value, ReadingRules.format(sensorValue)))
                }
            }
        },
    )
}

/** Erro do campo ou intervalo ideal (limiares do admin). */
@Composable
private fun ReadingHint(kind: ReadingKind, uiState: InterventionUiState, error: ReadingError?, ideal: ClosedFloatingPointRange<Double>?) {
    when {
        error == ReadingError.REQUIRED -> Text(stringResource(R.string.reading_error_required))
        error == ReadingError.NOT_A_NUMBER -> Text(stringResource(R.string.reading_error_not_a_number))
        error == ReadingError.OUT_OF_RANGE -> Text(
            stringResource(
                R.string.reading_error_out_of_range,
                ReadingRules.format(kind.validRange.start),
                ReadingRules.format(kind.validRange.endInclusive),
            ),
        )
        ideal != null && uiState.isOutsideIdeal(kind) -> Text(
            text = stringResource(R.string.reading_outside_ideal, ReadingRules.format(ideal.start), ReadingRules.format(ideal.endInclusive)),
            color = MaterialTheme.colorScheme.error,
        )
        ideal != null -> Text(stringResource(R.string.reading_ideal, ReadingRules.format(ideal.start), ReadingRules.format(ideal.endInclusive)))
    }
}

/** Botões −/+ do pH. O leitor de ecrã lê a descrição ("Diminuir o pH 0,1"), não o símbolo. */
@Composable
private fun StepButton(symbol: String, description: String, enabled: Boolean, onClick: () -> Unit) {
    OutlinedIconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .size(48.dp)
            .semantics { contentDescription = description },
    ) {
        Text(text = symbol, style = MaterialTheme.typography.titleLarge, modifier = Modifier.clearAndSetSemantics { })
    }
}

@Composable
private fun lastReadingText(reading: PoolReading): String {
    val parts = buildList {
        add(stringResource(R.string.last_reading_ph, ReadingRules.format(reading.phLevel)))
        add(stringResource(R.string.last_reading_chlorine, ReadingRules.format(reading.chlorinePpm)))
        add(stringResource(R.string.last_reading_temperature, ReadingRules.format(reading.temperatureC)))
        reading.salinityGl?.let { add(stringResource(R.string.last_reading_salinity, ReadingRules.format(it))) }
    }.joinToString(" · ")
    return reading.timestamp
        ?.let { stringResource(R.string.intervention_last_reading_dated, LisbonTime.formatDate(it), parts) }
        ?: stringResource(R.string.intervention_last_reading, parts)
}

private const val CLOCK_TICK_MS = 60_000L

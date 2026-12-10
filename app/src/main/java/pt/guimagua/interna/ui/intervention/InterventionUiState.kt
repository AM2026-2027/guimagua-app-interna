package pt.guimagua.interna.ui.intervention

import pt.guimagua.interna.domain.consumables.ConsumableUsageRules
import pt.guimagua.interna.domain.consumables.DraftItem
import pt.guimagua.interna.domain.consumables.DraftTotals
import pt.guimagua.interna.domain.intervention.ClosureBlocker
import pt.guimagua.interna.domain.intervention.ClosureRules
import pt.guimagua.interna.domain.intervention.InterventionDetails
import pt.guimagua.interna.domain.intervention.InterventionRules
import pt.guimagua.interna.domain.intervention.ReadingError
import pt.guimagua.interna.domain.intervention.ReadingKind
import pt.guimagua.interna.domain.intervention.ReadingRules
import pt.guimagua.interna.domain.intervention.ReadingsInput
import pt.guimagua.interna.domain.intervention.StartBlocker
import pt.guimagua.interna.domain.model.AlertThresholds
import pt.guimagua.interna.domain.model.AppointmentStatus
import pt.guimagua.interna.domain.model.Consumable
import pt.guimagua.interna.domain.model.DataError
import pt.guimagua.interna.domain.model.PoolReading
import pt.guimagua.interna.domain.telemetry.PoolTelemetry
import pt.guimagua.interna.domain.telemetry.SensorCheckRules
import pt.guimagua.interna.domain.telemetry.SensorTolerances
import java.time.Instant

/** Produto registado, pronto a mostrar (o artigo pode ser `null` se não foi possível lê-lo). */
data class UsedLine(val consumableId: String, val consumable: Consumable?, val quantity: Int)

/** Rascunho do painel "Registar consumo" (card #100). */
data class ConsumablesSheetState(
    val items: List<DraftItem>,
    val query: String = "",
    /** Produto cuja quantidade parou no stock em armazém (mostra o aviso). */
    val stockLimitFor: String? = null,
) {
    val totals: DraftTotals get() = ConsumableUsageRules.totals(items)
}

/** Mensagens de uma só vez (snackbar). */
enum class InterventionMessage { WRITE_REJECTED, START_FAILED, COMPLETED, COMPLETE_REJECTED }

data class InterventionUiState(
    val isLoading: Boolean = true,
    val details: InterventionDetails? = null,
    /** O agendamento já não existe. */
    val notFound: Boolean = false,
    val failure: DataError? = null,
    /** A visita é de hoje (o check-in só se faz no próprio dia). */
    val isToday: Boolean = false,
    val isStarting: Boolean = false,
    val startBlocker: StartBlocker? = null,
    val otherClientName: String? = null,
    val readings: ReadingsInput = ReadingsInput(),
    val lastReading: PoolReading? = null,
    val thresholds: AlertThresholds? = null,
    /** Valor atual do sensor da piscina (D-22); `null` se não houver ou não foi possível lê-lo. */
    val telemetry: PoolTelemetry? = null,
    val notes: String = "",
    /** Artigos conhecidos: os ativos do catálogo e os já registados nesta visita. */
    val catalog: Map<String, Consumable> = emptyMap(),
    val catalogFailure: DataError? = null,
    val consumablesSheet: ConsumablesSheetState? = null,
    /** O técnico já tocou em "Concluir": passa a mostrar o que falta e os campos obrigatórios vazios. */
    val closureAttempted: Boolean = false,
    val confirmingCompletion: Boolean = false,
    val message: InterventionMessage? = null,
) {
    val status: AppointmentStatus? get() = details?.appointment?.status
    val isEditable: Boolean get() = InterventionRules.isEditable(status)
    val canStart: Boolean get() = status == AppointmentStatus.SCHEDULED && isToday && !isStarting

    /** Produtos já guardados no agendamento. */
    val usedLines: List<UsedLine>
        get() = ConsumableUsageRules.fromUsage(details?.appointment?.consumablesUsed.orEmpty())
            .map { UsedLine(it.consumableId, catalog[it.consumableId], it.quantity) }

    /** Resultados da pesquisa no painel. */
    val searchResults: List<Consumable>
        get() = consumablesSheet?.let { ConsumableUsageRules.search(catalog.values, it.query) }.orEmpty()

    /** "Adicionar rápido": produtos previstos para o serviço. */
    val suggestions: List<DraftItem>
        get() = ConsumableUsageRules.suggestions(details?.service?.baseConsumables.orEmpty(), catalog)

    fun readingError(kind: ReadingKind): ReadingError? =
        ReadingRules.validate(kind, readings.valueOf(kind), requireValue = closureAttempted)

    /** O que falta para concluir; o cliente presente vem do bloco da assinatura. */
    fun closureBlockers(clientPresent: Boolean, diagnosisPending: Boolean = false): List<ClosureBlocker> {
        val appointment = details?.appointment ?: return listOf(ClosureBlocker.NOT_IN_PROGRESS)
        return ClosureRules.blockers(
            status, readings, appointment.photoPaths, clientPresent, appointment.signaturePath, diagnosisPending,
        )
    }

    /** Tolerâncias da comparação com o sensor, editadas pelo admin (D-22). */
    val tolerances: SensorTolerances get() = SensorTolerances.from(thresholds)

    /** Telemetria com 30 minutos ou menos, ou `null`. */
    fun freshTelemetry(now: Instant): PoolTelemetry? = SensorCheckRules.fresh(telemetry, now)

    /** Valor do sensor quando a leitura escrita passa a tolerância (aviso ao técnico; não bloqueia o fecho). */
    fun sensorDifference(kind: ReadingKind, now: Instant): Double? {
        if (readingError(kind) != null) return null
        return SensorCheckRules.differingSensorValue(kind, ReadingRules.parse(readings.valueOf(kind)), telemetry, tolerances, now)
    }

    fun isOutsideIdeal(kind: ReadingKind): Boolean = ReadingRules.isOutsideIdeal(kind, readings.valueOf(kind), thresholds)
}

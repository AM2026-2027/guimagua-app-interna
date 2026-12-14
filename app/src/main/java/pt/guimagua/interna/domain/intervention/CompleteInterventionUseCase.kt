package pt.guimagua.interna.domain.intervention

import pt.guimagua.interna.domain.model.Consumable
import pt.guimagua.interna.domain.repository.ClosureRepository
import pt.guimagua.interna.domain.repository.ClosureRequest
import pt.guimagua.interna.domain.telemetry.PoolTelemetry
import pt.guimagua.interna.domain.telemetry.SensorCheckRules
import pt.guimagua.interna.domain.telemetry.SensorTolerances
import java.time.Instant
import javax.inject.Inject

sealed interface CompleteResult {
    data object Completed : CompleteResult

    data class Blocked(val blockers: List<ClosureBlocker>) : CompleteResult
}

/**
 * Conclui a intervenção (card #101): valida o que falta e grava o fecho de uma só vez (D-10, RNF-TEC02).
 * As leituras só são gravadas aqui, porque cada `pool_reading` conta para os alertas do dashboard (D-12).
 * A comparação com o sensor (D-22) usa a telemetria já lida, por isso o fecho continua a funcionar offline;
 * uma diferença grande fica registada mas não impede o fecho.
 */
class CompleteInterventionUseCase @Inject constructor(
    private val closureRepository: ClosureRepository,
) {
    operator fun invoke(
        details: InterventionDetails,
        readings: ReadingsInput,
        techNotes: String,
        clientPresent: Boolean,
        catalog: Map<String, Consumable>,
        diagnosisPending: Boolean = false,
        telemetry: PoolTelemetry? = null,
        tolerances: SensorTolerances = SensorTolerances.DEFAULT,
        now: Instant = Instant.now(),
    ): CompleteResult {
        val appointment = details.appointment
        val blockers = ClosureRules.blockers(
            status = appointment.status,
            readings = readings,
            photoPaths = appointment.photoPaths,
            clientPresent = clientPresent,
            signaturePath = appointment.signaturePath,
            diagnosisPending = diagnosisPending,
        )
        val parsed = ClosureRules.parseReadings(readings)
        if (blockers.isNotEmpty() || parsed == null) {
            return CompleteResult.Blocked(blockers.ifEmpty { listOf(ClosureBlocker.READINGS_INVALID) })
        }
        val used = appointment.consumablesUsed
        closureRepository.complete(
            ClosureRequest(
                appointmentId = appointment.id,
                poolId = appointment.poolId,
                techId = appointment.techId,
                readings = parsed,
                sensorCheck = SensorCheckRules.check(parsed, telemetry, tolerances, now),
                techNotes = techNotes.take(InterventionRules.NOTES_MAX_LENGTH),
                consumablesUsed = used,
                stockChanges = ClosureRules.stockChanges(used, details.service?.baseConsumables.orEmpty(), catalog.keys),
                movements = ClosureRules.movements(used, catalog),
                usageRecords = ClosureRules.usageRecords(used, catalog),
            ),
        )
        return CompleteResult.Completed
    }
}

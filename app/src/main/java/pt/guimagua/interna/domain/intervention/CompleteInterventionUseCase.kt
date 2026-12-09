package pt.guimagua.interna.domain.intervention

import pt.guimagua.interna.domain.model.Consumable
import pt.guimagua.interna.domain.repository.ClosureRepository
import pt.guimagua.interna.domain.repository.ClosureRequest
import javax.inject.Inject

sealed interface CompleteResult {
    data object Completed : CompleteResult

    data class Blocked(val blockers: List<ClosureBlocker>) : CompleteResult
}

/**
 * Conclui a intervenção (card #101): valida o que falta e grava o fecho de uma só vez (D-10, RNF-TEC02).
 * As leituras só são gravadas aqui, porque cada `pool_reading` conta para os alertas do dashboard (D-12).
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
                techNotes = techNotes.take(InterventionRules.NOTES_MAX_LENGTH),
                consumablesUsed = used,
                stockChanges = ClosureRules.stockChanges(used, details.service?.baseConsumables.orEmpty(), catalog.keys),
                movements = ClosureRules.movements(used, catalog),
            ),
        )
        return CompleteResult.Completed
    }
}

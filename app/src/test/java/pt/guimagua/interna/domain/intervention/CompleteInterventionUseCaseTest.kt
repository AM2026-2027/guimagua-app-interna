package pt.guimagua.interna.domain.intervention

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import pt.guimagua.interna.domain.agenda.appointment
import pt.guimagua.interna.domain.agenda.service
import pt.guimagua.interna.domain.model.AppointmentStatus
import pt.guimagua.interna.domain.model.Consumable
import pt.guimagua.interna.domain.model.ConsumableQuantity
import pt.guimagua.interna.domain.model.ConsumableUsage
import pt.guimagua.interna.domain.model.DataError
import pt.guimagua.interna.domain.repository.ClosureRepository
import pt.guimagua.interna.domain.repository.ClosureRequest
import pt.guimagua.interna.domain.telemetry.PoolTelemetry
import pt.guimagua.interna.domain.telemetry.SensorCheckStatus
import pt.guimagua.interna.domain.telemetry.SensorTolerances
import java.time.Instant

class CompleteInterventionUseCaseTest {

    private class FakeClosureRepository : ClosureRepository {
        val requests = mutableListOf<ClosureRequest>()

        override fun complete(request: ClosureRequest) {
            requests += request
        }

        override fun writeFailures(): Flow<DataError> = emptyFlow()
    }

    private val repository = FakeClosureRepository()
    private val useCase = CompleteInterventionUseCase(repository)
    private val readings = ReadingsInput(ph = "7,4", chlorine = "1,2", temperature = "26", salinity = "")
    private val photos = listOf("appointments/a1/photos/before.jpg", "appointments/a1/photos/after.jpg")

    private val catalog = mapOf(
        "chlorine" to Consumable("chlorine", "Cloro", "kg", 20.0, 18.0, 2.0, "QUI-1", null, true),
    )

    private fun details(status: AppointmentStatus = AppointmentStatus.IN_PROGRESS, photoPaths: List<String> = photos) =
        InterventionDetails(
            appointment = appointment("a1", status = status).copy(
                photoPaths = photoPaths,
                consumablesUsed = listOf(ConsumableUsage("chlorine", 3.0)),
            ),
            pool = null,
            client = null,
            service = service().copy(baseConsumables = listOf(ConsumableQuantity("chlorine", 2.0))),
            checklist = emptyList(),
            detailsUnavailable = false,
        )

    @Test
    fun `writes the closure when everything is ready`() {
        val result = useCase(details(), readings, "Tudo em ordem.", clientPresent = false, catalog)

        assertEquals(CompleteResult.Completed, result)
        val request = repository.requests.single()
        assertEquals("a1", request.appointmentId)
        assertEquals("pool-1", request.poolId)
        assertEquals("uid-1", request.techId)
        assertEquals(ClosureReadings(7.4, 1.2, 26.0, null), request.readings)
        assertEquals("Tudo em ordem.", request.techNotes)
        assertEquals(listOf(StockChange("chlorine", -3.0, -1.0)), request.stockChanges)
        assertEquals(20.0, request.movements.single().stockBefore)
        // Sem telemetria, a comparação fica registada como indisponível.
        assertEquals(SensorCheckStatus.UNAVAILABLE, request.sensorCheck.status)
    }

    @Test
    fun `a sensor mismatch is recorded but does not block the closure`() {
        val now = Instant.parse("2026-12-10T15:00:00Z")
        val telemetry = PoolTelemetry("pool-1", 8.0, 1.3, 26.5, null, "simulator", now.minusSeconds(120))

        val result = useCase(
            details(), readings, "", clientPresent = false, catalog,
            telemetry = telemetry, tolerances = SensorTolerances.DEFAULT, now = now,
        )

        assertEquals(CompleteResult.Completed, result)
        val check = repository.requests.single().sensorCheck
        assertEquals(SensorCheckStatus.MISMATCH, check.status)
        assertEquals(listOf(ReadingKind.PH), check.mismatches)
        assertEquals(telemetry, check.telemetry)
    }

    @Test
    fun `blocked closures write nothing`() {
        val result = useCase(details(photoPaths = emptyList()), readings, "", clientPresent = true, catalog)

        assertEquals(
            CompleteResult.Blocked(
                listOf(ClosureBlocker.MISSING_BEFORE_PHOTO, ClosureBlocker.MISSING_AFTER_PHOTO, ClosureBlocker.MISSING_SIGNATURE),
            ),
            result,
        )
        assertTrue(repository.requests.isEmpty())
    }

    @Test
    fun `a completed visit cannot be closed again`() {
        val result = useCase(details(status = AppointmentStatus.COMPLETED), readings, "", clientPresent = false, catalog)

        assertEquals(CompleteResult.Blocked(listOf(ClosureBlocker.NOT_IN_PROGRESS)), result)
        assertTrue(repository.requests.isEmpty())
    }

    @Test
    fun `notes are cut to the maximum length`() {
        useCase(details(), readings, "x".repeat(600), clientPresent = false, catalog)

        assertEquals(InterventionRules.NOTES_MAX_LENGTH, repository.requests.single().techNotes.length)
    }
}

package pt.guimagua.interna.domain.repository

import kotlinx.coroutines.flow.Flow
import pt.guimagua.interna.domain.model.Appointment
import java.time.Instant

/** Agendamentos de um dia, com a indicação de que vieram da cache (sem ligação). */
data class DayAppointments(
    val appointments: List<Appointment>,
    val fromCache: Boolean,
)

interface AppointmentRepository {
    /**
     * Agendamentos do colaborador com início em [start, endExclusive), atualizados em tempo real.
     * Termina com [pt.guimagua.interna.domain.model.DataException] quando a leitura falha.
     */
    fun observeStaffAppointments(staffId: String, start: Instant, endExclusive: Instant): Flow<DayAppointments>
}

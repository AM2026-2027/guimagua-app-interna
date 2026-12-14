package pt.guimagua.interna.domain.agenda

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.emptyFlow
import pt.guimagua.interna.domain.model.AgendaVisit
import pt.guimagua.interna.domain.model.Appointment
import pt.guimagua.interna.domain.model.AppointmentStatus
import pt.guimagua.interna.domain.model.Client
import pt.guimagua.interna.domain.model.ConsumableUsage
import pt.guimagua.interna.domain.model.DataError
import pt.guimagua.interna.domain.model.DataException
import pt.guimagua.interna.domain.model.Pool
import pt.guimagua.interna.domain.model.Service
import pt.guimagua.interna.domain.model.ServiceType
import pt.guimagua.interna.domain.repository.AppointmentRepository
import pt.guimagua.interna.domain.repository.ClientRepository
import pt.guimagua.interna.domain.repository.DayAppointments
import pt.guimagua.interna.domain.repository.PoolRepository
import pt.guimagua.interna.domain.repository.ServiceRepository
import java.time.Instant

class FakeAppointmentRepository : AppointmentRepository {
    val snapshots = MutableSharedFlow<DayAppointments>(replay = 1)
    val single = MutableSharedFlow<Appointment?>(replay = 1)
    var lastQuery: Triple<String, Instant, Instant>? = null
    var inProgress: List<Appointment> = emptyList()
    var inProgressError: DataError? = null
    val started = mutableListOf<String>()
    val checklistWrites = mutableListOf<Triple<String, String, Boolean>>()
    val notesWrites = mutableListOf<Pair<String, String>>()
    val consumablesWrites = mutableListOf<Pair<String, List<ConsumableUsage>>>()
    val photoPathWrites = mutableListOf<Triple<String, String, Boolean>>()
    val signatureWrites = mutableListOf<Pair<String, String>>()

    override fun observeStaffAppointments(staffId: String, start: Instant, endExclusive: Instant): Flow<DayAppointments> {
        lastQuery = Triple(staffId, start, endExclusive)
        return snapshots
    }

    override fun observeAppointment(id: String): Flow<Appointment?> = single

    override suspend fun findInProgress(staffId: String): Result<List<Appointment>> {
        inProgressError?.let { return Result.failure(DataException(it)) }
        return Result.success(inProgress)
    }

    override fun startIntervention(id: String) {
        started += id
    }

    override fun setChecklistItem(id: String, task: String, done: Boolean) {
        checklistWrites += Triple(id, task, done)
    }

    override fun updateTechNotes(id: String, notes: String) {
        notesWrites += id to notes
    }

    override fun setConsumablesUsed(id: String, items: List<ConsumableUsage>) {
        consumablesWrites += id to items
    }

    override fun addPhotoPath(id: String, path: String) {
        photoPathWrites += Triple(id, path, true)
    }

    override fun removePhotoPath(id: String, path: String) {
        photoPathWrites += Triple(id, path, false)
    }

    override fun setSignaturePath(id: String, path: String) {
        signatureWrites += id to path
    }

    override fun writeFailures(): Flow<DataError> = emptyFlow()
}

class FakePoolRepository(private val pools: List<Pool> = emptyList(), var error: DataError? = null) : PoolRepository {
    val requested = mutableListOf<Set<String>>()
    override suspend fun getByIds(ids: Set<String>): Result<List<Pool>> {
        requested += ids
        error?.let { return Result.failure(DataException(it)) }
        return Result.success(pools.filter { it.id in ids })
    }
}

class FakeClientRepository(private val clients: List<Client> = emptyList()) : ClientRepository {
    val requested = mutableListOf<Set<String>>()
    override suspend fun getByIds(ids: Set<String>): Result<List<Client>> {
        requested += ids
        return Result.success(clients.filter { it.id in ids })
    }
}

class FakeServiceRepository(private val services: List<Service> = emptyList()) : ServiceRepository {
    var calls = 0
    override suspend fun getAll(): Result<List<Service>> {
        calls++
        return Result.success(services)
    }
}

fun appointment(
    id: String,
    date: String? = "2026-10-24T09:00:00Z",
    status: AppointmentStatus? = AppointmentStatus.SCHEDULED,
    poolId: String = "pool-1",
    clientId: String = "client-1",
    serviceId: String = "service-1",
    endDate: String? = null,
    notes: String = "",
    checklistResults: Map<String, Boolean> = emptyMap(),
) = Appointment(
    id = id,
    poolId = poolId,
    clientId = clientId,
    techId = "uid-1",
    serviceId = serviceId,
    date = date?.let(Instant::parse),
    endDate = endDate?.let(Instant::parse),
    checkinTimestamp = null,
    status = status,
    checklistResults = checklistResults,
    notes = notes,
    anomalyReported = false,
    photoPaths = emptyList(),
    reportPdfPath = null,
    consumablesUsed = emptyList(),
    ticketId = null,
    clientName = "",
    techName = "",
    techNotes = "",
)

fun pool(id: String = "pool-1", clientId: String = "client-1") = Pool(
    id = id,
    clientId = clientId,
    name = "Piscina Exterior",
    localAddress = "Estrada da Penha, Guimarães",
    dimensions = "12x5",
    volumeM3 = 120.0,
    treatmentType = "Sal",
    equipment = emptyList(),
    notes = null,
    isActive = true,
)

fun client(id: String = "client-1") = Client(
    id = id,
    userId = null,
    name = "Quinta da Penha",
    email = "penha@example.com",
    phone = "912345678",
    address = "Rua da Faturação, Guimarães",
    isActive = true,
)

fun service(id: String = "service-1", durationMin: Int = 75) = Service(
    id = id,
    name = "Manutenção semanal",
    type = ServiceType.MAINTENANCE,
    defaultDurationMin = durationMin,
    checklistTemplate = emptyList(),
    baseConsumables = emptyList(),
    description = null,
    isActive = true,
)

fun visit(
    id: String,
    start: String = "2026-10-24T09:00:00Z",
    status: AppointmentStatus? = AppointmentStatus.SCHEDULED,
) = AgendaVisit(
    appointmentId = id,
    start = Instant.parse(start),
    end = Instant.parse(start).plusSeconds(3600),
    status = status,
    serviceType = ServiceType.MAINTENANCE,
    serviceName = null,
    clientName = null,
    clientPhone = null,
    poolName = null,
    poolVolumeM3 = null,
    treatmentType = null,
    address = null,
    notes = "",
)

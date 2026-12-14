package pt.guimagua.interna.core.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import pt.guimagua.interna.data.repository.FirebaseAnomalyRepository
import pt.guimagua.interna.data.repository.FirebaseDiagnosisRepository
import pt.guimagua.interna.data.repository.FirebaseEvidenceRepository
import pt.guimagua.interna.data.repository.FirebaseSimulationGenerator
import pt.guimagua.interna.data.repository.FirebaseSurveyRepository
import pt.guimagua.interna.data.repository.FirestoreAppointmentRepository
import pt.guimagua.interna.data.repository.FirestoreClientRepository
import pt.guimagua.interna.data.repository.FirestoreClosureRepository
import pt.guimagua.interna.data.repository.FirestoreConsumableRepository
import pt.guimagua.interna.data.repository.FirestorePoolReadingRepository
import pt.guimagua.interna.data.repository.FirestorePoolRepository
import pt.guimagua.interna.data.repository.FirestoreServiceRepository
import pt.guimagua.interna.data.repository.FirestoreSettingsRepository
import pt.guimagua.interna.data.repository.FirestoreTelemetryRepository
import pt.guimagua.interna.domain.repository.AnomalyRepository
import pt.guimagua.interna.domain.repository.AppointmentRepository
import pt.guimagua.interna.domain.repository.ClientRepository
import pt.guimagua.interna.domain.repository.ClosureRepository
import pt.guimagua.interna.domain.repository.ConsumableRepository
import pt.guimagua.interna.domain.repository.DiagnosisRepository
import pt.guimagua.interna.domain.repository.EvidenceRepository
import pt.guimagua.interna.domain.repository.PoolReadingRepository
import pt.guimagua.interna.domain.repository.PoolRepository
import pt.guimagua.interna.domain.repository.ServiceRepository
import pt.guimagua.interna.domain.repository.SettingsRepository
import pt.guimagua.interna.domain.repository.SimulationGenerator
import pt.guimagua.interna.domain.repository.SurveyRepository
import pt.guimagua.interna.domain.repository.TelemetryRepository

/** Liga as interfaces dos repositórios do domínio às implementações com o Firebase. */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    abstract fun bindAppointmentRepository(impl: FirestoreAppointmentRepository): AppointmentRepository

    @Binds
    abstract fun bindPoolRepository(impl: FirestorePoolRepository): PoolRepository

    @Binds
    abstract fun bindClientRepository(impl: FirestoreClientRepository): ClientRepository

    @Binds
    abstract fun bindServiceRepository(impl: FirestoreServiceRepository): ServiceRepository

    @Binds
    abstract fun bindPoolReadingRepository(impl: FirestorePoolReadingRepository): PoolReadingRepository

    @Binds
    abstract fun bindSettingsRepository(impl: FirestoreSettingsRepository): SettingsRepository

    @Binds
    abstract fun bindConsumableRepository(impl: FirestoreConsumableRepository): ConsumableRepository

    @Binds
    abstract fun bindClosureRepository(impl: FirestoreClosureRepository): ClosureRepository

    @Binds
    abstract fun bindEvidenceRepository(impl: FirebaseEvidenceRepository): EvidenceRepository

    @Binds
    abstract fun bindAnomalyRepository(impl: FirebaseAnomalyRepository): AnomalyRepository

    @Binds
    abstract fun bindDiagnosisRepository(impl: FirebaseDiagnosisRepository): DiagnosisRepository

    @Binds
    abstract fun bindSurveyRepository(impl: FirebaseSurveyRepository): SurveyRepository

    @Binds
    abstract fun bindTelemetryRepository(impl: FirestoreTelemetryRepository): TelemetryRepository

    @Binds
    abstract fun bindSimulationGenerator(impl: FirebaseSimulationGenerator): SimulationGenerator
}

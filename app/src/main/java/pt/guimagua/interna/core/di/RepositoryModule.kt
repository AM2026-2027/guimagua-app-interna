package pt.guimagua.interna.core.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import pt.guimagua.interna.data.repository.FirestoreAppointmentRepository
import pt.guimagua.interna.data.repository.FirestoreClientRepository
import pt.guimagua.interna.data.repository.FirestoreConsumableRepository
import pt.guimagua.interna.data.repository.FirestorePoolReadingRepository
import pt.guimagua.interna.data.repository.FirestorePoolRepository
import pt.guimagua.interna.data.repository.FirestoreServiceRepository
import pt.guimagua.interna.data.repository.FirestoreSettingsRepository
import pt.guimagua.interna.domain.repository.AppointmentRepository
import pt.guimagua.interna.domain.repository.ClientRepository
import pt.guimagua.interna.domain.repository.ConsumableRepository
import pt.guimagua.interna.domain.repository.PoolReadingRepository
import pt.guimagua.interna.domain.repository.PoolRepository
import pt.guimagua.interna.domain.repository.ServiceRepository
import pt.guimagua.interna.domain.repository.SettingsRepository

/** Liga as interfaces dos repositórios do domínio às implementações com o Firestore. */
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
}

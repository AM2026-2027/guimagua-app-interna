package pt.guimagua.interna.core.di

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import pt.guimagua.interna.BuildConfig
import pt.guimagua.interna.data.auth.FirebaseAuthRepository
import pt.guimagua.interna.domain.auth.AppConfig
import pt.guimagua.interna.domain.repository.AuthRepository
import javax.inject.Singleton

/** Liga a autenticação do domínio à implementação Firebase. */
@Module
@InstallIn(SingletonComponent::class)
abstract class AuthModule {

    @Binds
    @Singleton
    abstract fun bindAuthRepository(impl: FirebaseAuthRepository): AuthRepository

    companion object {
        @Provides
        @Singleton
        fun provideAppConfig(): AppConfig = AppConfig(staffEmailBase = BuildConfig.STAFF_EMAIL_BASE)
    }
}

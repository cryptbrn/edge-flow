package id.my.cryptbrn.edgeflow.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import id.my.cryptbrn.edgeflow.data.repository.AppRepositoryImpl
import id.my.cryptbrn.edgeflow.data.repository.SettingsRepositoryImpl
import id.my.cryptbrn.edgeflow.data.repository.SystemStateRepositoryImpl
import id.my.cryptbrn.edgeflow.domain.repository.AppRepository
import id.my.cryptbrn.edgeflow.domain.repository.SettingsRepository
import id.my.cryptbrn.edgeflow.domain.repository.SystemStateRepository

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    abstract fun bindSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository

    @Binds
    abstract fun bindAppRepository(impl: AppRepositoryImpl): AppRepository

    @Binds
    abstract fun bindSystemStateRepository(impl: SystemStateRepositoryImpl): SystemStateRepository
}

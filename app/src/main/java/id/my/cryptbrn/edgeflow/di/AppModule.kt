package id.my.cryptbrn.edgeflow.di

import android.content.ComponentName
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStoreFile
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import id.my.cryptbrn.edgeflow.data.ConfigSerializer
import id.my.cryptbrn.edgeflow.domain.model.AppConfig
import id.my.cryptbrn.edgeflow.service.GestureService
import javax.inject.Qualifier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import javax.inject.Singleton

@Qualifier
@Retention(AnnotationRetention.RUNTIME)
annotation class ApplicationScope

@Qualifier
@Retention(AnnotationRetention.RUNTIME)
annotation class GestureServiceComponent

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    @ApplicationScope
    fun provideApplicationScope(): CoroutineScope {
        return CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }

    @Provides
    @Singleton
    fun provideConfigStore(@ApplicationContext context: Context): DataStore<AppConfig> {
        return DataStoreFactory.create(
            serializer = ConfigSerializer,
            corruptionHandler = ReplaceFileCorruptionHandler {
                AppConfig()
            },
            produceFile = {
                context.dataStoreFile("config.json")
            },
        )
    }

    @Provides
    @Singleton
    @GestureServiceComponent
    fun provideGestureServiceComponent(@ApplicationContext context: Context): ComponentName {
        return ComponentName(context, GestureService::class.java)
    }
}

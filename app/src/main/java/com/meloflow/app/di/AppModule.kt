package com.meloflow.app.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import com.meloflow.app.data.DefaultClock
import com.meloflow.app.data.local.AppDatabase
import com.meloflow.app.data.local.DownloadDao
import com.meloflow.app.data.local.InteractionDao
import com.meloflow.app.data.local.LibraryDao
import com.meloflow.app.data.local.SearchHistoryDao
import com.meloflow.app.data.repository.DownloadRepositoryImpl
import com.meloflow.app.data.repository.InteractionRepositoryImpl
import com.meloflow.app.data.repository.LibraryRepositoryImpl
import com.meloflow.app.data.repository.SearchHistoryRepositoryImpl
import com.meloflow.app.data.repository.JamendoMediaSourceRepository
import com.meloflow.app.data.repository.MockMediaSourceRepository
import com.meloflow.app.data.repository.PreferencesRepositoryImpl
import com.meloflow.app.data.repository.RecommendationRepositoryImpl
import com.meloflow.app.domain.Clock
import com.meloflow.app.downloads.AppDownloadStorage
import com.meloflow.app.downloads.DownloadScheduler
import com.meloflow.app.downloads.DownloadStorage
import com.meloflow.app.downloads.WorkManagerDownloadScheduler
import com.meloflow.app.domain.repository.DownloadRepository
import com.meloflow.app.domain.recommendation.RecommendationEngine
import com.meloflow.app.domain.recommendation.RuleBasedRecommendationEngine
import com.meloflow.app.domain.repository.InteractionRepository
import com.meloflow.app.domain.repository.LibraryRepository
import com.meloflow.app.domain.repository.SearchHistoryRepository
import com.meloflow.app.domain.repository.MediaSourceRepository
import com.meloflow.app.domain.repository.PreferencesRepository
import com.meloflow.app.domain.repository.RecommendationRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AppModule {

    @Binds @Singleton
    abstract fun bindPreferencesRepository(impl: PreferencesRepositoryImpl): PreferencesRepository

    @Binds @Singleton
    abstract fun bindInteractionRepository(impl: InteractionRepositoryImpl): InteractionRepository

    @Binds @Singleton
    abstract fun bindRecommendationRepository(impl: RecommendationRepositoryImpl): RecommendationRepository

    @Binds @Singleton
    abstract fun bindLibraryRepository(impl: LibraryRepositoryImpl): LibraryRepository

    @Binds @Singleton
    abstract fun bindSearchHistoryRepository(impl: SearchHistoryRepositoryImpl): SearchHistoryRepository

    @Binds @Singleton
    abstract fun bindDownloadRepository(impl: DownloadRepositoryImpl): DownloadRepository

    @Binds @Singleton
    abstract fun bindDownloadScheduler(impl: WorkManagerDownloadScheduler): DownloadScheduler

    @Binds @Singleton
    abstract fun bindDownloadStorage(impl: AppDownloadStorage): DownloadStorage

    /** Swap this binding to replace the rule-based engine (AI service, ML model, ...). */
    @Binds
    abstract fun bindRecommendationEngine(impl: RuleBasedRecommendationEngine): RecommendationEngine

    @Binds
    abstract fun bindClock(impl: DefaultClock): Clock

    companion object {
        /** Real catalog when a Jamendo client id was built in; otherwise the clearly flagged demo data. */
        @Provides @Singleton
        fun provideMediaSource(
            mock: MockMediaSourceRepository,
            jamendo: JamendoMediaSourceRepository
        ): MediaSourceRepository = if (jamendo.isConfigured) jamendo else mock

        @Provides @Singleton
        fun providePreferencesDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
            PreferenceDataStoreFactory.create { context.preferencesDataStoreFile("user_preferences") }

        @Provides @Singleton
        fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "meloflow.db")
                // TODO(before first release): replace with real migrations and commit the exported schemas.
                .fallbackToDestructiveMigration()
                .build()

        @Provides
        fun provideInteractionDao(db: AppDatabase): InteractionDao = db.interactionDao()

        @Provides
        fun provideLibraryDao(db: AppDatabase): LibraryDao = db.libraryDao()

        @Provides
        fun provideSearchHistoryDao(db: AppDatabase): SearchHistoryDao = db.searchHistoryDao()

        @Provides
        fun provideDownloadDao(db: AppDatabase): DownloadDao = db.downloadDao()
    }
}

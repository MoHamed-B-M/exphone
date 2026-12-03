package dev.alenajam.opendialer.core.common.di

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dev.alenajam.opendialer.core.common.DefaultPhoneManager
import dev.alenajam.opendialer.core.common.DefaultPhoneManagerImpl
import dev.alenajam.opendialer.core.common.telecom.CallScreeningPreferences
import dev.alenajam.opendialer.core.common.telecom.SharedPreferencesCallScreeningPreferences
import dev.alenajam.opendialer.core.common.telecom.SharedPreferencesSimPreferenceStore
import dev.alenajam.opendialer.core.common.telecom.SimPreferenceStore
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object CommonModule {
    @Provides
    @Singleton
    fun provideDefaultPhoneManager(@ApplicationContext context: Context): DefaultPhoneManager {
        return DefaultPhoneManagerImpl(context)
    }

    @Provides
    @Singleton
    fun provideSimPreferenceStore(@ApplicationContext context: Context): SimPreferenceStore {
        return SharedPreferencesSimPreferenceStore(context)
    }

    @Provides
    @Singleton
    fun provideCallScreeningPreferences(
        @ApplicationContext context: Context,
    ): CallScreeningPreferences {
        return SharedPreferencesCallScreeningPreferences(context)
    }
}

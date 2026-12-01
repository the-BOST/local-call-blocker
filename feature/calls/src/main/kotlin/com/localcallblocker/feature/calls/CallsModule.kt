package com.localcallblocker.feature.calls

import android.content.Context
import com.localcallblocker.core.data.settings.SettingsRepository
import com.localcallblocker.feature.calls.diagnostics.DiagnosticsRepository
import com.localcallblocker.feature.calls.role.CallRoleManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object CallsModule {

    @Provides
    @Singleton
    fun provideCallRoleManager(@ApplicationContext context: Context): CallRoleManager =
        CallRoleManager(context)

    @Provides
    @Singleton
    fun provideDiagnosticsRepository(
        roleManager: CallRoleManager,
        settingsRepository: SettingsRepository,
    ): DiagnosticsRepository = DiagnosticsRepository(roleManager, settingsRepository)
}

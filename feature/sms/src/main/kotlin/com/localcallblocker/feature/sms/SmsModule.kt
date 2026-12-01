package com.localcallblocker.feature.sms

import android.content.Context
import androidx.room.Room
import com.localcallblocker.feature.sms.db.QuarantineDao
import com.localcallblocker.feature.sms.db.QuarantineRepository
import com.localcallblocker.feature.sms.db.SmsDatabase
import com.localcallblocker.feature.sms.role.SmsRoleManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object SmsModule {

    @Provides
    @Singleton
    fun provideSmsDatabase(@ApplicationContext context: Context): SmsDatabase =
        Room.databaseBuilder(context, SmsDatabase::class.java, SmsDatabase.NAME).build()

    @Provides
    fun provideQuarantineDao(db: SmsDatabase): QuarantineDao = db.quarantineDao()

    @Provides
    @Singleton
    fun provideQuarantineRepository(dao: QuarantineDao): QuarantineRepository = QuarantineRepository(dao)

    @Provides
    @Singleton
    fun provideSmsWriter(@ApplicationContext context: Context): SmsWriter = SmsWriter(context)

    @Provides
    @Singleton
    fun provideSmsRoleManager(@ApplicationContext context: Context): SmsRoleManager = SmsRoleManager(context)
}

package com.localcallblocker.core.data.di

import android.content.Context
import androidx.room.Room
import com.localcallblocker.core.data.db.BlockEventDao
import com.localcallblocker.core.data.db.BlockerDatabase
import com.localcallblocker.core.data.db.ProfileDao
import com.localcallblocker.core.data.db.RuleDao
import com.localcallblocker.core.data.db.ScheduleDao
import com.localcallblocker.core.data.phone.LibPhoneNumberNormalizer
import com.localcallblocker.core.data.phone.RegionProvider
import com.localcallblocker.core.data.repository.ContactsRepository
import com.localcallblocker.core.data.repository.JournalRepository
import com.localcallblocker.core.data.repository.ProfileRepository
import com.localcallblocker.core.data.repository.RuleRepository
import com.localcallblocker.core.data.repository.RuleSnapshotFactory
import com.localcallblocker.core.data.seed.SeedLoader
import com.localcallblocker.core.data.settings.SettingsRepository
import com.localcallblocker.core.data.transfer.DataTransferService
import com.localcallblocker.core.rules.PhoneNormalizer
import com.localcallblocker.core.rules.RuleEngine
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): BlockerDatabase =
        Room.databaseBuilder(context, BlockerDatabase::class.java, BlockerDatabase.NAME).build()

    @Provides fun provideRuleDao(db: BlockerDatabase): RuleDao = db.ruleDao()
    @Provides fun provideProfileDao(db: BlockerDatabase): ProfileDao = db.profileDao()
    @Provides fun provideScheduleDao(db: BlockerDatabase): ScheduleDao = db.scheduleDao()
    @Provides fun provideBlockEventDao(db: BlockerDatabase): BlockEventDao = db.blockEventDao()

    @Provides
    @Singleton
    fun provideNormalizer(@ApplicationContext context: Context): PhoneNormalizer =
        LibPhoneNumberNormalizer(context)

    @Provides
    @Singleton
    fun provideRegionProvider(@ApplicationContext context: Context): RegionProvider =
        RegionProvider(context)

    @Provides @Singleton
    fun provideSettingsRepository(@ApplicationContext context: Context): SettingsRepository =
        SettingsRepository(context)

    @Provides @Singleton
    fun provideContactsRepository(@ApplicationContext context: Context): ContactsRepository =
        ContactsRepository(context)

    @Provides @Singleton
    fun provideRuleRepository(dao: RuleDao): RuleRepository = RuleRepository(dao)

    @Provides @Singleton
    fun provideProfileRepository(profileDao: ProfileDao, scheduleDao: ScheduleDao): ProfileRepository =
        ProfileRepository(profileDao, scheduleDao)

    @Provides @Singleton
    fun provideJournalRepository(dao: BlockEventDao): JournalRepository = JournalRepository(dao)

    @Provides @Singleton
    fun provideDataTransferService(db: BlockerDatabase): DataTransferService = DataTransferService(db)

    @Provides @Singleton
    fun provideSeedLoader(@ApplicationContext context: Context, dao: RuleDao): SeedLoader =
        SeedLoader(context, dao)

    @Provides @Singleton
    fun provideSnapshotFactory(
        ruleRepository: RuleRepository,
        profileRepository: ProfileRepository,
        settingsRepository: SettingsRepository,
        contactsRepository: ContactsRepository,
        normalizer: PhoneNormalizer,
        regionProvider: RegionProvider,
    ): RuleSnapshotFactory = RuleSnapshotFactory(
        ruleRepository, profileRepository, settingsRepository, contactsRepository, normalizer, regionProvider,
    )

    /** Singleton engine shared across the app; snapshot is published to it. */
    @Provides @Singleton
    fun provideRuleEngine(): RuleEngine = RuleEngine()

    @Provides @Singleton
    fun provideSnapshotCoordinator(
        factory: RuleSnapshotFactory,
        engine: RuleEngine,
        ruleRepository: RuleRepository,
        profileRepository: ProfileRepository,
        settingsRepository: SettingsRepository,
        contactsRepository: ContactsRepository,
    ): com.localcallblocker.core.data.repository.SnapshotCoordinator =
        com.localcallblocker.core.data.repository.SnapshotCoordinator(
            factory, engine, ruleRepository, profileRepository, settingsRepository, contactsRepository,
        )
}

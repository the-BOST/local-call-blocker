package com.localcallblocker.core.data.repository

import com.localcallblocker.core.data.db.ProfileDao
import com.localcallblocker.core.data.db.ScheduleDao
import com.localcallblocker.core.data.db.toEntity
import com.localcallblocker.core.data.db.toModel
import com.localcallblocker.core.model.Profile
import com.localcallblocker.core.model.Schedule
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ProfileRepository(
    private val profileDao: ProfileDao,
    private val scheduleDao: ScheduleDao,
) {
    fun observeProfiles(): Flow<List<Profile>> =
        profileDao.observeAll().map { list -> list.map { it.toModel() } }

    suspend fun getProfiles(): List<Profile> = profileDao.getAll().map { it.toModel() }

    suspend fun getProfile(id: Long): Profile? = profileDao.getById(id)?.toModel()

    suspend fun upsert(profile: Profile): Long = profileDao.upsert(profile.toEntity())

    suspend fun delete(profile: Profile) = profileDao.delete(profile.toEntity())

    suspend fun count(): Int = profileDao.count()

    // --- Schedules ---

    fun observeSchedules(): Flow<List<Schedule>> =
        scheduleDao.observeAll().map { list -> list.map { it.toModel() } }

    suspend fun getEnabledSchedules(): List<Schedule> = scheduleDao.getEnabled().map { it.toModel() }

    suspend fun getAllSchedules(): List<Schedule> = scheduleDao.getAll().map { it.toModel() }

    suspend fun upsertSchedule(schedule: Schedule): Long = scheduleDao.upsert(schedule.toEntity())

    suspend fun deleteSchedule(schedule: Schedule) = scheduleDao.delete(schedule.toEntity())
}

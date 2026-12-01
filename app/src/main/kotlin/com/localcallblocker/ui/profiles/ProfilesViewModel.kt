package com.localcallblocker.ui.profiles

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.localcallblocker.core.data.repository.ProfileRepository
import com.localcallblocker.core.model.Action
import com.localcallblocker.core.model.Profile
import com.localcallblocker.core.model.Schedule
import com.localcallblocker.schedule.ProfileScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.DayOfWeek
import java.time.LocalTime
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class ProfilesViewModel @Inject constructor(
    private val profileRepository: ProfileRepository,
    private val profileScheduler: ProfileScheduler,
) : ViewModel() {

    val profiles: StateFlow<List<Profile>> =
        profileRepository.observeProfiles().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val schedules: StateFlow<List<Schedule>> =
        profileRepository.observeSchedules().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setDefaultAction(profile: Profile, action: Action) = viewModelScope.launch {
        profileRepository.upsert(profile.copy(defaultAction = action))
    }

    fun addNightSchedule(profileId: Long) = viewModelScope.launch {
        profileRepository.upsertSchedule(
            Schedule(
                id = 0,
                profileId = profileId,
                daysOfWeek = DayOfWeek.entries.toSet(),
                start = LocalTime.of(22, 0),
                end = LocalTime.of(7, 0),
                enabled = true,
            ),
        )
        profileScheduler.applyAndReschedule()
    }

    fun toggleSchedule(schedule: Schedule, enabled: Boolean) = viewModelScope.launch {
        profileRepository.upsertSchedule(schedule.copy(enabled = enabled))
        profileScheduler.applyAndReschedule()
    }

    fun deleteSchedule(schedule: Schedule) = viewModelScope.launch {
        profileRepository.deleteSchedule(schedule)
        profileScheduler.applyAndReschedule()
    }
}

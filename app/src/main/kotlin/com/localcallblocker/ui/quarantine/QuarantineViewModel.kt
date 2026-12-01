package com.localcallblocker.ui.quarantine

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.localcallblocker.feature.sms.db.QuarantineRepository
import com.localcallblocker.feature.sms.db.QuarantinedSmsEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class QuarantineViewModel @Inject constructor(
    private val quarantineRepository: QuarantineRepository,
) : ViewModel() {

    val items: StateFlow<List<QuarantinedSmsEntity>> =
        quarantineRepository.observeAll()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun delete(id: Long) = viewModelScope.launch { quarantineRepository.delete(id) }
    fun clear() = viewModelScope.launch { quarantineRepository.clear() }
}

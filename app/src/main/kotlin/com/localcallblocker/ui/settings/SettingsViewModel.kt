package com.localcallblocker.ui.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.localcallblocker.core.data.repository.JournalRepository
import com.localcallblocker.core.data.seed.SeedLoader
import com.localcallblocker.core.data.settings.Retention
import com.localcallblocker.core.data.settings.Settings
import com.localcallblocker.core.data.settings.SettingsRepository
import com.localcallblocker.core.data.transfer.DataTransferService
import com.localcallblocker.core.data.transfer.ExportDocument
import com.localcallblocker.core.data.transfer.ImportPreview
import com.localcallblocker.core.data.transfer.ImportStrategy
import com.localcallblocker.core.data.transfer.ParseResult
import com.localcallblocker.core.data.transfer.TransferCodec
import com.localcallblocker.feature.sms.role.SmsRoleManager
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** A parsed-but-not-yet-applied import awaiting the user's conflict choice. */
data class PendingImport(val document: ExportDocument, val preview: ImportPreview)

sealed interface UserMessage {
    data class Info(val text: String) : UserMessage
    data class Error(val text: String) : UserMessage
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val transferService: DataTransferService,
    private val seedLoader: SeedLoader,
    private val journalRepository: JournalRepository,
    private val smsRoleManager: SmsRoleManager,
) : ViewModel() {

    val settings: StateFlow<Settings> =
        settingsRepository.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Settings())

    private val _message = kotlinx.coroutines.flow.MutableStateFlow<UserMessage?>(null)
    val message: StateFlow<UserMessage?> = _message
    fun consumeMessage() { _message.value = null }

    private val _pendingImport = kotlinx.coroutines.flow.MutableStateFlow<PendingImport?>(null)
    val pendingImport: StateFlow<PendingImport?> = _pendingImport
    fun cancelImport() { _pendingImport.value = null }

    fun setBlockingEnabled(v: Boolean) = viewModelScope.launch { settingsRepository.setBlockingEnabled(v) }
    fun setSkipCallLog(v: Boolean) = viewModelScope.launch { settingsRepository.setSkipCallLog(v) }
    fun setRegion(v: String?) = viewModelScope.launch { settingsRepository.setRegionOverride(v) }

    /** Intent to become the default SMS app (launched by the screen on enable). */
    fun smsRoleIntent(): android.content.Intent? = smsRoleManager.requestRoleIntent()

    fun enableSmsModule() = viewModelScope.launch {
        // Flip the SMS components on, then persist the flag. The screen launches
        // the role request; SMS permissions are only obtained by holding the role.
        smsRoleManager.setComponentsEnabled(true)
        settingsRepository.setSmsModuleEnabled(true)
    }

    fun disableSmsModule() = viewModelScope.launch {
        settingsRepository.setSmsModuleEnabled(false)
        smsRoleManager.setComponentsEnabled(false)
    }

    fun setRetention(retention: Retention) = viewModelScope.launch {
        settingsRepository.setRetention(retention)
        journalRepository.purge(retention.days, System.currentTimeMillis())
    }

    fun reloadArcep() = viewModelScope.launch {
        seedLoader.reloadArcep()
        _message.value = UserMessage.Info("Règles ARCEP rechargées.")
    }

    fun clearJournal() = viewModelScope.launch {
        journalRepository.clear()
        _message.value = UserMessage.Info("Journal effacé.")
    }

    // --- Export ---

    fun exportJson(uri: Uri) = viewModelScope.launch {
        runCatching {
            val doc = transferService.exportAll()
            writeText(uri, TransferCodec.encodeJson(doc))
        }.onSuccess { _message.value = UserMessage.Info("Export JSON réussi.") }
            .onFailure { _message.value = UserMessage.Error("Échec de l'export : ${it.message}") }
    }

    fun exportCsv(uri: Uri) = viewModelScope.launch {
        runCatching { writeText(uri, transferService.exportRulesCsv()) }
            .onSuccess { _message.value = UserMessage.Info("Export CSV réussi.") }
            .onFailure { _message.value = UserMessage.Error("Échec de l'export : ${it.message}") }
    }

    // --- Import ---

    fun stageImport(uri: Uri, isCsv: Boolean) = viewModelScope.launch {
        val text = runCatching { readText(uri) }.getOrElse {
            _message.value = UserMessage.Error("Fichier illisible : ${it.message}")
            return@launch
        }
        val parse = if (isCsv) TransferCodec.decodeCsv(text) else TransferCodec.decodeJson(text)
        when (parse) {
            is ParseResult.Failure ->
                _message.value = UserMessage.Error(parse.errors.joinToString("\n"))
            is ParseResult.Success -> {
                val preview = transferService.preview(parse.document)
                _pendingImport.value = PendingImport(parse.document, preview)
            }
        }
    }

    fun applyImport(strategy: ImportStrategy) = viewModelScope.launch {
        val pending = _pendingImport.value ?: return@launch
        runCatching { transferService.apply(pending.document, strategy) }
            .onSuccess { _message.value = UserMessage.Info("Import appliqué.") }
            .onFailure { _message.value = UserMessage.Error("Échec de l'import : ${it.message}") }
        _pendingImport.value = null
    }

    private fun writeText(uri: Uri, text: String) {
        context.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray()) }
            ?: error("flux de sortie indisponible")
    }

    private fun readText(uri: Uri): String =
        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            ?: error("flux d'entrée indisponible")
}

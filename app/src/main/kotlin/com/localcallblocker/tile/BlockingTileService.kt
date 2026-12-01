package com.localcallblocker.tile

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.localcallblocker.core.data.repository.SnapshotCoordinator
import com.localcallblocker.core.data.settings.SettingsRepository
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Quick Settings tile to toggle blocking on/off without opening the app.
 */
@AndroidEntryPoint
class BlockingTileService : TileService() {

    @Inject lateinit var settingsRepository: SettingsRepository
    @Inject lateinit var coordinator: SnapshotCoordinator

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartListening() {
        scope.launch {
            val enabled = settingsRepository.settings.first().blockingEnabled
            render(enabled)
        }
    }

    override fun onClick() {
        scope.launch {
            val current = settingsRepository.settings.first().blockingEnabled
            settingsRepository.setBlockingEnabled(!current)
            coordinator.refresh()
            render(!current)
        }
    }

    private fun render(enabled: Boolean) {
        val tile = qsTile ?: return
        tile.state = if (enabled) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = "Local Call Blocker"
        tile.contentDescription = if (enabled) "Blocage activé" else "Blocage désactivé"
        tile.updateTile()
    }
}

package id.my.cryptbrn.edgeflow.service

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import dagger.hilt.android.AndroidEntryPoint
import id.my.cryptbrn.edgeflow.R
import id.my.cryptbrn.edgeflow.domain.repository.SettingsRepository
import id.my.cryptbrn.edgeflow.domain.repository.SystemStateRepository
import id.my.cryptbrn.edgeflow.util.serviceScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class ToggleTile : TileService() {
    @Inject
    lateinit var settings: SettingsRepository

    @Inject
    lateinit var systemState: SystemStateRepository

    private val scope: CoroutineScope = serviceScope()
    private var showing: Job? = null

    override fun onStartListening() {
        super.onStartListening()
        showing = scope.launch {
            combine(settings.config, systemState.serviceEnabled) { config, serviceEnabled ->
                config.settings.enabled && serviceEnabled
            }.collect { on ->
                render(on)
            }
        }
    }

    override fun onStopListening() {
        val job = showing
        if (job != null) {
            job.cancel()
            showing = null
        }
        super.onStopListening()
    }

    override fun onClick() {
        if (!systemState.isServiceEnabled()) {
            openServiceSettings()
            return
        }
        scope.launch {
            settings.toggleGestures()
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun render(on: Boolean) {
        val tile = qsTile
        if (tile == null) {
            return
        }
        if (on) {
            tile.state = Tile.STATE_ACTIVE
        } else {
            tile.state = Tile.STATE_INACTIVE
        }
        tile.label = getString(R.string.tile_label)
        var description = R.string.tile_state_off
        if (on) {
            description = R.string.tile_state_on
        }
        tile.contentDescription = getString(description)
        tile.updateTile()
    }

    private fun openServiceSettings() {
        val intent = systemState.serviceSettingsIntent()
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startActivityAndCollapse(
                PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE)
            )
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
}

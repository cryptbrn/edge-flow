package id.my.cryptbrn.edgeflow.core.service

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import id.my.cryptbrn.edgeflow.R
import id.my.cryptbrn.edgeflow.core.config.ConfigStore

class ToggleTile : TileService() {
    private val store by lazy { ConfigStore(this) }

    override fun onStartListening() {
        render()
    }

    override fun onClick() {
        if (!ServiceStatus.isEnabled(this)) {
            openServiceSettings()
            return
        }
        store.updateSettings { current ->
            current.copy(enabled = !current.enabled)
        }
        render()
    }

    private fun render() {
        val tile = qsTile
        if (tile == null) {
            return
        }
        val on = store.settings().enabled && ServiceStatus.isEnabled(this)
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
        val intent = ServiceStatus.settingsIntent(this)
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

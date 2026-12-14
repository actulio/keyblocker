package dev.actulio.keyblocker

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

/**
 * Quick Settings tile.
 * On  -> tap turns the accessibility service fully off (so apps that refuse to run
 *        alongside accessibility services, like some banks, stop complaining).
 * Off -> tap opens Accessibility settings to switch it back on (an app cannot
 *        re-enable its own accessibility service without extra permissions).
 */
class ToggleTileService : TileService() {

    override fun onStartListening() = render()

    override fun onClick() {
        if (BlockerService.turnOff()) {
            render(forceOff = true)
        } else {
            openAccessibilitySettings()
        }
    }

    private fun render(forceOff: Boolean = false) {
        val tile = qsTile ?: return
        val on = !forceOff && BlockerService.running != null
        tile.state = if (on) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        if (Build.VERSION.SDK_INT >= 29) {
            tile.subtitle = getString(if (on) R.string.tile_on else R.string.tile_off)
        }
        tile.updateTile()
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    private fun openAccessibilitySettings() {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= 34) {
            val pi = PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE)
            startActivityAndCollapse(pi)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
}

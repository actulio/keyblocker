package dev.actulio.keyblocker

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Intent
import android.service.quicksettings.TileService
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent

/**
 * Swallows the keys in the user's list while blocking is on. Every other key passes through untouched.
 * Returning true from onKeyEvent consumes the event (DOWN, auto-repeats and UP alike),
 * so a stuck key's repeat stream is dropped too.
 */
class BlockerService : AccessibilityService() {

    companion object {
        /** The running service, if any. Used to shut it down fully (e.g. before opening a bank app). */
        @Volatile var running: BlockerService? = null
            private set

        /** Turns the accessibility service fully off. Returns false if it wasn't running. */
        fun turnOff(): Boolean {
            val s = running ?: return false
            s.disableSelf()
            return true
        }
    }

    override fun onServiceConnected() {
        running = this
        refreshTile()
    }

    override fun onUnbind(intent: Intent?): Boolean {
        running = null
        refreshTile()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        running = null
        refreshTile()
        super.onDestroy()
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        val code = event.keyCode
        if (code in Prefs.UNBLOCKABLE) return false
        if (!Prefs.isBlocking(this)) return false
        if (!Prefs.isBlockedKey(this, code)) return false
        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
            Prefs.countBlocked(this, code)
        }
        return true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit // subscribed to none

    override fun onInterrupt() = Unit

    private fun refreshTile() =
        TileService.requestListeningState(this, ComponentName(this, ToggleTileService::class.java))
}

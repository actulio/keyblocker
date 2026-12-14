package dev.actulio.keyblocker

import android.content.Context
import android.view.KeyEvent
import java.time.LocalDate

object Prefs {
    const val FILE = "prefs"
    private const val BLOCKING = "blocking"
    private const val KEYS = "keys"                // set of key codes to block
    private const val BLOCKED_COUNT = "blocked_count"
    private const val DAY_PREFIX = "day_"          // day_<epochDay> -> presses blocked that day
    private const val KEY_PREFIX = "key_count_"    // key_count_<keyCode> -> presses blocked for that key
    private const val KEEP_DAYS = 14

    /** Keys that must never be blocked: losing them could lock you out of the phone. */
    val UNBLOCKABLE = setOf(
        KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_HOME, KeyEvent.KEYCODE_APP_SWITCH,
        KeyEvent.KEYCODE_POWER, KeyEvent.KEYCODE_SLEEP, KeyEvent.KEYCODE_WAKEUP,
        KeyEvent.KEYCODE_UNKNOWN,
    )

    private fun sp(c: Context) = c.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun isBlocking(c: Context) = sp(c).getBoolean(BLOCKING, true)
    fun setBlocking(c: Context, on: Boolean) = sp(c).edit().putBoolean(BLOCKING, on).apply()

    fun blockedKeys(c: Context): List<Int> =
        (sp(c).getStringSet(KEYS, null) ?: setOf(KeyEvent.KEYCODE_VOLUME_UP.toString()))
            .mapNotNull { it.toIntOrNull() }.sorted()

    fun isBlockedKey(c: Context, keyCode: Int) = keyCode in blockedKeys(c)

    /** Returns false if the key can't be blocked or is already in the list. */
    fun addKey(c: Context, keyCode: Int): Boolean {
        if (keyCode in UNBLOCKABLE) return false
        val keys = blockedKeys(c)
        if (keyCode in keys) return false
        sp(c).edit().putStringSet(KEYS, (keys + keyCode).map { it.toString() }.toSet()).apply()
        return true
    }

    fun removeKey(c: Context, keyCode: Int) {
        val keys = blockedKeys(c) - keyCode
        sp(c).edit().putStringSet(KEYS, keys.map { it.toString() }.toSet()).remove(KEY_PREFIX + keyCode).apply()
    }

    fun blockedCount(c: Context) = sp(c).getInt(BLOCKED_COUNT, 0)
    fun keyCount(c: Context, keyCode: Int) = sp(c).getInt(KEY_PREFIX + keyCode, 0)

    fun countBlocked(c: Context, keyCode: Int) {
        val p = sp(c)
        val today = LocalDate.now().toEpochDay()
        val e = p.edit()
            .putInt(BLOCKED_COUNT, p.getInt(BLOCKED_COUNT, 0) + 1)
            .putInt(DAY_PREFIX + today, p.getInt(DAY_PREFIX + today, 0) + 1)
            .putInt(KEY_PREFIX + keyCode, p.getInt(KEY_PREFIX + keyCode, 0) + 1)
        p.all.keys
            .filter { it.startsWith(DAY_PREFIX) }
            .filter { (it.removePrefix(DAY_PREFIX).toLongOrNull() ?: 0) < today - KEEP_DAYS }
            .forEach { e.remove(it) }
        e.apply()
    }

    /** Presses blocked on each of the last 7 days, oldest first (last item = today). */
    fun lastWeek(c: Context): List<Int> {
        val p = sp(c)
        val today = LocalDate.now().toEpochDay()
        return (6 downTo 0).map { p.getInt(DAY_PREFIX + (today - it), 0) }
    }

    fun resetCount(c: Context) {
        val p = sp(c)
        val e = p.edit().putInt(BLOCKED_COUNT, 0)
        p.all.keys.filter { it.startsWith(DAY_PREFIX) || it.startsWith(KEY_PREFIX) }.forEach { e.remove(it) }
        e.apply()
    }
}

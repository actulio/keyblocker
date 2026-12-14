package dev.actulio.keyblocker

import android.content.Context
import java.time.LocalDate

object Prefs {
    const val FILE = "prefs"
    private const val BLOCKING = "blocking"
    private const val BLOCKED_COUNT = "blocked_count"
    private const val DAY_PREFIX = "day_" // day_<epochDay> -> presses blocked that day
    private const val KEEP_DAYS = 14

    private fun sp(c: Context) = c.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun isBlocking(c: Context) = sp(c).getBoolean(BLOCKING, true)
    fun setBlocking(c: Context, on: Boolean) = sp(c).edit().putBoolean(BLOCKING, on).apply()

    fun blockedCount(c: Context) = sp(c).getInt(BLOCKED_COUNT, 0)

    fun countBlocked(c: Context) {
        val p = sp(c)
        val today = LocalDate.now().toEpochDay()
        val e = p.edit()
            .putInt(BLOCKED_COUNT, p.getInt(BLOCKED_COUNT, 0) + 1)
            .putInt(DAY_PREFIX + today, p.getInt(DAY_PREFIX + today, 0) + 1)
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
        p.all.keys.filter { it.startsWith(DAY_PREFIX) }.forEach { e.remove(it) }
        e.apply()
    }
}

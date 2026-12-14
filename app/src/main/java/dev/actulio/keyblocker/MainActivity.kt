package dev.actulio.keyblocker

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.os.Bundle
import android.provider.Settings
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

class MainActivity : Activity() {

    private lateinit var statusPill: TextView
    private lateinit var glyph: DotMatrixView
    private lateinit var heroCaption: TextView
    private lateinit var headline1: TextView
    private lateinit var headline2: TextView
    private lateinit var body: TextView
    private lateinit var total: TextView
    private lateinit var todayPill: TextView
    private lateinit var weekTotal: TextView
    private lateinit var week: WeekDotsView
    private lateinit var blockSwitch: PillSwitch
    private lateinit var switchSub: TextView
    private lateinit var cta: View
    private lateinit var ctaText: TextView
    private lateinit var restrictedHint: TextView

    private val prefsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> refresh() }

    @Suppress("DEPRECATION")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Palette.apply(this)
        window.statusBarColor = Palette.BG
        window.navigationBarColor = Palette.BG
        window.decorView.systemUiVisibility = if (Palette.dark) 0 else
            View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR

        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dpi(20), dpi(12), dpi(20), dpi(28))
        }
        column.addView(header())
        column.addView(hero(), lp(top = 16))
        column.addView(headlines(), lp(top = 28))
        column.addView(statsCard(), lp(top = 24))
        column.addView(weekCard(), lp(top = 12))
        column.addView(switchCard(), lp(top = 12))
        column.addView(ctaPill(), lp(top = 20))
        restrictedHint = small(getString(R.string.restricted_hint)).apply { gravity = Gravity.CENTER }
        column.addView(restrictedHint, lp(top = 12))
        column.addView(small(getString(R.string.tile_hint)).apply { gravity = Gravity.CENTER }, lp(top = 20))
        column.addView(small(getString(R.string.privacy_note)).apply { gravity = Gravity.CENTER }, lp(top = 10))

        val root = ScrollView(this).apply {
            setBackgroundColor(Palette.BG)
            isVerticalScrollBarEnabled = false
            addView(column)
            setOnApplyWindowInsetsListener { v, insets ->
                v.setPadding(0, insets.systemWindowInsetTop, 0, insets.systemWindowInsetBottom)
                insets
            }
        }
        setContentView(root)
    }

    // ---------- sections ----------

    private fun header() = LinearLayout(this).apply {
        gravity = Gravity.CENTER_VERTICAL
        addView(text(getString(R.string.wordmark), 20f, Palette.INK, Type.bold).apply { letterSpacing = -0.03f })
        addView(View(context), LinearLayout.LayoutParams(0, 1, 1f))
        addView(text("v" + packageManager.getPackageInfo(packageName, 0).versionName, 12f, Palette.MUTED))
    }

    private fun hero() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = rounded(Palette.CARD, dp(28))
        setPadding(dpi(18), dpi(18), dpi(18), dpi(18))

        val top = LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL
            statusPill = text("", 11f, Palette.INK, Type.bold).apply {
                letterSpacing = 0.12f
                background = rounded(Palette.BG, dp(99))
                setPadding(dpi(12), dpi(6), dpi(12), dpi(6))
            }
            addView(statusPill)
            addView(View(context), LinearLayout.LayoutParams(0, 1, 1f))
            addView(text(getString(R.string.key_name), 11f, Palette.MUTED, Type.medium))
        }
        addView(top)

        glyph = DotMatrixView(context)
        addView(glyph, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
            topMargin = dpi(18); bottomMargin = dpi(14); leftMargin = dpi(8); rightMargin = dpi(8)
        })

        val bottom = LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL
            heroCaption = text("", 13f, Palette.INK).apply { setLineSpacing(0f, 1.15f) }
            addView(heroCaption, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { rightMargin = dpi(12) })
            addView(circle("↗", Palette.INK, Palette.CARD, 52) { openAccessibility() })
        }
        addView(bottom)
    }

    private fun headlines() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dpi(4), 0, dpi(4), 0)
        headline1 = text("", 34f, Palette.INK, Type.bold).apply { letterSpacing = -0.045f; includeFontPadding = false }
        headline2 = text("", 34f, Palette.MUTED, Type.bold).apply { letterSpacing = -0.045f; includeFontPadding = false }
        body = text("", 14f, Palette.MUTED).apply { setLineSpacing(0f, 1.2f) }
        addView(headline1)
        addView(headline2, lp(top = 2))
        addView(body, lp(top = 12))
    }

    private fun statsCard() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = strongCard(dp(28))
        setPadding(dpi(20), dpi(18), dpi(20), dpi(20))

        addView(LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(text(getString(R.string.blocked_label), 12f, Palette.MUTED, Type.medium))
            addView(View(context), LinearLayout.LayoutParams(0, 1, 1f))
            addView(text(getString(R.string.reset_count), 12f, Color.WHITE, Type.medium).apply {
                background = rounded(Palette.FAINT_ON_DARK, dp(99))
                setPadding(dpi(12), dpi(6), dpi(12), dpi(6))
                setOnClickListener { Prefs.resetCount(this@MainActivity) }
            })
        })
        total = text("0", 52f, Color.WHITE, Type.bold).apply { letterSpacing = -0.04f; includeFontPadding = false }
        addView(total, lp(top = 6))
        todayPill = text("", 12f, Palette.ACCENT, Type.medium).apply {
            background = rounded(Palette.ACCENT_SOFT, dp(99))
            setPadding(dpi(10), dpi(5), dpi(10), dpi(5))
        }
        addView(todayPill, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { topMargin = dpi(10) })
    }

    private fun weekCard() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = rounded(Palette.CARD, dp(28))
        setPadding(dpi(18), dpi(18), dpi(18), dpi(14))
        addView(LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(text(getString(R.string.this_week), 16f, Palette.INK, Type.bold).apply { letterSpacing = -0.02f })
            addView(View(context), LinearLayout.LayoutParams(0, 1, 1f))
            weekTotal = text("", 12f, Palette.MUTED, Type.medium)
            addView(weekTotal)
        })
        week = WeekDotsView(context)
        addView(week, lp(top = 10))
    }

    private fun switchCard() = LinearLayout(this).apply {
        gravity = Gravity.CENTER_VERTICAL
        background = strongCard(dp(28))
        setPadding(dpi(20), dpi(18), dpi(18), dpi(18))
        addView(LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            switchSub = text("", 12f, Palette.MUTED, Type.medium)
            addView(switchSub)
            addView(text(getString(R.string.block_volume_up), 18f, Color.WHITE, Type.bold).apply { letterSpacing = -0.02f }, lp(top = 2))
        }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        blockSwitch = PillSwitch(context).apply { onToggle = { Prefs.setBlocking(this@MainActivity, it) } }
        addView(blockSwitch)
    }

    private fun ctaPill() = LinearLayout(this).apply {
        gravity = Gravity.CENTER_VERTICAL
        background = strongCard(dp(99))
        setPadding(dpi(8), dpi(8), dpi(22), dpi(8))
        addView(circle("→", Palette.ACCENT, Color.WHITE, 52, clickable = false))
        ctaText = text("", 15f, Color.WHITE, Type.medium)
        addView(ctaText, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { leftMargin = dpi(16) })
        addView(text("›››", 18f, Palette.MUTED, Type.medium))
        setOnClickListener {
            if (BlockerService.running != null) {
                BlockerService.turnOff(); postDelayed({ refresh() }, 300)
            } else openAccessibility()
        }
        cta = this
    }

    // ---------- state ----------

    override fun onResume() {
        super.onResume()
        getSharedPreferences(Prefs.FILE, MODE_PRIVATE).registerOnSharedPreferenceChangeListener(prefsListener)
        refresh()
    }

    override fun onPause() {
        getSharedPreferences(Prefs.FILE, MODE_PRIVATE).unregisterOnSharedPreferenceChangeListener(prefsListener)
        super.onPause()
    }

    private fun refresh() {
        val on = isServiceEnabled()
        val blocking = Prefs.isBlocking(this)
        val active = on && blocking

        val label = getString(if (active) R.string.pill_active else if (on) R.string.pill_paused else R.string.pill_off)
        statusPill.text = SpannableString("●  $label").apply {
            setSpan(ForegroundColorSpan(if (active) Palette.ACCENT else Palette.MUTED), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        glyph.blocked = active
        heroCaption.text = getString(if (on) R.string.hero_on else R.string.hero_off)

        val (h1, h2, b) = when {
            active -> Triple(R.string.h1_active, R.string.h2_active, R.string.body_active)
            on -> Triple(R.string.h1_paused, R.string.h2_paused, R.string.body_paused)
            else -> Triple(R.string.h1_off, R.string.h2_off, R.string.body_off)
        }
        headline1.setText(h1); headline2.setText(h2); body.setText(b)

        val days = Prefs.lastWeek(this)
        total.text = Prefs.blockedCount(this).toString()
        todayPill.text = getString(R.string.today_count, days.last())
        week.values = days
        week.labels = (6 downTo 0).map { dayLabel(LocalDate.now().minusDays(it.toLong())) }
        weekTotal.text = getString(R.string.week_total, days.sum())

        blockSwitch.setChecked(blocking)
        switchSub.text = getString(if (blocking) R.string.switch_sub_on else R.string.switch_sub_off)

        ctaText.text = getString(if (on) R.string.cta_turn_off else R.string.cta_turn_on)
        restrictedHint.visibility = if (on) View.GONE else View.VISIBLE
    }

    private fun isServiceEnabled(): Boolean {
        val me = ComponentName(this, BlockerService::class.java)
        val enabled = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
            ?: return false
        return enabled.split(':').any { ComponentName.unflattenFromString(it) == me }
    }

    private fun openAccessibility() = startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))

    private fun dayLabel(d: LocalDate) =
        d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())
            .trimEnd('.').take(3).replaceFirstChar { it.titlecase(Locale.getDefault()) }

    // ---------- tiny view helpers ----------

    private fun text(s: String, size: Float, color: Int, face: android.graphics.Typeface = Type.regular) =
        TextView(this).apply { text = s; textSize = size; setTextColor(color); typeface = face }

    private fun small(s: String) = text(s, 12f, Palette.MUTED).apply { setLineSpacing(0f, 1.2f) }

    private fun circle(glyph: String, bg: Int, fg: Int, sizeDp: Int, clickable: Boolean = true, onClick: (() -> Unit)? = null) =
        FrameLayout(this).apply {
            background = rounded(bg, dp(sizeDp) / 2)
            layoutParams = LinearLayout.LayoutParams(dpi(sizeDp), dpi(sizeDp))
            addView(text(glyph, 20f, fg, Type.bold).apply { gravity = Gravity.CENTER },
                FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
            if (clickable && onClick != null) setOnClickListener { onClick() } else isClickable = false
        }

    private fun lp(top: Int = 0) = LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dpi(top) }
}

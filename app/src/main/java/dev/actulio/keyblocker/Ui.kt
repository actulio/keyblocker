package dev.actulio.keyblocker

import android.animation.ValueAnimator
import android.content.Context
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.view.animation.DecelerateInterpolator
import kotlin.math.ceil
import kotlin.math.min

/**
 * Colours for the current mode. Call [apply] before building views; the activity is
 * recreated when the system switches between light and dark, so it re-applies itself.
 */
object Palette {
    var dark = false; private set
    var BG = 0; private set            // screen background
    var CARD = 0; private set          // soft cards (hero, week chart)
    var INK = 0; private set           // primary text and filled dots on BG/CARD
    var MUTED = 0; private set         // secondary text
    var FAINT = 0; private set         // empty dots on CARD
    var STRONG = 0; private set        // contrast cards (stats, switch, CTA)
    var STRONG_STROKE = 0; private set // outline for STRONG cards (dark mode only)
    var FAINT_ON_DARK = 0; private set // chips/empty track on STRONG
    val ON_STRONG = Color.WHITE
    val ACCENT = Color.parseColor("#FF4F1A")
    val ACCENT_SOFT = Color.parseColor("#3A1A10")

    fun apply(c: Context) {
        dark = (c.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        if (dark) {
            BG = Color.parseColor("#121212"); CARD = Color.parseColor("#1E1E1E")
            INK = Color.parseColor("#F2F2F0"); MUTED = Color.parseColor("#8C8C8A")
            FAINT = Color.parseColor("#343434"); STRONG = Color.BLACK
            STRONG_STROKE = Color.parseColor("#2A2A2A"); FAINT_ON_DARK = Color.parseColor("#262626")
        } else {
            BG = Color.parseColor("#EDEDEB"); CARD = Color.WHITE
            INK = Color.parseColor("#111111"); MUTED = Color.parseColor("#9C9C9A")
            FAINT = Color.parseColor("#E3E3E1"); STRONG = Color.parseColor("#111111")
            STRONG_STROKE = STRONG; FAINT_ON_DARK = Color.parseColor("#2C2C2C")
        }
    }
}

fun Context.strongCard(radius: Float) = rounded(Palette.STRONG, radius, Palette.STRONG_STROKE, dpi(1))

object Type {
    val bold: Typeface = Typeface.create(Typeface.SANS_SERIF, 700, false)
    val medium: Typeface = Typeface.create(Typeface.SANS_SERIF, 500, false)
    val regular: Typeface = Typeface.create(Typeface.SANS_SERIF, 400, false)
}

fun Context.dp(v: Number) = v.toFloat() * resources.displayMetrics.density
fun Context.dpi(v: Number) = dp(v).toInt()

fun rounded(color: Int, radius: Float, stroke: Int? = null, strokeW: Int = 0) = GradientDrawable().apply {
    setColor(color)
    cornerRadius = radius
    if (stroke != null) setStroke(strokeW, stroke)
}

/**
 * Dot-matrix glyph: a speaker, with an orange X when Volume Up is blocked
 * or orange sound waves when it is not.
 */
class DotMatrixView(context: Context) : View(context) {
    var blocked = true
        set(v) { field = v; invalidate() }

    private val cols = 14
    private val rows = 9
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    private val speaker = setOf(
        0 to 4, 1 to 3, 1 to 4, 7 to 3, 7 to 4, 8 to 4,
    ) + (2..6).flatMap { r -> (0..4).map { c -> r to c } }

    private val cross = (0..4).flatMap { i -> listOf((2 + i) to (8 + i), (2 + i) to (12 - i)) }.toSet()

    private val waves = setOf(
        2 to 6, 6 to 6, 3 to 7, 4 to 7, 5 to 7,
        1 to 8, 7 to 8, 2 to 9, 3 to 9, 4 to 9, 5 to 9, 6 to 9,
        0 to 10, 8 to 10, 1 to 11, 2 to 11, 3 to 11, 4 to 11, 5 to 11, 6 to 11, 7 to 11,
    )

    override fun onMeasure(w: Int, h: Int) {
        val width = MeasureSpec.getSize(w)
        setMeasuredDimension(width, (width * rows / cols.toFloat() * 0.78f).toInt())
    }

    override fun onDraw(canvas: Canvas) {
        val cell = min(width / cols.toFloat(), height / rows.toFloat())
        val ox = (width - cell * cols) / 2
        val oy = (height - cell * rows) / 2
        val accent = if (blocked) cross else waves
        for (r in 0 until rows) for (c in 0 until cols) {
            val on = (r to c) in speaker
            val hot = (r to c) in accent
            paint.color = when { hot -> Palette.ACCENT; on -> Palette.INK; else -> Palette.FAINT }
            val radius = if (on || hot) cell * 0.36f else cell * 0.12f
            canvas.drawCircle(ox + c * cell + cell / 2, oy + r * cell + cell / 2, radius, paint)
        }
    }
}

/** Seven dotted columns, one per day; today's column is orange with its value in a pill above. */
class WeekDotsView(context: Context) : View(context) {
    var values: List<Int> = List(7) { 0 }
        set(v) { field = v; invalidate() }
    var labels: List<String> = List(7) { "" }
        set(v) { field = v; invalidate() }

    private val levels = 10
    private val dot = Paint(Paint.ANTI_ALIAS_FLAG)
    private val label = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER; textSize = context.dp(11); typeface = Type.medium
    }
    private val pillText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER; textSize = context.dp(11); typeface = Type.bold
    }
    private val pill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Palette.INK }

    override fun onMeasure(w: Int, h: Int) =
        setMeasuredDimension(MeasureSpec.getSize(w), context.dpi(190))

    override fun onDraw(canvas: Canvas) {
        val top = context.dp(30)
        val labelH = context.dp(22)
        val colW = width / 7f
        val gap = context.dp(4)
        val dotsPerRow = 3
        val cell = min((colW - gap * 2) / dotsPerRow, (height - top - labelH) / levels)
        val max = (values.maxOrNull() ?: 0).coerceAtLeast(1)
        values.forEachIndexed { i, v ->
            val isToday = i == values.lastIndex
            val filled = if (v == 0) 0 else ceil(v * levels / max.toFloat()).toInt().coerceIn(1, levels)
            val cx0 = i * colW + (colW - cell * dotsPerRow) / 2
            for (lvl in 0 until levels) {
                val y = height - labelH - lvl * cell - cell / 2
                for (k in 0 until dotsPerRow) {
                    val on = lvl < filled
                    dot.color = when { on && isToday -> Palette.ACCENT; on -> Palette.INK; else -> Palette.FAINT }
                    canvas.drawCircle(cx0 + k * cell + cell / 2, y, if (on) cell * 0.34f else cell * 0.16f, dot)
                }
            }
            label.color = if (isToday) Palette.INK else Palette.MUTED
            label.typeface = if (isToday) Type.bold else Type.medium
            canvas.drawText(labels.getOrElse(i) { "" }, i * colW + colW / 2, height - context.dp(4), label)
            if (isToday && v > 0) {
                val text = v.toString()
                val pw = pillText.measureText(text) + context.dp(18)
                val ph = context.dp(20)
                val cx = i * colW + colW / 2
                val py = height - labelH - filled * cell - context.dp(8) - ph
                pill.color = Palette.INK
                pillText.color = Palette.CARD
                val r = RectF(cx - pw / 2, py.coerceAtLeast(0f), cx + pw / 2, py.coerceAtLeast(0f) + ph)
                canvas.drawRoundRect(r, ph / 2, ph / 2, pill)
                canvas.drawText(text, cx, r.centerY() - (pillText.ascent() + pillText.descent()) / 2, pillText)
            }
        }
    }
}

/** Small line icons drawn on a 24-unit grid, so no arrows are typed as text. */
class IconView(context: Context, private val kind: Kind, color: Int, private val sizeDp: Int = 22) : View(context) {
    enum class Kind { ARROW_RIGHT, ARROW_UP_RIGHT, CLOSE, PLUS, CHEVRONS }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        this.color = color
    }

    override fun onMeasure(w: Int, h: Int) = setMeasuredDimension(context.dpi(sizeDp), context.dpi(sizeDp))

    override fun onDraw(canvas: Canvas) {
        val s = width / 24f
        paint.strokeWidth = 2.2f * s
        fun line(vararg p: Float) {
            for (i in 0 until p.size - 2 step 2) canvas.drawLine(p[i] * s, p[i + 1] * s, p[i + 2] * s, p[i + 3] * s, paint)
        }
        when (kind) {
            Kind.ARROW_RIGHT -> { line(5f, 12f, 19f, 12f); line(13f, 6f, 19f, 12f, 13f, 18f) }
            Kind.ARROW_UP_RIGHT -> { line(7f, 17f, 17f, 7f); line(9f, 7f, 17f, 7f, 17f, 15f) }
            Kind.CLOSE -> { line(7f, 7f, 17f, 17f); line(17f, 7f, 7f, 17f) }
            Kind.PLUS -> { line(12f, 5f, 12f, 19f); line(5f, 12f, 19f, 12f) }
            Kind.CHEVRONS -> listOf(3f, 9f, 15f).forEach { x -> line(x, 8f, x + 4f, 12f, x, 16f) }
        }
    }
}

/** Friendly names for the keys people are likely to block; anything else gets a tidied key code. */
fun Context.keyName(code: Int): String = when (code) {
    android.view.KeyEvent.KEYCODE_VOLUME_UP -> getString(R.string.k_volume_up)
    android.view.KeyEvent.KEYCODE_VOLUME_DOWN -> getString(R.string.k_volume_down)
    android.view.KeyEvent.KEYCODE_VOLUME_MUTE -> getString(R.string.k_volume_mute)
    android.view.KeyEvent.KEYCODE_CAMERA -> getString(R.string.k_camera)
    android.view.KeyEvent.KEYCODE_FOCUS -> getString(R.string.k_focus)
    android.view.KeyEvent.KEYCODE_HEADSETHOOK -> getString(R.string.k_headset)
    android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> getString(R.string.k_play_pause)
    android.view.KeyEvent.KEYCODE_MEDIA_NEXT -> getString(R.string.k_next)
    android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS -> getString(R.string.k_previous)
    android.view.KeyEvent.KEYCODE_ASSIST, android.view.KeyEvent.KEYCODE_VOICE_ASSIST -> getString(R.string.k_assistant)
    else -> android.view.KeyEvent.keyCodeToString(code).removePrefix("KEYCODE_")
        .replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }
}

/** Pill switch: orange track with a white knob when on, grey when off. */
class PillSwitch(context: Context) : View(context) {
    var onToggle: ((Boolean) -> Unit)? = null
    var checked = false
        private set
    private var pos = 0f
    private val track = Paint(Paint.ANTI_ALIAS_FLAG)
    private val knob = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }

    init {
        isClickable = true
        setOnClickListener { setChecked(!checked, animate = true); onToggle?.invoke(checked) }
    }

    fun setChecked(v: Boolean, animate: Boolean = false) {
        if (v == checked && (pos == if (v) 1f else 0f)) return
        checked = v
        val target = if (v) 1f else 0f
        if (!animate) { pos = target; invalidate(); return }
        ValueAnimator.ofFloat(pos, target).apply {
            duration = 180
            interpolator = DecelerateInterpolator()
            addUpdateListener { pos = it.animatedValue as Float; invalidate() }
        }.start()
    }

    override fun onMeasure(w: Int, h: Int) = setMeasuredDimension(context.dpi(56), context.dpi(32))

    override fun onDraw(canvas: Canvas) {
        val h = height.toFloat()
        track.color = blend(Palette.FAINT_ON_DARK, Palette.ACCENT, pos)
        canvas.drawRoundRect(0f, 0f, width.toFloat(), h, h / 2, h / 2, track)
        val pad = context.dp(4)
        val r = h / 2 - pad
        val cx = pad + r + (width - 2 * (pad + r)) * pos
        canvas.drawCircle(cx, h / 2, r, knob)
    }

    private fun blend(a: Int, b: Int, t: Float): Int {
        fun ch(s: Int) = ((a shr s and 0xFF) + ((b shr s and 0xFF) - (a shr s and 0xFF)) * t).toInt()
        return Color.rgb(ch(16), ch(8), ch(0))
    }
}

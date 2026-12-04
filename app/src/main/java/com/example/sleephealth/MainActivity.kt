package com.example.sleephealth

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.core.graphics.PathParser
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateGroupByPeriodRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.Period
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// =====================================================================
//  MÀU SẮC + ICON
// =====================================================================
object C {
    val BG = Color.parseColor("#F4F5FB")
    val INK = Color.parseColor("#1B1F3B")
    val MUTED = Color.parseColor("#5A6080")
    val INDIGO = Color.parseColor("#4B5BBF")
    val CHIP = Color.parseColor("#E8EAF6")
    val BORDER = Color.parseColor("#E3E5F0")
    val CELL = Color.parseColor("#EEF0F8")
    val LAV = Color.parseColor("#A3ACE0")
    val SLEEP = Color.parseColor("#7F8CD6")
}

object Ic {
    const val MENU = "M4 7h16M4 12h16M4 17h16"
    const val MOON = "M20 14.5A8 8 0 0 1 9.5 4 8 8 0 1 0 20 14.5z"
    const val DOWN = "M6 9l6 6 6-6"
    const val REFRESH = "M20 12a8 8 0 1 1-2.5-5.8M20 4v5h-5"
    const val CHECK = "M5 12.5l4.5 4.5L19 7.5"
    const val PLUS = "M12 5v14M5 12h14"
    const val HOME = "M4 11l8-7 8 7v8a1 1 0 0 1-1 1h-4v-6h-6v6H5a1 1 0 0 1-1-1z"
    const val CAL = "M7 5h10a3 3 0 0 1 3 3v9a3 3 0 0 1-3 3H7a3 3 0 0 1-3-3V8a3 3 0 0 1 3-3zM4 10h16M9 3v4M15 3v4"
    const val BARS = "M6 20V10M12 20V4M18 20v-7"
    const val TIMER = "M5 13a7 7 0 1 0 14 0a7 7 0 1 0-14 0M12 9v4l2 2M10 3h4"
    const val BACK = "M15 5l-7 7 7 7"
    const val NEXT = "M9 5l7 7-7 7"
    const val CLOSE = "M6 6l12 12M18 6L6 18"
    const val FLAME = "M12 3c1 3 5 5 5 10a5 5 0 0 1-10 0c0-2 1-3 2-4 0 2 1 3 2 3 0-3-1-6 1-9z"
    const val STOP = "M7 4h10a3 3 0 0 1 3 3v10a3 3 0 0 1-3 3H7a3 3 0 0 1-3-3V7a3 3 0 0 1 3-3z"
    const val PAUSE = "M5 4h5v16H5zM14 4h5v16h-5z"
    const val PLAY = "M7 4l13 8-13 8z"
}

// =====================================================================
//  HÀM TIỆN ÍCH VẼ GIAO DIỆN
// =====================================================================
fun Context.dp(v: Int): Int = (v * resources.displayMetrics.density + 0.5f).toInt()
fun Context.dpf(v: Float): Float = v * resources.displayMetrics.density

fun Context.lp(
    w: Int, h: Int, weight: Float = 0f,
    l: Int = 0, t: Int = 0, r: Int = 0, b: Int = 0
): LinearLayout.LayoutParams {
    val cw = if (w < 0) w else dp(w)
    val ch = if (h < 0) h else dp(h)
    val p = LinearLayout.LayoutParams(cw, ch, weight)
    p.setMargins(dp(l), dp(t), dp(r), dp(b))
    return p
}

fun Context.rounded(color: Int, radiusDp: Int, strokeColor: Int = 0, strokeDp: Int = 0): GradientDrawable {
    val g = GradientDrawable()
    g.setColor(color)
    g.cornerRadius = dpf(radiusDp.toFloat())
    if (strokeDp > 0) g.setStroke(dp(strokeDp), strokeColor)
    return g
}

fun Context.tv(
    text: String, sp: Float, color: Int = C.INK, bold: Boolean = false,
    gravity: Int = Gravity.START or Gravity.CENTER_VERTICAL
): TextView {
    val t = TextView(this)
    t.text = text
    t.textSize = sp
    t.setTextColor(color)
    t.gravity = gravity
    if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD)
    t.includeFontPadding = false
    return t
}

fun Context.hbox(): LinearLayout {
    val l = LinearLayout(this)
    l.orientation = LinearLayout.HORIZONTAL
    l.gravity = Gravity.CENTER_VERTICAL
    return l
}

fun Context.vbox(): LinearLayout {
    val l = LinearLayout(this)
    l.orientation = LinearLayout.VERTICAL
    return l
}

class IconView(
    ctx: Context, pathData: String, tint: Int, sizeDp: Int,
    stroke: Float = 2f, filled: Boolean = false
) : View(ctx) {
    private val path: Path = PathParser.createPathFromPathData(pathData) ?: Path()
    private val size = ctx.dp(sizeDp)
    private val strokeW = stroke
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = tint
        style = if (filled) Paint.Style.FILL else Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(size, size)
    }

    override fun onDraw(canvas: Canvas) {
        val s = width / 24f
        paint.strokeWidth = strokeW
        canvas.save()
        canvas.scale(s, s)
        canvas.drawPath(path, paint)
        canvas.restore()
    }
}

class RingView(ctx: Context) : View(ctx) {
    var progress = 0f
        set(v) { field = v; invalidate() }
    var trackColor = Color.parseColor("#DADCE8")
    var arcColor = C.LAV
    var fillColor = 0
    var strokeDp = 6f
    var centerText: String? = null
    var textColor = C.INK
    var textSp = 15f
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val tp = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onDraw(canvas: Canvas) {
        val d = resources.displayMetrics.density
        val sw = strokeDp * d
        val cx = width / 2f
        val cy = height / 2f
        val r = min(width, height) / 2f - sw / 2f
        if (fillColor != 0) {
            paint.style = Paint.Style.FILL
            paint.color = fillColor
            canvas.drawCircle(cx, cy, r, paint)
        }
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = sw
        paint.strokeCap = Paint.Cap.ROUND
        paint.color = trackColor
        canvas.drawCircle(cx, cy, r, paint)
        paint.color = arcColor
        val p = progress.coerceIn(0f, 1f)
        if (p > 0f) canvas.drawArc(RectF(cx - r, cy - r, cx + r, cy + r), -90f, 360f * p, false, paint)
        val t = centerText
        if (t != null) {
            tp.color = textColor
            tp.textSize = textSp * d
            tp.typeface = Typeface.DEFAULT_BOLD
            tp.textAlign = Paint.Align.CENTER
            canvas.drawText(t, cx, cy + textSp * d * 0.35f, tp)
        }
    }
}

class HeatGridView(
    ctx: Context, private val cols: Int, private val rows: Int,
    private val color: Int, private val rowMajor: Boolean
) : View(ctx) {
    var alphas: FloatArray = FloatArray(0)
    private val d = ctx.resources.displayMetrics.density
    private val gap = 2f * d
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    private fun cellW(w: Int) = (w - gap * (cols - 1)) / cols

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val ch = min(cellW(w), 30f * d)
        setMeasuredDimension(w, (rows * ch + gap * (rows - 1)).toInt() + 1)
    }

    override fun onDraw(canvas: Canvas) {
        val cw = cellW(width)
        val ch = min(cw, 30f * d)
        paint.color = color
        for (i in alphas.indices) {
            val a = alphas[i]
            if (a < 0f) continue
            val c = if (rowMajor) i % cols else i / rows
            val r = if (rowMajor) i / cols else i % rows
            val l = c * (cw + gap)
            val t = r * (ch + gap)
            paint.alpha = (a * 255).toInt().coerceIn(0, 255)
            canvas.drawRoundRect(RectF(l, t, l + cw, t + ch), 2f * d, 2f * d, paint)
        }
    }
}

class ProgressBg(private val tint: Int, private val frac: Float, private val radius: Float) : Drawable() {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val clip = Path()

    override fun draw(canvas: Canvas) {
        val r = RectF(bounds)
        clip.reset()
        clip.addRoundRect(r, radius, radius, Path.Direction.CW)
        canvas.save()
        canvas.clipPath(clip)
        p.color = Color.WHITE
        canvas.drawRect(r, p)
        p.color = tint
        canvas.drawRect(r.left, r.top, r.left + r.width() * frac.coerceIn(0f, 1f), r.bottom, p)
        canvas.restore()
    }

    override fun setAlpha(alpha: Int) {}
    override fun setColorFilter(colorFilter: ColorFilter?) {}
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

class TimelineView(ctx: Context) : View(ctx) {
    class Block(
        val col: Int, val startMin: Float, val endMin: Float,
        val color: Int, val l1: String, val l2: String
    )

    var blocks: List<Block> = emptyList()
    var hint: String? = null
    private val d = ctx.resources.displayMetrics.density
    private val hourH = 56f * d
    private val axisW = 44f * d
    private val padR = 8f * d
    private val gap = 4f * d
    private val top0 = 10f * d
    private val linePaint = Paint().apply { color = Color.parseColor("#E8EAF2"); strokeWidth = d }
    private val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = C.MUTED; textSize = 12f * d; textAlign = Paint.Align.RIGHT
    }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = C.INK; textSize = 10f * d; typeface = Typeface.DEFAULT_BOLD
    }
    private val ht = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = C.MUTED; textSize = 14f * d; textAlign = Paint.Align.CENTER
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), (top0 + hourH * 14 + 12f * d).toInt())
    }

    override fun onDraw(canvas: Canvas) {
        for (i in 0..14) {
            val y = top0 + i * hourH
            canvas.drawLine(axisW, y, width.toFloat(), y, linePaint)
            val hour = (18 + i) % 24
            canvas.drawText(String.format(Locale.US, "%02d:00", hour), axisW - 8f * d, y + 4f * d, txt)
        }
        val colW = (width - axisW - padR - gap * 6) / 7f
        for (b in blocks) {
            val l = axisW + b.col * (colW + gap)
            val t = top0 + b.startMin / 60f * hourH
            var bm = top0 + b.endMin / 60f * hourH
            if (bm - t < 22f * d) bm = t + 22f * d
            fill.color = b.color
            canvas.drawRoundRect(RectF(l, t, l + colW, bm), 8f * d, 8f * d, fill)
            canvas.save()
            canvas.clipRect(l, t, l + colW, bm)
            canvas.drawText(b.l1, l + 3f * d, t + 14f * d, bt)
            if (bm - t > 34f * d) canvas.drawText(b.l2, l + 3f * d, t + 26f * d, bt)
            canvas.restore()
        }
        val h = hint
        if (h != null) canvas.drawText(h, (axisW + width) / 2f, top0 + 3 * hourH, ht)
    }
}

// =====================================================================
//  DỮ LIỆU
// =====================================================================
private fun hex(h: String): Int = Color.parseColor("#$h")

enum class Habit(
    val key: String, val title: String, val longTitle: String,
    val chip: Int, val tint: Int, val accent: Int
) {
    SLEEP("sleep", "Ngủ đủ giấc", "Ngủ đủ 8 giờ mỗi đêm", hex("7FCDC3"), hex("E3F4F1"), hex("4DB6AC")),
    BEFORE23("before23", "Ngủ trước 23h", "Đi ngủ trước 23h", hex("F7A1BE"), hex("FDEEF3"), hex("F48FB1")),
    SCREEN("screen", "Tắt màn hình", "Tắt màn hình 30 phút", hex("A3ACE0"), hex("E9ECF8"), hex("7986CB")),
    MEDIT("medit", "Thiền thở", "Thiền thở 15 phút", hex("C5B3E6"), hex("F1ECF9"), hex("B39DDB")),
    CAFF("caff", "Bỏ caffeine", "Bỏ caffeine sau 14h", hex("FFA68A"), hex("FFF1EB"), hex("FF8A65")),
    WALK("walk", "Đi bộ nhẹ", "Đi bộ 5.000 bước", hex("FFD98A"), hex("FFF6DD"), hex("F5B93A"))
}

data class Night(val start: Long, val end: Long, val asleepMin: Int)
data class NightAgg(val startMs: Long, val endMs: Long, val asleepMin: Int)
data class Session(val startMs: Long, val minutes: Int, val mode: String)

class Store(ctx: Context) {
    private val p = ctx.getSharedPreferences("app2", Context.MODE_PRIVATE)

    private fun lines(key: String): List<String> =
        (p.getString(key, "") ?: "").split("\n").filter { it.isNotBlank() }

    private fun setLines(key: String, list: List<String>) {
        p.edit().putString(key, list.joinToString("\n")).apply()
    }

    private fun parseNights(key: String): List<Night> = lines(key).mapNotNull {
        val s = it.split("|")
        try {
            if (s.size >= 3) Night(s[0].toLong(), s[1].toLong(), s[2].toInt()) else null
        } catch (e: Exception) {
            null
        }
    }

    fun manual(): List<Night> = parseNights("manual")
    fun addManual(n: Night) = setLines("manual", lines("manual") + "${n.start}|${n.end}|${n.asleepMin}")
    fun clearManual() = p.edit().remove("manual").remove("mstart").apply()
    fun hc(): List<Night> = parseNights("hc")
    fun setHc(list: List<Night>) = setLines("hc", list.map { "${it.start}|${it.end}|${it.asleepMin}" })

    var manualStart: Long
        get() = p.getLong("mstart", 0L)
        set(v) { p.edit().putLong("mstart", v).apply() }

    fun steps(d: LocalDate): Int? {
        val v = p.getInt("steps|$d", -1)
        return if (v < 0) null else v
    }

    fun setSteps(map: Map<LocalDate, Int>) {
        val e = p.edit()
        for ((k, v) in map) e.putInt("steps|$k", v)
        e.apply()
    }

    fun habit(d: LocalDate, h: Habit): Float = p.getFloat("h|$d|${h.key}", 0f)
    fun setHabit(d: LocalDate, h: Habit, v: Float) {
        p.edit().putFloat("h|$d|${h.key}", v).apply()
    }

    fun sessions(): List<Session> = lines("sessions").mapNotNull {
        val s = it.split("|")
        try {
            if (s.size >= 3) Session(s[0].toLong(), s[1].toInt(), s[2]) else null
        } catch (e: Exception) {
            null
        }
    }

    fun addSession(s: Session) = setLines("sessions", lines("sessions") + "${s.startMs}|${s.minutes}|${s.mode}")
}

fun zone(): ZoneId = ZoneId.systemDefault()

/** Trả về (ngày của đêm, số phút kể từ 18:00 hôm đó) */
fun nightPos(ms: Long): Pair<LocalDate, Long> {
    val st = Instant.ofEpochMilli(ms).atZone(zone())
    val nd = st.minusHours(18).toLocalDate()
    val mins = Duration.between(nd.atTime(18, 0).atZone(zone()), st).toMinutes()
    return Pair(nd, mins)
}

/** Gộp các phiên ngủ theo ngày thức dậy */
fun buildNights(store: Store): Map<LocalDate, NightAgg> {
    val hc = store.hc()
    val manual = store.manual().filter { m -> hc.none { it.start < m.end && m.start < it.end } }
    val all = (hc + manual).filter { it.end - it.start >= 90 * 60_000L }
    val groups = HashMap<LocalDate, MutableList<Night>>()
    for (n in all) {
        val pos = nightPos(n.start)
        if (pos.second in 0L..840L) {
            groups.getOrPut(pos.first.plusDays(1)) { mutableListOf() }.add(n)
        }
    }
    val out = HashMap<LocalDate, NightAgg>()
    for ((k, l) in groups) {
        out[k] = NightAgg(l.minOf { it.start }, l.maxOf { it.end }, l.sumOf { it.asleepMin })
    }
    return out
}

object Hc {
    val perms = setOf(
        HealthPermission.getReadPermission(SleepSessionRecord::class),
        HealthPermission.getReadPermission(StepsRecord::class)
    )

    suspend fun sync(client: HealthConnectClient, store: Store): String? {
        var err: String? = null
        try {
            val end = Instant.now()
            val start = end.minus(365, ChronoUnit.DAYS)
            val recs = client.readRecords(
                ReadRecordsRequest(
                    SleepSessionRecord::class,
                    timeRangeFilter = TimeRangeFilter.between(start, end),
                    pageSize = 1000
                )
            ).records
            store.setHc(recs.map { r ->
                val total = ((r.endTime.toEpochMilli() - r.startTime.toEpochMilli()) / 60000).toInt()
                var awake = 0
                for (s in r.stages) {
                    if (s.stage == SleepSessionRecord.STAGE_TYPE_AWAKE ||
                        s.stage == SleepSessionRecord.STAGE_TYPE_OUT_OF_BED
                    ) {
                        awake += ((s.endTime.toEpochMilli() - s.startTime.toEpochMilli()) / 60000).toInt()
                    }
                }
                Night(r.startTime.toEpochMilli(), r.endTime.toEpochMilli(), max(1, total - awake))
            })
        } catch (e: Exception) {
            err = "Không đọc được giấc ngủ: ${e.message}"
        }
        try {
            val endL = LocalDate.now().plusDays(1).atStartOfDay()
            val startL = LocalDate.now().minusDays(119).atStartOfDay()
            val res = client.aggregateGroupByPeriod(
                AggregateGroupByPeriodRequest(
                    setOf(StepsRecord.COUNT_TOTAL),
                    TimeRangeFilter.between(startL, endL),
                    Period.ofDays(1)
                )
            )
            val map = HashMap<LocalDate, Int>()
            for (r in res) {
                val st = r.result[StepsRecord.COUNT_TOTAL]
                if (st != null) map[r.startTime.toLocalDate()] = st.toInt()
            }
            store.setSteps(map)
        } catch (e: Exception) {
            if (err == null) err = "Không đọc được bước chân: ${e.message}"
        }
        return err
    }
}

// =====================================================================
//  MÀN HÌNH CHÍNH
// =====================================================================
class MainActivity : ComponentActivity() {

    private lateinit var store: Store
    private lateinit var content: FrameLayout
    private lateinit var navBar: LinearLayout
    private var tab = 0
    private var selDate: LocalDate = LocalDate.now()
    private var reportMode = 2
    private var reportOffset = 0
    private var calOffset = 0
    private var habitsOpen = true
    private var nights: Map<LocalDate, NightAgg> = emptyMap()
    private val handler = Handler(Looper.getMainLooper())

    private val fmtHm = DateTimeFormatter.ofPattern("HH:mm")
    private val fmtDm = DateTimeFormatter.ofPattern("dd/MM")
    private val fmtDmHm = DateTimeFormatter.ofPattern("dd/MM HH:mm")
    private val dayNames = listOf("CN", "T2", "T3", "T4", "T5", "T6", "T7")

    // ---- trạng thái hẹn giờ ----
    private var tMode = 1                 // 0 = bấm giờ, 1 = đếm ngược
    private var tKind = "Thiền thở"
    private var tMinutes = 15
    private var tRunning = false
    private var tPaused = false
    private var tAccum = 0L
    private var tSegStart = 0L
    private var tStartWall = 0L
    private var tNotify = true
    private val tLog = ArrayList<Pair<String, String>>()
    private var tvTime: TextView? = null
    private var timerRing: RingView? = null

    private val permLauncher =
        registerForActivityResult(PermissionController.createRequestPermissionResultContract()) { granted ->
    

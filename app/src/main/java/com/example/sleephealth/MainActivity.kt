package com.example.sleephealth

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.Manifest
import android.app.AlertDialog
import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.provider.Settings
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.text.InputType
import android.widget.EditText
import androidx.activity.result.contract.ActivityResultContracts
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.time.LocalTime
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import kotlin.math.sqrt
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
    const val SPARK = "M12 3l1.8 5.2L19 10l-5.2 1.8L12 17l-1.8-5.2L5 10l5.2-1.8zM19 16l.7 2 2 .7-2 .7-.7 2-.7-2-2-.7 2-.7z"
    const val SEND = "M4 12l16-8-6 16-3-7z"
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
    fun auto(): List<Night> = parseNights("auto")
    fun setAuto(list: List<Night>) = setLines("auto", list.map { "${it.start}|${it.end}|${it.asleepMin}" })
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

    var apiKey: String
        get() = p.getString("apikey", "") ?: ""
        set(v) { p.edit().putString("apikey", v).apply() }

    var recordAudio: Boolean
        get() = p.getBoolean("rec", true)
        set(v) { p.edit().putBoolean("rec", v).apply() }

    var trackStart: Long
        get() = p.getLong("tstart", 0L)
        set(v) { p.edit().putLong("tstart", v).apply() }

    fun epochs(): List<Int> =
        (p.getString("tepochs", "") ?: "").split(",").filter { it.isNotBlank() }.mapNotNull { it.toIntOrNull() }

    fun addEpochs(list: List<Int>) {
        val cur = p.getString("tepochs", "") ?: ""
        val add = list.joinToString(",")
        p.edit().putString("tepochs", if (cur.isEmpty()) add else "$cur,$add").apply()
    }

    fun clearEpochs() {
        p.edit().remove("tepochs").apply()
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
    val base = hc + manual
    val auto = store.auto().filter { a -> base.none { it.start < a.end && a.start < it.end } }
    val all = (base + auto).filter { it.end - it.start >= 90 * 60_000L }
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

/** Đoán giờ ngủ từ lịch sử tắt/mở màn hình (cần quyền "Truy cập dữ liệu sử dụng") */
object AutoSleep {
    fun hasPermission(ctx: Context): Boolean {
        return try {
            val ops = ctx.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
            @Suppress("DEPRECATION")
            val mode = ops.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), ctx.packageName
            )
            mode == AppOpsManager.MODE_ALLOWED
        } catch (e: Exception) {
            false
        }
    }

    fun analyze(ctx: Context, store: Store): Int {
        val usm = ctx.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val now = System.currentTimeMillis()
        val begin = now - 7L * 24L * 3600_000L
        val ue = usm.queryEvents(begin, now)
        val ev = UsageEvents.Event()
        val on = ArrayList<LongArray>()
        var onStart = -1L
        while (ue.hasNextEvent()) {
            ue.getNextEvent(ev)
            if (ev.eventType == UsageEvents.Event.SCREEN_INTERACTIVE) {
                if (onStart < 0) onStart = ev.timeStamp
            } else if (ev.eventType == UsageEvents.Event.SCREEN_NON_INTERACTIVE) {
                if (onStart >= 0) {
                    on.add(longArrayOf(onStart, ev.timeStamp))
                    onStart = -1L
                }
            }
        }
        if (onStart >= 0) on.add(longArrayOf(onStart, now))
        // bỏ qua các lần sáng màn hình ngắn (< 5 phút), ví dụ do thông báo
        val kept = on.filter { it[1] - it[0] >= 5 * 60_000L }
        val found = ArrayList<Night>()
        for (i in 0 until kept.size - 1) {
            val gs = kept[i][1]
            val ge = kept[i + 1][0]
            val dur = ge - gs
            if (dur < 3 * 3600_000L || dur > 15 * 3600_000L) continue
            val pos = nightPos(gs).second
            if (pos < 60L || pos > 660L) continue
            val asleep = max(30, (dur / 60_000L).toInt() - 10)
            found.add(Night(gs + 10 * 60_000L, ge, asleep))
        }
        val keep = store.auto().filter { it.end < begin }
        store.setAuto(keep + found)
        return found.size
    }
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
fun writeWav(f: File, pcm: ByteArray, rate: Int) {
    val h = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
    h.put("RIFF".toByteArray())
    h.putInt(36 + pcm.size)
    h.put("WAVE".toByteArray())
    h.put("fmt ".toByteArray())
    h.putInt(16)
    h.putShort(1.toShort())
    h.putShort(1.toShort())
    h.putInt(rate)
    h.putInt(rate * 2)
    h.putShort(2.toShort())
    h.putShort(16.toShort())
    h.put("data".toByteArray())
    h.putInt(pcm.size)
    FileOutputStream(f).use {
        it.write(h.array())
        it.write(pcm)
    }
}

/** Tính giờ ngủ từ dữ liệu cử động đã ghi (mỗi phần tử = 1 phút, giá trị = số lần máy rung lắc) */
object Tracker {
    fun finish(store: Store, wakeMs: Long = 0L): String {
        val start = store.trackStart
        if (start == 0L) return "Chưa bắt đầu theo dõi"
        val all = store.epochs()
        val ep = if (wakeMs > 0L) all.take(max(0, ((wakeMs - start) / 60_000L).toInt())) else all
        store.trackStart = 0L
        store.clearEpochs()
        val total = ep.size
        var onset = -1
        for (i in 0..(total - 15)) {
            var still = true
            for (j in i until i + 15) {
                if (ep[j] >= 2) {
                    still = false
                    break
                }
            }
            if (still) {
                onset = i
                break
            }
        }
        if (onset < 0) return "Không đủ dữ liệu (cần nằm yên ít nhất 15 phút)"
        var last = -1
        for (i in onset until total) if (ep[i] >= 2) last = i
        val wakeIdx = if (last < 0) total else last + 1
        var asleep = wakeIdx - onset
        var run = 0
        for (i in onset until wakeIdx) {
            if (ep[i] >= 2) {
                run++
            } else {
                if (run >= 3) asleep -= run
                run = 0
            }
        }
        if (run >= 3) asleep -= run
        if (asleep < 30) return "Giấc ngủ quá ngắn nên không lưu"
        store.addManual(Night(start + onset * 60_000L, start + wakeIdx * 60_000L, asleep))
        return "Đã lưu giấc ngủ ${asleep / 60}g ${asleep % 60}p"
    }
}

class SleepService : Service(), SensorEventListener {
    private var sm: SensorManager? = null
    private var wl: PowerManager.WakeLock? = null
    private var epochStart = 0L
    private var hits = 0
    private var prev: FloatArray? = null
    private var rx: BroadcastReceiver? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val ch = "sleep"
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(NotificationChannel(ch, "Theo dõi giấc ngủ", NotificationManager.IMPORTANCE_LOW))
        val pi = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val n = Notification.Builder(this, ch)
            .setContentTitle("Đang theo dõi giấc ngủ")
            .setContentText("Bấm để mở ứng dụng và dừng theo dõi")
            .setSmallIcon(android.R.drawable.ic_menu_recent_history)
            .setContentIntent(pi)
            .setOngoing(true)
            .build()
        val micOk = Store(this).recordAudio &&
            checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (Build.VERSION.SDK_INT >= 34) {
            var type = ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            if (micOk) type = type or ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            startForeground(1, n, type)
        } else {
            startForeground(1, n)
        }
        if (wl == null) {
            if (micOk) startAudio()
            val pm = getSystemService(POWER_SERVICE) as PowerManager
            val lock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "sleephealth:track")
            lock.acquire(14 * 60 * 60 * 1000L)
            wl = lock
            val mgr = getSystemService(SENSOR_SERVICE) as SensorManager
            sm = mgr
            epochStart = SystemClock.elapsedRealtime()
            val acc = mgr.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            if (acc != null) mgr.registerListener(this, acc, SensorManager.SENSOR_DELAY_NORMAL)

            // Mở khoá máy sau >= 4 tiếng theo dõi => coi như đã thức dậy
            val r = object : BroadcastReceiver() {
                override fun onReceive(c: Context, i: Intent) {
                    val st = Store(c)
                    val begin = st.trackStart
                    val now = System.currentTimeMillis()
                    if (begin != 0L && now - begin >= 4 * 3600_000L) {
                        val msg = Tracker.finish(st, now)
                        val note = Notification.Builder(c, "sleep")
                            .setContentTitle("Chào buổi sáng ☀️")
                            .setContentText(msg)
                            .setSmallIcon(android.R.drawable.ic_menu_recent_history)
                            .build()
                        (c.getSystemService(NOTIFICATION_SERVICE) as NotificationManager).notify(2, note)
                        stopSelf()
                    }
                }
            }
            rx = r
            val filter = IntentFilter(Intent.ACTION_USER_PRESENT)
            if (Build.VERSION.SDK_INT >= 33) {
                registerReceiver(r, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                registerReceiver(r, filter)
            }
        }
        return START_STICKY
    }

    override fun onSensorChanged(e: SensorEvent) {
        val p = prev
        if (p != null) {
            val dx = e.values[0] - p[0]
            val dy = e.values[1] - p[1]
            val dz = e.values[2] - p[2]
            if (sqrt(dx * dx + dy * dy + dz * dz) > 0.15f) hits++
        }
        prev = floatArrayOf(e.values[0], e.values[1], e.values[2])
        val elapsed = SystemClock.elapsedRealtime() - epochStart
        if (elapsed >= 60_000L) {
            val k = (elapsed / 60_000L).toInt()
            val list = ArrayList<Int>()
            list.add(hits)
            for (i in 1 until k) list.add(0)
            Store(this).addEpochs(list)
            epochStart += k * 60_000L
            hits = 0
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    @Volatile
    private var recRunning = false
    private var recThread: Thread? = null

    /** Ghi âm ngắn: chỉ lưu những đoạn có tiếng động lớn hơn nền (ngáy, nói mơ...) */
    private fun startAudio() {
        val rate = 16000
        val minBuf = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        if (minBuf <= 0) return
        val rec = try {
            AudioRecord(
                MediaRecorder.AudioSource.MIC, rate, AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT, minBuf * 2
            )
        } catch (e: Exception) {
            return
        }
        if (rec.state != AudioRecord.STATE_INITIALIZED) {
            rec.release()
            return
        }
        val dir = File(filesDir, "clips")
        dir.mkdirs()
        recRunning = true
        val th = Thread {
            val chunk = ShortArray(rate / 10)
            var floor = 300.0
            var clip: ByteArrayOutputStream? = null
            var quiet = 0
            var total = 0
            var loudN = 0
            var clipStart = 0L
            try {
                rec.startRecording()
                while (recRunning) {
                    val n = rec.read(chunk, 0, chunk.size)
                    if (n <= 0) continue
                    var sum = 0.0
                    for (i in 0 until n) sum += chunk[i].toDouble() * chunk[i].toDouble()
                    val rms = sqrt(sum / n)
                    val loud = rms > max(800.0, floor * 3.5)
                    if (!loud) floor = floor * 0.98 + rms * 0.02
                    if (clip == null && loud) {
                        val cnt = dir.listFiles()?.size ?: 0
                        if (cnt < 25) {
                            clip = ByteArrayOutputStream()
                            clipStart = System.currentTimeMillis()
                            quiet = 0
                            total = 0
                            loudN = 0
                        }
                    }
                    val c = clip
                    if (c != null) {
                        val bb = ByteBuffer.allocate(n * 2).order(ByteOrder.LITTLE_ENDIAN)
                        for (i in 0 until n) bb.putShort(chunk[i])
                        c.write(bb.array())
                        total++
                        if (loud) {
                            quiet = 0
                            loudN++
                        } else {
                            quiet++
                        }
                        if (quiet >= 30 || total >= 300) {
                            if (loudN >= 5) writeWav(File(dir, "clip_$clipStart.wav"), c.toByteArray(), rate)
                            clip = null
                        }
                    }
                }
            } catch (e: Exception) {
            } finally {
                try {
                    rec.stop()
                } catch (e: Exception) {
                }
                rec.release()
            }
        }
        recThread = th
        th.start()
    }

    override fun onDestroy() {
        recRunning = false
        try {
            sm?.unregisterListener(this)
        } catch (e: Exception) {
        }
        try {
            rx?.let { unregisterReceiver(it) }
        } catch (e: Exception) {
        }
        val lock = wl
        if (lock != null && lock.isHeld) lock.release()
        super.onDestroy()
    }
}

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

    // ---- trợ lý AI + phát lại âm thanh ----
    private val aiChat = ArrayList<Pair<Boolean, String>>()
    private val aiHistory = ArrayList<Pair<String, String>>()
    private var aiBusy = false
    private var chatBox: LinearLayout? = null
    private var chatScroll: ScrollView? = null
    private var player: MediaPlayer? = null

    private val permLauncher =
        registerForActivityResult(PermissionController.createRequestPermissionResultContract()) { granted ->
            if (granted.containsAll(Hc.perms)) syncNow(true) else toast("Chưa cấp đủ quyền Health Connect")
        }

    private val permReq =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { beginTracking() }

    @Suppress("DEPRECATION")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = Store(this)
        window.statusBarColor = Color.WHITE
        window.navigationBarColor = Color.WHITE
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setBackgroundColor(Color.WHITE)
        content = FrameLayout(this)
        root.addView(content, lp(-1, 0, 1f))
        val line = View(this)
        line.setBackgroundColor(C.BORDER)
        root.addView(line, lp(-1, 1))
        navBar = LinearLayout(this)
        navBar.setBackgroundColor(Color.WHITE)
        root.addView(navBar, lp(-1, 72))
        setContentView(root)

        autoRefresh()
        nights = buildNights(store)
        show(0)
        handler.post(ticker)
        syncNow(false)
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        player?.release()
        super.onDestroy()
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()

    override fun onResume() {
        super.onResume()
        if (::content.isInitialized) {
            autoRefresh()
            nights = buildNights(store)
            show(tab)
        }
    }

    private fun startTracking() {
        val need = ArrayList<String>()
        if (store.recordAudio &&
            checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED
        ) need.add(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED
        ) need.add("android.permission.POST_NOTIFICATIONS")
        if (need.isEmpty()) beginTracking() else permReq.launch(need.toTypedArray())
    }

    private fun beginTracking() {
        File(filesDir, "clips").listFiles()?.forEach { it.delete() }
        store.trackStart = System.currentTimeMillis()
        store.clearEpochs()
        startForegroundService(Intent(this, SleepService::class.java))
        toast("Bắt đầu theo dõi. Chúc bạn ngủ ngon 🌙")
        show(tab)
    }

    private fun stopTracking() {
        stopService(Intent(this, SleepService::class.java))
        val msg = Tracker.finish(store)
        nights = buildNights(store)
        toast(msg)
        show(tab)
    }

    private fun show(t: Int) {
        tab = t
        content.removeAllViews()
        val v = when (t) {
            0 -> todayScreen()
            1 -> calendarScreen()
            2 -> reportScreen()
            3 -> timerScreen()
            else -> assistantScreen()
        }
        content.addView(v, FrameLayout.LayoutParams(-1, -1))
        window.statusBarColor = if (t == 3) C.LAV else Color.WHITE
        buildNav()
    }

    private fun buildNav() {
        navBar.removeAllViews()
        navBar.setPadding(dp(12), dp(8), dp(12), dp(8))
        val items = listOf(
            Triple("Hôm nay", Ic.HOME, 0), Triple("Lịch", Ic.CAL, 1),
            Triple("Báo cáo", Ic.BARS, 2), Triple("Hẹn giờ", Ic.TIMER, 3), Triple("Trợ lý", Ic.SPARK, 4)
        )
        for ((label, icon, idx) in items) {
            val sel = idx == tab
            val col = vbox()
            col.gravity = Gravity.CENTER
            if (sel) col.background = rounded(C.CHIP, 14)
            val color = if (sel) C.INDIGO else C.MUTED
            col.addView(IconView(this, icon, color, 22), lp(22, 22, b = 2))
            col.addView(tv(label, 12f, color, sel, Gravity.CENTER))
            col.setOnClickListener { show(idx) }
            navBar.addView(col, lp(0, -1, 1f, l = 2, r = 2))
        }
    }

    private fun iconButton(
        path: String, bg: Int, fg: Int, radius: Int = 14, icon: Int = 22,
        stroke: Float = 2f, filled: Boolean = false, border: Int = 0, borderDp: Int = 0,
        onClick: (View) -> Unit
    ): FrameLayout {
        val f = FrameLayout(this)
        f.background = rounded(bg, radius, border, borderDp)
        f.addView(IconView(this, path, fg, icon, stroke, filled), FrameLayout.LayoutParams(-2, -2, Gravity.CENTER))
        f.setOnClickListener { onClick(f) }
        return f
    }

    // ---------------- logic thói quen ----------------
    private fun bedMinutes(n: NightAgg): Long = nightPos(n.startMs).second

    private fun prog(h: Habit, d: LocalDate): Float? = when (h) {
        Habit.SLEEP -> nights[d]?.let { min(1f, it.asleepMin / 480f) }
        Habit.BEFORE23 -> nights[d]?.let { if (bedMinutes(it) <= 300) 1f else 0f }
        Habit.SCREEN -> min(1f, store.habit(d, h) / 30f)
        Habit.MEDIT -> min(1f, store.habit(d, h) / 15f)
        Habit.CAFF -> if (store.habit(d, h) >= 1f) 1f else 0f
        Habit.WALK -> store.steps(d)?.let { min(1f, it / 5000f) }
    }

    private fun done(h: Habit, d: LocalDate): Boolean = (prog(h, d) ?: 0f) >= 1f

    private fun streak(h: Habit, date: LocalDate): Int {
        var d = date
        if (!done(h, d)) d = d.minusDays(1)
        var c = 0
        while (c < 400 && done(h, d)) {
            c++
            d = d.minusDays(1)
        }
        return c
    }

    private fun hmText(total: Int): String = "${total / 60}g ${total % 60}p"
    private fun num(f: Float): String = String.format(Locale("vi"), "%.1f", f)
    private fun intVi(i: Int): String = String.format(Locale("vi"), "%,d", i)

    // ---------------- phân tích tự động ----------------
    private fun autoRefresh() {
        if (AutoSleep.hasPermission(this)) {
            try {
                AutoSleep.analyze(this, store)
            } catch (e: Exception) {
            }
        }
    }

    private fun requestUsage() {
        try {
            val i = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
            i.data = Uri.parse("package:$packageName")
            startActivity(i)
        } catch (e: Exception) {
            try {
                startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
            } catch (e2: Exception) {
                toast("Hãy vào Cài đặt > Ứng dụng > Quyền truy cập đặc biệt > Truy cập dữ liệu sử dụng")
            }
        }
    }

    // ---------------- âm thanh ----------------
    private fun clipFiles(): List<File> =
        File(filesDir, "clips").listFiles()?.filter { it.name.endsWith(".wav") }?.sortedBy { it.name } ?: emptyList()

    private fun play(f: File) {
        try {
            player?.release()
            val mp = MediaPlayer()
            mp.setDataSource(f.absolutePath)
            mp.prepare()
            mp.setOnCompletionListener {
                it.release()
                if (player === it) player = null
            }
            mp.start()
            player = mp
        } catch (e: Exception) {
            toast("Không phát được: ${e.message}")
        }
    }

    // ---------------- trợ lý AI ----------------
    private fun hhmm(ms: Long): String = Instant.ofEpochMilli(ms).atZone(zone()).format(fmtHm)

    private fun sleepContext(): String {
        val today = LocalDate.now()
        val sb = StringBuilder("Hôm nay: $today\n")
        for (i in 0..13) {
            val d = today.minusDays(i.toLong())
            val n = nights[d]
            val line = if (n == null) "không có dữ liệu"
            else "ngủ ${hmText(n.asleepMin)}, đi ngủ ${hhmm(n.startMs)}, dậy ${hhmm(n.endMs)}"
            sb.append("- Sáng $d: $line\n")
        }
        sb.append("Số ngày đạt thói quen trong 7 ngày qua: ")
        for (h in Habit.values()) {
            val c = (0..6).count { done(h, today.minusDays(it.toLong())) }
            sb.append("${h.longTitle} $c/7; ")
        }
        return sb.toString()
    }

    private fun systemPrompt(): String =
        "Bạn là trợ lý giấc ngủ trong ứng dụng Giấc Ngủ Khoẻ. Trả lời bằng tiếng Việt, ngắn gọn " +
            "(tối đa khoảng 150 từ), thân thiện, dựa trên dữ liệu bên dưới. Không chẩn đoán bệnh; " +
            "nếu có dấu hiệu nghiêm trọng hoặc kéo dài, khuyên gặp bác sĩ.\n\nDỮ LIỆU NGƯỜI DÙNG:\n" + sleepContext()

    private fun askAi(msgs: List<Pair<String, String>>): String {
        val arr = JSONArray()
        for (m in msgs) arr.put(JSONObject().put("role", m.first).put("content", m.second))
        val body = JSONObject()
            .put("model", "claude-haiku-5-5")
            .put("max_tokens", 700)
            .put("system", systemPrompt())
            .put("messages", arr)
        val conn = URL("https://api.anthropic.com/v1/messages").openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.setRequestProperty("x-api-key", store.apiKey)
        conn.setRequestProperty("anthropic-version", "2023-06-01")
        conn.setRequestProperty("content-type", "application/json")
        conn.connectTimeout = 15000
        conn.readTimeout = 60000
        conn.doOutput = true
        conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val text = stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        if (code !in 200..299) {
            val msg = try {
                JSONObject(text).getJSONObject("error").getString("message")
            } catch (e: Exception) {
                text.take(200)
            }
            throw Exception("Lỗi $code: $msg")
        }
        val content = JSONObject(text).getJSONArray("content")
        val sb = StringBuilder()
        for (i in 0 until content.length()) {
            val o = content.getJSONObject(i)
            if (o.optString("type") == "text") sb.append(o.getString("text"))
        }
        return sb.toString().trim()
    }

    private fun localAnalysis(): String {
        val today = LocalDate.now()
        val list = (0..6).mapNotNull { nights[today.minusDays(it.toLong())] }
        if (list.isEmpty()) {
            return "Mình chưa có dữ liệu giấc ngủ 7 ngày qua. Hãy bật theo dõi ban đêm hoặc đồng bộ Health Connect nhé."
        }
        val avg = list.sumOf { it.asleepMin } / list.size
        val best = list.maxByOrNull { it.asleepMin }!!
        val worst = list.minByOrNull { it.asleepMin }!!
        val bedAvg = list.map { nightPos(it.startMs).second }.average()
        val bed = LocalTime.of(18, 0).plusMinutes(bedAvg.toLong())
        val sb = StringBuilder()
        sb.append("📊 7 ngày qua (${list.size} đêm có dữ liệu):\n")
        sb.append("• Trung bình ${hmText(avg)} mỗi đêm\n")
        sb.append("• Dài nhất ${hmText(best.asleepMin)}, ngắn nhất ${hmText(worst.asleepMin)}\n")
        sb.append("• Giờ đi ngủ trung bình khoảng ${bed.format(fmtHm)}\n\n")
        sb.append(
            when {
                avg >= 420 -> "Bạn đang ngủ khá đủ. Hãy giữ giờ đi ngủ và giờ dậy đều đặn mỗi ngày."
                avg >= 360 -> "Bạn hơi thiếu ngủ. Thử đi ngủ sớm hơn 30–60 phút và tắt màn hình trước khi ngủ."
                else -> "Bạn đang thiếu ngủ khá nhiều. Hạn chế caffeine sau 14h, tránh màn hình trước khi ngủ 1 giờ, giữ phòng tối và mát."
            }
        )
        return sb.toString()
    }

    private fun askKey() {
        val et = EditText(this)
        et.hint = "sk-ant-..."
        et.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        et.setText(store.apiKey)
        AlertDialog.Builder(this)
            .setTitle("Khoá API Anthropic")
            .setMessage(
                "Lấy khoá tại console.anthropic.com (cần nạp tiền, tách biệt với gói Claude). " +
                    "Khoá chỉ lưu trên máy này và chỉ gửi tới api.anthropic.com."
            )
            .setView(et)
            .setPositiveButton("Lưu") { _, _ ->
                store.apiKey = et.text.toString().trim()
                toast("Đã lưu khoá")
                if (tab == 4) show(4)
            }
            .setNegativeButton("Huỷ", null)
            .show()
    }

    private fun addBubble(isUser: Boolean, text: String): TextView? {
        val box = chatBox ?: return null
        val t = tv(text, 15f, if (isUser) Color.WHITE else C.INK)
        t.background = rounded(if (isUser) C.INDIGO else Color.WHITE, 16, if (isUser) 0 else C.BORDER, if (isUser) 0 else 1)
        t.setPadding(dp(14), dp(10), dp(14), dp(10))
        t.maxWidth = dp(300)
        t.setTextIsSelectable(true)
        val l = lp(-2, -2, t = 4, b = 4)
        l.gravity = if (isUser) Gravity.END else Gravity.START
        box.addView(t, l)
        chatScroll?.post { chatScroll?.fullScroll(View.FOCUS_DOWN) }
        return t
    }

    private fun sendAi(raw: String) {
        val text = raw.trim()
        if (text.isEmpty() || aiBusy) return
        aiChat.add(Pair(true, text))
        addBubble(true, text)
        if (store.apiKey.isBlank()) {
            val r = localAnalysis() + "\n\n(Đang trả lời bằng phân tích có sẵn. Nhập khoá AI trong menu ☰ để chat với AI.)"
            aiChat.add(Pair(false, r))
            addBubble(false, r)
            return
        }
        aiBusy = true
        val thinking = addBubble(false, "Đang suy nghĩ…")
        val msgs = ArrayList<Pair<String, String>>(aiHistory.takeLast(8))
        while (msgs.isNotEmpty() && msgs[0].first != "user") msgs.removeAt(0)
        msgs.add(Pair("user", text))
        lifecycleScope.launch {
            var ok = true
            val reply = try {
                withContext(Dispatchers.IO) { askAi(msgs) }
            } catch (e: Exception) {
                ok = false
                "Không gọi được AI: ${e.message}"
            }
            val box = chatBox
            if (thinking != null && box != null) box.removeView(thinking)
            aiBusy = false
            if (ok) {
                aiHistory.add(Pair("user", text))
                aiHistory.add(Pair("assistant", reply))
            }
            aiChat.add(Pair(false, reply))
            addBubble(false, reply)
        }
    }

    private fun assistantScreen(): View {
        val col = vbox()
        col.setBackgroundColor(C.BG)

        val header = hbox()
        header.setBackgroundColor(Color.WHITE)
        header.setPadding(dp(16), dp(12), dp(16), dp(12))
        header.addView(View(this), lp(44, 44))
        header.addView(tv("Trợ lý giấc ngủ AI", 18f, C.INK, true, Gravity.CENTER), lp(0, -2, 1f))
        header.addView(iconButton(Ic.MENU, C.CHIP, C.INK) { showMenu(it) }, lp(44, 44))
        col.addView(header, lp(-1, -2))

        if (store.apiKey.isBlank()) {
            val b = tv("Chưa có khoá AI nên trợ lý trả lời bằng phân tích có sẵn. Bấm vào đây để nhập khoá.", 13f, C.INK)
            b.background = rounded(Color.parseColor("#FFE3A3"), 12)
            b.setPadding(dp(12), dp(10), dp(12), dp(10))
            b.setOnClickListener { askKey() }
            col.addView(b, lp(-1, -2, l = 12, t = 10, r = 12))
        }

        val sc = ScrollView(this)
        val box = vbox()
        box.setPadding(dp(12), dp(10), dp(12), dp(10))
        sc.addView(box)
        chatBox = box
        chatScroll = sc
        col.addView(sc, lp(-1, 0, 1f))
        if (aiChat.isEmpty()) {
            addBubble(false, "Xin chào! Mình là trợ lý giấc ngủ. Hỏi mình về giấc ngủ của bạn hoặc chọn gợi ý bên dưới nhé.")
        }
        for (m in aiChat) addBubble(m.first, m.second)

        val chips = android.widget.HorizontalScrollView(this)
        val crow = hbox()
        crow.setPadding(dp(12), dp(4), dp(12), dp(4))
        for (q in listOf("Phân tích tuần này", "Mẹo ngủ ngon hơn", "Vì sao tôi hay mệt?")) {
            val c = tv(q, 13f, C.INDIGO, true, Gravity.CENTER)
            c.background = rounded(Color.WHITE, 16, C.INDIGO, 1)
            c.setPadding(dp(12), dp(8), dp(12), dp(8))
            c.setOnClickListener { sendAi(q) }
            crow.addView(c, lp(-2, -2, r = 8))
        }
        chips.addView(crow)
        chips.isHorizontalScrollBarEnabled = false
        col.addView(chips, lp(-1, -2))

        val inRow = hbox()
        inRow.setBackgroundColor(Color.WHITE)
        inRow.setPadding(dp(12), dp(8), dp(12), dp(8))
        val et = EditText(this)
        et.hint = "Nhập câu hỏi…"
        et.textSize = 15f
        et.maxLines = 3
        et.background = rounded(C.CELL, 20)
        et.setPadding(dp(16), dp(10), dp(16), dp(10))
        inRow.addView(et, lp(0, -2, 1f, r = 8))
        inRow.addView(
            iconButton(Ic.SEND, C.INDIGO, Color.WHITE, 22, 22, 2f) {
                val q = et.text.toString()
                et.setText("")
                sendAi(q)
            },
            lp(44, 44)
        )
        col.addView(inRow, lp(-1, -2))
        return col
    }

    // ---------------- menu / đồng bộ ----------------
    private fun showMenu(anchor: View) {
        val m = PopupMenu(this, anchor)
        m.menu.add(0, 1, 0, "Đồng bộ / cấp quyền Health Connect")
        m.menu.add(0, 2, 1, if (store.manualStart == 0L) "Bắt đầu đi ngủ (ghi thủ công)" else "Thức dậy (kết thúc ghi)")
        m.menu.add(0, 3, 2, "Xoá nhật ký ngủ thủ công")
        m.menu.add(0, 4, 3, if (store.recordAudio) "Tắt ghi âm tiếng ngáy/nói mơ" else "Bật ghi âm tiếng ngáy/nói mơ")
        m.menu.add(0, 5, 4, "Nhập khoá AI (Anthropic)")
        m.setOnMenuItemClickListener {
            when (it.itemId) {
                1 -> syncNow(true)
                2 -> toggleSleep()
                4 -> {
                    store.recordAudio = !store.recordAudio
                    toast(if (store.recordAudio) "Đã bật ghi âm ban đêm" else "Đã tắt ghi âm ban đêm")
                    show(tab)
                }
                5 -> askKey()
                3 -> {
                    store.clearManual()
                    nights = buildNights(store)
                    show(tab)
                }
            }
            true
        }
        m.show()
    }

    private fun toggleSleep() {
        val s = store.manualStart
        if (s == 0L) {
            store.manualStart = System.currentTimeMillis()
            toast("Chúc bạn ngủ ngon 🌙")
        } else {
            val now = System.currentTimeMillis()
            store.addManual(Night(s, now, max(1, ((now - s) / 60000).toInt())))
            store.manualStart = 0L
            nights = buildNights(store)
            toast("Đã lưu giấc ngủ")
        }
        show(tab)
    }

    private fun syncNow(manual: Boolean) {
        if (HealthConnectClient.getSdkStatus(this) != HealthConnectClient.SDK_AVAILABLE) {
            if (manual) {
                toast("Cần cài/cập nhật Health Connect")
                try {
                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=com.google.android.apps.healthdata")))
                } catch (e: Exception) {
                }
            }
            return
        }
        lifecycleScope.launch {
            try {
                val client = HealthConnectClient.getOrCreate(this@MainActivity)
                val granted = client.permissionController.getGrantedPermissions()
                if (!granted.containsAll(Hc.perms)) {
                    if (manual) permLauncher.launch(Hc.perms)
                    return@launch
                }
                val err = Hc.sync(client, store)
                nights = buildNights(store)
                show(tab)
                if (manual) toast(err ?: "Đã đồng bộ")
            } catch (e: Exception) {
                if (manual) toast("Lỗi: ${e.message}")
            }
        }
    }

    // =================================================================
    //  MÀN: HÔM NAY
    // =================================================================
    private fun todayScreen(): View {
        val col = vbox()
        col.setBackgroundColor(C.BG)

        val header = hbox()
        header.setBackgroundColor(Color.WHITE)
        header.setPadding(dp(16), dp(12), dp(16), dp(12))
        header.addView(iconButton(Ic.MENU, C.CHIP, C.INK) { showMenu(it) }, lp(44, 44))
        header.addView(tv("Hôm nay", 18f, C.INK, true, Gravity.CENTER), lp(0, -2, 1f))
        header.addView(iconButton(Ic.MOON, C.INK, Color.WHITE) { show(3) }, lp(44, 44))
        col.addView(header, lp(-1, -2))

        val strip = hbox()
        strip.setBackgroundColor(Color.WHITE)
        strip.setPadding(dp(9), 0, dp(9), dp(14))
        val sunday = selDate.minusDays((selDate.dayOfWeek.value % 7).toLong())
        for (i in 0..6) {
            val d = sunday.plusDays(i.toLong())
            val sel = d == selDate
            val cell = vbox()
            cell.gravity = Gravity.CENTER
            cell.background = if (sel) rounded(Color.WHITE, 12, C.INK, 2) else rounded(C.CELL, 12)
            cell.addView(tv(dayNames[i], 12f, C.INDIGO, sel, Gravity.CENTER))
            cell.addView(tv("${d.dayOfMonth}", 20f, C.INK, true, Gravity.CENTER), lp(-2, -2, t = 2))
            cell.setOnClickListener {
                selDate = d
                show(0)
            }
            strip.addView(cell, lp(0, 60, 1f, l = 3, r = 3))
        }
        col.addView(strip, lp(-1, -2))

        val scroll = ScrollView(this)
        val inner = vbox()
        inner.setPadding(dp(12), dp(14), dp(12), dp(16))
        scroll.addView(inner)
        col.addView(scroll, lp(-1, 0, 1f))

        // banner đang ngủ
        if (store.manualStart != 0L) {
            val st = Instant.ofEpochMilli(store.manualStart).atZone(zone()).format(fmtHm)
            val b = tv("🌙 Đang ghi giấc ngủ từ $st — bấm để thức dậy", 14f, C.INK, true)
            b.background = rounded(Color.parseColor("#FFE3A3"), 14)
            b.setPadding(dp(14), dp(12), dp(14), dp(12))
            b.setOnClickListener { toggleSleep() }
            inner.addView(b, lp(-1, -2, b = 12))
        }

        // thẻ phân tích tự động (từ lịch sử tắt/mở màn hình)
        val autoOn = AutoSleep.hasPermission(this)
        val ac = hbox()
        ac.background = rounded(Color.WHITE, 16, C.BORDER, 1)
        ac.setPadding(dp(14), dp(12), dp(14), dp(12))
        val al = vbox()
        al.addView(tv("Phân tích tự động giấc ngủ", 14f, C.INK, true))
        val an = nights[selDate]
        val asub = if (!autoOn) {
            "Cho phép “Truy cập dữ liệu sử dụng” để app tự đoán giờ ngủ từ lúc bạn dùng máy."
        } else if (an != null) {
            "✅ Đã ngủ: " + hhmm(an.startMs) + " → " + hhmm(an.endMs) + " (" + hmText(an.asleepMin) + ")"
        } else {
            "⏳ Chưa phát hiện giấc ngủ. Sáng ra mở máy là app tự cập nhật."
        }
        al.addView(tv(asub, 12f, C.MUTED), lp(-2, -2, t = 4))
        ac.addView(al, lp(0, -2, 1f, r = 8))
        if (!autoOn) {
            val abtn = tv("Cấp quyền", 14f, Color.WHITE, true, Gravity.CENTER)
            abtn.background = rounded(C.INDIGO, 12)
            abtn.setPadding(dp(14), 0, dp(14), 0)
            abtn.setOnClickListener { requestUsage() }
            ac.addView(abtn, lp(-2, 42))
        }
        inner.addView(ac, lp(-1, -2, b = 12))

        // thẻ theo dõi tự động
        val tracking = store.trackStart != 0L
        val tcard = hbox()
        tcard.background = rounded(Color.WHITE, 16, C.BORDER, 1)
        tcard.setPadding(dp(14), dp(12), dp(14), dp(12))
        val tl = vbox()
        tl.addView(tv("Theo dõi tự động bằng điện thoại", 14f, C.INK, true))
        val sub = if (tracking) {
            "Đang theo dõi từ " + Instant.ofEpochMilli(store.trackStart).atZone(zone()).format(fmtHm)
        } else {
            "Đặt máy trên nệm, cắm sạc rồi bấm Bắt đầu. Sáng mở khoá máy là tự lưu."
        }
        tl.addView(tv(sub, 12f, C.MUTED), lp(-2, -2, t = 4))
        tcard.addView(tl, lp(0, -2, 1f, r = 8))
        val tbtn = tv(if (tracking) "Dừng & lưu" else "Bắt đầu", 14f, Color.WHITE, true, Gravity.CENTER)
        tbtn.background = rounded(if (tracking) hex("E57373") else C.INDIGO, 12)
        tbtn.setPadding(dp(14), 0, dp(14), 0)
        tbtn.setOnClickListener { if (tracking) stopTracking() else startTracking() }
        tcard.addView(tbtn, lp(-2, 42))
        inner.addView(tcard, lp(-1, -2, b = 12))

        // thẻ tóm tắt
        val night = nights[selDate]
        val card = hbox()
        card.background = rounded(C.INDIGO, 20)
        card.setPadding(dp(16), dp(16), dp(16), dp(16))
        val left = vbox()
        val title = if (selDate == LocalDate.now()) "Đêm qua bạn ngủ" else "Đêm trước ngày ${selDate.format(fmtDm)}"
        left.addView(tv(title, 13f, Color.WHITE))
        if (night != null) {
            left.addView(tv(hmText(night.asleepMin), 30f, Color.WHITE, true), lp(-2, -2, t = 4, b = 4))
            val a = Instant.ofEpochMilli(night.startMs).atZone(zone()).format(fmtHm)
            val b = Instant.ofEpochMilli(night.endMs).atZone(zone()).format(fmtHm)
            left.addView(tv("Đi ngủ $a · Thức dậy $b", 13f, Color.WHITE))
        } else {
            left.addView(tv("Chưa có dữ liệu", 24f, Color.WHITE, true), lp(-2, -2, t = 4, b = 4))
            left.addView(tv("Mở menu ☰ để đồng bộ hoặc ghi thủ công", 12f, Color.WHITE))
        }
        card.addView(left, lp(0, -2, 1f))
        val ring = RingView(this)
        ring.trackColor = Color.argb(77, 255, 255, 255)
        ring.arcColor = Color.WHITE
        ring.strokeDp = 7f
        ring.textColor = Color.WHITE
        val q = if (night != null) min(1f, night.asleepMin / 480f) else 0f
        ring.progress = q
        ring.centerText = if (night != null) "${(q * 100).roundToInt()}%" else "–"
        card.addView(ring, lp(64, 64))
        inner.addView(card, lp(-1, -2))

        // âm thanh ban đêm
        val clips = clipFiles()
        if (clips.isNotEmpty() || store.recordAudio) {
            val cc = vbox()
            cc.background = rounded(Color.WHITE, 16, C.BORDER, 1)
            cc.setPadding(dp(14), dp(12), dp(14), dp(12))
            val chd = hbox()
            chd.addView(tv("🎙️ Âm thanh ban đêm (ngáy, nói mơ)", 14f, C.INK, true), lp(0, -2, 1f))
            if (clips.isNotEmpty()) {
                val del = tv("Xoá hết", 13f, C.INDIGO, true)
                del.setOnClickListener {
                    for (f in clips) f.delete()
                    player?.release()
                    player = null
                    show(0)
                }
                chd.addView(del)
            }
            cc.addView(chd)
            if (clips.isEmpty()) {
                cc.addView(
                    tv("Khi theo dõi ban đêm, app tự lưu các đoạn có tiếng động trên máy. Sáng ra bấm ▶ để nghe lại.", 12f, C.MUTED),
                    lp(-2, -2, t = 6)
                )
            }
            for (f in clips.take(15)) {
                val ms = f.name.removePrefix("clip_").removeSuffix(".wav").toLongOrNull() ?: 0L
                val label = Instant.ofEpochMilli(ms).atZone(zone()).format(DateTimeFormatter.ofPattern("dd/MM HH:mm:ss"))
                val sec = max(1L, (f.length() - 44L) / 32000L)
                val r = hbox()
                r.addView(tv("$label · ${sec}s", 13f, C.INK), lp(0, -2, 1f))
                r.addView(iconButton(Ic.PLAY, C.CHIP, C.INK, 12, 14, 1f, true) { play(f) }, lp(40, 36))
                cc.addView(r, lp(-1, -2, t = 8))
            }
            inner.addView(cc, lp(-1, -2, b = 12))
        }

        // tiêu đề mục
        val sec = hbox()
        sec.setPadding(dp(4), dp(14), dp(4), dp(8))
        sec.addView(tv("Thói quen ngủ khỏe", 15f, C.INK, true), lp(0, -2, 1f))
        val cnt = Habit.values().count { done(it, selDate) }
        sec.addView(tv("$cnt/${Habit.values().size}", 14f, C.MUTED), lp(-2, -2, r = 8))
        val chev = iconButton(Ic.DOWN, Color.TRANSPARENT, C.INDIGO, 15, 16, 2.4f, false, C.INDIGO, 2) {
            habitsOpen = !habitsOpen
            show(0)
        }
        chev.rotation = if (habitsOpen) 0f else -90f
        sec.addView(chev, lp(30, 30))
        inner.addView(sec, lp(-1, -2))

        if (habitsOpen) for (h in Habit.values()) inner.addView(habitRow(h, selDate), lp(-1, 58, b = 8))
        return col
    }

    private fun habitRow(h: Habit, date: LocalDate): View {
        val p = prog(h, date)
        val ok = (p ?: 0f) >= 1f
        val v = store.habit(date, h)
        var valueText = ""
        var onClick: () -> Unit = {}
        var icon = Ic.REFRESH
        when (h) {
            Habit.SLEEP -> {
                val n = nights[date]
                valueText = if (n == null) "Chưa có dữ liệu" else "${num(n.asleepMin / 60f)} / 8 giờ"
                onClick = { syncNow(true) }
            }
            Habit.BEFORE23 -> {
                val n = nights[date]
                valueText = if (n == null) "Chưa có dữ liệu" else if (ok) "1 / 1 lần" else "0 / 1 lần"
                onClick = { syncNow(true) }
            }
            Habit.SCREEN -> {
                valueText = "${v.toInt()} / 30 phút"
                icon = Ic.PLUS
                onClick = {
                    store.setHabit(date, h, if (ok) 0f else v + 10f)
                    show(0)
                }
            }
            Habit.MEDIT -> {
                valueText = "${v.toInt()} / 15 phút"
                icon = Ic.PLUS
                onClick = {
                    store.setHabit(date, h, if (ok) 0f else v + 5f)
                    show(0)
                }
            }
            Habit.CAFF -> {
                valueText = if (ok) "Sau 14:00 · đạt" else "Sau 14:00 · chưa"
                icon = Ic.PLUS
                onClick = {
                    store.setHabit(date, h, if (ok) 0f else 1f)
                    show(0)
                }
            }
            Habit.WALK -> {
                val s = store.steps(date)
                valueText = if (s == null) "Chưa đồng bộ" else "${intVi(s)} / 5.000 bước"
                onClick = { syncNow(true) }
            }
        }

        val row = hbox()
        row.setPadding(dp(8), dp(8), dp(8), dp(8))
        row.background = ProgressBg(h.tint, if (ok) 1f else (p ?: 0f), dpf(16f))

        val chip = tv(h.title, 14f, C.INK, true, Gravity.CENTER)
        chip.background = rounded(h.chip, 12)
        chip.setPadding(dp(14), 0, dp(14), 0)
        chip.isSingleLine = true
        if (ok) chip.paintFlags = chip.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
        row.addView(chip, lp(-2, 40))

        val st = hbox()
        st.background = rounded(Color.WHITE, 10, C.BORDER, 1)
        st.setPadding(dp(8), 0, dp(8), 0)
        st.addView(tv("${streak(h, date)}", 12f, C.INK, true), lp(-2, -2, r = 3))
        st.addView(IconView(this, Ic.FLAME, h.accent, 13, 1f, true), lp(13, 13))
        row.addView(st, lp(-2, 28, l = 8))

        val value = tv(valueText, 13f, C.INK, false, Gravity.END or Gravity.CENTER_VERTICAL)
        value.isSingleLine = true
        row.addView(value, lp(0, -2, 1f, l = 8, r = 8))

        val btn = if (ok) iconButton(Ic.CHECK, h.chip, C.INK, 12, 20, 2.4f) { onClick() }
        else iconButton(icon, Color.WHITE, C.INK, 12, 18, 2.4f, false, h.chip, 3) { onClick() }
        row.addView(btn, lp(40, 40))
        return row
    }

    // =================================================================
    //  MÀN: LỊCH
    // =================================================================
    private fun calendarScreen(): View {
        val col = vbox()
        col.setBackgroundColor(Color.WHITE)

        val header = hbox()
        header.setPadding(dp(16), dp(12), dp(16), dp(12))
        header.addView(iconButton(Ic.MENU, C.CHIP, C.INK) { showMenu(it) }, lp(44, 44))
        header.addView(tv("Lịch ngủ", 18f, C.INK, true, Gravity.CENTER), lp(0, -2, 1f))
        header.addView(View(this), lp(44, 44))
        col.addView(header, lp(-1, -2))

        val today = LocalDate.now()
        val base = today.plusWeeks(calOffset.toLong())
        val sunday = base.minusDays((base.dayOfWeek.value % 7).toLong())
        val mid = sunday.plusDays(3)

        val nav = hbox()
        nav.setPadding(dp(16), 0, dp(16), dp(12))
        val lab = tv("Tháng ${mid.monthValue}, ${mid.year}", 15f, C.INK, true, Gravity.CENTER)
        lab.background = rounded(C.CHIP, 12)
        nav.addView(lab, lp(0, 44, 1f, r = 6))
        nav.addView(iconButton(Ic.BACK, C.CHIP, C.INK, 12, 20, 2.4f) { calOffset--; show(1) }, lp(44, 44, r = 6))
        val todayBtn = tv("Hôm nay", 14f, Color.WHITE, true, Gravity.CENTER)
        todayBtn.background = rounded(C.INK, 12)
        todayBtn.setPadding(dp(12), 0, dp(12), 0)
        todayBtn.setOnClickListener { calOffset = 0; show(1) }
        nav.addView(todayBtn, lp(-2, 44, r = 6))
        nav.addView(iconButton(Ic.NEXT, C.CHIP, C.INK, 12, 20, 2.4f) { calOffset++; show(1) }, lp(44, 44))
        col.addView(nav, lp(-1, -2))

        val heads = hbox()
        heads.setPadding(dp(42), dp(8), dp(6), dp(8))
        for (i in 0..6) {
            val d = sunday.plusDays(i.toLong())
            val isToday = d == today
            val c = vbox()
            c.gravity = Gravity.CENTER
            if (isToday) c.background = rounded(C.CHIP, 10)
            c.addView(tv(dayNames[i], 12f, if (isToday) C.INDIGO else C.MUTED, isToday, Gravity.CENTER))
            c.addView(tv("${d.dayOfMonth}", 17f, C.INK, true, Gravity.CENTER), lp(-2, -2, t = 2))
            heads.addView(c, lp(0, -2, 1f, l = 2, r = 2))
        }
        col.addView(heads, lp(-1, -2))
        val line = View(this)
        line.setBackgroundColor(Color.parseColor("#E8EAF2"))
        col.addView(line, lp(-1, 1))

        val blocks = ArrayList<TimelineView.Block>()
        for (i in 0..6) {
            val d = sunday.plusDays(i.toLong())
            val n = nights[d.plusDays(1)]
            if (n != null) {
                val s = nightPos(n.startMs)
                val e = (n.endMs - n.startMs) / 60000f
                val st = s.second.toFloat()
                blocks.add(
                    TimelineView.Block(
                        i, st, min(840f, st + e), C.SLEEP, "Ngủ",
                        "${n.asleepMin / 60}g${n.asleepMin % 60}"
                    )
                )
            }
        }
        for (s in store.sessions()) {
            val pos = nightPos(s.startMs)
            val idx = ChronoUnit.DAYS.between(sunday, pos.first).toInt()
            if (idx in 0..6 && pos.second in 0L..839L) {
                val colr = when (s.mode) {
                    "Thiền thở" -> hex("C5B3E6")
                    "Tắt màn hình" -> hex("C9D0F2")
                    else -> hex("FFE3A3")
                }
                val short = when (s.mode) {
                    "Thiền thở" -> "Thiền"
                    "Tắt màn hình" -> "Tắt màn"
                    else -> "Hẹn giờ"
                }
                blocks.add(
                    TimelineView.Block(
                        idx, pos.second.toFloat(), min(840f, pos.second + s.minutes.toFloat()),
                        colr, short, "${s.minutes}p"
                    )
                )
            }
        }
        val tl = TimelineView(this)
        tl.blocks = blocks
        if (blocks.isEmpty()) tl.hint = "Chưa có dữ liệu tuần này"
        val sc = ScrollView(this)
        sc.addView(tl)
        col.addView(sc, lp(-1, 0, 1f))
        return col
    }

    // =================================================================
    //  MÀN: BÁO CÁO
    // =================================================================
    private fun reportScreen(): View {
        val col = vbox()
        col.setBackgroundColor(Color.WHITE)
        val today = LocalDate.now()

        val header = hbox()
        header.setPadding(dp(16), dp(12), dp(16), dp(12))
        header.addView(iconButton(Ic.CLOSE, Color.TRANSPARENT, C.INK, 12, 24, 2.4f) { show(0) }, lp(44, 44))
        header.addView(tv("Báo cáo giấc ngủ", 18f, C.INK, true, Gravity.CENTER), lp(0, -2, 1f))
        header.addView(View(this), lp(44, 44))
        col.addView(header, lp(-1, -2))

        val seg = hbox()
        seg.setPadding(dp(16), 0, dp(16), 0)
        val names = listOf("Tuần", "Tháng", "Năm")
        for (i in 0..2) {
            val sel = i == reportMode
            val b = tv(names[i], 15f, if (sel) Color.WHITE else C.INK, sel, Gravity.CENTER)
            b.background = rounded(if (sel) C.INK else C.CHIP, 14)
            b.setOnClickListener { reportMode = i; reportOffset = 0; show(2) }
            seg.addView(b, lp(0, 48, 1f, l = if (i == 0) 0 else 4, r = if (i == 2) 0 else 4))
        }
        col.addView(seg, lp(-1, -2))

        val s: LocalDate
        val e: LocalDate
        val label: String
        when (reportMode) {
            0 -> {
                e = today.plusDays(7L * reportOffset)
                s = e.minusDays(6)
                label = "${s.format(fmtDm)} – ${e.format(fmtDm)}"
            }
            1 -> {
                val ym = YearMonth.from(today).plusMonths(reportOffset.toLong())
                s = ym.atDay(1)
                e = ym.atEndOfMonth()
                label = "Tháng ${ym.monthValue}, ${ym.year}"
            }
            else -> {
                val y = today.year + reportOffset
                s = LocalDate.of(y, 1, 1)
                e = LocalDate.of(y, 12, 31)
                label = "$y"
            }
        }

        val nav = hbox()
        nav.setPadding(dp(16), dp(12), dp(16), dp(14))
        val lab = tv(label, 15f, C.INK, true, Gravity.CENTER)
        lab.background = rounded(C.CHIP, 12)
        nav.addView(lab, lp(0, 44, 1f, r = 8))
        nav.addView(iconButton(Ic.BACK, C.CHIP, C.INK, 12, 20, 2.4f) { reportOffset--; show(2) }, lp(44, 44, r = 8))
        val tb = tv("Hôm nay", 14f, Color.WHITE, true, Gravity.CENTER)
        tb.background = rounded(C.INK, 12)
        tb.setPadding(dp(14), 0, dp(14), 0)
        tb.setOnClickListener { reportOffset = 0; show(2) }
        nav.addView(tb, lp(-2, 44, r = 8))
        nav.addView(iconButton(Ic.NEXT, C.CHIP, C.INK, 12, 20, 2.4f) { reportOffset++; show(2) }, lp(44, 44))
        col.addView(nav, lp(-1, -2))

        val sc = ScrollView(this)
        sc.setBackgroundColor(C.BG)
        val inner = vbox()
        inner.setPadding(dp(12), dp(12), dp(12), dp(16))
        sc.addView(inner)

        val len = (ChronoUnit.DAYS.between(s, e) + 1).toInt()
        val pad = if (reportMode == 0) 0 else s.dayOfWeek.value - 1
        val cols: Int
        val rows: Int
        val rowMajor: Boolean
        when (reportMode) {
            0 -> { cols = 7; rows = 1; rowMajor = true }
            1 -> { cols = 7; rows = (pad + len + 6) / 7; rowMajor = true }
            else -> { cols = (pad + len + 6) / 7; rows = 7; rowMajor = false }
        }

        for (h in Habit.values()) {
            val alphas = FloatArray(cols * rows) { -1f }
            var doneCnt = 0
            var total = 0
            for (i in 0 until len) {
                val d = s.plusDays(i.toLong())
                val a: Float
                if (d.isAfter(today)) {
                    a = 0.07f
                } else {
                    total++
                    val pr = prog(h, d)
                    if (pr != null && pr >= 1f) doneCnt++
                    a = if (pr == null || pr <= 0f) 0.14f else 0.45f + 0.55f * pr
                }
                val idx = pad + i
                if (idx < alphas.size) alphas[idx] = a
            }
            val pct = if (total > 0) (doneCnt * 100f / total).roundToInt() else 0

            val card = vbox()
            card.background = rounded(Color.WHITE, 16)
            card.setPadding(dp(12), dp(10), dp(12), dp(12))
            val tr = hbox()
            val dot = View(this)
            dot.background = rounded(h.accent, 4)
            tr.addView(dot, lp(12, 12, r = 8))
            tr.addView(tv(h.longTitle, 14f, C.INK, true), lp(0, -2, 1f))
            tr.addView(tv("$pct%", 14f, C.INK, true))
            card.addView(tr, lp(-1, -2, b = 8))
            val grid = HeatGridView(this, cols, rows, h.accent, rowMajor)
            grid.alphas = alphas
            card.addView(grid, lp(-1, -2))
            inner.addView(card, lp(-1, -2, b = 10))
        }
        col.addView(sc, lp(-1, 0, 1f))
        return col
    }

    // =================================================================
    //  MÀN: HẸN GIỜ
    // =================================================================
    private fun elapsed(): Long =
        tAccum + (if (tRunning && !tPaused) SystemClock.elapsedRealtime() - tSegStart else 0L)

    private fun fmtClock(ms: Long): String {
        val total = ms / 1000
        val h = total / 3600
        val m = (total % 3600) / 60
        val s = total % 60
        return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
        else String.format(Locale.US, "%02d:%02d", m, s)
    }

    private fun addLog(label: String) {
        tLog.add(0, Pair(java.time.LocalDateTime.now().format(fmtDmHm), label))
    }

    private val ticker = object : Runnable {
        override fun run() {
            if (tRunning && !tPaused) {
                if (tMode == 1 && elapsed() >= tMinutes * 60_000L) finishTimer(true)
                else if (tab == 3) updateTimerUi()
            }
            handler.postDelayed(this, 250)
        }
    }

    private fun updateTimerUi() {
        val total = tMinutes * 60_000L
        val el = elapsed()
        if (tMode == 1) {
            tvTime?.text = fmtClock(max(0L, total - el))
            timerRing?.progress = if (total > 0) el.toFloat() / total else 0f
        } else {
            tvTime?.text = fmtClock(el)
            timerRing?.progress = (el % 3_600_000L).toFloat() / 3_600_000f
        }
    }

    private fun startTimer() {
        tRunning = true
        tPaused = false
        tAccum = 0L
        tSegStart = SystemClock.elapsedRealtime()
        tStartWall = System.currentTimeMillis()
        addLog("Bắt đầu")
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        show(3)
    }

    private fun pauseTimer() {
        tAccum += SystemClock.elapsedRealtime() - tSegStart
        tPaused = true
        addLog("Tạm dừng")
        show(3)
    }

    private fun resumeTimer() {
        tSegStart = SystemClock.elapsedRealtime()
        tPaused = false
        addLog("Tiếp tục")
        show(3)
    }

    private fun finishTimer(completed: Boolean) {
        val minutes = (elapsed() / 60_000L).toInt()
        tRunning = false
        tPaused = false
        tAccum = 0L
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (minutes >= 1) {
            store.addSession(Session(tStartWall, minutes, tKind))
            val today = LocalDate.now()
            if (tKind == "Thiền thở") store.setHabit(today, Habit.MEDIT, store.habit(today, Habit.MEDIT) + minutes)
            if (tKind == "Tắt màn hình") store.setHabit(today, Habit.SCREEN, store.habit(today, Habit.SCREEN) + minutes)
        }
        addLog(if (completed) "Hoàn thành" else "Kết thúc ($minutes phút)")
        if (completed && tNotify) {
            try {
                val vib = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                vib?.vibrate(VibrationEffect.createOneShot(700, VibrationEffect.DEFAULT_AMPLITUDE))
            } catch (e: Exception) {
            }
            try {
                ToneGenerator(AudioManager.STREAM_ALARM, 100).startTone(ToneGenerator.TONE_PROP_BEEP2, 600)
            } catch (e: Exception) {
            }
            toast("Hết giờ! 🌙")
        }
        if (tab == 3) show(3)
    }

    private fun timerScreen(): View {
        val col = vbox()
        col.setBackgroundColor(Color.WHITE)

        // header
        val head = vbox()
        head.setBackgroundColor(C.LAV)
        head.setPadding(dp(16), dp(12), dp(16), 0)
        val top = hbox()
        top.addView(iconButton(Ic.BACK, Color.TRANSPARENT, C.INK, 12, 24, 2.4f) { show(0) }, lp(44, 44))
        top.addView(tv("Chuẩn bị ngủ", 18f, C.INK, true, Gravity.CENTER), lp(0, -2, 1f))
        top.addView(View(this), lp(44, 44))
        head.addView(top, lp(-1, -2, b = 6))
        val tabs = hbox()
        val tn = listOf("Bấm giờ", "Đếm ngược")
        for (i in 0..1) {
            val sel = i == tMode
            val c = vbox()
            c.addView(tv(tn[i], 15f, C.INK, sel, Gravity.CENTER), lp(-1, -2, t = 10, b = 12))
            val ind = View(this)
            ind.setBackgroundColor(if (sel) C.INK else Color.TRANSPARENT)
            c.addView(ind, lp(-1, 3))
            c.setOnClickListener {
                if (!tRunning) {
                    tMode = i
                    show(3)
                }
            }
            tabs.addView(c, lp(0, -2, 1f))
        }
        head.addView(tabs, lp(-1, -2))
        col.addView(head, lp(-1, -2))

        // nhắc khi hết giờ
        val r1 = hbox()
        r1.setPadding(dp(16), dp(10), dp(16), dp(10))
        r1.addView(tv("Nhắc khi hết giờ", 15f, C.INK, true), lp(0, -2, 1f))
        val sw = android.widget.Switch(this)
        sw.isChecked = tNotify
        sw.setOnCheckedChangeListener { _, b -> tNotify = b }
        r1.addView(sw, lp(-2, -2))
        col.addView(r1, lp(-1, -2))
        val l1 = View(this)
        l1.setBackgroundColor(Color.parseColor("#E8EAF2"))
        col.addView(l1, lp(-1, 1))

        // chế độ
        val r2 = hbox()
        r2.setPadding(dp(16), dp(10), dp(16), dp(10))
        r2.addView(tv("Chế độ", 15f, C.INK, true), lp(0, -2, 1f))
        val mode = tv("$tKind  ▾", 14f, C.INK, false)
        mode.background = rounded(C.CHIP, 12)
        mode.setPadding(dp(14), 0, dp(14), 0)
        mode.setOnClickListener {
            if (tRunning) return@setOnClickListener
            val m = PopupMenu(this, mode)
            listOf("Thiền thở", "Tắt màn hình", "Đi ngủ").forEachIndexed { i, s -> m.menu.add(0, i, i, s) }
            m.setOnMenuItemClickListener {
                tKind = it.title.toString()
                show(3)
                true
            }
            m.show()
        }
        r2.addView(mode, lp(170, 44))
        col.addView(r2, lp(-1, -2))
        val l2 = View(this)
        l2.setBackgroundColor(Color.parseColor("#E8EAF2"))
        col.addView(l2, lp(-1, 1))

        // vòng tròn
        val mid = vbox()
        mid.gravity = Gravity.CENTER_HORIZONTAL
        val box = FrameLayout(this)
        val ring = RingView(this)
        ring.fillColor = Color.parseColor("#F1F2FA")
        ring.trackColor = Color.parseColor("#DADCE8")
        ring.arcColor = C.LAV
        ring.strokeDp = 6f
        box.addView(ring, FrameLayout.LayoutParams(-1, -1))
        val ctr = vbox()
        ctr.gravity = Gravity.CENTER
        val time = tv("00:00", 48f, C.INK, true, Gravity.CENTER)
        ctr.addView(time)
        val durRow = hbox()
        durRow.gravity = Gravity.CENTER
        durRow.addView(IconView(this, Ic.MOON, C.INK, 20, 2.2f), lp(20, 20, r = 6))
        val dur = tv(if (tMode == 1) "$tMinutes phút ▾" else "Bấm giờ", 18f, C.INK, true, Gravity.CENTER)
        dur.setOnClickListener {
            if (tRunning || tMode != 1) return@setOnClickListener
            val m = PopupMenu(this, dur)
            listOf(5, 10, 15, 20, 30, 45, 60).forEachIndexed { i, v -> m.menu.add(0, v, i, "$v phút") }
            m.setOnMenuItemClickListener {
                tMinutes = it.itemId
                show(3)
                true
            }
            m.show()
        }
        durRow.addView(dur)
        ctr.addView(durRow, lp(-2, -2, t = 6))
        box.addView(ctr, FrameLayout.LayoutParams(-1, -1))
        mid.addView(box, lp(236, 236, t = 24))
        tvTime = time
        timerRing = ring
        updateTimerUi()

        val btns = hbox()
        btns.setPadding(dp(24), 0, dp(24), 0)
        val stop = hbox()
        stop.gravity = Gravity.CENTER
        stop.background = rounded(C.BORDER, 14)
        stop.addView(IconView(this, Ic.STOP, C.INK, 14, 1f, true), lp(14, 14, r = 10))
        stop.addView(tv("Dừng", 16f, C.INK, true))
        stop.setOnClickListener { if (tRunning) finishTimer(false) }
        btns.addView(stop, lp(0, 60, 1f, r = 6))
        val main = hbox()
        main.gravity = Gravity.CENTER
        main.background = rounded(C.INK, 14)
        val mainIcon = if (tRunning && !tPaused) Ic.PAUSE else Ic.PLAY
        val mainText = if (!tRunning) "Bắt đầu" else if (tPaused) "Tiếp tục" else "Tạm dừng"
        main.addView(IconView(this, mainIcon, Color.WHITE, 14, 1f, true), lp(14, 14, r = 10))
        main.addView(tv(mainText, 16f, Color.WHITE, true))
        main.setOnClickListener {
            if (!tRunning) startTimer() else if (tPaused) resumeTimer() else pauseTimer()
        }
        btns.addView(main, lp(0, 60, 1f, l = 6))
        mid.addView(btns, lp(-1, -2, t = 22, b = 20))
        col.addView(mid, lp(-1, -2))

        // nhật ký
        val logWrap = ScrollView(this)
        logWrap.setBackgroundColor(C.BG)
        val log = vbox()
        log.setPadding(dp(28), dp(16), dp(28), dp(16))
        if (tLog.isEmpty()) log.addView(tv("Chưa có hoạt động. Bấm “Bắt đầu” để thiền thở hoặc tắt màn hình.", 14f, C.MUTED))
        for (e in tLog) {
            val r = hbox()
            r.addView(tv(e.first, 14f, C.MUTED), lp(0, -2, 1f))
            r.addView(tv(e.second, 14f, C.INK, true))
            log.addView(r, lp(-1, -2, b = 12))
        }
        logWrap.addView(log)
        col.addView(logWrap, lp(-1, 0, 1f))
        return col
    }
}

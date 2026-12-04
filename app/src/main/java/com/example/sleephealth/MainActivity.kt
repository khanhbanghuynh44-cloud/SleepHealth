package com.example.sleephealth

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.time.Duration
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {

    private val permissions = setOf(
        HealthPermission.getReadPermission(SleepSessionRecord::class),
        HealthPermission.getReadPermission(HeartRateRecord::class),
        HealthPermission.getReadPermission(StepsRecord::class)
    )

    private lateinit var statusView: TextView
    private lateinit var reportView: TextView
    private lateinit var manualView: TextView
    private lateinit var sleepButton: Button
    private val prefs by lazy { getSharedPreferences("sleep", MODE_PRIVATE) }
    private val fmt = SimpleDateFormat("EEE dd/MM HH:mm", Locale("vi"))

    private val requestPermissions =
        registerForActivityResult(PermissionController.createRequestPermissionResultContract()) { granted ->
            if (granted.containsAll(permissions)) {
                statusView.text = "✅ Đã cấp đủ quyền Health Connect"
                loadHealthData()
            } else {
                statusView.text = "⚠️ Chưa cấp đủ quyền. Bấm nút để cấp lại."
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
        refreshManual()
        checkHealthConnect()
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun text(size: Float, bold: Boolean = false, color: Int = Color.parseColor("#222222")) =
        TextView(this).apply {
            textSize = size; setTextColor(color)
            if (bold) setTypeface(null, Typeface.BOLD)
            setPadding(0, dp(6), 0, dp(6))
        }

    private fun button(label: String, onClick: () -> Unit) = Button(this).apply {
        text = label
        setOnClickListener { onClick() }
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(40), dp(20), dp(20))
            setBackgroundColor(Color.parseColor("#F4F6FB"))
        }
        root.addView(text(26f, true, Color.parseColor("#1A2B6D")).apply { text = "😴 Giấc Ngủ Khoẻ" })
        statusView = text(14f).also { root.addView(it) }

        root.addView(button("🔐 Cấp quyền Health Connect") { requestHealthPermissions() })
        root.addView(button("📊 Đọc dữ liệu 7 ngày qua") { loadHealthData() })

        reportView = text(15f).apply { text = "Chưa có dữ liệu." }
        root.addView(reportView)

        root.addView(text(18f, true).apply { text = "Theo dõi thủ công" })
        sleepButton = button("🌙 Bắt đầu đi ngủ") { toggleSleep() }
        root.addView(sleepButton)
        manualView = text(14f).also { root.addView(it) }

        root.addView(button("🗑️ Xoá nhật ký thủ công") {
            prefs.edit().clear().apply(); refreshManual()
        })
        root.addView(text(12f, color = Color.GRAY).apply {
            text = "Ứng dụng chỉ mang tính tham khảo, không thay thế tư vấn y tế."
        })

        setContentView(ScrollView(this).apply { addView(root) })
    }

    private fun checkHealthConnect() {
        when (HealthConnectClient.getSdkStatus(this)) {
            HealthConnectClient.SDK_AVAILABLE -> {
                statusView.text = "Health Connect sẵn sàng. Bấm cấp quyền để đọc giấc ngủ."
                lifecycleScope.launch {
                    val client = HealthConnectClient.getOrCreate(this@MainActivity)
                    val granted = client.permissionController.getGrantedPermissions()
                    if (granted.containsAll(permissions)) {
                        statusView.text = "✅ Đã cấp đủ quyền Health Connect"
                        loadHealthData()
                    }
                }
            }
            else -> {
                statusView.text = "Cần cài/cập nhật Health Connect từ Google Play (bấm nút cấp quyền để mở)."
            }
        }
    }

    private fun requestHealthPermissions() {
        if (HealthConnectClient.getSdkStatus(this) != HealthConnectClient.SDK_AVAILABLE) {
            startActivity(
                Intent(Intent.ACTION_VIEW,
                    Uri.parse("market://details?id=com.google.android.apps.healthdata"))
            )
            return
        }
        requestPermissions.launch(permissions)
    }

    private fun loadHealthData() {
        if (HealthConnectClient.getSdkStatus(this) != HealthConnectClient.SDK_AVAILABLE) return
        lifecycleScope.launch {
            try {
                val client = HealthConnectClient.getOrCreate(this@MainActivity)
                if (!client.permissionController.getGrantedPermissions().containsAll(permissions)) {
                    reportView.text = "Hãy cấp quyền trước."
                    return@launch
                }
                val end = Instant.now()
                val start = end.minus(7, ChronoUnit.DAYS)
                val range = TimeRangeFilter.between(start, end)

                val sessions = client.readRecords(
                    ReadRecordsRequest(SleepSessionRecord::class, timeRangeFilter = range)
                ).records

                val sb = StringBuilder()
                if (sessions.isEmpty()) {
                    sb.append("Không có dữ liệu giấc ngủ trong 7 ngày qua.\n")
                    sb.append("Hãy dùng đồng hồ/app ngủ ghi vào Health Connect, hoặc dùng theo dõi thủ công bên dưới.\n")
                } else {
                    var total = 0L
                    for (s in sessions.sortedByDescending { it.startTime }) {
                        val d = Duration.between(s.startTime, s.endTime).toMinutes()
                        total += d
                        var deep = 0L; var rem = 0L; var light = 0L
                        for (st in s.stages) {
                            val m = Duration.between(st.startTime, st.endTime).toMinutes()
                            when (st.stage) {
                                SleepSessionRecord.STAGE_TYPE_DEEP -> deep += m
                                SleepSessionRecord.STAGE_TYPE_REM -> rem += m
                                SleepSessionRecord.STAGE_TYPE_LIGHT,
                                SleepSessionRecord.STAGE_TYPE_SLEEPING -> light += m
                            }
                        }
                        sb.append("• ${fmt.format(Date.from(s.startTime))} → ${fmt.format(Date.from(s.endTime))}\n")
                        sb.append("   ${d / 60}g${d % 60}p")
                        if (s.stages.isNotEmpty()) sb.append("  (sâu ${deep}p · REM ${rem}p · nhẹ ${light}p)")
                        sb.append("\n")
                    }
                    val avg = total / sessions.size
                    sb.append("\nTrung bình: ${avg / 60}g${avg % 60}p / đêm\n")
                    sb.append(score(avg) + "\n")
                }

                val agg = client.aggregate(
                    AggregateRequest(
                        metrics = setOf(StepsRecord.COUNT_TOTAL, HeartRateRecord.BPM_AVG),
                        timeRangeFilter = range
                    )
                )
                val steps = agg[StepsRecord.COUNT_TOTAL]
                val bpm = agg[HeartRateRecord.BPM_AVG]
                sb.append("\n👣 Bước chân 7 ngày: ${steps ?: "không có dữ liệu"}")
                sb.append("\n❤️ Nhịp tim trung bình: ${bpm ?: "không có dữ liệu"} bpm")
                reportView.text = sb.toString()
            } catch (e: Exception) {
                reportView.text = "Lỗi đọc dữ liệu: ${e.message}"
            }
        }
    }

    private fun score(avgMinutes: Long): String {
        val h = avgMinutes / 60.0
        return when {
            h >= 7 && h <= 9 -> "🟢 Giấc ngủ tốt (7–9 giờ là lý tưởng)."
            h >= 6 -> "🟡 Hơi thiếu ngủ. Thử đi ngủ sớm hơn 30–60 phút."
            else -> "🔴 Thiếu ngủ. Hạn chế caffeine chiều tối, tắt màn hình trước khi ngủ 1 giờ."
        }
    }

    private fun toggleSleep() {
        val start = prefs.getLong("start", 0L)
        if (start == 0L) {
            prefs.edit().putLong("start", System.currentTimeMillis()).apply()
        } else {
            val log = prefs.getString("log", "") ?: ""
            val entry = "$start|${System.currentTimeMillis()}"
            prefs.edit().putString("log", if (log.isEmpty()) entry else "$log\n$entry")
                .remove("start").apply()
        }
        refreshManual()
    }

    private fun refreshManual() {
        val start = prefs.getLong("start", 0L)
        sleepButton.text = if (start == 0L) "🌙 Bắt đầu đi ngủ" else "☀️ Thức dậy"
        val sb = StringBuilder()
        if (start != 0L) sb.append("Đang ngủ từ ${fmt.format(Date(start))}…\n\n")
        val entries = (prefs.getString("log", "") ?: "").split("\n").filter { it.isNotBlank() }
        if (entries.isEmpty() && start == 0L) sb.append("Chưa có nhật ký.")
        var total = 0L
        for (e in entries.reversed().take(7)) {
            val (a, b) = e.split("|").map { it.toLong() }
            val m = (b - a) / 60000
            total += m
            sb.append("• ${fmt.format(Date(a))} → ${fmt.format(Date(b))}: ${m / 60}g${m % 60}p\n")
        }
        if (entries.isNotEmpty()) {
            val n = minOf(entries.size, 7)
            sb.append("\nTrung bình: ${total / n / 60}g${total / n % 60}p\n${score(total / n)}")
        }
        manualView.text = sb.toString()
    }
}

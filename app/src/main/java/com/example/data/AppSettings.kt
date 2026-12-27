package com.example.data

import com.example.lunar.HoNgocDucLunarEngine
import java.util.Calendar
import java.util.GregorianCalendar

enum class IntervalOption(val minutes: Int, val labelVi: String) {
    EVERY_15_MIN(15, "15 phút"),
    EVERY_30_MIN(30, "30 phút"),
    EVERY_60_MIN(60, "60 phút"),
    TEST_1_MIN(1, "Thử 1 phút");

    companion object {
        fun fromMinutes(minutes: Int): IntervalOption =
            entries.firstOrNull { it.minutes == minutes } ?: EVERY_15_MIN
    }
}

enum class SpeechStyle(val key: String, val labelVi: String) {
    NATURAL_12H("natural_12h", "Tự nhiên 12 giờ"),
    STANDARD_24H("standard_24h", "Chuẩn 24 giờ");

    companion object {
        fun fromKey(key: String?): SpeechStyle =
            entries.firstOrNull { it.key == key } ?: NATURAL_12H
    }
}

enum class ChimeStyle(val key: String, val labelVi: String, val descriptionVi: String) {
    TEMPLE_BELL("temple_bell", "Chuông chùa êm", "Âm chuông đồng ấm áp, vang nhẹ"),
    BAMBOO_CHIME("bamboo_chime", "Chuông gió trúc", "Hai nốt ngũ cung thanh thoát"),
    JADE_CHIME("jade_chime", "Khánh ngọc", "Hợp âm khánh trong trẻo"),
    DOUBLE_PING("double_ping", "Bíp đôi nhẹ", "Tín hiệu điện tử êm dịu"),
    NONE("none", "Không chuông", "Chỉ đọc giọng tiếng Việt");

    companion object {
        fun fromKey(key: String?): ChimeStyle =
            entries.firstOrNull { it.key == key } ?: TEMPLE_BELL
    }
}

enum class AppThemeMode(val key: String, val labelVi: String) {
    SYSTEM("system", "Theo hệ thống"),
    LIGHT("light", "Sáng"),
    DARK("dark", "Tối");

    companion object {
        fun fromKey(key: String?): AppThemeMode =
            entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

data class AnnouncementLogEntry(
    val timestampMillis: Long,
    val formattedTime: String,
    val triggerLabel: String, // "Tự động", "Đọc ngay", "Yên lặng"
    val spokenText: String,
    val success: Boolean
)

data class AppSettings(
    val is24HourDisplay: Boolean = true,
    val autoAnnounceEnabled: Boolean = false,
    val intervalOption: IntervalOption = IntervalOption.EVERY_15_MIN,
    val speechStyle: SpeechStyle = SpeechStyle.NATURAL_12H,
    val includeLunarHour: Boolean = true,
    val includeLunarDateOnTopHour: Boolean = true,
    val chimeStyle: ChimeStyle = ChimeStyle.TEMPLE_BELL,
    val speechRate: Float = 1.0f,
    val useAlarmStream: Boolean = true,
    val quietHoursEnabled: Boolean = true,
    val quietStartHour: Int = 22,
    val quietStartMinute: Int = 0,
    val quietEndHour: Int = 6,
    val quietEndMinute: Int = 0,
    val keepScreenOn: Boolean = false,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM
) {
    val quietStartFormatted: String
        get() = "%02d:%02d".format(quietStartHour, quietStartMinute)

    val quietEndFormatted: String
        get() = "%02d:%02d".format(quietEndHour, quietEndMinute)

    /**
     * Checks whether the given Vietnam time (hour24, minute) falls inside quiet hours.
     * Supports overnight windows (e.g. 22:00 -> 06:00) and same-day windows.
     */
    fun isInQuietHours(hour24: Int, minute: Int): Boolean {
        if (!quietHoursEnabled) return false
        val current = hour24 * 60 + minute
        val start = quietStartHour * 60 + quietStartMinute
        val end = quietEndHour * 60 + quietEndMinute
        if (start == end) return false
        return if (start < end) {
            current in start until end
        } else {
            current >= start || current < end
        }
    }

    /**
     * Calculates the next exact boundary mark in epoch millis (Vietnam UTC+7 timezone).
     * For 15 min -> :00, :15, :30, :45; for 30 min -> :00, :30; for 60 min -> :00; for 1 min -> next :00 sec.
     */
    fun computeNextTriggerMillis(nowMillis: Long): Long {
        val stepMinutes = intervalOption.minutes
        val cal = GregorianCalendar(HoNgocDucLunarEngine.VIETNAM_TIME_ZONE).apply {
            timeInMillis = nowMillis
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val currentMin = cal.get(Calendar.MINUTE)
        val nextMarkMin = ((currentMin / stepMinutes) + 1) * stepMinutes
        val deltaMinutes = nextMarkMin - currentMin
        cal.add(Calendar.MINUTE, deltaMinutes)
        // Safety guard: ensure strictly in the future by at least 1 second
        if (cal.timeInMillis <= nowMillis + 500L) {
            cal.add(Calendar.MINUTE, stepMinutes)
        }
        return cal.timeInMillis
    }
}

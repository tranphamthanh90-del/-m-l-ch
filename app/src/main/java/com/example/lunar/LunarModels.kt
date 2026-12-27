package com.example.lunar

/**
 * Pure domain models for Vietnamese Solar & Lunar timekeeping (UTC+7).
 */
data class SolarDate(
    val day: Int,
    val month: Int,
    val year: Int,
    val dayOfWeek: Int // Calendar.SUNDAY (1) .. Calendar.SATURDAY (7)
) {
    val vietnameseWeekday: String
        get() = when (dayOfWeek) {
            1 -> "Chủ Nhật"
            2 -> "Thứ Hai"
            3 -> "Thứ Ba"
            4 -> "Thứ Tư"
            5 -> "Thứ Năm"
            6 -> "Thứ Sáu"
            7 -> "Thứ Bảy"
            else -> ""
        }

    val fullVietnameseString: String
        get() = "$vietnameseWeekday, ngày $day tháng $month năm $year"

    val shortDateString: String
        get() = "%02d/%02d/%04d".format(day, month, year)
}

data class LunarDate(
    val day: Int,
    val month: Int,
    val year: Int,
    val isLeapMonth: Boolean,
    val julianDay: Int
) {
    val isMung1: Boolean get() = day == 1
    val isRam15: Boolean get() = day == 15

    val dayDisplay: String
        get() = if (day <= 10) "Mùng $day" else "$day"

    val monthDisplay: String
        get() {
            val base = when (month) {
                1 -> "Giêng"
                12 -> "Chạp"
                else -> "$month"
            }
            return if (isLeapMonth) "$base (nhuận)" else base
        }

    val numericShort: String
        get() {
            val leap = if (isLeapMonth) "N" else ""
            return if (day == 1) "$day/$month$leap" else "$day"
        }

    val fullNumericString: String
        get() {
            val leap = if (isLeapMonth) " nhuận" else ""
            return "Ngày $day tháng $month$leap năm $year"
        }
}

data class CanChiTriple(
    val yearCanChi: String,
    val monthCanChi: String,
    val dayCanChi: String,
    val dayChiIndex: Int
)

data class AuspiciousHourSlot(
    val chiIndex: Int,
    val chiName: String,
    val canChiName: String,
    val startHour: Int,
    val endHour: Int,
    val starName: String,
    val isAuspicious: Boolean
) {
    val timeRangeText: String
        get() = "${startHour}h–${endHour}h"
}

data class LunarHourInfo(
    val chiIndex: Int,
    val chiName: String,
    val canChiName: String,
    val startHour: Int,
    val endHour: Int,
    val khac: Int, // 1..8 (each khắc = 15 minutes within the 2-hour Chi block)
    val isHoangDao: Boolean,
    val starName: String
) {
    val timeRangeText: String
        get() = "%02d:00 – %02d:00".format(startHour, endHour)

    val khacLabel: String
        get() = "Khắc $khac/8"

    val statusLabel: String
        get() = if (isHoangDao) "Giờ Hoàng Đạo" else "Giờ Hắc Đạo"
}

data class DayDetailInfo(
    val solarDate: SolarDate,
    val lunarDate: LunarDate,
    val canChi: CanChiTriple,
    val auspiciousHours: List<AuspiciousHourSlot>,
    val allHours: List<AuspiciousHourSlot>
)

data class CalendarDayCell(
    val solarDate: SolarDate,
    val lunarDate: LunarDate,
    val isCurrentMonth: Boolean,
    val isToday: Boolean
)

data class VietnamClockSnapshot(
    val epochMillis: Long,
    val hour24: Int,
    val minute: Int,
    val second: Int,
    val solarDate: SolarDate,
    val lunarDate: LunarDate,
    val canChi: CanChiTriple,
    val lunarHour: LunarHourInfo,
    val auspiciousHours: List<AuspiciousHourSlot>
) {
    val hour12: Int
        get() = when (val h = hour24 % 12) {
            0 -> 12
            else -> h
        }

    val periodLabelVi: String
        get() = when (hour24) {
            in 0..4 -> "Đêm"
            in 5..10 -> "Sáng"
            in 11..12 -> "Trưa"
            in 13..17 -> "Chiều"
            else -> "Tối"
        }

    val periodAmPm: String
        get() = if (hour24 < 12) "SA" else "CH"
}

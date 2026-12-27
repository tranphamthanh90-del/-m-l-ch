package com.example.lunar

import com.example.data.AppSettings
import com.example.data.SpeechStyle

/**
 * Builds natural Vietnamese spoken announcements for TextToSpeech.
 */
object VietnameseTimeSpeechFormatter {

    fun buildAnnouncementText(
        snapshot: VietnamClockSnapshot,
        settings: AppSettings,
        forceIncludeLunarDateIfTopOfHour: Boolean = true
    ): String {
        val parts = mutableListOf<String>()

        // 1. Solar time phrase
        val timePhrase = when (settings.speechStyle) {
            SpeechStyle.NATURAL_12H -> formatNatural12Hour(snapshot.hour24, snapshot.minute)
            SpeechStyle.STANDARD_24H -> formatStandard24Hour(snapshot.hour24, snapshot.minute)
        }
        parts.add("Bây giờ là $timePhrase.")

        // 2. Optional Lunar Hour (Can Chi, Khắc, Hoàng Đạo / Hắc Đạo)
        if (settings.includeLunarHour) {
            val lh = snapshot.lunarHour
            val daoLabel = if (lh.isHoangDao) "giờ Hoàng Đạo" else "giờ Hắc Đạo"
            parts.add("Giờ âm lịch là giờ ${lh.canChiName}, khắc ${lh.khac} trên 8, $daoLabel.")
        }

        // 3. Optional Lunar Date on top of hour (:00)
        if (settings.includeLunarDateOnTopHour && forceIncludeLunarDateIfTopOfHour && snapshot.minute == 0) {
            val lunar = snapshot.lunarDate
            val dayPhrase = if (lunar.day <= 10) "mùng ${lunar.day}" else "ngày ${lunar.day}"
            val monthPhrase = when (lunar.month) {
                1 -> "tháng Giêng"
                12 -> "tháng Chạp"
                else -> "tháng ${lunar.month}"
            }
            val leapPhrase = if (lunar.isLeapMonth) " nhuận" else ""
            parts.add("Hôm nay âm lịch là $dayPhrase $monthPhrase$leapPhrase, năm ${snapshot.canChi.yearCanChi}.")
        }

        return parts.joinToString(" ")
    }

    private fun formatNatural12Hour(hour24: Int, minute: Int): String {
        val period = when (hour24) {
            0 -> "đêm"
            in 1..4 -> "giờ sáng sớm"
            in 5..10 -> "sáng"
            in 11..12 -> "trưa"
            in 13..17 -> "chiều"
            in 18..21 -> "tối"
            else -> "đêm"
        }
        val hour12 = when (val h = hour24 % 12) {
            0 -> 12
            else -> h
        }

        val cleanPeriod = if (period == "giờ sáng sớm") "sáng" else period

        return when (minute) {
            0 -> "$hour12 giờ đúng $cleanPeriod"
            30 -> "$hour12 giờ rưỡi $cleanPeriod"
            else -> "$hour12 giờ $minute phút $cleanPeriod"
        }
    }

    private fun formatStandard24Hour(hour24: Int, minute: Int): String {
        return when (minute) {
            0 -> "$hour24 giờ đúng"
            else -> "$hour24 giờ $minute phút"
        }
    }
}

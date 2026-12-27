package com.example

import com.example.audio.ChimeSynthesizer
import com.example.data.AnnouncementLogEntry
import com.example.data.AppSettings
import com.example.data.ChimeStyle
import com.example.data.IntervalOption
import com.example.data.SettingsRepository
import com.example.data.SpeechStyle
import com.example.lunar.HoNgocDucLunarEngine
import com.example.lunar.VietnameseTimeSpeechFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.GregorianCalendar

class HoNgocDucLunarEngineTest {

    @Test
    fun `verified Vietnamese Lunar New Year and leap month dates UTC+7`() {
        // Tết Ất Tỵ 2025: 29/01/2025 -> 01/01/2025 Âm lịch
        val tet2025 = HoNgocDucLunarEngine.convertSolarToLunar(29, 1, 2025)
        assertEquals(1, tet2025.day)
        assertEquals(1, tet2025.month)
        assertEquals(2025, tet2025.year)
        assertFalse(tet2025.isLeapMonth)
        assertEquals("Ất Tỵ", HoNgocDucLunarEngine.getCanChi(tet2025).yearCanChi)

        // Năm 2025 có tháng 6 nhuận: 25/07/2025 -> Mùng 1 tháng 6 nhuận 2025
        val leap2025 = HoNgocDucLunarEngine.convertSolarToLunar(25, 7, 2025)
        assertEquals(1, leap2025.day)
        assertEquals(6, leap2025.month)
        assertEquals(2025, leap2025.year)
        assertTrue(leap2025.isLeapMonth)

        // Tết Bính Ngọ 2026: 17/02/2026 -> 01/01/2026 Âm lịch
        val tet2026 = HoNgocDucLunarEngine.convertSolarToLunar(17, 2, 2026)
        assertEquals(1, tet2026.day)
        assertEquals(1, tet2026.month)
        assertEquals(2026, tet2026.year)
        assertFalse(tet2026.isLeapMonth)
        val canChi2026 = HoNgocDucLunarEngine.getCanChi(tet2026)
        assertEquals("Bính Ngọ", canChi2026.yearCanChi)
        assertEquals("Canh Dần", canChi2026.monthCanChi)

        // Rằm tháng Giêng 2026: 03/03/2026 -> 15/01/2026 Âm lịch
        val ramThangGieng2026 = HoNgocDucLunarEngine.convertSolarToLunar(3, 3, 2026)
        assertEquals(15, ramThangGieng2026.day)
        assertEquals(1, ramThangGieng2026.month)
        assertTrue(ramThangGieng2026.isRam15)

        // Trung Thu 2026: 25/09/2026 -> 15/08/2026 Âm lịch
        val trungThu2026 = HoNgocDucLunarEngine.convertSolarToLunar(25, 9, 2026)
        assertEquals(15, trungThu2026.day)
        assertEquals(8, trungThu2026.month)
        assertEquals(2026, trungThu2026.year)

        // Tết Đinh Mùi 2027: 06/02/2027 -> 01/01/2027 Âm lịch
        val tet2027 = HoNgocDucLunarEngine.convertSolarToLunar(6, 2, 2027)
        assertEquals(1, tet2027.day)
        assertEquals(1, tet2027.month)
        assertEquals(2027, tet2027.year)
        assertEquals("Đinh Mùi", HoNgocDucLunarEngine.getCanChi(tet2027).yearCanChi)
    }

    @Test
    fun `every day has exactly 6 Gio Hoang Dao and valid Khac 1 to 8`() {
        val baseJd = HoNgocDucLunarEngine.jdFromDate(17, 2, 2026)
        for (offset in 0 until 12) {
            val auspicious = HoNgocDucLunarEngine.getAuspiciousHoursForDay(baseJd + offset)
            assertEquals(6, auspicious.size)
        }

        // Verify Khắc boundaries for Giờ Tý (23:00 -> 00:59)
        assertEquals(1, HoNgocDucLunarEngine.getLunarHourInfo(baseJd, 23, 0).khac)
        assertEquals(2, HoNgocDucLunarEngine.getLunarHourInfo(baseJd, 23, 15).khac)
        assertEquals(4, HoNgocDucLunarEngine.getLunarHourInfo(baseJd, 23, 45).khac)
        assertEquals(5, HoNgocDucLunarEngine.getLunarHourInfo(baseJd, 0, 0).khac)
        assertEquals(8, HoNgocDucLunarEngine.getLunarHourInfo(baseJd, 0, 59).khac)
        assertEquals("Tý", HoNgocDucLunarEngine.getLunarHourInfo(baseJd, 23, 30).chiName)
        assertEquals("Ngọ", HoNgocDucLunarEngine.getLunarHourInfo(baseJd, 11, 30).chiName)
    }

    @Test
    fun `quiet hours and next exact trigger marks work accurately in UTC+7`() {
        val settings = AppSettings(
            intervalOption = IntervalOption.EVERY_15_MIN,
            quietHoursEnabled = true,
            quietStartHour = 22,
            quietStartMinute = 0,
            quietEndHour = 6,
            quietEndMinute = 0
        )

        assertTrue(settings.isInQuietHours(22, 0))
        assertTrue(settings.isInQuietHours(23, 45))
        assertTrue(settings.isInQuietHours(0, 30))
        assertTrue(settings.isInQuietHours(5, 59))
        assertFalse(settings.isInQuietHours(6, 0))
        assertFalse(settings.isInQuietHours(14, 15))
        assertFalse(settings.isInQuietHours(21, 59))

        // At 14:17:20 UTC+7 with 15-min interval -> next trigger must be 14:30:00 UTC+7
        val cal = GregorianCalendar(HoNgocDucLunarEngine.VIETNAM_TIME_ZONE).apply {
            set(2026, Calendar.DECEMBER, 28, 14, 17, 20)
            set(Calendar.MILLISECOND, 0)
        }
        val nextMillis = settings.computeNextTriggerMillis(cal.timeInMillis)
        val nextCal = GregorianCalendar(HoNgocDucLunarEngine.VIETNAM_TIME_ZONE).apply {
            timeInMillis = nextMillis
        }
        assertEquals(14, nextCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(30, nextCal.get(Calendar.MINUTE))
        assertEquals(0, nextCal.get(Calendar.SECOND))
    }

    @Test
    fun `speech formatter and chime synthesizer and log codec behave properly`() {
        val cal = GregorianCalendar(HoNgocDucLunarEngine.VIETNAM_TIME_ZONE).apply {
            set(2026, Calendar.FEBRUARY, 17, 15, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val snap = HoNgocDucLunarEngine.getSnapshot(cal.timeInMillis)
        val settings = AppSettings(
            speechStyle = SpeechStyle.NATURAL_12H,
            includeLunarHour = true,
            includeLunarDateOnTopHour = true
        )
        val text = VietnameseTimeSpeechFormatter.buildAnnouncementText(snap, settings)
        assertTrue(text.contains("3 giờ đúng chiều"))
        assertTrue(text.contains("Giờ âm lịch"))
        assertTrue(text.contains("mùng 1 tháng Giêng"))

        assertTrue(ChimeSynthesizer.synthesizePcm(ChimeStyle.TEMPLE_BELL).isNotEmpty())
        assertTrue(ChimeSynthesizer.synthesizePcm(ChimeStyle.BAMBOO_CHIME).isNotEmpty())
        assertTrue(ChimeSynthesizer.synthesizePcm(ChimeStyle.JADE_CHIME).isNotEmpty())
        assertTrue(ChimeSynthesizer.synthesizePcm(ChimeStyle.DOUBLE_PING).isNotEmpty())
        assertEquals(0, ChimeSynthesizer.synthesizePcm(ChimeStyle.NONE).size)

        val entries = (1..12).map { i ->
            AnnouncementLogEntry(
                timestampMillis = i * 1000L,
                formattedTime = "10:0$i",
                triggerLabel = "Tự động",
                spokenText = "Bây giờ là 10 giờ",
                success = true
            )
        }
        val decoded = SettingsRepository.decodeLogs(SettingsRepository.encodeLogs(entries))
        assertEquals(8, decoded.size)
    }
}

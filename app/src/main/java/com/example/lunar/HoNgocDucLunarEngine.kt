package com.example.lunar

import java.util.Calendar
import java.util.GregorianCalendar
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.sin

/**
 * Astronomical Vietnamese Lunar Calendar engine based on Hồ Ngọc Đức's algorithm (UTC+7).
 * Compatible with Android API 24+ (uses GregorianCalendar with GMT+07:00).
 */
object HoNgocDucLunarEngine {

    const val VIETNAM_TIMEZONE_HOURS = 7.0
    val VIETNAM_TIME_ZONE: TimeZone = TimeZone.getTimeZone("GMT+07:00")

    val CAN = arrayOf(
        "Giáp", "Ất", "Bính", "Đinh", "Mậu",
        "Kỷ", "Canh", "Tân", "Nhâm", "Quý"
    )

    val CHI = arrayOf(
        "Tý", "Sửu", "Dần", "Mão", "Thìn", "Tỵ",
        "Ngọ", "Mùi", "Thân", "Dậu", "Tuất", "Hợi"
    )

    // Traditional 12-star cycle (Thanh Long -> Minh Đường -> Thiên Hình -> Chu Tước ->
    // Kim Quỹ -> Thiên Đức -> Bạch Hổ -> Ngọc Đường -> Thiên Lao -> Huyền Vũ -> Tư Mệnh -> Câu Trần)
    private val TWELVE_STARS = arrayOf(
        "Thanh Long", "Minh Đường", "Thiên Hình", "Chu Tước",
        "Kim Quỹ", "Bảo Quang", "Bạch Hổ", "Ngọc Đường",
        "Thiên Lao", "Huyền Vũ", "Tư Mệnh", "Câu Trần"
    )

    // Starting Chi index of Thanh Long for each Day Chi % 6 (Tý/Ngọ=0, Sửu/Mùi=1, Dần/Thân=2, Mão/Dậu=3, Thìn/Tuất=4, Tỵ/Hợi=5)
    // Day Tý/Ngọ: Thanh Long at Thân (8) -> Hoàng Đạo at 8,9,0,1,3,6 -> wait, verify exact Ngọc Hạp Thông Thư:
    // Thanh Long (HD), Minh Đường (HD), Kim Quỹ (HD), Bảo Quang (HD), Ngọc Đường (HD), Tư Mệnh (HD) = offsets +0, +1, +4, +5, +7, +10
    // Check starting Chi (Thanh Long position) for each Day Chi % 6:
    // - Tý (0), Ngọ (6): start = Thân (8): (8+0)%12=8(Thân), (8+1)%12=9(Dậu), (8+4)%12=0(Tý), (8+5)%12=1(Sửu), (8+7)%12=3(Mão), (8+10)%12=6(Ngọ) -> 110100101100!
    // - Sửu (1), Mùi (7): start = Tuất (10): 10(Tuất), 11(Hợi), 2(Dần), 3(Mão), 5(Tỵ), 8(Thân) -> 001101001011!
    // - Dần (2), Thân (8): start = Tý (0): 0(Tý), 1(Sửu), 4(Thìn), 5(Tỵ), 7(Mùi), 10(Tuất) -> 110011010010!
    // - Mão (3), Dậu (9): start = Dần (2): 2(Dần), 3(Mão), 6(Ngọ), 7(Mùi), 9(Dậu), 0(Tý) -> 101100110100!
    // - Thìn (4), Tuất (10): start = Thìn (4): 4(Thìn), 5(Tỵ), 8(Thân), 9(Dậu), 11(Hợi), 2(Dần) -> 001011001101!
    // - Tỵ (5), Hợi (11): start = Ngọ (6): 6(Ngọ), 7(Mùi), 10(Tuất), 11(Hợi), 1(Sửu), 4(Thìn) -> 010010110011!
    private val THANH_LONG_START_CHI = intArrayOf(8, 10, 0, 2, 4, 6)

    // Hồ Ngọc Đức's exact GIO_HD bitmask per dayChi % 6
    private val GIO_HD_PATTERNS = arrayOf(
        "110100101100", // Tý, Ngọ
        "001101001011", // Sửu, Mùi
        "110011010010", // Dần, Thân
        "101100110100", // Mão, Dậu
        "001011001101", // Thìn, Tuất
        "010010110011"  // Tỵ, Hợi
    )

    private val CHI_START_HOURS = intArrayOf(23, 1, 3, 5, 7, 9, 11, 13, 15, 17, 19, 21)
    private val CHI_END_HOURS = intArrayOf(1, 3, 5, 7, 9, 11, 13, 15, 17, 19, 21, 23)

    /**
     * Compute the Julian Day Number for a Gregorian/Julian calendar date.
     */
    fun jdFromDate(dd: Int, mm: Int, yy: Int): Int {
        val a = (14 - mm) / 12
        val y = yy + 4800 - a
        val m = mm + 12 * a - 3
        var jd = dd + (153 * m + 2) / 5 + 365 * y + y / 4 - y / 100 + y / 400 - 32045
        if (jd < 2299161) {
            jd = dd + (153 * m + 2) / 5 + 365 * y + y / 4 - 32083
        }
        return jd
    }

    /**
     * Compute the time of the k-th new moon after the new moon of 1/1/1900 13:52 UCT (Jean Meeus).
     */
    private fun newMoon(k: Int): Double {
        val t = k / 1236.85
        val t2 = t * t
        val t3 = t2 * t
        val dr = PI / 180.0
        var jd1 = 2415020.75933 + 29.53058868 * k + 0.0001178 * t2 - 0.000000155 * t3
        jd1 += 0.00033 * sin((166.56 + 132.87 * t - 0.009173 * t2) * dr)
        val m = 359.2242 + 29.10535608 * k - 0.0000333 * t2 - 0.00000347 * t3
        val mpr = 306.0253 + 385.81691806 * k + 0.0107306 * t2 + 0.00001236 * t3
        val f = 21.2964 + 390.67050646 * k - 0.0016528 * t2 - 0.00000239 * t3
        var c1 = (0.1734 - 0.000393 * t) * sin(m * dr) + 0.0021 * sin(2 * dr * m)
        c1 = c1 - 0.4068 * sin(mpr * dr) + 0.0161 * sin(dr * 2 * mpr)
        c1 -= 0.0004 * sin(dr * 3 * mpr)
        c1 = c1 + 0.0104 * sin(dr * 2 * f) - 0.0051 * sin(dr * (m + mpr))
        c1 = c1 - 0.0074 * sin(dr * (m - mpr)) + 0.0004 * sin(dr * (2 * f + m))
        c1 = c1 - 0.0004 * sin(dr * (2 * f - m)) - 0.0006 * sin(dr * (2 * f + mpr))
        c1 = c1 + 0.0010 * sin(dr * (2 * f - mpr)) + 0.0005 * sin(dr * (2 * mpr + m))
        val deltat = if (t < -11.0) {
            0.001 + 0.000839 * t + 0.0002261 * t2 - 0.00000845 * t3 - 0.000000081 * t * t3
        } else {
            -0.000278 + 0.000265 * t + 0.000262 * t2
        }
        return jd1 + c1 - deltat
    }

    private fun getNewMoonDay(k: Int, timeZone: Double): Int {
        return floor(newMoon(k) + 0.5 + timeZone / 24.0).toInt()
    }

    /**
     * Compute the longitude of the sun at any Julian Day (in radians).
     */
    private fun sunLongitude(jdn: Double): Double {
        val t = (jdn - 2451545.0) / 36525.0
        val t2 = t * t
        val dr = PI / 180.0
        val m = 357.52910 + 35999.05030 * t - 0.0001559 * t2 - 0.00000048 * t * t2
        val l0 = 280.46645 + 36000.76983 * t + 0.0003032 * t2
        var dl = (1.914600 - 0.004817 * t - 0.000014 * t2) * sin(dr * m)
        dl += (0.019993 - 0.000101 * t) * sin(dr * 2 * m) + 0.000290 * sin(dr * 3 * m)
        var l = (l0 + dl) * dr
        l -= PI * 2.0 * floor(l / (PI * 2.0))
        return l
    }

    private fun getSunLongitude(dayNumber: Int, timeZone: Double): Int {
        return floor(sunLongitude(dayNumber - 0.5 - timeZone / 24.0) / PI * 6.0).toInt()
    }

    private fun getLunarMonth11(yy: Int, timeZone: Double): Int {
        val off = jdFromDate(31, 12, yy) - 2415021
        val k = floor(off / 29.530588853).toInt()
        var nm = getNewMoonDay(k, timeZone)
        val sunLong = getSunLongitude(nm, timeZone)
        if (sunLong >= 9) {
            nm = getNewMoonDay(k - 1, timeZone)
        }
        return nm
    }

    private fun getLeapMonthOffset(a11: Int, timeZone: Double): Int {
        val k = floor((a11 - 2415021.076998695) / 29.530588853 + 0.5).toInt()
        var last: Int
        var i = 1
        var arc = getSunLongitude(getNewMoonDay(k + i, timeZone), timeZone)
        do {
            last = arc
            i++
            arc = getSunLongitude(getNewMoonDay(k + i, timeZone), timeZone)
        } while (arc != last && i < 14)
        return i - 1
    }

    /**
     * Convert solar date (dd/mm/yy) to Vietnamese LunarDate using Hồ Ngọc Đức's UTC+7 algorithm.
     */
    fun convertSolarToLunar(
        dd: Int,
        mm: Int,
        yy: Int,
        timeZone: Double = VIETNAM_TIMEZONE_HOURS
    ): LunarDate {
        val dayNumber = jdFromDate(dd, mm, yy)
        val k = floor((dayNumber - 2415021.076998695) / 29.530588853).toInt()
        var monthStart = getNewMoonDay(k + 1, timeZone)
        if (monthStart > dayNumber) {
            monthStart = getNewMoonDay(k, timeZone)
        }
        var a11 = getLunarMonth11(yy, timeZone)
        var b11 = a11
        var lunarYear: Int
        if (a11 >= monthStart) {
            lunarYear = yy
            a11 = getLunarMonth11(yy - 1, timeZone)
        } else {
            lunarYear = yy + 1
            b11 = getLunarMonth11(yy + 1, timeZone)
        }
        val lunarDay = dayNumber - monthStart + 1
        val diff = floor((monthStart - a11) / 29.0).toInt()
        var lunarLeap = false
        var lunarMonth = diff + 11
        if (b11 - a11 > 365) {
            val leapMonthDiff = getLeapMonthOffset(a11, timeZone)
            if (diff >= leapMonthDiff) {
                lunarMonth = diff + 10
                if (diff == leapMonthDiff) {
                    lunarLeap = true
                }
            }
        }
        if (lunarMonth > 12) {
            lunarMonth -= 12
        }
        if (lunarMonth >= 11 && diff < 4) {
            lunarYear -= 1
        }
        return LunarDate(
            day = lunarDay,
            month = lunarMonth,
            year = lunarYear,
            isLeapMonth = lunarLeap,
            julianDay = dayNumber
        )
    }

    fun getCanChi(lunarDate: LunarDate): CanChiTriple {
        val yearCan = floorMod(lunarDate.year + 6, 10)
        val yearChi = floorMod(lunarDate.year + 8, 12)
        val monthCan = floorMod(lunarDate.year * 12 + lunarDate.month + 3, 10)
        val monthChi = floorMod(lunarDate.month + 1, 12)
        val dayCan = floorMod(lunarDate.julianDay + 9, 10)
        val dayChi = floorMod(lunarDate.julianDay + 1, 12)

        return CanChiTriple(
            yearCanChi = "${CAN[yearCan]} ${CHI[yearChi]}",
            monthCanChi = "${CAN[monthCan]} ${CHI[monthChi]}",
            dayCanChi = "${CAN[dayCan]} ${CHI[dayChi]}",
            dayChiIndex = dayChi
        )
    }

    /**
     * Returns all 12 lunar hours of the day, with Can Chi, time range, Hoàng Đạo flag, and star name.
     */
    fun getAllHoursForDay(julianDay: Int): List<AuspiciousHourSlot> {
        val dayCan = floorMod(julianDay + 9, 10)
        val dayChi = floorMod(julianDay + 1, 12)
        val pattern = GIO_HD_PATTERNS[dayChi % 6]
        val thanhLongStart = THANH_LONG_START_CHI[dayChi % 6]
        val tyCanIndex = (dayCan % 5) * 2

        return (0 until 12).map { chiIndex ->
            val hourCan = (tyCanIndex + chiIndex) % 10
            val starIndex = floorMod(chiIndex - thanhLongStart, 12)
            AuspiciousHourSlot(
                chiIndex = chiIndex,
                chiName = CHI[chiIndex],
                canChiName = "${CAN[hourCan]} ${CHI[chiIndex]}",
                startHour = CHI_START_HOURS[chiIndex],
                endHour = CHI_END_HOURS[chiIndex],
                starName = TWELVE_STARS[starIndex],
                isAuspicious = pattern[chiIndex] == '1'
            )
        }
    }

    fun getAuspiciousHoursForDay(julianDay: Int): List<AuspiciousHourSlot> {
        return getAllHoursForDay(julianDay).filter { it.isAuspicious }
    }

    /**
     * Computes exact Lunar Hour (Can Chi, Khắc 1/8, Hoàng Đạo / Hắc Đạo) for a Vietnam UTC+7 clock time.
     * Note: 23:00–23:59 begins Giờ Tý of the next traditional lunar day cycle for Can Giờ.
     */
    fun getLunarHourInfo(julianDay: Int, hour24: Int, minute: Int): LunarHourInfo {
        val chiIndex = ((hour24 + 1) / 2) % 12
        val effectiveJd = if (hour24 == 23) julianDay + 1 else julianDay
        val dayCanForHour = floorMod(effectiveJd + 9, 10)
        val dayChiForDay = floorMod(julianDay + 1, 12)

        val hourCan = ((dayCanForHour % 5) * 2 + chiIndex) % 10
        val offsetMinutesInChi = ((hour24 + 1) % 2) * 60 + minute // 0..119
        val khac = (offsetMinutesInChi / 15) + 1 // 1..8

        val pattern = GIO_HD_PATTERNS[dayChiForDay % 6]
        val isHoangDao = pattern[chiIndex] == '1'
        val thanhLongStart = THANH_LONG_START_CHI[dayChiForDay % 6]
        val starName = TWELVE_STARS[floorMod(chiIndex - thanhLongStart, 12)]

        return LunarHourInfo(
            chiIndex = chiIndex,
            chiName = CHI[chiIndex],
            canChiName = "${CAN[hourCan]} ${CHI[chiIndex]}",
            startHour = CHI_START_HOURS[chiIndex],
            endHour = CHI_END_HOURS[chiIndex],
            khac = khac.coerceIn(1, 8),
            isHoangDao = isHoangDao,
            starName = starName
        )
    }

    fun getSnapshot(epochMillis: Long = System.currentTimeMillis()): VietnamClockSnapshot {
        val cal = GregorianCalendar(VIETNAM_TIME_ZONE).apply {
            timeInMillis = epochMillis
        }
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        val hour24 = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE)
        val second = cal.get(Calendar.SECOND)

        val solarDate = SolarDate(day = day, month = month, year = year, dayOfWeek = dow)
        val lunarDate = convertSolarToLunar(day, month, year)
        val canChi = getCanChi(lunarDate)
        val lunarHour = getLunarHourInfo(lunarDate.julianDay, hour24, minute)
        val auspiciousHours = getAuspiciousHoursForDay(lunarDate.julianDay)

        return VietnamClockSnapshot(
            epochMillis = epochMillis,
            hour24 = hour24,
            minute = minute,
            second = second,
            solarDate = solarDate,
            lunarDate = lunarDate,
            canChi = canChi,
            lunarHour = lunarHour,
            auspiciousHours = auspiciousHours
        )
    }

    fun getDayDetail(day: Int, month: Int, year: Int): DayDetailInfo {
        val cal = GregorianCalendar(VIETNAM_TIME_ZONE).apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val solarDate = SolarDate(
            day = day,
            month = month,
            year = year,
            dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
        )
        val lunarDate = convertSolarToLunar(day, month, year)
        val canChi = getCanChi(lunarDate)
        val allHours = getAllHoursForDay(lunarDate.julianDay)

        return DayDetailInfo(
            solarDate = solarDate,
            lunarDate = lunarDate,
            canChi = canChi,
            auspiciousHours = allHours.filter { it.isAuspicious },
            allHours = allHours
        )
    }

    /**
     * Generates a Monday-first 42-cell (6 rows x 7 cols) monthly Solar-Lunar calendar grid.
     */
    fun getMonthGrid(year: Int, month: Int, todaySolar: SolarDate): List<CalendarDayCell> {
        val firstDayCal = GregorianCalendar(VIETNAM_TIME_ZONE).apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        // Convert Calendar.DAY_OF_WEEK (Sun=1, Mon=2..Sat=7) -> Monday-first offset (Mon=0..Sun=6)
        val firstDow = firstDayCal.get(Calendar.DAY_OF_WEEK)
        val mondayOffset = if (firstDow == Calendar.SUNDAY) 6 else firstDow - Calendar.MONDAY
        firstDayCal.add(Calendar.DAY_OF_MONTH, -mondayOffset)

        val cells = ArrayList<CalendarDayCell>(42)
        for (i in 0 until 42) {
            val d = firstDayCal.get(Calendar.DAY_OF_MONTH)
            val m = firstDayCal.get(Calendar.MONTH) + 1
            val y = firstDayCal.get(Calendar.YEAR)
            val dow = firstDayCal.get(Calendar.DAY_OF_WEEK)
            val solar = SolarDate(day = d, month = m, year = y, dayOfWeek = dow)
            val lunar = convertSolarToLunar(d, m, y)
            cells.add(
                CalendarDayCell(
                    solarDate = solar,
                    lunarDate = lunar,
                    isCurrentMonth = (y == year && m == month),
                    isToday = (y == todaySolar.year && m == todaySolar.month && d == todaySolar.day)
                )
            )
            firstDayCal.add(Calendar.DAY_OF_MONTH, 1)
        }
        return cells
    }

    private fun floorMod(value: Int, mod: Int): Int {
        val r = value % mod
        return if (r < 0) r + mod else r
    }
}

package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.ChimeSynthesizer
import com.example.background.AlarmScheduler
import com.example.background.SystemPermissionStatus
import com.example.background.SystemPermissionsHelper
import com.example.background.TimeAnnouncementService
import com.example.data.AnnouncementLogEntry
import com.example.data.AppSettings
import com.example.data.AppThemeMode
import com.example.data.ChimeStyle
import com.example.data.IntervalOption
import com.example.data.SettingsRepository
import com.example.data.SpeechStyle
import com.example.lunar.CalendarDayCell
import com.example.lunar.DayDetailInfo
import com.example.lunar.HoNgocDucLunarEngine
import com.example.lunar.SolarDate
import com.example.lunar.VietnamClockSnapshot
import com.example.widget.LunarClockWidgetProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.GregorianCalendar

data class CountdownState(
    val nextMarkLabel: String,
    val remainingText: String,
    val progress: Float,
    val isInQuietHours: Boolean
)

data class CalendarUiState(
    val displayedYear: Int,
    val displayedMonth: Int,
    val cells: List<CalendarDayCell>,
    val selectedDayDetail: DayDetailInfo
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SettingsRepository(application.applicationContext)

    val settings: StateFlow<AppSettings> = repository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = AppSettings()
    )

    val recentLogs: StateFlow<List<AnnouncementLogEntry>> = repository.logsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = emptyList()
    )

    val isSpeaking: StateFlow<Boolean> = TimeAnnouncementService.isSpeaking

    private val initialSnapshot = HoNgocDucLunarEngine.getSnapshot()

    private val _clockSnapshot = MutableStateFlow(initialSnapshot)
    val clockSnapshot: StateFlow<VietnamClockSnapshot> = _clockSnapshot.asStateFlow()

    val countdownState: StateFlow<CountdownState> = combine(
        clockSnapshot,
        settings
    ) { snap, cfg ->
        computeCountdown(snap, cfg)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = computeCountdown(initialSnapshot, AppSettings())
    )

    private val _calendarState = MutableStateFlow(
        buildCalendarState(
            year = initialSnapshot.solarDate.year,
            month = initialSnapshot.solarDate.month,
            selectedSolar = initialSnapshot.solarDate,
            todaySolar = initialSnapshot.solarDate
        )
    )
    val calendarState: StateFlow<CalendarUiState> = _calendarState.asStateFlow()

    private val _permissionStatus = MutableStateFlow(
        SystemPermissionsHelper.checkStatus(application.applicationContext)
    )
    val permissionStatus: StateFlow<SystemPermissionStatus> = _permissionStatus.asStateFlow()

    private val _isDeskMode = MutableStateFlow(false)
    val isDeskMode: StateFlow<Boolean> = _isDeskMode.asStateFlow()

    init {
        TimeAnnouncementService.ensureNotificationChannel(application.applicationContext)
        startClockTicker()
        ensureScheduledIfEnabled()
    }

    private fun startClockTicker() {
        viewModelScope.launch {
            while (isActive) {
                val now = System.currentTimeMillis()
                val snap = HoNgocDucLunarEngine.getSnapshot(now)
                val prevSolar = _clockSnapshot.value.solarDate
                _clockSnapshot.value = snap

                // If midnight rolled over in UTC+7, refresh today highlight on calendar
                if (prevSolar.day != snap.solarDate.day || prevSolar.month != snap.solarDate.month) {
                    val cal = _calendarState.value
                    _calendarState.value = buildCalendarState(
                        year = cal.displayedYear,
                        month = cal.displayedMonth,
                        selectedSolar = cal.selectedDayDetail.solarDate,
                        todaySolar = snap.solarDate
                    )
                }

                val millisIntoSecond = now % 1000L
                delay((1000L - millisIntoSecond).coerceIn(100L, 1000L))
            }
        }
    }

    private fun ensureScheduledIfEnabled() {
        viewModelScope.launch {
            val current = repository.getCurrentSettings()
            if (current.autoAnnounceEnabled) {
                AlarmScheduler.scheduleNext(getApplication(), current)
            }
        }
    }

    fun refreshPermissionStatus() {
        _permissionStatus.value = SystemPermissionsHelper.checkStatus(getApplication())
        LunarClockWidgetProvider.updateAllWidgetsAsync(getApplication())
    }

    fun setDeskMode(enabled: Boolean) {
        _isDeskMode.value = enabled
    }

    fun toggle24HourDisplay() {
        viewModelScope.launch {
            repository.updateSettings { it.copy(is24HourDisplay = !it.is24HourDisplay) }
            LunarClockWidgetProvider.updateAllWidgetsNow(getApplication())
        }
    }

    fun setKeepScreenOn(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(keepScreenOn = enabled) }
        }
    }

    fun setAutoAnnounceEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(autoAnnounceEnabled = enabled) }
            val updated = repository.getCurrentSettings()
            if (updated.autoAnnounceEnabled) {
                AlarmScheduler.scheduleNext(getApplication(), updated)
            } else {
                AlarmScheduler.cancel(getApplication())
            }
            refreshPermissionStatus()
        }
    }

    fun setIntervalOption(option: IntervalOption) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(intervalOption = option) }
            val updated = repository.getCurrentSettings()
            if (updated.autoAnnounceEnabled) {
                AlarmScheduler.scheduleNext(getApplication(), updated)
            }
        }
    }

    fun setSpeechStyle(style: SpeechStyle) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(speechStyle = style) }
        }
    }

    fun setIncludeLunarHour(include: Boolean) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(includeLunarHour = include) }
        }
    }

    fun setIncludeLunarDateOnTopHour(include: Boolean) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(includeLunarDateOnTopHour = include) }
        }
    }

    fun setChimeStyle(style: ChimeStyle) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(chimeStyle = style) }
        }
    }

    fun previewChime(style: ChimeStyle) {
        viewModelScope.launch {
            ChimeSynthesizer.play(style = style, useAlarmStream = settings.value.useAlarmStream)
        }
    }

    fun setSpeechRate(rate: Float) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(speechRate = rate) }
        }
    }

    fun setUseAlarmStream(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(useAlarmStream = enabled) }
        }
    }

    fun setQuietHoursEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(quietHoursEnabled = enabled) }
        }
    }

    fun setQuietStartTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            repository.updateSettings {
                it.copy(quietStartHour = hour, quietStartMinute = minute)
            }
        }
    }

    fun setQuietEndTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            repository.updateSettings {
                it.copy(quietEndHour = hour, quietEndMinute = minute)
            }
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(themeMode = mode) }
        }
    }

    fun cycleThemeMode() {
        val next = when (settings.value.themeMode) {
            AppThemeMode.SYSTEM -> AppThemeMode.DARK
            AppThemeMode.DARK -> AppThemeMode.LIGHT
            AppThemeMode.LIGHT -> AppThemeMode.SYSTEM
        }
        setThemeMode(next)
    }

    fun speakNow() {
        TimeAnnouncementService.startAnnouncement(
            context = getApplication(),
            isManual = true
        )
    }

    fun clearLogs() {
        viewModelScope.launch {
            repository.clearLogs()
        }
    }

    // --- Calendar Actions ---
    fun navigateCalendarMonth(deltaMonths: Int) {
        val cur = _calendarState.value
        val cal = GregorianCalendar(HoNgocDucLunarEngine.VIETNAM_TIME_ZONE).apply {
            set(Calendar.YEAR, cur.displayedYear)
            set(Calendar.MONTH, cur.displayedMonth - 1)
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, deltaMonths)
        }
        val newYear = cal.get(Calendar.YEAR)
        val newMonth = cal.get(Calendar.MONTH) + 1
        val today = _clockSnapshot.value.solarDate
        val defaultSelected = if (newYear == today.year && newMonth == today.month) {
            today
        } else {
            HoNgocDucLunarEngine.getDayDetail(1, newMonth, newYear).solarDate
        }
        _calendarState.value = buildCalendarState(
            year = newYear,
            month = newMonth,
            selectedSolar = defaultSelected,
            todaySolar = today
        )
    }

    fun jumpCalendarToToday() {
        val today = _clockSnapshot.value.solarDate
        _calendarState.value = buildCalendarState(
            year = today.year,
            month = today.month,
            selectedSolar = today,
            todaySolar = today
        )
    }

    fun selectCalendarDay(solarDate: SolarDate) {
        val today = _clockSnapshot.value.solarDate
        _calendarState.value = buildCalendarState(
            year = solarDate.year,
            month = solarDate.month,
            selectedSolar = solarDate,
            todaySolar = today
        )
    }

    private fun buildCalendarState(
        year: Int,
        month: Int,
        selectedSolar: SolarDate,
        todaySolar: SolarDate
    ): CalendarUiState {
        return CalendarUiState(
            displayedYear = year,
            displayedMonth = month,
            cells = HoNgocDucLunarEngine.getMonthGrid(year, month, todaySolar),
            selectedDayDetail = HoNgocDucLunarEngine.getDayDetail(
                day = selectedSolar.day,
                month = selectedSolar.month,
                year = selectedSolar.year
            )
        )
    }

    private fun computeCountdown(snap: VietnamClockSnapshot, cfg: AppSettings): CountdownState {
        val nextMillis = cfg.computeNextTriggerMillis(snap.epochMillis)
        val remainingSec = ((nextMillis - snap.epochMillis + 500L) / 1000L).coerceAtLeast(0L)
        val totalPeriodSec = (cfg.intervalOption.minutes * 60L).coerceAtLeast(60L)
        val elapsedSec = (totalPeriodSec - remainingSec).coerceIn(0L, totalPeriodSec)
        val progress = elapsedSec.toFloat() / totalPeriodSec.toFloat()

        val nextCal = GregorianCalendar(HoNgocDucLunarEngine.VIETNAM_TIME_ZONE).apply {
            timeInMillis = nextMillis
        }
        val nextH = nextCal.get(Calendar.HOUR_OF_DAY)
        val nextM = nextCal.get(Calendar.MINUTE)
        val nextMarkLabel = "%02d:%02d".format(nextH, nextM)

        val remMin = remainingSec / 60L
        val remSec = remainingSec % 60L
        val remainingText = "%02d:%02d".format(remMin, remSec)

        return CountdownState(
            nextMarkLabel = nextMarkLabel,
            remainingText = remainingText,
            progress = progress.coerceIn(0f, 1f),
            isInQuietHours = cfg.isInQuietHours(snap.hour24, snap.minute)
        )
    }
}

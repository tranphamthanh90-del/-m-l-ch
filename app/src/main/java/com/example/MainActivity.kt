package com.example

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTimeFilled
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.MainViewModel
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.ClockScreen
import com.example.ui.screens.DeskClockOverlay
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.GioAmLichTheme

enum class MainTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    CLOCK(
        labelRes = R.string.nav_clock,
        selectedIcon = Icons.Filled.AccessTimeFilled,
        unselectedIcon = Icons.Outlined.AccessTime,
        testTag = "nav_tab_clock"
    ),
    CALENDAR(
        labelRes = R.string.nav_calendar,
        selectedIcon = Icons.Filled.CalendarMonth,
        unselectedIcon = Icons.Outlined.CalendarMonth,
        testTag = "nav_tab_calendar"
    ),
    SETTINGS(
        labelRes = R.string.nav_settings,
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_tab_settings"
    )
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MainViewModel = viewModel()
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val isDeskMode by viewModel.isDeskMode.collectAsStateWithLifecycle()

            // Apply FLAG_KEEP_SCREEN_ON whenever toggled by user (or active in Desk Mode with setting)
            LaunchedEffect(settings.keepScreenOn, isDeskMode) {
                if (settings.keepScreenOn) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            // Refresh exact alarm / battery / notification permission statuses on resume
            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        viewModel.refreshPermissionStatus()
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                }
            }

            GioAmLichTheme(
                themeMode = settings.themeMode,
                forceDarkStatusBarIcons = isDeskMode
            ) {
                GioAmLichApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun GioAmLichApp(viewModel: MainViewModel) {
    val snapshot by viewModel.clockSnapshot.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val countdown by viewModel.countdownState.collectAsStateWithLifecycle()
    val calendarState by viewModel.calendarState.collectAsStateWithLifecycle()
    val permissionStatus by viewModel.permissionStatus.collectAsStateWithLifecycle()
    val recentLogs by viewModel.recentLogs.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.isSpeaking.collectAsStateWithLifecycle()
    val isDeskMode by viewModel.isDeskMode.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(MainTab.CLOCK) }

    // Return to Clock tab on system Back when viewing secondary tabs
    BackHandler(enabled = !isDeskMode && currentTab != MainTab.CLOCK) {
        currentTab = MainTab.CLOCK
    }

    if (isDeskMode) {
        DeskClockOverlay(
            snapshot = snapshot,
            settings = settings,
            countdown = countdown,
            isSpeaking = isSpeaking,
            onToggle24h = viewModel::toggle24HourDisplay,
            onToggleKeepScreenOn = { viewModel.setKeepScreenOn(!settings.keepScreenOn) },
            onSpeakNow = viewModel::speakNow,
            onExit = { viewModel.setDeskMode(false) }
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 700.dp

        if (useNavRail) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }

                    MainTabContent(
                        currentTab = currentTab,
                        snapshot = snapshot,
                        settings = settings,
                        countdown = countdown,
                        calendarState = calendarState,
                        permissionStatus = permissionStatus,
                        recentLogs = recentLogs,
                        isSpeaking = isSpeaking,
                        viewModel = viewModel,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        } else {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            ) { innerPadding ->
                MainTabContent(
                    currentTab = currentTab,
                    snapshot = snapshot,
                    settings = settings,
                    countdown = countdown,
                    calendarState = calendarState,
                    permissionStatus = permissionStatus,
                    recentLogs = recentLogs,
                    isSpeaking = isSpeaking,
                    viewModel = viewModel,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                )
            }
        }
    }
}

@Composable
private fun MainTabContent(
    currentTab: MainTab,
    snapshot: com.example.lunar.VietnamClockSnapshot,
    settings: com.example.data.AppSettings,
    countdown: com.example.ui.CountdownState,
    calendarState: com.example.ui.CalendarUiState,
    permissionStatus: com.example.background.SystemPermissionStatus,
    recentLogs: List<com.example.data.AnnouncementLogEntry>,
    isSpeaking: Boolean,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    Crossfade(
        targetState = currentTab,
        modifier = modifier,
        label = "main_tab_crossfade"
    ) { tab ->
        when (tab) {
            MainTab.CLOCK -> ClockScreen(
                snapshot = snapshot,
                settings = settings,
                countdown = countdown,
                isSpeaking = isSpeaking,
                onToggle24h = viewModel::toggle24HourDisplay,
                onToggleAutoAnnounce = viewModel::setAutoAnnounceEnabled,
                onSpeakNow = viewModel::speakNow,
                onOpenDeskMode = { viewModel.setDeskMode(true) },
                onToggleKeepScreenOn = { viewModel.setKeepScreenOn(!settings.keepScreenOn) },
                onCycleTheme = viewModel::cycleThemeMode
            )

            MainTab.CALENDAR -> CalendarScreen(
                calendarState = calendarState,
                onPrevMonth = { viewModel.navigateCalendarMonth(-1) },
                onNextMonth = { viewModel.navigateCalendarMonth(1) },
                onJumpToday = viewModel::jumpCalendarToToday,
                onSelectDay = viewModel::selectCalendarDay
            )

            MainTab.SETTINGS -> SettingsScreen(
                settings = settings,
                permissionStatus = permissionStatus,
                recentLogs = recentLogs,
                onToggleAutoAnnounce = viewModel::setAutoAnnounceEnabled,
                onSelectInterval = viewModel::setIntervalOption,
                onSelectSpeechStyle = viewModel::setSpeechStyle,
                onToggleIncludeLunarHour = viewModel::setIncludeLunarHour,
                onToggleIncludeLunarDateTopHour = viewModel::setIncludeLunarDateOnTopHour,
                onSelectChimeStyle = viewModel::setChimeStyle,
                onPreviewChime = viewModel::previewChime,
                onSpeechRateChange = viewModel::setSpeechRate,
                onToggleUseAlarmStream = viewModel::setUseAlarmStream,
                onToggleQuietHours = viewModel::setQuietHoursEnabled,
                onSetQuietStart = viewModel::setQuietStartTime,
                onSetQuietEnd = viewModel::setQuietEndTime,
                onSelectThemeMode = viewModel::setThemeMode,
                onClearLogs = viewModel::clearLogs,
                onRefreshPermissions = viewModel::refreshPermissionStatus
            )
        }
    }
}

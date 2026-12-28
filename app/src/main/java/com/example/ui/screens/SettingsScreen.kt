package com.example.ui.screens

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.background.SystemPermissionStatus
import com.example.background.SystemPermissionsHelper
import com.example.data.AnnouncementLogEntry
import com.example.data.AppSettings
import com.example.data.AppThemeMode
import com.example.data.ChimeStyle
import com.example.data.IntervalOption
import com.example.data.SpeechStyle
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalLunarColors
import com.example.widget.LunarClockWidgetProvider
import kotlin.math.roundToInt

private enum class QuietPickerTarget { START, END }

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    permissionStatus: SystemPermissionStatus,
    recentLogs: List<AnnouncementLogEntry>,
    onToggleAutoAnnounce: (Boolean) -> Unit,
    onSelectInterval: (IntervalOption) -> Unit,
    onSelectSpeechStyle: (SpeechStyle) -> Unit,
    onToggleIncludeLunarHour: (Boolean) -> Unit,
    onToggleIncludeLunarDateTopHour: (Boolean) -> Unit,
    onSelectChimeStyle: (ChimeStyle) -> Unit,
    onPreviewChime: (ChimeStyle) -> Unit,
    onSpeechRateChange: (Float) -> Unit,
    onToggleUseAlarmStream: (Boolean) -> Unit,
    onToggleQuietHours: (Boolean) -> Unit,
    onSetQuietStart: (Int, Int) -> Unit,
    onSetQuietEnd: (Int, Int) -> Unit,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onClearLogs: () -> Unit,
    onRefreshPermissions: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var quietPickerTarget by remember { mutableStateOf<QuietPickerTarget?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onRefreshPermissions()
        if (!granted) {
            SystemPermissionsHelper.openNotificationSettings(context)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item(key = "settings_header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
            ) {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = stringResource(R.string.app_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 1. Schedule section
        item(key = "sec_schedule") {
            SettingsSectionCard(
                title = stringResource(R.string.settings_section_schedule),
                icon = Icons.Filled.Schedule
            ) {
                SettingsSwitchRow(
                    title = stringResource(R.string.settings_auto_enable),
                    subtitle = stringResource(R.string.settings_auto_enable_desc),
                    checked = settings.autoAnnounceEnabled,
                    onCheckedChange = onToggleAutoAnnounce,
                    testTag = "switch_auto_announce"
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Text(
                    text = stringResource(R.string.settings_interval),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IntervalOption.entries.forEach { option ->
                        FilterChip(
                            selected = settings.intervalOption == option,
                            onClick = { onSelectInterval(option) },
                            label = { Text(option.labelVi) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("chip_interval_${option.minutes}")
                        )
                    }
                }
            }
        }

        // 2. Voice & Chime section
        item(key = "sec_voice") {
            SettingsSectionCard(
                title = stringResource(R.string.settings_section_voice),
                icon = Icons.AutoMirrored.Filled.VolumeUp
            ) {
                Text(
                    text = stringResource(R.string.settings_speech_style),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SpeechStyle.entries.forEach { style ->
                        FilterChip(
                            selected = settings.speechStyle == style,
                            onClick = { onSelectSpeechStyle(style) },
                            label = { Text(style.labelVi) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("chip_speech_${style.key}")
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                SettingsSwitchRow(
                    title = stringResource(R.string.settings_include_lunar_hour),
                    subtitle = stringResource(R.string.settings_include_lunar_hour_desc),
                    checked = settings.includeLunarHour,
                    onCheckedChange = onToggleIncludeLunarHour,
                    testTag = "switch_include_lunar_hour"
                )

                SettingsSwitchRow(
                    title = stringResource(R.string.settings_include_lunar_date_top_hour),
                    subtitle = stringResource(R.string.settings_include_lunar_date_top_hour_desc),
                    checked = settings.includeLunarDateOnTopHour,
                    onCheckedChange = onToggleIncludeLunarDateTopHour,
                    testTag = "switch_include_lunar_date"
                )

                SettingsSwitchRow(
                    title = stringResource(R.string.settings_use_alarm_stream),
                    subtitle = stringResource(R.string.settings_use_alarm_stream_desc),
                    checked = settings.useAlarmStream,
                    onCheckedChange = onToggleUseAlarmStream,
                    testTag = "switch_alarm_stream"
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Speech rate slider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.settings_speech_rate),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "%.2fx".format(settings.speechRate),
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = settings.speechRate,
                    onValueChange = { raw ->
                        val snapped = (raw * 20f).roundToInt() / 20f
                        onSpeechRateChange(snapped.coerceIn(0.65f, 1.50f))
                    },
                    valueRange = 0.65f..1.50f,
                    modifier = Modifier.testTag("slider_speech_rate")
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Chime style picker with preview buttons
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.MusicNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.settings_chime_style),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ChimeStyle.entries.forEach { chime ->
                        val selected = settings.chimeStyle == chime
                        Surface(
                            onClick = { onSelectChimeStyle(chime) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("chime_option_${chime.key}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = selected,
                                    onClick = { onSelectChimeStyle(chime) }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = chime.labelVi,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = chime.descriptionVi,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (chime != ChimeStyle.NONE) {
                                    IconButton(
                                        onClick = { onPreviewChime(chime) },
                                        modifier = Modifier.testTag("btn_preview_${chime.key}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.PlayArrow,
                                            contentDescription = stringResource(R.string.settings_preview_chime),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Quiet Hours section
        item(key = "sec_quiet") {
            SettingsSectionCard(
                title = stringResource(R.string.settings_section_quiet),
                icon = Icons.Filled.Bedtime
            ) {
                SettingsSwitchRow(
                    title = stringResource(R.string.settings_quiet_enable),
                    subtitle = stringResource(R.string.settings_quiet_desc),
                    checked = settings.quietHoursEnabled,
                    onCheckedChange = onToggleQuietHours,
                    testTag = "switch_quiet_hours"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TimeSlotPickerButton(
                        label = stringResource(R.string.settings_quiet_start),
                        timeText = settings.quietStartFormatted,
                        enabled = settings.quietHoursEnabled,
                        onClick = { quietPickerTarget = QuietPickerTarget.START },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("btn_quiet_start")
                    )
                    TimeSlotPickerButton(
                        label = stringResource(R.string.settings_quiet_end),
                        timeText = settings.quietEndFormatted,
                        enabled = settings.quietHoursEnabled,
                        onClick = { quietPickerTarget = QuietPickerTarget.END },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("btn_quiet_end")
                    )
                }
            }
        }

        // 4. Appearance & Home Screen Widget section
        item(key = "sec_appearance") {
            SettingsSectionCard(
                title = stringResource(R.string.settings_section_appearance),
                icon = Icons.Filled.Palette
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { onSelectThemeMode(mode) },
                            label = { Text(mode.labelVi) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("chip_theme_${mode.key}")
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                PermissionActionRow(
                    icon = Icons.Filled.Widgets,
                    title = stringResource(R.string.widget_add_title),
                    subtitle = stringResource(R.string.widget_add_desc),
                    isGranted = null,
                    onClick = {
                        val pinned = LunarClockWidgetProvider.requestPinWidget(context)
                        if (!pinned) {
                            Toast.makeText(
                                context,
                                context.getString(R.string.widget_pin_fallback),
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    },
                    testTag = "btn_add_home_widget"
                )
            }
        }

        // 5. System Permissions & Reliable Background Shortcuts
        item(key = "sec_permissions") {
            SettingsSectionCard(
                title = stringResource(R.string.settings_section_permissions),
                icon = Icons.Filled.Shield
            ) {
                PermissionActionRow(
                    icon = Icons.Filled.Alarm,
                    title = stringResource(R.string.perm_exact_alarm_title),
                    subtitle = stringResource(R.string.perm_exact_alarm_desc),
                    isGranted = permissionStatus.exactAlarmGranted,
                    onClick = { SystemPermissionsHelper.openExactAlarmSettings(context) },
                    testTag = "btn_perm_exact_alarm"
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                PermissionActionRow(
                    icon = Icons.Filled.BatteryChargingFull,
                    title = stringResource(R.string.perm_battery_title),
                    subtitle = stringResource(R.string.perm_battery_desc),
                    isGranted = permissionStatus.ignoringBatteryOptimizations,
                    onClick = { SystemPermissionsHelper.openBatteryOptimizationSettings(context) },
                    testTag = "btn_perm_battery"
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                PermissionActionRow(
                    icon = Icons.Filled.Notifications,
                    title = stringResource(R.string.perm_notification_title),
                    subtitle = stringResource(R.string.perm_notification_desc),
                    isGranted = permissionStatus.notificationsGranted,
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !permissionStatus.notificationsGranted
                        ) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            SystemPermissionsHelper.openNotificationSettings(context)
                        }
                    },
                    testTag = "btn_perm_notifications"
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                PermissionActionRow(
                    icon = Icons.Filled.RecordVoiceOver,
                    title = stringResource(R.string.perm_tts_title),
                    subtitle = stringResource(R.string.perm_tts_desc),
                    isGranted = null,
                    onClick = { SystemPermissionsHelper.openTtsSettings(context) },
                    testTag = "btn_perm_tts"
                )
            }
        }

        // 6. Recent 8 Logs
        item(key = "sec_logs") {
            val lunarColors = LocalLunarColors.current
            SettingsSectionCard(
                title = stringResource(R.string.settings_section_logs),
                icon = Icons.Filled.History,
                trailingAction = if (recentLogs.isNotEmpty()) {
                    {
                        TextButton(
                            onClick = onClearLogs,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("btn_clear_logs")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteSweep,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.logs_clear))
                        }
                    }
                } else null
            ) {
                if (recentLogs.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = stringResource(R.string.logs_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        recentLogs.forEach { entry ->
                            Surface(
                                color = lunarColors.cardElevated,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = entry.formattedTime,
                                            fontFamily = JetBrainsMonoFamily,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Surface(
                                            color = if (entry.success) {
                                                MaterialTheme.colorScheme.tertiaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.errorContainer
                                            },
                                            shape = RoundedCornerShape(999.dp)
                                        ) {
                                            Text(
                                                text = entry.triggerLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (entry.success) {
                                                    MaterialTheme.colorScheme.onTertiaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onErrorContainer
                                                },
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = entry.spokenText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 7. Author & Offline Attribution Footer
        item(key = "sec_author") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "${stringResource(R.string.app_name)} • ${stringResource(R.string.app_author)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.app_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }

        item(key = "settings_bottom_spacer") {
            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    // Quiet Hours TimePicker Dialog
    val activeTarget = quietPickerTarget
    if (activeTarget != null) {
        val initialHour = if (activeTarget == QuietPickerTarget.START) {
            settings.quietStartHour
        } else {
            settings.quietEndHour
        }
        val initialMinute = if (activeTarget == QuietPickerTarget.START) {
            settings.quietStartMinute
        } else {
            settings.quietEndMinute
        }
        val timePickerState = rememberTimePickerState(
            initialHour = initialHour,
            initialMinute = initialMinute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { quietPickerTarget = null },
            title = {
                Text(
                    text = if (activeTarget == QuietPickerTarget.START) {
                        "Giờ bắt đầu yên lặng"
                    } else {
                        "Giờ kết thúc yên lặng"
                    }
                )
            },
            text = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TimePicker(state = timePickerState)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (activeTarget == QuietPickerTarget.START) {
                            onSetQuietStart(timePickerState.hour, timePickerState.minute)
                        } else {
                            onSetQuietEnd(timePickerState.hour, timePickerState.minute)
                        }
                        quietPickerTarget = null
                    }
                ) {
                    Text("Lưu")
                }
            },
            dismissButton = {
                TextButton(onClick = { quietPickerTarget = null }) {
                    Text("Hủy")
                }
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    icon: ImageVector,
    trailingAction: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 680.dp),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                trailingAction?.invoke()
            }
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun TimeSlotPickerButton(
    label: String,
    timeText: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 58.dp),
        shape = RoundedCornerShape(14.dp),
        color = if (enabled) {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
        },
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = timeText,
                fontFamily = JetBrainsMonoFamily,
                style = MaterialTheme.typography.titleLarge,
                color = if (enabled) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
    }
}

@Composable
private fun PermissionActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isGranted: Boolean?,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (isGranted != null) {
                Surface(
                    color = if (isGranted) {
                        MaterialTheme.colorScheme.tertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.errorContainer
                    },
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (isGranted) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                            contentDescription = null,
                            tint = if (isGranted) {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.onErrorContainer
                            },
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (isGranted) {
                                stringResource(R.string.perm_status_granted)
                            } else {
                                stringResource(R.string.perm_status_needed)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isGranted) {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.onErrorContainer
                            }
                        )
                    }
                }
            } else {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.perm_status_open),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

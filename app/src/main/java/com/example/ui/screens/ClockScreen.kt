package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import android.widget.Toast
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AppSettings
import com.example.lunar.AuspiciousHourSlot
import com.example.lunar.VietnamClockSnapshot
import com.example.ui.CountdownState
import com.example.ui.components.LunarPhaseVisual
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalLunarColors
import com.example.widget.LunarClockWidgetProvider

@Composable
fun ClockScreen(
    snapshot: VietnamClockSnapshot,
    settings: AppSettings,
    countdown: CountdownState,
    isSpeaking: Boolean,
    onToggle24h: () -> Unit,
    onToggleAutoAnnounce: (Boolean) -> Unit,
    onSpeakNow: () -> Unit,
    onOpenDeskMode: () -> Unit,
    onToggleKeepScreenOn: () -> Unit,
    onCycleTheme: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier.fillMaxSize()
    ) {
        val isWide = maxWidth >= 760.dp
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item(key = "header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 960.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = stringResource(R.string.clock_timezone_badge),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    val context = LocalContext.current
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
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
                            modifier = Modifier.testTag("btn_pin_widget_clock")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Widgets,
                                contentDescription = stringResource(R.string.widget_add_title),
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                        IconButton(
                            onClick = onCycleTheme,
                            modifier = Modifier.testTag("btn_cycle_theme")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Brightness6,
                                contentDescription = stringResource(R.string.cd_toggle_theme),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            if (isWide) {
                item(key = "wide_top_row") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 960.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1.1f),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            HeroDigitalClockCard(
                                snapshot = snapshot,
                                is24Hour = settings.is24HourDisplay,
                                onToggle24h = onToggle24h
                            )
                            CountdownAndActionsCard(
                                settings = settings,
                                countdown = countdown,
                                isSpeaking = isSpeaking,
                                onToggleAutoAnnounce = onToggleAutoAnnounce,
                                onSpeakNow = onSpeakNow,
                                onOpenDeskMode = onOpenDeskMode,
                                onToggleKeepScreenOn = onToggleKeepScreenOn
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            LunarHourAndDateCard(snapshot = snapshot)
                            AuspiciousHoursCard(
                                auspiciousHours = snapshot.auspiciousHours,
                                currentChiIndex = snapshot.lunarHour.chiIndex
                            )
                        }
                    }
                }
            } else {
                item(key = "hero_clock") {
                    HeroDigitalClockCard(
                        snapshot = snapshot,
                        is24Hour = settings.is24HourDisplay,
                        onToggle24h = onToggle24h,
                        modifier = Modifier.widthIn(max = 600.dp)
                    )
                }

                item(key = "countdown_actions") {
                    CountdownAndActionsCard(
                        settings = settings,
                        countdown = countdown,
                        isSpeaking = isSpeaking,
                        onToggleAutoAnnounce = onToggleAutoAnnounce,
                        onSpeakNow = onSpeakNow,
                        onOpenDeskMode = onOpenDeskMode,
                        onToggleKeepScreenOn = onToggleKeepScreenOn,
                        modifier = Modifier.widthIn(max = 600.dp)
                    )
                }

                item(key = "lunar_detail") {
                    LunarHourAndDateCard(
                        snapshot = snapshot,
                        modifier = Modifier.widthIn(max = 600.dp)
                    )
                }

                item(key = "auspicious_hours") {
                    AuspiciousHoursCard(
                        auspiciousHours = snapshot.auspiciousHours,
                        currentChiIndex = snapshot.lunarHour.chiIndex,
                        modifier = Modifier.widthIn(max = 600.dp)
                    )
                }
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun HeroDigitalClockCard(
    snapshot: VietnamClockSnapshot,
    is24Hour: Boolean,
    onToggle24h: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lunarColors = LocalLunarColors.current
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_lunar_banner_1798381478546)
    } else {
        null
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("hero_clock_card"),
        shape = RoundedCornerShape(28.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 212.dp)
        ) {
            AsyncImage(
                model = R.drawable.img_lunar_banner_1798381478546,
                contentDescription = stringResource(R.string.cd_banner_art),
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )

            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                lunarColors.heroScrimTop,
                                lunarColors.heroScrimBottom
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = lunarColors.heroGoldAccent.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, lunarColors.heroGoldAccent.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Schedule,
                                contentDescription = null,
                                tint = lunarColors.heroGoldAccent,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Giờ ${snapshot.lunarHour.canChiName} • ${snapshot.lunarHour.khacLabel}",
                                style = MaterialTheme.typography.labelMedium,
                                color = lunarColors.heroGoldAccent
                            )
                        }
                    }

                    // Quick 24h / 12h toggle with >= 48dp touch target
                    Surface(
                        onClick = onToggle24h,
                        color = lunarColors.heroOnText.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, lunarColors.heroOnText.copy(alpha = 0.25f)),
                        modifier = Modifier.testTag("btn_toggle_24h")
                    ) {
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (is24Hour) {
                                    stringResource(R.string.clock_format_24h)
                                } else {
                                    stringResource(R.string.clock_format_12h)
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = lunarColors.heroOnText
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Main Large Digital Clock with seconds
                val hourText = if (is24Hour) {
                    "%02d".format(snapshot.hour24)
                } else {
                    "%02d".format(snapshot.hour12)
                }
                val minuteText = "%02d".format(snapshot.minute)
                val secondText = "%02d".format(snapshot.second)

                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "$hourText:$minuteText",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 62.sp,
                        lineHeight = 66.sp,
                        letterSpacing = (-2).sp,
                        color = lunarColors.heroOnText,
                        modifier = Modifier.testTag("digital_clock_time")
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column(
                        modifier = Modifier.padding(bottom = 8.dp),
                        horizontalAlignment = Alignment.Start
                    ) {
                        if (!is24Hour) {
                            Text(
                                text = snapshot.periodLabelVi.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = lunarColors.heroGoldAccent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = ":$secondText",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 26.sp,
                            color = lunarColors.heroGoldAccent
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = snapshot.solarDate.fullVietnameseString,
                    style = MaterialTheme.typography.titleMedium,
                    color = lunarColors.heroSubtleText,
                    modifier = Modifier.testTag("solar_date_full")
                )
            }
        }
    }
}

@Composable
private fun CountdownAndActionsCard(
    settings: AppSettings,
    countdown: CountdownState,
    isSpeaking: Boolean,
    onToggleAutoAnnounce: (Boolean) -> Unit,
    onSpeakNow: () -> Unit,
    onOpenDeskMode: () -> Unit,
    onToggleKeepScreenOn: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = countdown.progress,
        animationSpec = spring(),
        label = "countdown_progress"
    )

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Countdown header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            !settings.autoAnnounceEnabled -> stringResource(R.string.clock_countdown_paused)
                            countdown.isInQuietHours -> stringResource(R.string.clock_countdown_quiet)
                            else -> "${stringResource(R.string.clock_countdown_title)} (${settings.intervalOption.labelVi})"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Mốc ${countdown.nextMarkLabel}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Surface(
                    color = if (settings.autoAnnounceEnabled) {
                        MaterialTheme.colorScheme.tertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = countdown.remainingText,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = if (settings.autoAnnounceEnabled) {
                            MaterialTheme.colorScheme.onTertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("countdown_remaining")
                    )
                }
            }

            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = if (settings.autoAnnounceEnabled) {
                    MaterialTheme.colorScheme.tertiary
                } else {
                    MaterialTheme.colorScheme.outline
                },
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                strokeCap = StrokeCap.Round
            )

            // Primary action buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { onToggleAutoAnnounce(!settings.autoAnnounceEnabled) },
                    modifier = Modifier
                        .weight(1.25f)
                        .heightIn(min = 48.dp)
                        .testTag("btn_toggle_auto_announce"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (settings.autoAnnounceEnabled) {
                            MaterialTheme.colorScheme.tertiary
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = if (settings.autoAnnounceEnabled) {
                            Icons.Filled.NotificationsActive
                        } else {
                            Icons.Filled.NotificationsOff
                        },
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (settings.autoAnnounceEnabled) "Báo giờ: BẬT" else "Bật báo giờ",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                FilledTonalButton(
                    onClick = onSpeakNow,
                    enabled = !isSpeaking,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("btn_speak_now"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isSpeaking) {
                            stringResource(R.string.clock_speaking)
                        } else {
                            stringResource(R.string.clock_speak_now)
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Secondary Desk Mode & Keep Screen On toggles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenDeskMode,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("btn_desk_mode"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Fullscreen,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.clock_desk_mode),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (settings.keepScreenOn) {
                    FilledTonalButton(
                        onClick = onToggleKeepScreenOn,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("btn_keep_screen_on"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LightMode,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${stringResource(R.string.clock_keep_screen_on)}: Bật",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    OutlinedButton(
                        onClick = onToggleKeepScreenOn,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("btn_keep_screen_on"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LightMode,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.clock_keep_screen_on),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LunarHourAndDateCard(
    snapshot: VietnamClockSnapshot,
    modifier: Modifier = Modifier
) {
    val lunarColors = LocalLunarColors.current
    val lh = snapshot.lunarHour
    val lunar = snapshot.lunarDate

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("lunar_info_card"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top section: Moon phase + Lunar Hour + Hoàng Đạo/Hắc Đạo badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                LunarPhaseVisual(
                    lunarDay = lunar.day,
                    modifier = Modifier.size(64.dp),
                    description = stringResource(R.string.cd_moon_phase)
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.clock_lunar_hour_title),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Giờ ${lh.canChiName}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("lunar_hour_can_chi")
                    )
                    Text(
                        text = "${lh.timeRangeText} • Sao ${lh.starName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    color = if (lh.isHoangDao) lunarColors.hoangDaoContainer else lunarColors.hacDaoContainer,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = if (lh.isHoangDao) Icons.Filled.AutoAwesome else Icons.Filled.NightsStay,
                            contentDescription = null,
                            tint = if (lh.isHoangDao) lunarColors.hoangDaoAccent else lunarColors.onHacDaoContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (lh.isHoangDao) "Hoàng Đạo" else "Hắc Đạo",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (lh.isHoangDao) lunarColors.onHoangDaoContainer else lunarColors.onHacDaoContainer,
                            modifier = Modifier.testTag("lunar_hour_dao_label")
                        )
                    }
                }
            }

            // 8-segment Khắc indicator
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = lh.khacLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("lunar_hour_khac")
                    )
                    Text(
                        text = "Mỗi khắc 15 phút (2 giờ = 8 khắc)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (segment in 1..8) {
                        val active = segment <= lh.khac
                        val isCurrent = segment == lh.khac
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(if (isCurrent) 8.dp else 6.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    when {
                                        isCurrent -> MaterialTheme.colorScheme.primary
                                        active -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.72f)
                                        else -> MaterialTheme.colorScheme.surfaceVariant
                                    }
                                )
                        )
                    }
                }
            }

            // Lunar Date Banner
            Surface(
                color = lunarColors.cardElevated,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.clock_lunar_date_label),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${lunar.dayDisplay} tháng ${lunar.monthDisplay} năm ${lunar.year}",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.testTag("lunar_date_full")
                            )
                        }
                        if (lunar.isMung1 || lunar.isRam15 || lunar.isLeapMonth) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = when {
                                        lunar.isMung1 -> "Mùng 1"
                                        lunar.isRam15 -> "Rằm 15"
                                        else -> "Tháng nhuận"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    // Can Chi Năm - Tháng - Ngày
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CanChiPill(
                            label = stringResource(R.string.clock_can_chi_year),
                            value = snapshot.canChi.yearCanChi,
                            modifier = Modifier.weight(1f)
                        )
                        CanChiPill(
                            label = stringResource(R.string.clock_can_chi_month),
                            value = snapshot.canChi.monthCanChi,
                            modifier = Modifier.weight(1f)
                        )
                        CanChiPill(
                            label = stringResource(R.string.clock_can_chi_day),
                            value = snapshot.canChi.dayCanChi,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CanChiPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AuspiciousHoursCard(
    auspiciousHours: List<AuspiciousHourSlot>,
    currentChiIndex: Int?,
    modifier: Modifier = Modifier,
    title: String = stringResource(R.string.clock_six_auspicious_hours)
) {
    val lunarColors = LocalLunarColors.current

    Card(
        modifier = modifier.fillMaxWidth(),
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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(lunarColors.hoangDaoContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = lunarColors.hoangDaoAccent,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // 3 rows x 2 columns grid for the 6 Giờ Hoàng Đạo
            val rows = auspiciousHours.chunked(2)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rows.forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { slot ->
                            val isNow = currentChiIndex != null && slot.chiIndex == currentChiIndex
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                color = if (isNow) {
                                    lunarColors.hoangDaoContainer
                                } else {
                                    lunarColors.cardElevated
                                },
                                border = BorderStroke(
                                    width = if (isNow) 1.5.dp else 1.dp,
                                    color = if (isNow) {
                                        lunarColors.hoangDaoAccent
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    }
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Giờ ${slot.chiName}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isNow) {
                                                lunarColors.onHoangDaoContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                        Text(
                                            text = slot.timeRangeText,
                                            fontFamily = JetBrainsMonoFamily,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isNow) {
                                                lunarColors.hoangDaoAccent
                                            } else {
                                                MaterialTheme.colorScheme.primary
                                            }
                                        )
                                    }
                                    Text(
                                        text = "${slot.canChiName} • ${slot.starName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isNow) {
                                            lunarColors.onHoangDaoContainer.copy(alpha = 0.85f)
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

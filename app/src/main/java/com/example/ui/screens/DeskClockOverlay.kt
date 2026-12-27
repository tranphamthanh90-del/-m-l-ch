package com.example.ui.screens

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.R
import com.example.data.AppSettings
import com.example.lunar.VietnamClockSnapshot
import com.example.ui.CountdownState
import com.example.ui.components.LunarPhaseVisual
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalLunarColors

@Composable
fun DeskClockOverlay(
    snapshot: VietnamClockSnapshot,
    settings: AppSettings,
    countdown: CountdownState,
    isSpeaking: Boolean,
    onToggle24h: () -> Unit,
    onToggleKeepScreenOn: () -> Unit,
    onSpeakNow: () -> Unit,
    onExit: () -> Unit
) {
    val lunarColors = LocalLunarColors.current
    var controlsVisible by remember { mutableStateOf(true) }
    val view = LocalView.current

    BackHandler(onBack = onExit)

    // Hide system bars while in Desk Mode and restore them cleanly upon exit
    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())
        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(lunarColors.deskBackground)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                controlsVisible = !controlsVisible
            }
            .safeDrawingPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp)
            .testTag("desk_mode_overlay")
    ) {
        val isWide = maxWidth > maxHeight || maxWidth >= 600.dp
        val clockSizeSp = if (isWide) 96.sp else 72.sp
        val secondsSizeSp = if (isWide) 38.sp else 30.sp

        // Centered Desk Timepiece
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Lunar Hour Pill
            Surface(
                color = if (snapshot.lunarHour.isHoangDao) {
                    lunarColors.hoangDaoContainer
                } else {
                    lunarColors.hacDaoContainer
                },
                shape = RoundedCornerShape(999.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = if (snapshot.lunarHour.isHoangDao) {
                            lunarColors.hoangDaoAccent
                        } else {
                            lunarColors.onHacDaoContainer
                        },
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Giờ ${snapshot.lunarHour.canChiName} • ${snapshot.lunarHour.khacLabel} • ${snapshot.lunarHour.statusLabel}",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (snapshot.lunarHour.isHoangDao) {
                            lunarColors.onHoangDaoContainer
                        } else {
                            lunarColors.onHacDaoContainer
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Huge Tabular Digital Clock
            val hourText = if (settings.is24HourDisplay) {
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
                    fontSize = clockSizeSp,
                    lineHeight = clockSizeSp,
                    letterSpacing = (-2).sp,
                    color = lunarColors.deskPrimaryText
                )
                Spacer(modifier = Modifier.width(6.dp))
                Column(
                    horizontalAlignment = Alignment.Start,
                    modifier = Modifier.padding(bottom = if (isWide) 12.dp else 8.dp)
                ) {
                    if (!settings.is24HourDisplay) {
                        Text(
                            text = snapshot.periodLabelVi.uppercase(),
                            style = MaterialTheme.typography.labelMedium,
                            color = lunarColors.deskGoldAccent
                        )
                    }
                    Text(
                        text = ":$secondText",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = secondsSizeSp,
                        color = lunarColors.deskGoldAccent
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Solar Date
            Text(
                text = snapshot.solarDate.fullVietnameseString,
                style = MaterialTheme.typography.titleMedium,
                color = lunarColors.deskPrimaryText.copy(alpha = 0.88f),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Lunar Date with Phase
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                LunarPhaseVisual(
                    lunarDay = snapshot.lunarDate.day,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Âm lịch: ${snapshot.lunarDate.dayDisplay} tháng ${snapshot.lunarDate.monthDisplay} • Năm ${snapshot.canChi.yearCanChi}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = lunarColors.deskGoldAccent,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Next mark countdown
            Text(
                text = if (settings.autoAnnounceEnabled) {
                    if (countdown.isInQuietHours) {
                        "Yên lặng ban đêm (${settings.quietStartFormatted}–${settings.quietEndFormatted})"
                    } else {
                        "Mốc báo tiếp theo ${countdown.nextMarkLabel} • Còn ${countdown.remainingText}"
                    }
                } else {
                    "Báo giờ tự động đang tắt • Mốc kế ${countdown.nextMarkLabel}"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = lunarColors.deskSubtleText
            )
        }

        // Floating Bottom Controls (toggleable by tapping anywhere)
        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalButton(
                        onClick = onToggle24h,
                        modifier = Modifier.testTag("desk_btn_24h")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Schedule,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (settings.is24HourDisplay) "24h" else "12h")
                    }

                    FilledTonalButton(
                        onClick = onSpeakNow,
                        enabled = !isSpeaking,
                        modifier = Modifier.testTag("desk_btn_speak")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            if (isSpeaking) stringResource(R.string.clock_speaking)
                            else stringResource(R.string.clock_speak_now)
                        )
                    }

                    FilledTonalButton(
                        onClick = onToggleKeepScreenOn,
                        modifier = Modifier.testTag("desk_btn_keep_on")
                    ) {
                        Icon(
                            imageVector = if (settings.keepScreenOn) Icons.Filled.LightMode else Icons.Outlined.LightMode,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (settings.keepScreenOn) "Sáng" else "Tự tắt")
                    }

                    FilledTonalButton(
                        onClick = onExit,
                        modifier = Modifier.testTag("desk_btn_exit")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.clock_exit_desk_mode),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.clock_desk_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = lunarColors.deskSubtleText
                )
            }
        }
    }
}

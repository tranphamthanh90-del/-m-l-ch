package com.example.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.lunar.CalendarDayCell
import com.example.lunar.DayDetailInfo
import com.example.lunar.SolarDate
import com.example.ui.CalendarUiState
import com.example.ui.components.LunarPhaseVisual
import com.example.ui.theme.LocalLunarColors
import java.util.Calendar

private val WEEKDAY_HEADERS = listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN")

@Composable
fun CalendarScreen(
    calendarState: CalendarUiState,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onJumpToday: () -> Unit,
    onSelectDay: (SolarDate) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 760.dp

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item(key = "calendar_top_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 960.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.calendar_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Tháng ${calendarState.displayedMonth} năm ${calendarState.displayedYear}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    FilledTonalButton(
                        onClick = onJumpToday,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("btn_calendar_today"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Today,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(text = stringResource(R.string.calendar_today))
                    }
                }
            }

            if (isWide) {
                item(key = "calendar_wide_pane") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 960.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        MonthGridCard(
                            calendarState = calendarState,
                            onPrevMonth = onPrevMonth,
                            onNextMonth = onNextMonth,
                            onSelectDay = onSelectDay,
                            modifier = Modifier.weight(1.15f)
                        )
                        SelectedDayDetailSection(
                            detail = calendarState.selectedDayDetail,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                item(key = "calendar_grid") {
                    MonthGridCard(
                        calendarState = calendarState,
                        onPrevMonth = onPrevMonth,
                        onNextMonth = onNextMonth,
                        onSelectDay = onSelectDay,
                        modifier = Modifier.widthIn(max = 600.dp)
                    )
                }

                item(key = "calendar_selected_detail") {
                    SelectedDayDetailSection(
                        detail = calendarState.selectedDayDetail,
                        modifier = Modifier.widthIn(max = 600.dp)
                    )
                }
            }

            item(key = "calendar_bottom_space") {
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun MonthGridCard(
    calendarState: CalendarUiState,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDay: (SolarDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val lunarColors = LocalLunarColors.current
    val selected = calendarState.selectedDayDetail.solarDate

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Month switcher bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onPrevMonth,
                    modifier = Modifier.testTag("btn_prev_month")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = stringResource(R.string.calendar_prev_month)
                    )
                }

                Text(
                    text = "Tháng ${calendarState.displayedMonth}, ${calendarState.displayedYear}",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("calendar_month_label")
                )

                IconButton(
                    onClick = onNextMonth,
                    modifier = Modifier.testTag("btn_next_month")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = stringResource(R.string.calendar_next_month)
                    )
                }
            }

            // Weekday labels
            Row(modifier = Modifier.fillMaxWidth()) {
                WEEKDAY_HEADERS.forEachIndexed { idx, label ->
                    Text(
                        text = label,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (idx == 6) {
                            lunarColors.sundayAccent
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }

            // 6x7 day cells
            val weeks = calendarState.cells.chunked(7)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                weeks.forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        week.forEach { cell ->
                            val isSelected = cell.solarDate.day == selected.day &&
                                cell.solarDate.month == selected.month &&
                                cell.solarDate.year == selected.year

                            CalendarCellItem(
                                cell = cell,
                                isSelected = isSelected,
                                onClick = { onSelectDay(cell.solarDate) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Legend
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendChip(
                    color = lunarColors.mung1Highlight,
                    label = stringResource(R.string.calendar_legend_mung1)
                )
                LegendChip(
                    color = lunarColors.ram15Highlight,
                    label = stringResource(R.string.calendar_legend_ram)
                )
                LegendChip(
                    color = MaterialTheme.colorScheme.tertiary,
                    label = stringResource(R.string.calendar_legend_today)
                )
            }
        }
    }
}

@Composable
private fun CalendarCellItem(
    cell: CalendarDayCell,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lunarColors = LocalLunarColors.current
    val isSunday = cell.solarDate.dayOfWeek == Calendar.SUNDAY
    val alpha = if (cell.isCurrentMonth) 1f else 0.36f

    val containerColor = when {
        isSelected -> MaterialTheme.colorScheme.primary
        cell.isToday -> MaterialTheme.colorScheme.tertiaryContainer
        cell.lunarDate.isMung1 && cell.isCurrentMonth -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        cell.lunarDate.isRam15 && cell.isCurrentMonth -> lunarColors.hoangDaoContainer.copy(alpha = 0.6f)
        else -> Color.Transparent
    }

    val solarTextColor = when {
        isSelected -> MaterialTheme.colorScheme.onPrimary
        cell.isToday -> MaterialTheme.colorScheme.onTertiaryContainer
        isSunday -> lunarColors.sundayAccent.copy(alpha = alpha)
        else -> MaterialTheme.colorScheme.onSurface.copy(alpha = alpha)
    }

    val lunarTextColor = when {
        isSelected -> MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
        cell.lunarDate.isMung1 -> lunarColors.mung1Highlight.copy(alpha = alpha)
        cell.lunarDate.isRam15 -> lunarColors.ram15Highlight.copy(alpha = alpha)
        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = alpha)
    }

    Surface(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 54.dp)
            .testTag("cal_cell_${cell.solarDate.year}_${cell.solarDate.month}_${cell.solarDate.day}"),
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = if (cell.isToday && !isSelected) {
            BorderStroke(1.5.dp, MaterialTheme.colorScheme.tertiary)
        } else null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 5.dp, horizontal = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "${cell.solarDate.day}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (isSelected || cell.isToday) FontWeight.Bold else FontWeight.SemiBold,
                color = solarTextColor
            )
            Text(
                text = cell.lunarDate.numericShort,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (cell.lunarDate.isMung1 || cell.lunarDate.isRam15) {
                    FontWeight.Bold
                } else {
                    FontWeight.Normal
                },
                color = lunarTextColor,
                maxLines = 1
            )
            if (cell.lunarDate.isMung1 || cell.lunarDate.isRam15) {
                Spacer(modifier = Modifier.height(2.dp))
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isSelected -> MaterialTheme.colorScheme.onPrimary
                                cell.lunarDate.isMung1 -> lunarColors.mung1Highlight
                                else -> lunarColors.ram15Highlight
                            }
                        )
                )
            }
        }
    }
}

@Composable
private fun LegendChip(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SelectedDayDetailSection(
    detail: DayDetailInfo,
    modifier: Modifier = Modifier
) {
    val lunarColors = LocalLunarColors.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("selected_day_detail_card"),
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
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    LunarPhaseVisual(
                        lunarDay = detail.lunarDate.day,
                        modifier = Modifier.size(56.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = detail.solarDate.fullVietnameseString,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Âm lịch: ${detail.lunarDate.dayDisplay} tháng ${detail.lunarDate.monthDisplay} năm ${detail.lunarDate.year}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (detail.lunarDate.isMung1 || detail.lunarDate.isRam15) {
                        Surface(
                            color = if (detail.lunarDate.isMung1) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                lunarColors.hoangDaoContainer
                            },
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = if (detail.lunarDate.isMung1) {
                                    stringResource(R.string.calendar_mung_1)
                                } else {
                                    stringResource(R.string.calendar_ram_15)
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (detail.lunarDate.isMung1) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    lunarColors.onHoangDaoContainer
                                },
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CanChiPill(
                        label = stringResource(R.string.clock_can_chi_year),
                        value = detail.canChi.yearCanChi,
                        modifier = Modifier.weight(1f)
                    )
                    CanChiPill(
                        label = stringResource(R.string.clock_can_chi_month),
                        value = detail.canChi.monthCanChi,
                        modifier = Modifier.weight(1f)
                    )
                    CanChiPill(
                        label = stringResource(R.string.clock_can_chi_day),
                        value = detail.canChi.dayCanChi,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        AuspiciousHoursCard(
            auspiciousHours = detail.auspiciousHours,
            currentChiIndex = null,
            title = "6 Giờ Hoàng Đạo ngày ${detail.solarDate.shortDateString}"
        )
    }
}

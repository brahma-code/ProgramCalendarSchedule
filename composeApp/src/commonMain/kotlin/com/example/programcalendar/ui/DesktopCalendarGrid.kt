package com.example.programcalendar.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.NavigateBefore
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.programcalendar.model.CalendarEntry
import com.example.programcalendar.model.YearMonthKey
import com.example.programcalendar.theme.AutumnPalette
import kotlinx.datetime.LocalDate

private val weekdayHeaders = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")

/**
 * Full-screen Desktop/Web Calendar grid displaying ONE month at a time
 * with Previous and Next navigation arrows. Past days before today are disabled.
 */
@Composable
fun DesktopCalendarGrid(
    monthKey: YearMonthKey,
    today: LocalDate,
    entriesByDate: Map<LocalDate, List<CalendarEntry>>,
    onDayClick: (LocalDate) -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    canNavigatePrevious: Boolean,
    canNavigateNext: Boolean = true,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AutumnPalette.CreamBackground)
            .padding(10.dp)
    ) {
        MonthGridCard(
            monthKey = monthKey,
            today = today,
            entriesByDate = entriesByDate,
            onDayClick = onDayClick,
            onPreviousMonth = onPreviousMonth,
            onNextMonth = onNextMonth,
            canNavigatePrevious = canNavigatePrevious,
            canNavigateNext = canNavigateNext,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun MonthGridCard(
    monthKey: YearMonthKey,
    today: LocalDate,
    entriesByDate: Map<LocalDate, List<CalendarEntry>>,
    onDayClick: (LocalDate) -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    canNavigatePrevious: Boolean,
    canNavigateNext: Boolean,
    modifier: Modifier = Modifier
) {
    val firstDay = monthKey.firstDate()
    val startOffset = (firstDay.dayOfWeek.ordinal + 1) % 7
    val totalDays = monthKey.daysInMonth()
    val totalCells = startOffset + totalDays
    val rowCount = (totalCells + 6) / 7

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = AutumnPalette.IvorySurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, AutumnPalette.OutlineWarm)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Month header bar with Navigation Arrows
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AutumnPalette.DeepEspresso)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onPreviousMonth,
                    enabled = canNavigatePrevious
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.NavigateBefore,
                        contentDescription = "Previous Month",
                        tint = if (canNavigatePrevious) Color.White else Color.White.copy(alpha = 0.35f)
                    )
                }

                Text(
                    text = "${monthKey.monthName()} ${monthKey.year}",
                    style = MaterialTheme.typography.titleLarge.copy(
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                )

                IconButton(
                    onClick = onNextMonth,
                    enabled = canNavigateNext
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.NavigateNext,
                        contentDescription = "Next Month",
                        tint = if (canNavigateNext) Color.White else Color.White.copy(alpha = 0.35f)
                    )
                }
            }

            // Weekday header row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AutumnPalette.SoftSandTint)
                    .padding(vertical = 6.dp)
            ) {
                weekdayHeaders.forEachIndexed { idx, label ->
                    val isWeekend = idx == 0 || idx == 6
                    Text(
                        text = label,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = if (isWeekend) AutumnPalette.WarmCinnamon else AutumnPalette.DeepEspresso,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }

            // Calendar day rows
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                for (week in 0 until rowCount) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        for (col in 0 until 7) {
                            val cellIndex = week * 7 + col
                            val dayNumber = cellIndex - startOffset + 1
                            if (dayNumber in 1..totalDays) {
                                val date = LocalDate(monthKey.year, monthKey.monthNumber, dayNumber)
                                val dayEntries = entriesByDate[date].orEmpty()
                                val isToday = date == today
                                val isPastDay = date < today
                                val isWeekend = col == 0 || col == 6
                                DesktopDayCell(
                                    date = date,
                                    isToday = isToday,
                                    isPastDay = isPastDay,
                                    isWeekend = isWeekend,
                                    entries = dayEntries,
                                    onClick = { onDayClick(date) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .background(AutumnPalette.CreamBackground.copy(alpha = 0.55f))
                                        .border(0.5.dp, AutumnPalette.OutlineWarm.copy(alpha = 0.4f))
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DesktopDayCell(
    date: LocalDate,
    isToday: Boolean,
    isPastDay: Boolean,
    isWeekend: Boolean,
    entries: List<CalendarEntry>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }

    val bgColor = when {
        isPastDay -> AutumnPalette.CreamBackground.copy(alpha = 0.55f)
        isToday -> AutumnPalette.TodayHighlight
        isWeekend -> AutumnPalette.WeekendTint
        else -> AutumnPalette.IvorySurface
    }
    val borderColor = when {
        isPastDay -> AutumnPalette.OutlineWarm.copy(alpha = 0.3f)
        isToday -> AutumnPalette.AutumnOrange
        else -> AutumnPalette.OutlineWarm.copy(alpha = 0.45f)
    }
    val borderWidth: Dp = if (isToday) 1.5.dp else 0.5.dp

    Column(
        modifier = modifier
            .background(bgColor)
            .border(borderWidth, borderColor)
            .pointerHoverIcon(if (!isPastDay) PointerIcon.Hand else PointerIcon.Default)
            .clickable(
                interactionSource = interactionSource,
                indication = if (!isPastDay) ripple() else null,
                enabled = !isPastDay,
                onClick = onClick
            )
            .padding(horizontal = 4.dp, vertical = 3.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(if (isToday) AutumnPalette.AutumnOrange else Color.Transparent),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = date.dayOfMonth.toString(),
                    fontSize = 11.5.sp,
                    lineHeight = 12.sp,
                    textAlign = TextAlign.Center,
                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.SemiBold,
                    color = when {
                        isToday -> Color.White
                        isPastDay -> AutumnPalette.TextSecondary.copy(alpha = 0.45f)
                        else -> AutumnPalette.TextPrimary
                    }
                )
            }
            if (entries.isNotEmpty()) {
                Text(
                    text = "${entries.size}",
                    fontSize = 9.sp,
                    color = if (isPastDay) AutumnPalette.TextSecondary.copy(alpha = 0.45f) else AutumnPalette.TextSecondary,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        val maxVisible = 3
        entries.take(maxVisible).forEach { entry ->
            EntryPill(
                entry = entry,
                modifier = if (isPastDay) Modifier.alpha(0.55f) else Modifier
            )
        }
        if (entries.size > maxVisible) {
            Text(
                text = "+${entries.size - maxVisible} more",
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isPastDay) AutumnPalette.WarmCinnamon.copy(alpha = 0.5f) else AutumnPalette.WarmCinnamon,
                modifier = Modifier.padding(start = 2.dp)
            )
        }
    }
}

@Composable
fun EntryPill(
    entry: CalendarEntry,
    modifier: Modifier = Modifier
) {
    val pType = entry.programType
    val bgColor = if (entry.isAutoEntry) pType.autoEntryColor else pType.primaryColor
    val textColor = if (entry.isAutoEntry) pType.autoEntryTextColor else pType.onPrimaryColor

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(bgColor)
            .padding(horizontal = 4.dp, vertical = 1.5.dp)
    ) {
        Text(
            text = entry.title,
            color = textColor,
            fontSize = 9.5.sp,
            lineHeight = 11.sp,
            fontWeight = if (entry.isAutoEntry) FontWeight.Medium else FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

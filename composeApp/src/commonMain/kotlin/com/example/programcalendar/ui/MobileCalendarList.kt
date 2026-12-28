package com.example.programcalendar.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.NavigateBefore
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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

/**
 * Mobile Calendar view:
 * Displays single month dates with Previous and Next navigation controls.
 * Past days before today are disabled.
 */
@Composable
fun MobileCalendarList(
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
    val dates = remember(monthKey) {
        (1..monthKey.daysInMonth()).map { day ->
            LocalDate(monthKey.year, monthKey.monthNumber, day)
        }
    }
    val listState = rememberLazyListState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AutumnPalette.CreamBackground)
    ) {
        // Navigation header bar for Mobile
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
                style = MaterialTheme.typography.titleMedium.copy(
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

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val rowHeight: Dp = (maxHeight / 14f).coerceAtLeast(48.dp)

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize()
            ) {
                items(dates, key = { it.toString() }) { date ->
                    val dayEntries = entriesByDate[date].orEmpty()
                    val isToday = date == today
                    val isPastDay = date < today
                    val isWeekend = date.dayOfWeek.ordinal >= 5
                    val isFirstOfMonth = date.dayOfMonth == 1

                    MobileDayRow(
                        date = date,
                        isToday = isToday,
                        isPastDay = isPastDay,
                        isWeekend = isWeekend,
                        isFirstOfMonth = isFirstOfMonth,
                        entries = dayEntries,
                        rowHeight = rowHeight,
                        onClick = { onDayClick(date) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MobileDayRow(
    date: LocalDate,
    isToday: Boolean,
    isPastDay: Boolean,
    isWeekend: Boolean,
    isFirstOfMonth: Boolean,
    entries: List<CalendarEntry>,
    rowHeight: Dp,
    onClick: () -> Unit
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
        else -> AutumnPalette.OutlineWarm.copy(alpha = 0.55f)
    }
    val borderWidth = if (isToday) 1.5.dp else 0.5.dp

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(rowHeight)
            .background(bgColor)
            .border(borderWidth, borderColor)
            .pointerHoverIcon(if (!isPastDay) PointerIcon.Hand else PointerIcon.Default)
            .clickable(
                interactionSource = interactionSource,
                indication = if (!isPastDay) ripple() else null,
                enabled = !isPastDay,
                onClick = onClick
            )
            .padding(horizontal = 10.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left date badge column
        Row(
            modifier = Modifier.width(86.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            isToday -> AutumnPalette.AutumnOrange
                            isFirstOfMonth -> AutumnPalette.DeepEspresso.copy(alpha = if (isPastDay) 0.4f else 1f)
                            else -> AutumnPalette.SoftSandTint.copy(alpha = if (isPastDay) 0.4f else 1f)
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = date.dayOfMonth.toString(),
                    fontSize = 12.sp,
                    lineHeight = 13.sp,
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Bold,
                    color = when {
                        isToday || isFirstOfMonth -> Color.White.copy(alpha = if (isPastDay && !isToday) 0.5f else 1f)
                        isPastDay -> AutumnPalette.DeepEspresso.copy(alpha = 0.45f)
                        else -> AutumnPalette.DeepEspresso
                    }
                )
            }
            Column {
                Text(
                    text = shortWeekday(date.dayOfWeek.ordinal),
                    fontSize = 11.sp,
                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.SemiBold,
                    color = when {
                        isPastDay -> AutumnPalette.TextSecondary.copy(alpha = 0.45f)
                        isWeekend -> AutumnPalette.WarmCinnamon
                        else -> AutumnPalette.TextPrimary
                    },
                    lineHeight = 12.sp
                )
                Text(
                    text = shortMonth(date.monthNumber),
                    fontSize = 9.5.sp,
                    color = AutumnPalette.TextSecondary.copy(alpha = if (isPastDay) 0.45f else 1f),
                    lineHeight = 11.sp
                )
            }
        }

        // Entry badges area
        if (entries.isEmpty()) {
            Spacer(modifier = Modifier.weight(1f))
            if (!isPastDay) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add entry",
                    tint = AutumnPalette.OutlineWarm,
                    modifier = Modifier.size(16.dp)
                )
            }
        } else {
            FlowRow(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                maxLines = 2
            ) {
                entries.take(4).forEach { entry ->
                    val pType = entry.programType
                    val pillBg = if (entry.isAutoEntry) pType.autoEntryColor else pType.primaryColor
                    val pillFg = if (entry.isAutoEntry) pType.autoEntryTextColor else pType.onPrimaryColor
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(if (isPastDay) pillBg.copy(alpha = 0.5f) else pillBg)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = entry.title,
                            color = if (isPastDay) pillFg.copy(alpha = 0.6f) else pillFg,
                            fontSize = 10.sp,
                            fontWeight = if (entry.isAutoEntry) FontWeight.Medium else FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (entries.size > 4) {
                    Text(
                        text = "+${entries.size - 4}",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isPastDay) AutumnPalette.WarmCinnamon.copy(alpha = 0.5f) else AutumnPalette.WarmCinnamon,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                }
            }
        }
    }
}

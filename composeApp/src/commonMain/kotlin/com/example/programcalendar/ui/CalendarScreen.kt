package com.example.programcalendar.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.programcalendar.model.CalendarEntry
import com.example.programcalendar.model.ProgramScheduleData
import com.example.programcalendar.model.ProgramType
import com.example.programcalendar.model.YearMonthKey
import com.example.programcalendar.theme.AutumnPalette
import kotlinx.datetime.LocalDate

private val MOBILE_BREAKPOINT = 600.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    today: LocalDate,
    scheduleData: ProgramScheduleData,
    onAddEntry: (date: LocalDate, title: String, type: ProgramType) -> Unit,
    onDeleteEntry: (entryId: String) -> Unit,
    onOpenSettings: () -> Unit
) {
    var selectedDateForDialog by remember { mutableStateOf<LocalDate?>(null) }

    // Start stack at current month
    val initialMonth = remember(today.year, today.monthNumber) {
        YearMonthKey(today.year, today.monthNumber)
    }

    var availableMonths by remember(initialMonth) {
        val m1 = initialMonth
        val m2 = m1.nextMonth()
        val m3 = m2.nextMonth()
        mutableStateOf(listOf(m1, m2, m3))
    }

    var selectedMonthIndex by remember { mutableStateOf(0) }

    val currentMonthKey = availableMonths[selectedMonthIndex.coerceIn(0, availableMonths.lastIndex)]
    val canNavigatePrevious = selectedMonthIndex > 0

    val onPreviousMonth: () -> Unit = {
        if (selectedMonthIndex > 0) {
            selectedMonthIndex--
        }
    }

    val onNextMonth: () -> Unit = {
        if (selectedMonthIndex + 1 < availableMonths.size) {
            selectedMonthIndex++
        } else {
            val next = availableMonths.last().nextMonth()
            availableMonths = availableMonths + next
            selectedMonthIndex++
        }
    }

    val entriesByDate: Map<LocalDate, List<CalendarEntry>> = remember(scheduleData.entries) {
        scheduleData.entries
            .groupBy { it.date }
            .mapValues { (_, list) ->
                // Primary program entries first, then auto-entries ordered closest first
                list.sortedWith(
                    compareBy<CalendarEntry> { it.isAutoEntry }
                        .thenBy { it.daysBefore ?: 0 }
                        .thenBy { it.title }
                )
            }
    }

    val monthSubtitle = "${currentMonthKey.monthName()} ${currentMonthKey.year}"

    Scaffold(
        containerColor = AutumnPalette.CreamBackground,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Program Schedule",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = Color.White
                        )
                        Text(
                            text = monthSubtitle,
                            fontSize = 11.5.sp,
                            color = AutumnPalette.SoftSand
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Open Settings",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = AutumnPalette.DeepEspresso
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Responsive switch: mobile (< 600dp) = list view, desktop (>= 600dp) = full-screen grid
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                if (maxWidth < MOBILE_BREAKPOINT) {
                    MobileCalendarList(
                        monthKey = currentMonthKey,
                        today = today,
                        entriesByDate = entriesByDate,
                        onDayClick = { date -> if (date >= today) selectedDateForDialog = date },
                        onPreviousMonth = onPreviousMonth,
                        onNextMonth = onNextMonth,
                        canNavigatePrevious = canNavigatePrevious
                    )
                } else {
                    DesktopCalendarGrid(
                        monthKey = currentMonthKey,
                        today = today,
                        entriesByDate = entriesByDate,
                        onDayClick = { date -> if (date >= today) selectedDateForDialog = date },
                        onPreviousMonth = onPreviousMonth,
                        onNextMonth = onNextMonth,
                        canNavigatePrevious = canNavigatePrevious
                    )
                }
            }
        }
    }

    selectedDateForDialog?.let { clickedDate ->
        AddEntryDialog(
            selectedDate = clickedDate,
            existingEntries = entriesByDate[clickedDate].orEmpty(),
            programConfigs = scheduleData.programConfigs,
            onDismiss = { selectedDateForDialog = null },
            onAddEntry = { title, type ->
                onAddEntry(clickedDate, title, type)
                selectedDateForDialog = null
            },
            onDeleteEntry = onDeleteEntry
        )
    }
}

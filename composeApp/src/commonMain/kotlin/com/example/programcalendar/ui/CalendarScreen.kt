package com.example.programcalendar.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.programcalendar.model.CalendarEntry
import com.example.programcalendar.model.ProgramScheduleData
import com.example.programcalendar.model.ProgramType
import com.example.programcalendar.model.SyncStatus
import com.example.programcalendar.model.YearMonthKey
import com.example.programcalendar.theme.AutumnPalette
import kotlinx.datetime.LocalDate

private val MOBILE_BREAKPOINT = 600.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    today: LocalDate,
    scheduleData: ProgramScheduleData,
    syncStatus: SyncStatus,
    onAddEntry: (date: LocalDate, endDate: LocalDate, title: String, type: ProgramType) -> Unit,
    onDeleteEntry: (entryId: String) -> Unit,
    onOpenSettings: () -> Unit
) {
    var selectedDateForDialog by remember { mutableStateOf<LocalDate?>(null) }
    var showErrorDetails by remember { mutableStateOf<String?>(null) }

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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Program Schedule",
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = Color.White
                            )
                            SyncStatusBadge(
                                syncStatus = syncStatus,
                                onClick = {
                                    if (syncStatus is SyncStatus.Error) {
                                        showErrorDetails = syncStatus.message
                                    }
                                }
                            )
                        }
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
            onAddEntry = { title, type, endDate ->
                onAddEntry(clickedDate, endDate, title, type)
                selectedDateForDialog = null
            },
            onDeleteEntry = onDeleteEntry
        )
    }

    if (showErrorDetails != null) {
        AlertDialog(
            onDismissRequest = { showErrorDetails = null },
            title = { Text("Cloud Sync Error Details", fontWeight = FontWeight.Bold, color = AutumnPalette.DeepEspresso) },
            text = { Text(showErrorDetails.orEmpty(), color = AutumnPalette.TextPrimary) },
            confirmButton = {
                TextButton(onClick = { showErrorDetails = null }) {
                    Text("OK", color = AutumnPalette.WarmCinnamon, fontWeight = FontWeight.Bold)
                }
            },
            containerColor = AutumnPalette.IvorySurface,
            shape = RoundedCornerShape(14.dp)
        )
    }
}

@Composable
fun SyncStatusBadge(
    syncStatus: SyncStatus,
    onClick: (() -> Unit)? = null
) {
    val (text, color) = when (syncStatus) {
        is SyncStatus.Synced -> "Synced" to Color(0xFF81C784)
        is SyncStatus.Syncing -> "Syncing..." to Color(0xFFFFD54F)
        is SyncStatus.Error -> "Sync Error" to Color(0xFFE57373)
        is SyncStatus.LocalOnly -> "Local Only" to Color(0xFFB0BEC5)
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black.copy(alpha = 0.25f))
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            )
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.5.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = text,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White
        )
    }
}


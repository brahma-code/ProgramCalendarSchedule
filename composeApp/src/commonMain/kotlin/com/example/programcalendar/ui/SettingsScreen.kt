package com.example.programcalendar.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.programcalendar.model.ProgramType
import com.example.programcalendar.model.SyncStatus
import com.example.programcalendar.theme.AutumnPalette
import kotlinx.coroutines.launch

private val twoWeeksBeforeDays = listOf(21, 20, 19, 18, 17, 16, 15)
private val weekBeforeDays = listOf(14, 13, 12, 11, 10, 9, 8)
private val programWeekDays = listOf(7, 6, 5, 4, 3, 2, 1)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    programConfigs: Map<String, List<Int>>,
    syncStatus: SyncStatus,
    onSaveConfigs: (Map<String, List<Int>>) -> Unit,
    onBack: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var draftConfigs by remember(programConfigs) {
        mutableStateOf(programConfigs)
    }

    val isDirty = remember(draftConfigs, programConfigs) {
        draftConfigs != programConfigs
    }

    Scaffold(
        containerColor = AutumnPalette.CreamBackground,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Program Settings",
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = Color.White
                            )
                            SyncStatusBadge(syncStatus = syncStatus)
                        }
                        Text(
                            text = "Tap day circles to toggle auto-entries (up to 3 weeks prior)",
                            fontSize = 11.5.sp,
                            color = AutumnPalette.SoftSand
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Calendar",
                            tint = Color.White
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            draftConfigs = ProgramType.entries.associate {
                                it.displayName to it.defaultDaysBefore
                            }
                            scope.launch {
                                snackbarHostState.showSnackbar("Program formats reset to defaults")
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.RestartAlt,
                            contentDescription = "Reset defaults",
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
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ProgramType.entries.forEach { programType ->
                val selectedDays = draftConfigs[programType.displayName]
                    ?: programType.defaultDaysBefore

                ProgramConfigCard(
                    programType = programType,
                    selectedDays = selectedDays,
                    onToggleDay = { dayOffset ->
                        val existing = draftConfigs[programType.displayName] ?: programType.defaultDaysBefore
                        val updatedSet = if (existing.contains(dayOffset)) {
                            existing - dayOffset
                        } else {
                            (existing + dayOffset).distinct().sortedDescending()
                        }
                        draftConfigs = draftConfigs.toMutableMap().apply {
                            put(programType.displayName, updatedSet)
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Prominent Save Button at the bottom
            Button(
                onClick = {
                    onSaveConfigs(draftConfigs)
                    scope.launch {
                        snackbarHostState.showSnackbar("Settings saved & synced to cloud")
                    }
                },
                enabled = isDirty,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AutumnPalette.DeepEspresso,
                    contentColor = Color.White,
                    disabledContainerColor = AutumnPalette.OutlineWarm.copy(alpha = 0.4f),
                    disabledContentColor = AutumnPalette.TextSecondary
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = if (isDirty) "Save Settings" else "Saved",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun ProgramConfigCard(
    programType: ProgramType,
    selectedDays: List<Int>,
    onToggleDay: (Int) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = AutumnPalette.IvorySurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
        border = BorderStroke(1.dp, programType.primaryColor.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Program title & color preview row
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
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(programType.primaryColor)
                    )
                    Text(
                        text = programType.displayName,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = AutumnPalette.DeepEspresso
                        )
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(programType.autoEntryColor)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "${selectedDays.size} auto-entries",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = programType.autoEntryTextColor
                    )
                }
            }

            // Line 1: Two weeks before (Day-21 .. Day-15)
            WeekCircleRow(
                label = "Two weeks before:",
                days = twoWeeksBeforeDays,
                selectedDays = selectedDays,
                programType = programType,
                onToggleDay = onToggleDay
            )

            // Line 2: A week before (Day-14 .. Day-8)
            WeekCircleRow(
                label = "A week before:",
                days = weekBeforeDays,
                selectedDays = selectedDays,
                programType = programType,
                onToggleDay = onToggleDay
            )

            // Line 3: Program Week (Day-7 .. Day-1)
            WeekCircleRow(
                label = "Program Week:",
                days = programWeekDays,
                selectedDays = selectedDays,
                programType = programType,
                onToggleDay = onToggleDay
            )
        }
    }
}

@Composable
private fun WeekCircleRow(
    label: String,
    days: List<Int>,
    selectedDays: List<Int>,
    programType: ProgramType,
    onToggleDay: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                color = AutumnPalette.TextSecondary,
                fontWeight = FontWeight.SemiBold
            )
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            days.forEach { dayNumber ->
                val isSelected = selectedDays.contains(dayNumber)
                DaySelectorCircle(
                    label = "Day-$dayNumber",
                    isSelected = isSelected,
                    selectedColor = programType.primaryColor,
                    selectedTextColor = programType.onPrimaryColor,
                    onClick = { onToggleDay(dayNumber) }
                )
            }
        }
    }
}

@Composable
private fun DaySelectorCircle(
    label: String,
    isSelected: Boolean,
    selectedColor: Color,
    selectedTextColor: Color,
    onClick: () -> Unit
) {
    val bgColor = if (isSelected) selectedColor else AutumnPalette.CreamBackground
    val fgColor = if (isSelected) selectedTextColor else AutumnPalette.TextSecondary
    val borderColor = if (isSelected) selectedColor else AutumnPalette.OutlineWarm

    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(bgColor)
            .border(width = if (isSelected) 2.dp else 1.dp, color = borderColor, shape = CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = fgColor,
            fontSize = 9.5.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            textAlign = TextAlign.Center,
            lineHeight = 11.sp
        )
    }
}

package com.example.programcalendar.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.programcalendar.model.CalendarEntry
import com.example.programcalendar.model.ProgramType
import com.example.programcalendar.theme.AutumnPalette
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEntryDialog(
    selectedDate: LocalDate,
    existingEntries: List<CalendarEntry>,
    programConfigs: Map<String, List<Int>>,
    onDismiss: () -> Unit,
    onAddEntry: (title: String, type: ProgramType, endDate: LocalDate) -> Unit,
    onDeleteEntry: (entryId: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(ProgramType.IE) }
    var durationDays by remember { mutableStateOf(1) }
    var typeDropdownExpanded by remember { mutableStateOf(false) }
    var durationDropdownExpanded by remember { mutableStateOf(false) }
    var showTitleError by remember { mutableStateOf(false) }
    var entryToDeleteId by remember { mutableStateOf<String?>(null) }

    val calculatedEndDate = remember(selectedDate, durationDays) {
        selectedDate.plus(durationDays - 1, DateTimeUnit.DAY)
    }

    val configuredOffsets = remember(selectedType, programConfigs) {
        (programConfigs[selectedType.displayName] ?: selectedType.defaultDaysBefore)
            .sortedDescending()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AutumnPalette.IvorySurface,
        titleContentColor = AutumnPalette.TextPrimary,
        shape = RoundedCornerShape(18.dp),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Add Program Entry",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = AutumnPalette.DeepEspresso
                        )
                    )
                    Text(
                        text = "Start Date: ${formatFullDate(selectedDate)}",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = AutumnPalette.TextSecondary
                        )
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close dialog",
                        tint = AutumnPalette.TextSecondary
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 500.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Title input (required)
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        if (showTitleError && it.isNotBlank()) showTitleError = false
                    },
                    label = { Text("Title *") },
                    placeholder = { Text("e.g. IE Program") },
                    singleLine = true,
                    isError = showTitleError,
                    supportingText = if (showTitleError) {
                        { Text("Title is required") }
                    } else null,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AutumnPalette.AutumnOrange,
                        unfocusedBorderColor = AutumnPalette.OutlineWarm,
                        focusedLabelColor = AutumnPalette.DeepEspresso,
                        cursorColor = AutumnPalette.AutumnOrange
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                // Program Type dropdown
                ExposedDropdownMenuBox(
                    expanded = typeDropdownExpanded,
                    onExpandedChange = { typeDropdownExpanded = !typeDropdownExpanded },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = selectedType.displayName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Type") },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(selectedType.primaryColor)
                            )
                        },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = typeDropdownExpanded)
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = selectedType.primaryColor,
                            unfocusedBorderColor = AutumnPalette.OutlineWarm,
                            focusedLabelColor = AutumnPalette.DeepEspresso
                        ),
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )

                    ExposedDropdownMenu(
                        expanded = typeDropdownExpanded,
                        onDismissRequest = { typeDropdownExpanded = false },
                        modifier = Modifier.background(AutumnPalette.IvorySurface)
                    ) {
                        ProgramType.entries.forEach { programType ->
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(CircleShape)
                                                .background(programType.primaryColor)
                                        )
                                        Text(
                                            text = programType.displayName,
                                            color = AutumnPalette.TextPrimary,
                                            fontWeight = if (programType == selectedType) {
                                                FontWeight.Bold
                                            } else {
                                                FontWeight.Normal
                                            }
                                        )
                                    }
                                },
                                onClick = {
                                    selectedType = programType
                                    typeDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                // Duration / End Date Dropdown (1..21 days)
                ExposedDropdownMenuBox(
                    expanded = durationDropdownExpanded,
                    onExpandedChange = { durationDropdownExpanded = !durationDropdownExpanded },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val durationLabel = if (durationDays == 1) {
                        "1 Day (Ends ${selectedDate.dayOfMonth} ${shortMonth(selectedDate.monthNumber)})"
                    } else {
                        "$durationDays Days (Ends ${calculatedEndDate.dayOfMonth} ${shortMonth(calculatedEndDate.monthNumber)})"
                    }

                    OutlinedTextField(
                        value = durationLabel,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Program Duration / End Date (1–21 Days)") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = durationDropdownExpanded)
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AutumnPalette.AutumnOrange,
                            unfocusedBorderColor = AutumnPalette.OutlineWarm,
                            focusedLabelColor = AutumnPalette.DeepEspresso
                        ),
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )

                    ExposedDropdownMenu(
                        expanded = durationDropdownExpanded,
                        onDismissRequest = { durationDropdownExpanded = false },
                        modifier = Modifier
                            .heightIn(max = 260.dp)
                            .background(AutumnPalette.IvorySurface)
                    ) {
                        (1..21).forEach { days ->
                            val endDateForOption = selectedDate.plus(days - 1, DateTimeUnit.DAY)
                            val optionText = if (days == 1) {
                                "1 Day (Ends ${endDateForOption.dayOfMonth} ${shortMonth(endDateForOption.monthNumber)})"
                            } else {
                                "$days Days (Ends ${endDateForOption.dayOfMonth} ${shortMonth(endDateForOption.monthNumber)})"
                            }

                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = optionText,
                                        color = AutumnPalette.TextPrimary,
                                        fontWeight = if (days == durationDays) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    durationDays = days
                                    durationDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                // Live preview box for program entries & auto-entries
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(selectedType.autoEntryColor.copy(alpha = 0.65f))
                        .border(
                            width = 1.dp,
                            color = selectedType.primaryColor.copy(alpha = 0.35f),
                            shape = RoundedCornerShape(10.dp)
                        )
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val displayTitle = title.ifBlank { "Program" }
                    Text(
                        text = if (durationDays == 1) "Entry: $displayTitle" else "Program Span ($durationDays days):",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = selectedType.autoEntryTextColor,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    if (durationDays > 1) {
                        Text(
                            text = "• Day 1 (${selectedDate.dayOfMonth} ${shortMonth(selectedDate.monthNumber)}): $displayTitle starts\n" +
                                    (if (durationDays > 2) "• Day 2..${durationDays - 1}: $displayTitle Day 2 .. Day ${durationDays - 1}\n" else "") +
                                    "• Day $durationDays (${calculatedEndDate.dayOfMonth} ${shortMonth(calculatedEndDate.monthNumber)}): $displayTitle Last day",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = selectedType.autoEntryTextColor,
                                fontSize = 11.sp
                            )
                        )
                    }

                    if (configuredOffsets.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        val previewText = configuredOffsets.joinToString(", ") { offset ->
                            val target = selectedDate.minus(offset, DateTimeUnit.DAY)
                            "Day-$offset (${target.dayOfMonth} ${shortMonth(target.monthNumber)})"
                        }
                        Text(
                            text = "Auto-entries before Start Date (${configuredOffsets.size}): $previewText",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = selectedType.autoEntryTextColor,
                                fontSize = 11.sp
                            )
                        )
                    }
                }

                // Existing entries on this day
                if (existingEntries.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    HorizontalDivider(color = AutumnPalette.OutlineWarm.copy(alpha = 0.6f))
                    Text(
                        text = "Entries on this day",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = AutumnPalette.TextSecondary,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        existingEntries.forEach { entry ->
                            val pType = entry.programType
                            val bgColor = if (entry.isAutoEntry) pType.autoEntryColor else pType.primaryColor
                            val fgColor = if (entry.isAutoEntry) pType.autoEntryTextColor else pType.onPrimaryColor
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(bgColor)
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.title,
                                        color = fgColor,
                                        fontSize = 12.sp,
                                        fontWeight = if (entry.isAutoEntry) FontWeight.Medium else FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (entry.isAutoEntry) "${entry.typeName} • Auto entry" else entry.typeName,
                                        color = fgColor.copy(alpha = 0.85f),
                                        fontSize = 10.sp
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                IconButton(
                                    onClick = { entryToDeleteId = entry.id },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "Delete entry",
                                        tint = fgColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank()) {
                        showTitleError = true
                    } else {
                        onAddEntry(title.trim(), selectedType, calculatedEndDate)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = AutumnPalette.DeepEspresso,
                    contentColor = AutumnPalette.IvorySurface
                ),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Save Entry")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = AutumnPalette.TextSecondary)
            }
        }
    )

    // Confirmation Alert Dialog for Deletion
    entryToDeleteId?.let { targetId ->
        AlertDialog(
            onDismissRequest = { entryToDeleteId = null },
            containerColor = AutumnPalette.IvorySurface,
            titleContentColor = AutumnPalette.TextPrimary,
            shape = RoundedCornerShape(16.dp),
            text = {
                Text(
                    text = "Are you sure you want to delete this Program?",
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.Medium,
                        color = AutumnPalette.TextPrimary
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteEntry(targetId)
                        entryToDeleteId = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AutumnPalette.WarmCinnamon,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Yes", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { entryToDeleteId = null }
                ) {
                    Text("No", color = AutumnPalette.TextSecondary, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

fun formatFullDate(date: LocalDate): String {
    val dow = when (date.dayOfWeek.ordinal) {
        0 -> "Monday"
        1 -> "Tuesday"
        2 -> "Wednesday"
        3 -> "Thursday"
        4 -> "Friday"
        5 -> "Saturday"
        else -> "Sunday"
    }
    return "$dow, ${date.dayOfMonth} ${shortMonth(date.monthNumber)} ${date.year}"
}

fun shortMonth(monthNumber: Int): String = when (monthNumber) {
    1 -> "Jan"
    2 -> "Feb"
    3 -> "Mar"
    4 -> "Apr"
    5 -> "May"
    6 -> "Jun"
    7 -> "Jul"
    8 -> "Aug"
    9 -> "Sep"
    10 -> "Oct"
    11 -> "Nov"
    12 -> "Dec"
    else -> ""
}

fun shortWeekday(dayOfWeekOrdinal: Int): String = when (dayOfWeekOrdinal) {
    0 -> "Mon"
    1 -> "Tue"
    2 -> "Wed"
    3 -> "Thu"
    4 -> "Fri"
    5 -> "Sat"
    else -> "Sun"
}

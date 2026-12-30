package com.example.programcalendar.model

import androidx.compose.ui.graphics.Color
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

/**
 * Supported program types with colors derived from the Autumn Maple palette:
 *   - Deep Espresso:  #5C2813
 *   - Warm Cinnamon:  #9F5818
 *   - Soft Sand:      #E5BA85
 *   - Golden Amber:   #EEAC32
 *   - Autumn Orange:  #F76D22
 */
enum class ProgramType(
    val displayName: String,
    val primaryColor: Color,
    val onPrimaryColor: Color,
    val autoEntryColor: Color,
    val autoEntryTextColor: Color,
    val defaultDaysBefore: List<Int>
) {
    IE(
        displayName = "IE",
        primaryColor = Color(0xFFF76D22),
        onPrimaryColor = Color(0xFFFFFFFF),
        autoEntryColor = Color(0xFFFDE2D2),
        autoEntryTextColor = Color(0xFF7A2E08),
        defaultDaysBefore = listOf(14, 7, 5, 3, 2, 1)
    ),
    PCS(
        displayName = "PCS",
        primaryColor = Color(0xFF9F5818),
        onPrimaryColor = Color(0xFFFFFFFF),
        autoEntryColor = Color(0xFFEFE0D1),
        autoEntryTextColor = Color(0xFF5C2E0B),
        defaultDaysBefore = listOf(3, 2, 1)
    ),
    HATHA_YOGA(
        displayName = "Hatha Yoga",
        primaryColor = Color(0xFFEEAC32),
        onPrimaryColor = Color(0xFF3D2200),
        autoEntryColor = Color(0xFFFCF0D1),
        autoEntryTextColor = Color(0xFF6B4800),
        defaultDaysBefore = listOf(7, 5, 3, 2, 1)
    ),
    DEVI_SADHNA(
        displayName = "Devi Sadhna",
        primaryColor = Color(0xFFB83B1D),
        onPrimaryColor = Color(0xFFFFFFFF),
        autoEntryColor = Color(0xFFF5D8D1),
        autoEntryTextColor = Color(0xFF6E1F0C),
        defaultDaysBefore = listOf(2, 1)
    ),
    UPA_YOGA(
        displayName = "Upa Yoga",
        primaryColor = Color(0xFF6B7A3B),
        onPrimaryColor = Color(0xFFFFFFFF),
        autoEntryColor = Color(0xFFE3E8D3),
        autoEntryTextColor = Color(0xFF3A441C),
        defaultDaysBefore = listOf(3, 2, 1)
    ),
    JANANI(
        displayName = "Janani",
        primaryColor = Color(0xFFD47A42),
        onPrimaryColor = Color(0xFFFFFFFF),
        autoEntryColor = Color(0xFFF8E5D8),
        autoEntryTextColor = Color(0xFF6F3918),
        defaultDaysBefore = listOf(3, 2, 1)
    ),
    OTHERS(
        displayName = "Others",
        primaryColor = Color(0xFF5C2813),
        onPrimaryColor = Color(0xFFFFFFFF),
        autoEntryColor = Color(0xFFE6DBD5),
        autoEntryTextColor = Color(0xFF3D190B),
        defaultDaysBefore = listOf(2, 1)
    );

    companion object {
        fun fromDisplayName(name: String): ProgramType {
            return entries.firstOrNull { it.displayName.equals(name, ignoreCase = true) } ?: OTHERS
        }
    }
}

@Serializable
data class CalendarEntry(
    val id: String,
    val dateIso: String,
    val title: String,
    val typeName: String,
    val isAutoEntry: Boolean = false,
    val parentEntryId: String? = null,
    val daysBefore: Int? = null,
    val endDateIso: String? = null
) {
    val date: LocalDate
        get() = LocalDate.parse(dateIso)

    val programType: ProgramType
        get() = ProgramType.fromDisplayName(typeName)
}

@Serializable
data class ProgramScheduleData(
    val schemaVersion: Int = 1,
    val programConfigs: Map<String, List<Int>> = ProgramType.entries.associate {
        it.displayName to it.defaultDaysBefore
    },
    val entries: List<CalendarEntry> = emptyList()
)

data class YearMonthKey(
    val year: Int,
    val monthNumber: Int
) {
    fun monthName(): String = when (monthNumber) {
        1 -> "January"
        2 -> "February"
        3 -> "March"
        4 -> "April"
        5 -> "May"
        6 -> "June"
        7 -> "July"
        8 -> "August"
        9 -> "September"
        10 -> "October"
        11 -> "November"
        12 -> "December"
        else -> "Month $monthNumber"
    }

    fun shortMonthName(): String = monthName().take(3)

    fun nextMonth(): YearMonthKey =
        if (monthNumber == 12) YearMonthKey(year + 1, 1)
        else YearMonthKey(year, monthNumber + 1)

    fun daysInMonth(): Int = when (monthNumber) {
        1, 3, 5, 7, 8, 10, 12 -> 31
        4, 6, 9, 11 -> 30
        2 -> if (isLeapYear(year)) 29 else 28
        else -> 30
    }

    fun firstDate(): LocalDate = LocalDate(year, monthNumber, 1)

    fun lastDate(): LocalDate = LocalDate(year, monthNumber, daysInMonth())

    private fun isLeapYear(y: Int): Boolean =
        (y % 4 == 0 && y % 100 != 0) || (y % 400 == 0)
}

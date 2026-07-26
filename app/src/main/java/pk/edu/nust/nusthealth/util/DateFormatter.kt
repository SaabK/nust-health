package pk.edu.nust.nusthealth.util

import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/** Formats "2026-07-27" as "July 27th, 2026". */
object DateFormatter {

    fun formatWithOrdinal(isoDate: String): String {
        val date = LocalDate.parse(isoDate)
        val monthName = date.month.getDisplayName(TextStyle.FULL, Locale.getDefault())
        val day = date.dayOfMonth
        val suffix = ordinalSuffix(day)
        return "$monthName $day$suffix, ${date.year}"
    }

    private fun ordinalSuffix(day: Int): String {
        if (day in 11..13) return "th" // 11th, 12th, 13th are exceptions
        return when (day % 10) {
            1 -> "st"
            2 -> "nd"
            3 -> "rd"
            else -> "th"
        }
    }
}
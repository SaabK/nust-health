package pk.edu.nust.nusthealth.util

import java.text.NumberFormat
import java.util.Locale

/** Formats a number with thousands separators, e.g. 12345 -> "12,345". */
object NumberFormatter {
    fun formatWithCommas(number: Long): String {
        return NumberFormat.getNumberInstance(Locale.US).format(number)
    }
}
package pk.edu.nust.nusthealth.util

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import java.time.temporal.WeekFields

/**
 * Date rules for the weekly league. A league week runs Monday to Sunday.
 * The week after it ends is a grace period (Monday and Tuesday) so students
 * who haven't opened the app since the weekend can still sync their steps.
 * From Wednesday the previous week's results are final.
 */
object LeagueWeek {

    /**
     * The Monday the league officially begins. Weeks before this never get
     * results. Set this to your real launch Monday before shipping.
     */
    val LEAGUE_START: LocalDate = LocalDate.of(2026, 10, 26)

    /** Days after Sunday during which a finished week is still provisional. */
    private const val GRACE_DAYS = 2

    fun mondayOf(date: LocalDate): LocalDate =
        date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    fun sundayOf(monday: LocalDate): LocalDate = monday.plusDays(6)

    /** The seven "yyyy-MM-dd" strings of a week, matching daily_steps' date field. */
    fun datesOf(monday: LocalDate): List<String> =
        (0L..6L).map { monday.plusDays(it).toString() }

    fun weekNumber(monday: LocalDate): Int =
        monday.get(WeekFields.ISO.weekOfWeekBasedYear())

    fun weekYear(monday: LocalDate): Int =
        monday.get(WeekFields.ISO.weekBasedYear())

    /** True once a finished week's results can no longer change. */
    fun isFinal(monday: LocalDate, today: LocalDate): Boolean =
        !today.isBefore(monday.plusDays(7L + GRACE_DAYS))

    /** Every week from LEAGUE_START up to the latest final one, oldest first. */
    fun finalWeeks(today: LocalDate): List<LocalDate> =
        generateSequence(mondayOf(LEAGUE_START)) { it.plusWeeks(1) }
            .takeWhile { isFinal(it, today) }
            .toList()
}
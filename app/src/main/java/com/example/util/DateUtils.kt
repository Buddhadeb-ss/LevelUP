package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.max

object DateUtils {
    private val isoFormat get() = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val displayHeaderFormat get() = SimpleDateFormat("EEE, MMM d", Locale.US)
    private val shortDateFormat get() = SimpleDateFormat("MMM d", Locale.US)

    fun todayIso(): String = isoFormat.format(Date())

    fun isoFromOffsetDays(offsetDays: Int, baseIso: String = todayIso()): String {
        val cal = parseIsoToCalendar(baseIso)
        cal.add(Calendar.DAY_OF_YEAR, offsetDays)
        return isoFormat.format(cal.time)
    }

    fun formatDisplayHeader(iso: String = todayIso()): String {
        return displayHeaderFormat.format(parseIsoToCalendar(iso).time)
    }

    fun formatShortDate(iso: String?): String {
        if (iso.isNullOrBlank()) return "Never"
        return try {
            shortDateFormat.format(parseIsoToCalendar(iso).time)
        } catch (_: Exception) {
            iso
        }
    }

    fun relativeDaysLabel(iso: String?): String {
        if (iso.isNullOrBlank()) return "Never practiced"
        val days = daysBetween(iso, todayIso())
        return when {
            days <= 0 -> "Today"
            days == 1 -> "Yesterday"
            else -> "${days}d ago"
        }
    }

    fun daysBetween(fromIso: String, toIso: String): Int {
        val from = parseIsoToCalendar(fromIso)
        val to = parseIsoToCalendar(toIso)
        val diffMs = to.timeInMillis - from.timeInMillis
        return (diffMs / (1000L * 60L * 60L * 24L)).toInt()
    }

    fun datesBetweenExclusiveStartInclusiveEnd(startExclusiveIso: String, endInclusiveIso: String): List<String> {
        val result = mutableListOf<String>()
        val diff = daysBetween(startExclusiveIso, endInclusiveIso)
        if (diff <= 0) return result
        val capped = minOf(diff, 14) // avoid runaway loop after long dormancy
        val startOffset = max(1, diff - capped + 1)
        for (i in startOffset..diff) {
            result.add(isoFromOffsetDays(i, startExclusiveIso))
        }
        return result
    }

    fun isWeekend(iso: String = todayIso()): Boolean {
        val dow = parseIsoToCalendar(iso).get(Calendar.DAY_OF_WEEK)
        return dow == Calendar.SATURDAY || dow == Calendar.SUNDAY
    }

    /**
     * Returns Mon..Sun ISO dates for the current calendar week.
     */
    fun currentWeekDates(todayIso: String = todayIso()): List<Pair<String, String>> {
        val cal = parseIsoToCalendar(todayIso)
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
        val diffToMonday = when (dayOfWeek) {
            Calendar.SUNDAY -> -6
            else -> Calendar.MONDAY - dayOfWeek
        }
        cal.add(Calendar.DAY_OF_YEAR, diffToMonday)
        val labels = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        return labels.map { label ->
            val iso = isoFormat.format(cal.time)
            cal.add(Calendar.DAY_OF_YEAR, 1)
            label to iso
        }
    }

    /**
     * Day bit index: 0=Mon, 1=Tue, 2=Wed, 3=Thu, 4=Fri, 5=Sat, 6=Sun
     */
    fun calendarDayToMonIndex(calendarDayOfWeek: Int): Int {
        return when (calendarDayOfWeek) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            Calendar.SATURDAY -> 5
            Calendar.SUNDAY -> 6
            else -> 0
        }
    }

    fun formatTime12h(hour: Int, minute: Int): String {
        val amPm = if (hour < 12) "AM" else "PM"
        val h12 = when {
            hour == 0 -> 12
            hour > 12 -> hour - 12
            else -> hour
        }
        return String.format(Locale.US, "%d:%02d %s", h12, minute, amPm)
    }

    fun parseIsoToCalendar(iso: String): Calendar {
        val cal = Calendar.getInstance()
        val parsed = try {
            isoFormat.parse(iso)
        } catch (_: Exception) {
            null
        }
        if (parsed != null) {
            cal.time = parsed
        }
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal
    }
}

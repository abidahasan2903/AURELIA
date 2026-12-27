package com.example.core

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

object DateUtils {
    private fun locale(isBangla: Boolean): Locale =
        if (isBangla) Locale("bn", "BD") else Locale.ENGLISH

    fun todayKey(): String = dayKeyFromMillis(System.currentTimeMillis())

    fun monthKeyFromMillis(millis: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM", Locale.US)
        return sdf.format(Date(millis))
    }

    fun dayKeyFromMillis(millis: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date(millis))
    }

    fun millisFromDayKey(dayKey: String): Long {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            sdf.parse(dayKey)?.time ?: System.currentTimeMillis()
        } catch (_: Exception) {
            System.currentTimeMillis()
        }
    }

    fun formatDate(millis: Long, pattern: String = "dd MMM yyyy", isBangla: Boolean = false): String {
        val sdf = SimpleDateFormat(pattern, locale(isBangla))
        return sdf.format(Date(millis))
    }

    fun formatTime(hour: Int, minute: Int, use24Hour: Boolean): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
        }
        val pattern = if (use24Hour) "HH:mm" else "hh:mm a"
        return SimpleDateFormat(pattern, Locale.ENGLISH).format(cal.time)
    }

    fun formatDateTime(millis: Long, use24Hour: Boolean = false, isBangla: Boolean = false): String {
        val pattern = if (use24Hour) "dd MMM yyyy, HH:mm" else "dd MMM yyyy, hh:mm a"
        return SimpleDateFormat(pattern, locale(isBangla)).format(Date(millis))
    }

    fun formatDurationMs(durationMs: Long): String {
        val totalSeconds = (durationMs / 1000).coerceAtLeast(0)
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }

    fun startOfDay(millis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun endOfDay(millis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        return cal.timeInMillis
    }

    fun addDays(millis: Long, days: Int): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = millis
            add(Calendar.DAY_OF_YEAR, days)
        }
        return cal.timeInMillis
    }

    fun daysBetween(startMillis: Long, endMillis: Long): Int {
        val s = startOfDay(startMillis)
        val e = startOfDay(endMillis)
        return TimeUnit.MILLISECONDS.toDays(e - s).toInt()
    }

    fun combineDayAndTime(dayMillis: Long, hour: Int, minute: Int): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = dayMillis
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun monthDaysGrid(year: Int, monthZeroBased: Int, firstDaySunday: Boolean = true): List<Long?> {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) // Sun=1..Sat=7
        val leadingEmpty = if (firstDaySunday) {
            firstDayOfWeek - Calendar.SUNDAY
        } else {
            (firstDayOfWeek - Calendar.MONDAY + 7) % 7
        }
        val list = mutableListOf<Long?>()
        repeat(leadingEmpty) { list.add(null) }
        for (day in 1..daysInMonth) {
            cal.set(Calendar.DAY_OF_MONTH, day)
            list.add(cal.timeInMillis)
        }
        while (list.size % 7 != 0) list.add(null)
        return list
    }

    fun weekDaysFor(anchorMillis: Long, firstDaySunday: Boolean = true): List<Long> {
        val cal = Calendar.getInstance().apply {
            timeInMillis = startOfDay(anchorMillis)
            val targetStart = if (firstDaySunday) Calendar.SUNDAY else Calendar.MONDAY
            while (get(Calendar.DAY_OF_WEEK) != targetStart) {
                add(Calendar.DAY_OF_YEAR, -1)
            }
        }
        return (0..6).map { offset ->
            val c = cal.clone() as Calendar
            c.add(Calendar.DAY_OF_YEAR, offset)
            c.timeInMillis
        }
    }

    fun greetingKey(): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when {
            hour < 12 -> "morning"
            hour < 17 -> "afternoon"
            hour < 21 -> "evening"
            else -> "night"
        }
    }
}

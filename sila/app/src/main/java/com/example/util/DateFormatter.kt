package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateFormatter {
    private val idLocale = Locale.forLanguageTag("id-ID")
    private val dateFormat = SimpleDateFormat("dd MMM yyyy", idLocale)
    private val dateTimeFormat = SimpleDateFormat("dd MMM yyyy, HH:mm", idLocale)
    private val compactDateFormat = SimpleDateFormat("dd/MM/yy", idLocale)

    fun formatDate(millis: Long?): String {
        if (millis == null) return "-"
        return dateFormat.format(Date(millis))
    }

    fun formatDateTime(millis: Long?): String {
        if (millis == null) return "-"
        return dateTimeFormat.format(Date(millis))
    }

    fun formatCompactDate(millis: Long?): String {
        if (millis == null) return "-"
        return compactDateFormat.format(Date(millis))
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
}

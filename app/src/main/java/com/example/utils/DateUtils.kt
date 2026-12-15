package com.example.utils

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateUtils {
    const val THIRTY_DAYS_MILLIS: Long = 30L * 24L * 60L * 60L * 1000L

    private val localeEs = Locale.forLanguageTag("es-ES")

    fun formatDate(millis: Long): String {
        val formatter = SimpleDateFormat("dd/MM/yyyy", localeEs)
        return formatter.format(Date(millis))
    }

    fun formatDateTime(millis: Long): String {
        val formatter = SimpleDateFormat("dd/MM/yyyy HH:mm", localeEs)
        return formatter.format(Date(millis))
    }

    fun isSameMonthAndYear(targetMillis: Long, referenceMillis: Long): Boolean {
        val targetCal = Calendar.getInstance().apply { timeInMillis = targetMillis }
        val refCal = Calendar.getInstance().apply { timeInMillis = referenceMillis }
        return targetCal.get(Calendar.YEAR) == refCal.get(Calendar.YEAR) &&
            targetCal.get(Calendar.MONTH) == refCal.get(Calendar.MONTH)
    }

    fun daysRemainingInTrash(trashedAtMillis: Long, nowMillis: Long = System.currentTimeMillis()): Int {
        val expiresAt = trashedAtMillis + THIRTY_DAYS_MILLIS
        val remainingMillis = (expiresAt - nowMillis).coerceAtLeast(0L)
        return ((remainingMillis + (24L * 60L * 60L * 1000L - 1L)) / (24L * 60L * 60L * 1000L)).toInt()
    }
}

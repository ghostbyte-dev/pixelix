package com.daniebeler.pfpixelix.utils

import kotlin.time.Instant

actual fun formatLocalized(dataDate: String): String {
    if (dataDate.isEmpty()) return ""
    return try {
        val instant = Instant.parse(dataDate)
        val date = java.util.Date(instant.toEpochMilliseconds())
        java.text.DateFormat.getDateTimeInstance(
            java.text.DateFormat.SHORT,
            java.text.DateFormat.MEDIUM
        ).format(date)
    } catch (e: Throwable) {
        e.printStackTrace()
        ""
    }
}

actual fun formatLocalizedOnlyDate(dataDate: String): String {
    if (dataDate.isEmpty()) return ""
    return try {
        val instant = Instant.parse(dataDate)
        val date = java.util.Date(instant.toEpochMilliseconds())
        java.text.DateFormat.getDateInstance(
            java.text.DateFormat.LONG
        ).format(date)
    } catch (e: Throwable) {
        e.printStackTrace()
        ""
    }
}

actual fun formatLocalizedShortDate(dataDate: String): String {
    if (dataDate.isEmpty()) return ""
    return try {
        val instant = Instant.parse(dataDate)
        val date = java.util.Date(instant.toEpochMilliseconds())
        java.text.DateFormat.getDateInstance(
            java.text.DateFormat.SHORT
        ).format(date)
    } catch (e: Throwable) {
        e.printStackTrace()
        ""
    }
}

actual fun formatLocalizedTime(dataDate: String): String {
    if (dataDate.isEmpty()) return ""
    return try {
        val instant = Instant.parse(dataDate)
        val date = java.util.Date(instant.toEpochMilliseconds())
        java.text.DateFormat.getTimeInstance(
            java.text.DateFormat.SHORT
        ).format(date)
    } catch (e: Throwable) {
        e.printStackTrace()
        ""
    }
}
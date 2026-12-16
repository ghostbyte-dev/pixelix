package com.daniebeler.pfpixelix.utils

import kotlin.time.Instant

actual fun formatLocalized(dataDate: String): String {
    if (dataDate.isEmpty()) return ""
    return try {
        val millis = Instant.parse(dataDate).toEpochMilliseconds()
        formatDateTime(millis.toDouble())
    } catch (e: Throwable) {
        e.printStackTrace()
        ""
    }
}

actual fun formatLocalizedOnlyDate(dataDate: String): String {
    if (dataDate.isEmpty()) return ""
    return try {
        val millis = Instant.parse(dataDate).toEpochMilliseconds()
        formatDate(millis.toDouble())
    } catch (e: Throwable) {
        e.printStackTrace()
        ""
    }
}

actual fun formatLocalizedShortDate(dataDate: String): String {
    if (dataDate.isEmpty()) return ""
    return try {
        val millis = Instant.parse(dataDate).toEpochMilliseconds()
        formatShortDate(millis.toDouble())
    } catch (e: Throwable) {
        e.printStackTrace()
        ""
    }
}

actual fun formatLocalizedTime(dataDate: String): String {
    if (dataDate.isEmpty()) return ""
    return try {
        val millis = Instant.parse(dataDate).toEpochMilliseconds()
        formatTime(millis.toDouble())
    } catch (e: Throwable) {
        e.printStackTrace()
        ""
    }
}

// Delegate localization to the browser's Intl-backed Date formatting.
private fun formatDateTime(epochMillis: Double): String =
    js("new Date(epochMillis).toLocaleString()")

private fun formatDate(epochMillis: Double): String =
    js("new Date(epochMillis).toLocaleDateString(undefined, { dateStyle: 'long' })")

private fun formatShortDate(epochMillis: Double): String =
    js("new Date(epochMillis).toLocaleDateString(undefined, { dateStyle: 'short' })")

private fun formatTime(epochMillis: Double): String =
    js("new Date(epochMillis).toLocaleTimeString(undefined, { timeStyle: 'short' })")

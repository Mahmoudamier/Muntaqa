package com.muntaqa.app.util

import android.content.Context
import android.text.format.Formatter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

fun formatDuration(durationMs: Long): String {
    val totalSeconds = (durationMs.coerceAtLeast(0L) / 1000L)
    val hours = TimeUnit.SECONDS.toHours(totalSeconds)
    val minutes = TimeUnit.SECONDS.toMinutes(totalSeconds) % 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%d:%02d", minutes, seconds)
    }
}

fun formatSpeed(speed: Float): String {
    val number = if (speed == speed.toInt().toFloat()) {
        speed.toInt().toString()
    } else {
        speed.toString().trimEnd('0').trimEnd('.')
    }
    return "$number×"
}

fun formatFileSize(context: Context, bytes: Long): String {
    return Formatter.formatShortFileSize(context, bytes.coerceAtLeast(0L))
}

fun formatCount(count: Int): String = String.format(Locale.US, "%,d", count)

fun formatDate(epochSeconds: Long, languageTag: String): String {
    if (epochSeconds <= 0L) return ""
    val locale = Locale.forLanguageTag("$languageTag-u-nu-latn")
    val formatter = SimpleDateFormat("d MMM yyyy", locale)
    return formatter.format(Date(epochSeconds * 1000L))
}

fun formatPercent(ratio: Float): String = String.format(Locale.US, "%d%%", (ratio.coerceIn(0f, 1f) * 100f).toInt())

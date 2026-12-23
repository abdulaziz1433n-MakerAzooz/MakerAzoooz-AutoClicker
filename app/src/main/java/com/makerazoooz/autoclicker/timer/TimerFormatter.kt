package com.makerazoooz.autoclicker.timer

import com.makerazoooz.autoclicker.data.model.TimerConfig

object TimerFormatter {

    data class TimeParts(
        val hours: Int,
        val minutes: Int,
        val seconds: Int,
        val millis: Int,
    )

    fun split(totalMillis: Long): TimeParts {
        val safe = totalMillis.coerceAtLeast(0L)
        val hours = (safe / 3_600_000L).toInt()
        val minutes = ((safe % 3_600_000L) / 60_000L).toInt()
        val seconds = ((safe % 60_000L) / 1000L).toInt()
        val millis = (safe % 1000L).toInt()
        return TimeParts(hours, minutes, seconds, millis)
    }

    fun format(totalMillis: Long, showMilliseconds: Boolean = true): String {
        val parts = split(totalMillis)
        return if (showMilliseconds) {
            "%02d:%02d:%02d.%03d".format(parts.hours, parts.minutes, parts.seconds, parts.millis)
        } else {
            "%02d:%02d:%02d".format(parts.hours, parts.minutes, parts.seconds)
        }
    }

    fun formatCompactDuration(totalMillis: Long): String {
        val safe = totalMillis.coerceAtLeast(0L)
        return when {
            safe >= 3_600_000L -> {
                val h = safe / 3_600_000L
                val m = (safe % 3_600_000L) / 60_000L
                val s = (safe % 60_000L) / 1000L
                if (s > 0) "${h}س ${m}د ${s}ث" else "${h}س ${m}د"
            }
            safe >= 60_000L -> {
                val m = safe / 60_000L
                val s = (safe % 60_000L) / 1000L
                if (s > 0) "${m}د ${s}ث" else "${m}د"
            }
            safe >= 1000L -> {
                val s = safe / 1000L
                val ms = safe % 1000L
                if (ms > 0) "${s}.${"%03d".format(ms).trimEnd('0')} ث" else "$s ث"
            }
            else -> "$safe مللي ث"
        }
    }

    fun toConfigMillis(hours: Int, minutes: Int, seconds: Int, millis: Int): Long {
        return TimerConfig(hours, minutes, seconds, millis).totalMillis
    }
}

package com.makerazoooz.autoclicker

import com.makerazoooz.autoclicker.timer.TimerFormatter
import org.junit.Assert.assertEquals
import org.junit.Test

class TimerFormatterTest {

    @Test
    fun format_withMilliseconds_rendersFullPattern() {
        val ms = (2 * 3600_000L) + (15 * 60_000L) + (4 * 1000L) + 37L
        assertEquals("02:15:04.037", TimerFormatter.format(ms, showMilliseconds = true))
    }

    @Test
    fun format_withoutMilliseconds_hidesMillis() {
        val ms = (1 * 3600_000L) + (5 * 60_000L) + (9 * 1000L) + 890L
        assertEquals("01:05:09", TimerFormatter.format(ms, showMilliseconds = false))
    }

    @Test
    fun format_negativeValue_clampsToZero() {
        assertEquals("00:00:00.000", TimerFormatter.format(-500L, showMilliseconds = true))
    }

    @Test
    fun split_decomposesCorrectly() {
        val parts = TimerFormatter.split(3_661_234L)
        assertEquals(1, parts.hours)
        assertEquals(1, parts.minutes)
        assertEquals(1, parts.seconds)
        assertEquals(234, parts.millis)
    }

    @Test
    fun toConfigMillis_clampsOutOfRangeFields() {
        val ms = TimerFormatter.toConfigMillis(hours = 1, minutes = 90, seconds = 75, millis = 1500)
        // Clamped to 1h 59m 59s 999ms
        val expected = (1 * 3600L + 59 * 60L + 59L) * 1000L + 999L
        assertEquals(expected, ms)
    }

    @Test
    fun formatCompactDuration_formatsArabicUnits() {
        assertEquals("500 مللي ث", TimerFormatter.formatCompactDuration(500L))
        assertEquals("2 ث", TimerFormatter.formatCompactDuration(2000L))
        assertEquals("1.5 ث", TimerFormatter.formatCompactDuration(1500L))
        assertEquals("2د 3ث", TimerFormatter.formatCompactDuration(123_000L))
        assertEquals("1س 2د", TimerFormatter.formatCompactDuration(3_720_000L))
    }
}

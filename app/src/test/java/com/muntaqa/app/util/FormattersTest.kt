package com.muntaqa.app.util

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.TimeZone

class FormattersTest {

    private lateinit var originalTimeZone: TimeZone

    @Before
    fun setUp() {
        originalTimeZone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
    }

    @After
    fun tearDown() {
        TimeZone.setDefault(originalTimeZone)
    }

    @Test
    fun formatDuration_handlesMinutesAndHours() {
        assertEquals("0:00", formatDuration(0L))
        assertEquals("0:00", formatDuration(-500L))
        assertEquals("0:07", formatDuration(7_400L))
        assertEquals("1:05", formatDuration(65_000L))
        assertEquals("59:59", formatDuration(3_599_000L))
        assertEquals("1:00:00", formatDuration(3_600_000L))
        assertEquals("2:03:04", formatDuration(7_384_000L))
    }

    @Test
    fun formatSpeed_printsWholeNumbersWithoutDecimals() {
        assertEquals("1×", formatSpeed(1f))
        assertEquals("2×", formatSpeed(2f))
        assertEquals("0.75×", formatSpeed(0.75f))
        assertEquals("1.25×", formatSpeed(1.25f))
        assertEquals("1.5×", formatSpeed(1.5f))
    }

    @Test
    fun formatCount_groupsThousands() {
        assertEquals("0", formatCount(0))
        assertEquals("999", formatCount(999))
        assertEquals("1,000", formatCount(1_000))
        assertEquals("12,345", formatCount(12_345))
    }

    @Test
    fun formatDate_formatsWithLatinDigitsAndReturnsEmptyForInvalidInput() {
        assertEquals("", formatDate(0L, "en"))
        assertEquals("", formatDate(-10L, "ar"))
        val english = formatDate(1_700_049_600L, "en")
        assertEquals("15 Nov 2023", english)
        val arabic = formatDate(1_700_049_600L, "ar")
        assertTrue("expected latin digits in Arabic date, got $arabic", arabic.contains("2023") && arabic.contains("15"))
    }

    @Test
    fun formatPercent_clampsRatio() {
        assertEquals("0%", formatPercent(0f))
        assertEquals("50%", formatPercent(0.5f))
        assertEquals("100%", formatPercent(1.4f))
        assertEquals("0%", formatPercent(-0.3f))
    }
}

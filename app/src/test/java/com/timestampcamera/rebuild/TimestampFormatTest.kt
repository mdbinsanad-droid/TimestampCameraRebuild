package com.timestampcamera.rebuild

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TimestampFormatTest {
    private val timestamp = "2026-12-20 18:30:45"

    @Test
    fun everyTimedDateStyleHasFourTimeVariants() {
        val timedStyles = listOf(
            "iso", "dmy_dash", "dmy_slash", "ar_weekday",
            "ar_date", "hijri_weekday", "hijri_gregorian"
        )
        val timeStyles = listOf("24h", "24h_seconds", "12h", "12h_seconds")
        timedStyles.forEach { dateStyle ->
            timeStyles.forEach { timeStyle ->
                assertTrue(FIELD_PHOTO_TIMESTAMP_FORMATS.any { it.id == "${dateStyle}_${timeStyle}" })
            }
        }
        assertEquals(31, FIELD_PHOTO_TIMESTAMP_FORMATS.size)
    }

    @Test
    fun formatsTwentyFourHourTimeWithoutSeconds() {
        assertEquals("الأحد، 20 ديسمبر 2026 - 18:30", timestampCameraFormatTimestamp(timestamp, "ar_weekday_24h"))
    }

    @Test
    fun formatsTwentyFourHourTimeWithSeconds() {
        assertEquals("الأحد، 20 ديسمبر 2026 - 18:30:45", timestampCameraFormatTimestamp(timestamp, "ar_weekday_24h_seconds"))
    }

    @Test
    fun formatsTwelveHourTimeWithAmPm() {
        assertEquals("الأحد، 20 ديسمبر 2026 - 06:30 PM", timestampCameraFormatTimestamp(timestamp, "ar_weekday_12h"))
    }

    @Test
    fun formatsTwelveHourTimeWithSecondsAndAmPm() {
        assertEquals("الأحد، 20 ديسمبر 2026 - 06:30:45 PM", timestampCameraFormatTimestamp(timestamp, "ar_weekday_12h_seconds"))
    }

    @Test
    fun hijriFormatContainsArabicWeekdayMonthAndHijriMarker() {
        val formatted = timestampCameraFormatTimestamp(timestamp, "hijri_weekday_24h")
        assertTrue(formatted.contains("هـ"))
        assertTrue(formatted.contains(" - 18:30"))
        assertTrue(formatted.contains("الأحد"))
    }

    @Test
    fun hijriSampleDateMatchesTheRuntimeUmalquraChronology() {
        assertEquals(
            "الأحد، 11 رجب 1448 هـ",
            timestampCameraFormatTimestamp(timestamp, "hijri_weekday_date")
        )
        assertEquals(
            "الأحد، 11 رجب 1448هـ، الموافق 20 ديسمبر 2026م",
            timestampCameraFormatTimestamp(timestamp, "hijri_gregorian_date")
        )
    }

    @Test
    fun hijriFormatSupportsAllFourTimeStyles() {
        assertTrue(timestampCameraFormatTimestamp(timestamp, "hijri_weekday_24h").endsWith("18:30"))
        assertTrue(timestampCameraFormatTimestamp(timestamp, "hijri_weekday_24h_seconds").endsWith("18:30:45"))
        assertTrue(timestampCameraFormatTimestamp(timestamp, "hijri_weekday_12h").endsWith("06:30 PM"))
        assertTrue(timestampCameraFormatTimestamp(timestamp, "hijri_weekday_12h_seconds").endsWith("06:30:45 PM"))
    }

    @Test
    fun dateOnlyFormatDoesNotIncludeTime() {
        assertEquals(
            "الأحد، 20 ديسمبر 2026",
            timestampCameraFormatTimestamp(timestamp, "ar_weekday_date", showDate = true, showTime = false)
        )
    }

    @Test
    fun hijriDateOnlyFormatIsAvailableAndOmitsTime() {
        assertTrue(FIELD_PHOTO_TIMESTAMP_FORMATS.any { it.id == "hijri_weekday_date" })
        val formatted = timestampCameraFormatTimestamp(timestamp, "hijri_weekday_date")
        assertTrue(formatted.contains("هـ"))
        assertTrue(formatted.contains("الأحد"))
        assertTrue(!formatted.contains(":"))
    }

    @Test
    fun hijriAndGregorianCombinedDateHasFourTimeOptions() {
        val expectedSuffixes = listOf("18:30", "18:30:45", "06:30 PM", "06:30:45 PM")
        val ids = listOf(
            "hijri_gregorian_24h",
            "hijri_gregorian_24h_seconds",
            "hijri_gregorian_12h",
            "hijri_gregorian_12h_seconds"
        )
        ids.zip(expectedSuffixes).forEach { (id, suffix) ->
            val formatted = timestampCameraFormatTimestamp(timestamp, id)
            assertTrue(formatted.contains("الموافق"))
            assertTrue(formatted.endsWith(suffix))
        }
    }

    @Test
    fun hijriAndGregorianDateOnlyFormatIsAvailableAndOmitsTime() {
        assertTrue(FIELD_PHOTO_TIMESTAMP_FORMATS.any { it.id == "hijri_gregorian_date" })
        val formatted = timestampCameraFormatTimestamp(timestamp, "hijri_gregorian_date")
        assertTrue(formatted.contains("هـ"))
        assertTrue(formatted.contains("الموافق"))
        assertTrue(formatted.contains("20 ديسمبر 2026م"))
        assertTrue(formatted.contains("الأحد"))
        assertTrue(!formatted.contains(":"))
    }

    @Test
    fun gregorianDateOnlyFormatOmitsTimeEvenWhenTimeVisibilityIsEnabled() {
        assertEquals(
            "الأحد، 20 ديسمبر 2026",
            timestampCameraFormatTimestamp(timestamp, "ar_weekday_date", showDate = true, showTime = true)
        )
    }

    @Test
    fun oldSavedFormatIdsAreMigratedWithoutResettingTheSelection() {
        assertEquals("ar_weekday_24h", timestampCameraNormalizeTimestampFormat("ar_weekday_full"))
        assertEquals("ar_weekday_24h_seconds", timestampCameraNormalizeTimestampFormat("ar_weekday_seconds"))
        assertEquals("iso_24h_seconds", timestampCameraNormalizeTimestampFormat("iso_datetime"))
    }

    @Test
    fun dateAndTimeVisibilityAreRespected() {
        assertEquals("06:30 PM", timestampCameraFormatTimestamp(timestamp, "ar_weekday_12h", showDate = false, showTime = true))
        assertEquals("", timestampCameraFormatTimestamp(timestamp, "ar_weekday_24h", showDate = false, showTime = false))
    }


    @Test
    fun combinedTimestampFormatFlowsIntoSharedStampLinesForAllTimeVariants() {
        val ids = listOf(
            "hijri_gregorian_24h",
            "hijri_gregorian_24h_seconds",
            "hijri_gregorian_12h",
            "hijri_gregorian_12h_seconds"
        )
        val suffixes = listOf("18:30", "18:30:45", "06:30 PM", "06:30:45 PM")

        ids.zip(suffixes).forEach { (id, suffix) ->
            val lines = timestampCameraFormattedTimestampLines(
                value = timestamp,
                formatId = id,
                showDate = true,
                showTime = true
            )
            assertEquals(1, lines.size)
            assertTrue(lines.single().contains("الموافق"))
            assertTrue(lines.single().endsWith(suffix))
        }
    }

    @Test
    fun combinedDateOnlyFormatFlowsIntoSharedStampLinesWithoutTime() {
        val lines = timestampCameraFormattedTimestampLines(
            value = timestamp,
            formatId = "hijri_gregorian_date",
            showDate = true,
            showTime = true
        )
        assertEquals(1, lines.size)
        assertTrue(lines.single().contains("الموافق"))
        assertTrue(lines.single().contains("20 ديسمبر 2026م"))
        assertTrue(!lines.single().substringAfter("التاريخ والوقت: ").contains(":"))
    }

    @Test
    fun invalidStoredFormatFallsBackToDefault() {
        assertEquals(FIELD_PHOTO_DEFAULT_TIMESTAMP_FORMAT, timestampCameraNormalizeTimestampFormat("unknown"))
    }
}

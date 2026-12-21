package com.timestampcamera.rebuild

import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.time.ZoneId
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

internal data class TimestampCameraTimestampFormatOption(
    val id: String,
    val label: String
)

private data class TimestampDateStyle(
    val id: String,
    val label: String,
    val datePattern: String,
    val arabic: Boolean = false
)

private data class TimestampTimeStyle(
    val id: String,
    val label: String,
    val pattern: String
)

private val dateStyles = listOf(
    TimestampDateStyle("iso", "2026-12-20", "yyyy-MM-dd"),
    TimestampDateStyle("dmy_dash", "20-12-2026", "dd-MM-yyyy"),
    TimestampDateStyle("dmy_slash", "20/12/2026", "dd/MM/yyyy"),
    TimestampDateStyle("ar_weekday", "الأحد، 20 ديسمبر 2026", "EEEE، d MMMM yyyy", true),
    TimestampDateStyle("ar_date", "20 ديسمبر 2026", "d MMMM yyyy", true),
    TimestampDateStyle("hijri_weekday", "الأحد، 11 رجب 1448 هـ", "", true),
    TimestampDateStyle(
        "hijri_gregorian",
        "الأحد، 11 رجب 1448هـ، الموافق 20 ديسمبر 2026م",
        "",
        true
    )
)

private val timeStyles = listOf(
    TimestampTimeStyle("24h", "24 ساعة دون ثوانٍ", "HH:mm"),
    TimestampTimeStyle("24h_seconds", "24 ساعة مع الثواني", "HH:mm:ss"),
    TimestampTimeStyle("12h", "12 ساعة دون ثوانٍ (AM/PM)", "hh:mm a"),
    TimestampTimeStyle("12h_seconds", "12 ساعة مع الثواني (AM/PM)", "hh:mm:ss a")
)

internal const val FIELD_PHOTO_DEFAULT_TIMESTAMP_FORMAT = "ar_weekday_24h"

internal val FIELD_PHOTO_TIMESTAMP_FORMATS: List<TimestampCameraTimestampFormatOption> =
    dateStyles.flatMap { dateStyle ->
        timeStyles.map { timeStyle ->
            val timeSample = when (timeStyle.id) {
                "24h" -> "18:30"
                "24h_seconds" -> "18:30:45"
                "12h" -> "06:30 PM"
                else -> "06:30:45 PM"
            }
            TimestampCameraTimestampFormatOption(
                "${dateStyle.id}_${timeStyle.id}",
                "${dateStyle.label} - $timeSample"
            )
        }
    } + listOf(
        TimestampCameraTimestampFormatOption("ar_weekday_date", "الأحد، 20 ديسمبر 2026"),
        TimestampCameraTimestampFormatOption("hijri_weekday_date", "الأحد، 11 رجب 1448 هـ"),
        TimestampCameraTimestampFormatOption(
            "hijri_gregorian_date",
            "الأحد، 11 رجب 1448هـ، الموافق 20 ديسمبر 2026م"
        )
    )

private val legacyTimestampFormatIds = mapOf(
    "iso_datetime" to "iso_24h_seconds",
    "dmy_dash_datetime" to "dmy_dash_24h_seconds",
    "dmy_slash_datetime" to "dmy_slash_24h",
    "ar_weekday_full" to "ar_weekday_24h",
    "ar_date_full" to "ar_date_24h",
    "ar_weekday_seconds" to "ar_weekday_24h_seconds"
)

internal fun timestampCameraNormalizeTimestampFormat(value: String?): String {
    val candidate = legacyTimestampFormatIds[value] ?: value
    return FIELD_PHOTO_TIMESTAMP_FORMATS.firstOrNull { it.id == candidate }?.id
        ?: FIELD_PHOTO_DEFAULT_TIMESTAMP_FORMAT
}

internal fun timestampCameraTimestampFormatLabel(formatId: String): String {
    return FIELD_PHOTO_TIMESTAMP_FORMATS.firstOrNull { it.id == formatId }?.label
        ?: FIELD_PHOTO_TIMESTAMP_FORMATS.first { it.id == FIELD_PHOTO_DEFAULT_TIMESTAMP_FORMAT }.label
}

private val FIELD_PHOTO_DATE_INPUT_PATTERNS = listOf(
    "yyyy-MM-dd HH:mm:ss",
    "yyyy-MM-dd HH:mm",
    "yyyy-MM-dd'T'HH:mm:ss",
    "yyyy-MM-dd'T'HH:mm",
    "yyyy-MM-dd'T'HH:mm:ss.SSS",
    "yyyy:MM:dd HH:mm:ss",
    "yyyy:MM:dd HH:mm",
    "yyyy-MM-dd",
    "yyyy:MM:dd",
    "dd/MM/yyyy"
)

private fun timestampCameraParseTimestamp(value: String): Date? {
    for (pattern in FIELD_PHOTO_DATE_INPUT_PATTERNS) {
        val parser = SimpleDateFormat(pattern, Locale.US).apply { isLenient = false }
        val position = ParsePosition(0)
        val parsed = parser.parse(value, position)
        if (parsed != null && position.index == value.length) return parsed
    }
    return null
}

private fun timestampCameraFormatHijriDate(date: Date): String {
    val localDate = date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate()
    val hijriDate = HijrahDate.from(localDate)
    val formatter = DateTimeFormatter.ofPattern(
        "EEEE، d MMMM yyyy 'هـ'",
        Locale.forLanguageTag("ar-u-nu-latn")
    )
    return formatter.format(hijriDate)
}

private fun timestampCameraFormatHijriAndGregorianDate(date: Date): String {
    val hijriText = timestampCameraFormatHijriDate(date).replace(" هـ", "هـ")
    val gregorianText = timestampCameraFormatDate(date, "d MMMM yyyy'م'", true)
    return "$hijriText، الموافق $gregorianText"
}

internal fun timestampCameraFormatTimestamp(
    value: String,
    formatId: String,
    showDate: Boolean = true,
    showTime: Boolean = true
): String {
    if (value.isBlank() || (!showDate && !showTime)) return ""
    val date = timestampCameraParseTimestamp(value) ?: return value
    val selectedFormat = timestampCameraNormalizeTimestampFormat(formatId)
    val dateStyle = dateStyles.firstOrNull { selectedFormat.startsWith("${it.id}_") }
    val timeStyle = timeStyles.firstOrNull { selectedFormat.endsWith("_${it.id}") }

    if (!showDate) {
        val selectedTime = timeStyle ?: timeStyles.first()
        return SimpleDateFormat(selectedTime.pattern, Locale.US).format(date)
    }

    if (selectedFormat == "ar_weekday_date") {
        return timestampCameraFormatArabicDate(date, "EEEE، d MMMM yyyy")
    }
    if (selectedFormat == "hijri_weekday_date") {
        return timestampCameraFormatHijriDate(date)
    }
    if (selectedFormat == "hijri_gregorian_date") {
        return timestampCameraFormatHijriAndGregorianDate(date)
    }

    val selectedDateStyle = dateStyle ?: dateStyles.first { it.id == "ar_weekday" }
    val dateText = when (selectedDateStyle.id) {
        "hijri_weekday" -> timestampCameraFormatHijriDate(date)
        "hijri_gregorian" -> timestampCameraFormatHijriAndGregorianDate(date)
        else -> timestampCameraFormatDate(date, selectedDateStyle.datePattern, selectedDateStyle.arabic)
    }
    if (!showTime) return dateText

    val selectedTimeStyle = timeStyle ?: timeStyles.first()
    val timeText = SimpleDateFormat(selectedTimeStyle.pattern, Locale.US).format(date)
    return "$dateText - $timeText"
}

private fun timestampCameraFormatArabicDate(date: Date, pattern: String): String {
    return timestampCameraFormatDate(date, pattern, true)
}

private fun timestampCameraFormatDate(date: Date, pattern: String, arabic: Boolean): String {
    val formatter = SimpleDateFormat(
        pattern,
        if (arabic) Locale.forLanguageTag("ar-u-nu-latn") else Locale.US
    )
    return formatter.format(date)
}

internal fun timestampCameraFormattedTimestampLines(
    value: String,
    formatId: String,
    showDate: Boolean,
    showTime: Boolean
): List<String> {
    val formatted = timestampCameraFormatTimestamp(value, formatId, showDate, showTime)
    return formatted.takeIf { it.isNotBlank() }
        ?.let { listOf("التاريخ والوقت: $it") }
        ?: emptyList()
}

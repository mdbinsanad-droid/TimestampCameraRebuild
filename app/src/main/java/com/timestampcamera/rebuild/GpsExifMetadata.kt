package com.timestampcamera.rebuild

import androidx.exifinterface.media.ExifInterface
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale

internal data class GpsCoordinates(
    val latitude: Double,
    val longitude: Double,
    val altitudeMeters: Double? = null,
    val speedMetersPerSecond: Double? = null
)

/**
 * Writes a complete, internally consistent GPS IFD for an exported JPEG.
 *
 * ExifInterface expects GPS rational values in numerator/denominator form.
 * The source speed is stored internally in meters per second; EXIF speed is
 * written in kilometers per hour with GPSSpeedRef = "K".
 */
internal object GpsExifMetadata {

    private const val SPEED_RATIONAL_SCALE = 1_000L

    private val gpsTags = listOf(
        "GPSVersionID",
        ExifInterface.TAG_GPS_LATITUDE_REF,
        ExifInterface.TAG_GPS_LATITUDE,
        ExifInterface.TAG_GPS_LONGITUDE_REF,
        ExifInterface.TAG_GPS_LONGITUDE,
        ExifInterface.TAG_GPS_ALTITUDE_REF,
        ExifInterface.TAG_GPS_ALTITUDE,
        ExifInterface.TAG_GPS_TIMESTAMP,
        ExifInterface.TAG_GPS_SATELLITES,
        ExifInterface.TAG_GPS_STATUS,
        ExifInterface.TAG_GPS_MEASURE_MODE,
        ExifInterface.TAG_GPS_DOP,
        ExifInterface.TAG_GPS_SPEED_REF,
        ExifInterface.TAG_GPS_SPEED,
        ExifInterface.TAG_GPS_TRACK_REF,
        ExifInterface.TAG_GPS_TRACK,
        ExifInterface.TAG_GPS_IMG_DIRECTION_REF,
        ExifInterface.TAG_GPS_IMG_DIRECTION,
        ExifInterface.TAG_GPS_MAP_DATUM,
        ExifInterface.TAG_GPS_DEST_LATITUDE_REF,
        ExifInterface.TAG_GPS_DEST_LATITUDE,
        ExifInterface.TAG_GPS_DEST_LONGITUDE_REF,
        ExifInterface.TAG_GPS_DEST_LONGITUDE,
        ExifInterface.TAG_GPS_DEST_BEARING_REF,
        ExifInterface.TAG_GPS_DEST_BEARING,
        ExifInterface.TAG_GPS_DEST_DISTANCE_REF,
        ExifInterface.TAG_GPS_DEST_DISTANCE,
        ExifInterface.TAG_GPS_PROCESSING_METHOD,
        ExifInterface.TAG_GPS_AREA_INFORMATION,
        ExifInterface.TAG_GPS_DATESTAMP,
        ExifInterface.TAG_GPS_DIFFERENTIAL
    )

    fun write(exif: ExifInterface, gps: GpsCoordinates?) {
        clear(exif)
        if (gps == null) return

        require(gps.latitude.isFinite() && gps.latitude in -90.0..90.0) {
            "GPS latitude is outside the valid range"
        }
        require(gps.longitude.isFinite() && gps.longitude in -180.0..180.0) {
            "GPS longitude is outside the valid range"
        }

        exif.setAttribute("GPSVersionID", "2.3.0.0")
        exif.setLatLong(gps.latitude, gps.longitude)

        gps.altitudeMeters
            ?.takeIf { it.isFinite() }
            ?.let(exif::setAltitude)

        val speedMetersPerSecond = gps.speedMetersPerSecond
            ?.takeIf { it.isFinite() && it >= 0.0 }

        if (speedMetersPerSecond != null) {
            val speedKilometersPerHour = speedMetersPerSecond * 3.6
            if (speedKilometersPerHour.isFinite()) {
                exif.setAttribute(ExifInterface.TAG_GPS_SPEED_REF, "K")
                exif.setAttribute(
                    ExifInterface.TAG_GPS_SPEED,
                    toExifRational(speedKilometersPerHour)
                )
            }
        }
    }

    fun clear(exif: ExifInterface) {
        gpsTags.filterNotNull().forEach { tag -> exif.setAttribute(tag, null) }
    }

    fun readSpeedMetersPerSecond(exif: ExifInterface): Double? {
        val speed = exif.getAttributeDouble(ExifInterface.TAG_GPS_SPEED, Double.NaN)
        if (!speed.isFinite() || speed < 0.0) return null

        return when (
            exif.getAttribute(ExifInterface.TAG_GPS_SPEED_REF)?.uppercase(Locale.US)
        ) {
            "K" -> speed / 3.6
            "M" -> speed * 0.44704
            "N" -> speed * 0.514444
            else -> null
        }
    }

    private fun toExifRational(value: Double): String {
        val numerator = BigDecimal.valueOf(value)
            .setScale(3, RoundingMode.HALF_UP)
            .movePointRight(3)
            .longValueExact()

        val divisor = gcd(kotlin.math.abs(numerator), SPEED_RATIONAL_SCALE)
        return "${numerator / divisor}/${SPEED_RATIONAL_SCALE / divisor}"
    }

    private fun gcd(first: Long, second: Long): Long {
        var a = first
        var b = second
        while (b != 0L) {
            val remainder = a % b
            a = b
            b = remainder
        }
        return if (a == 0L) 1L else a
    }
}

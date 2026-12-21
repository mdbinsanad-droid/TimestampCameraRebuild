package com.timestampcamera.rebuild

import androidx.exifinterface.media.ExifInterface
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.Base64

class GpsExifMetadataTest {

    /**
     * A tiny valid JPEG fixture encoded as data so local JVM tests do not
     * depend on java.awt/ImageIO, which is not available on Android runtimes.
     */
    private fun createJpeg(): File {
        val jpegBytes = Base64.getDecoder().decode(
            "/9j/4AAQSkZJRgABAQAAAQABAAD/2wBDAAUDBAQEAwUEBAQFBQUGBwwIBwcHBw8LCwkMEQ8SEhEPERETFhwXExQaFRERGCEYGh0dHx8fExciJCIeJBweHx7/2wBDAQUFBQcGBw4ICA4eFBEUHh4eHh4eHh4eHh4eHh4eHh4eHh4eHh4eHh4eHh4eHh4eHh4eHh4eHh4eHh4eHh4eHh4eHh4eHh4eHh4eHh7/wAARCAACAAIDASIAAhEBAxEB/8QAHwAAAQUBAQEBAQEAAAAAAAAAAAECAwQFBgcICQoL/8QAtRAAAgEDAwIEAwUFBAQAAAF9AQIDAAQRBRIhMUEGE1FhByJxFDKBkaEII0KxwRVS0fAkM2JyggkKFhcYGRolJicoKSo0NTY3ODk6Q0RFRkdISUpTVFVWV1hZWmNkZWZnaGlqc3R1dnd3eHl6DhIWGh4iJipKTlJWWl5iZmqKjpKWmp6ipqrKztLW2t7i5usLDxMXGx8jJytLT1NXW19jZ2uHi4+Tl5ufo6erx8vP09fb3+Pn6/8QAHwEAAwEBAQEBAQEBAQAAAAAAAAECAwQFBgcICQoL/8QAtREAAgECBAQDBAcFBAQAAQJ3AAECAxEEBSExBhJBUQdhcRMiMoEIFEKRobHBCSMzUvAVYnLRChYkNOEl8RcYGRomJygpKjU2Nzg5OkNERUZHSElKU1RVVldYWVpjZGVmZ2hpanN0dXZ3eHl6goOEhYaHiImKkpOUlZaXmJmaoqOkpaanqKmqsrO0tba3uLm6wsPExcbHyMnK0tPU1dbX2Nna4uPk5ebn6Onq8vP09fb3+Pn6/9oADAMBAAIRAxEAPwD7LooooA//2Q=="
        )
        return File.createTempFile("timestamp-gps-", ".jpg").apply {
            writeBytes(jpegBytes)
            deleteOnExit()
        }
    }

    @Test
    fun writesCoordinatesAltitudeAndRationalSpeedInExifUnits() {
        val file = createJpeg()
        val exif = ExifInterface(file.absolutePath)

        GpsExifMetadata.write(
            exif,
            GpsCoordinates(
                latitude = 15.123456,
                longitude = 48.123456,
                altitudeMeters = -12.75,
                speedMetersPerSecond = 5.0
            )
        )
        exif.saveAttributes()

        val saved = ExifInterface(file.absolutePath)
        val coordinates = FloatArray(2)
        assertTrue(saved.getLatLong(coordinates))
        assertEquals(15.123456, coordinates[0].toDouble(), 0.00002)
        assertEquals(48.123456, coordinates[1].toDouble(), 0.00002)
        assertEquals(-12.75, saved.getAltitude(Double.NaN), 0.001)
        assertEquals("K", saved.getAttribute(ExifInterface.TAG_GPS_SPEED_REF))
        assertEquals(18.0, saved.getAttributeDouble(ExifInterface.TAG_GPS_SPEED, Double.NaN), 0.001)
        assertEquals(5.0, GpsExifMetadata.readSpeedMetersPerSecond(saved)!!, 0.001)
        assertEquals("2.3.0.0", saved.getAttribute("GPSVersionID"))
    }

    @Test
    fun writesPositiveAltitudeAndZeroSpeed() {
        val file = createJpeg()
        val exif = ExifInterface(file.absolutePath)

        GpsExifMetadata.write(
            exif,
            GpsCoordinates(
                latitude = -15.5,
                longitude = -48.5,
                altitudeMeters = 123.4,
                speedMetersPerSecond = 0.0
            )
        )
        exif.saveAttributes()

        val saved = ExifInterface(file.absolutePath)
        val coordinates = FloatArray(2)
        assertTrue(saved.getLatLong(coordinates))
        assertEquals(-15.5, coordinates[0].toDouble(), 0.00002)
        assertEquals(-48.5, coordinates[1].toDouble(), 0.00002)
        assertEquals(123.4, saved.getAltitude(Double.NaN), 0.001)
        assertEquals(0.0, saved.getAttributeDouble(ExifInterface.TAG_GPS_SPEED, Double.NaN), 0.001)
        assertEquals(0.0, GpsExifMetadata.readSpeedMetersPerSecond(saved)!!, 0.001)
    }

    @Test
    fun clearsAllGpsMetadataWhenExportExcludesLocation() {
        val file = createJpeg()
        val exif = ExifInterface(file.absolutePath)

        GpsExifMetadata.write(
            exif,
            GpsCoordinates(
                latitude = 15.0,
                longitude = 48.0,
                altitudeMeters = 10.0,
                speedMetersPerSecond = 2.0
            )
        )
        GpsExifMetadata.write(exif, null)
        exif.saveAttributes()

        val saved = ExifInterface(file.absolutePath)
        val coordinates = FloatArray(2)
        assertFalse(saved.getLatLong(coordinates))
        assertNull(saved.getAttribute(ExifInterface.TAG_GPS_ALTITUDE))
        assertNull(saved.getAttribute(ExifInterface.TAG_GPS_ALTITUDE_REF))
        assertNull(saved.getAttribute(ExifInterface.TAG_GPS_SPEED))
        assertNull(saved.getAttribute(ExifInterface.TAG_GPS_SPEED_REF))
        assertNull(saved.getAttribute("GPSVersionID"))
    }

    @Test
    fun rejectsInvalidCoordinatesBeforeWritingGps() {
        val file = createJpeg()
        val exif = ExifInterface(file.absolutePath)

        try {
            GpsExifMetadata.write(
                exif,
                GpsCoordinates(latitude = 91.0, longitude = 48.0)
            )
            throw AssertionError("Invalid latitude should be rejected")
        } catch (_: IllegalArgumentException) {
            // Expected.
        }
    }
}

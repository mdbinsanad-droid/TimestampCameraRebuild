package com.timestampcamera.rebuild

import androidx.exifinterface.media.ExifInterface
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

class GpsExifMetadataTest {

    private fun createJpeg(): File {
        val file = File.createTempFile("fieldphoto-gps-", ".jpg")
        val image = BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB)
        check(ImageIO.write(image, "jpg", file)) {
            "The JVM test environment could not create a JPEG fixture"
        }
        file.deleteOnExit()
        return file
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

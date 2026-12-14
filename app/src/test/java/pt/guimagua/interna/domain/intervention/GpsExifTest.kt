package pt.guimagua.interna.domain.intervention

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GpsExifTest {

    @Test
    fun `converts decimal degrees to EXIF rationals`() {
        assertEquals("41/1,26/1,3300/100", GpsExif.toRational(41.4425))
        assertEquals("8/1,17/1,3048/100", GpsExif.toRational(-8.2918))
        assertEquals("0/1,0/1,0/100", GpsExif.toRational(0.0))
    }

    @Test
    fun `rounding to 60 seconds carries to the next minute`() {
        assertEquals("41/1,27/1,0/100", GpsExif.toRational(41.4499999))
    }

    @Test
    fun `references follow the hemisphere`() {
        assertEquals("N", GpsExif.latitudeRef(41.4))
        assertEquals("S", GpsExif.latitudeRef(-1.0))
        assertEquals("E", GpsExif.longitudeRef(2.0))
        assertEquals("W", GpsExif.longitudeRef(-8.29))
    }

    @Test
    fun `rejects coordinates out of range`() {
        assertTrue(GpsExif.isValid(GpsLocation(41.44, -8.29)))
        assertFalse(GpsExif.isValid(GpsLocation(91.0, 0.0)))
        assertFalse(GpsExif.isValid(GpsLocation(0.0, Double.NaN)))
    }
}

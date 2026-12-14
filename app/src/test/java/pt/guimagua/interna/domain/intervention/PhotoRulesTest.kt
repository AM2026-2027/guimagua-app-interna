package pt.guimagua.interna.domain.intervention

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PhotoRulesTest {

    private val folder = "appointments/a1/photos"

    @Test
    fun `storage paths follow D-09 with fixed names for before and after`() {
        assertEquals("$folder/before.jpg", PhotoRules.storagePath("a1", PhotoKind.BEFORE, 123))
        assertEquals("$folder/after.jpg", PhotoRules.storagePath("a1", PhotoKind.AFTER, 123))
        assertEquals("$folder/extra_123.jpg", PhotoRules.storagePath("a1", PhotoKind.EXTRA, 123))
        assertEquals("$folder/signature.png", PhotoRules.signaturePath("a1"))
    }

    @Test
    fun `kindOf reads the file name and ignores other files`() {
        assertEquals(PhotoKind.BEFORE, PhotoRules.kindOf("$folder/before.jpg"))
        assertEquals(PhotoKind.AFTER, PhotoRules.kindOf("$folder/after.jpg"))
        assertEquals(PhotoKind.EXTRA, PhotoRules.kindOf("$folder/extra_99.jpg"))
        assertNull(PhotoRules.kindOf("$folder/signature.png"))
        assertNull(PhotoRules.kindOf("appointments/a1/survey/front.jpg"))
    }

    @Test
    fun `evidence removes duplicates and counts required photos`() {
        val paths = listOf("$folder/before.jpg", "$folder/before.jpg", "$folder/signature.png", "$folder/extra_1.jpg")
        assertEquals(2, PhotoRules.evidence(paths).size)
        assertEquals(1, PhotoRules.requiredAttached(paths))
        assertTrue(PhotoRules.has(paths, PhotoKind.BEFORE))
        assertFalse(PhotoRules.has(paths, PhotoKind.AFTER))
        assertEquals(listOf("$folder/extra_1.jpg"), PhotoRules.extras(paths))
    }

    @Test
    fun `extras are limited`() {
        val paths = (1..PhotoRules.MAX_EXTRAS).map { "$folder/extra_$it.jpg" }
        assertFalse(PhotoRules.canAddExtra(paths))
        assertTrue(PhotoRules.canAddExtra(paths.drop(1)))
    }

    @Test
    fun `sampleSize keeps the image at least as large as the target`() {
        assertEquals(1, PhotoRules.sampleSize(1920, 1080))
        assertEquals(2, PhotoRules.sampleSize(4000, 3000))
        assertEquals(4, PhotoRules.sampleSize(8000, 6000))
        assertEquals(1, PhotoRules.sampleSize(0, 0))
    }

    @Test
    fun `targetSize limits the longest side and keeps the ratio`() {
        assertEquals(1920 to 1440, PhotoRules.targetSize(2000, 1500))
        assertEquals(1080 to 1920, PhotoRules.targetSize(2160, 3840))
        assertEquals(800 to 600, PhotoRules.targetSize(800, 600))
    }

    @Test
    fun `qualities go down from the start to the minimum`() {
        val qualities = PhotoRules.qualities()
        assertEquals(PhotoRules.START_QUALITY, qualities.first())
        assertTrue(qualities.last() >= PhotoRules.MIN_QUALITY)
        assertEquals(qualities.sortedDescending(), qualities)
    }

    @Test
    fun `signature needs enough points and a pad size`() {
        val points = (1..10).map { SignaturePoint(it.toFloat(), it.toFloat()) }
        assertTrue(SignatureRules.isValid(Signature(listOf(points), 300, 150)))
        assertFalse(SignatureRules.isValid(Signature(listOf(points.take(3)), 300, 150)))
        assertFalse(SignatureRules.isValid(Signature(listOf(points), 0, 150)))
    }
}

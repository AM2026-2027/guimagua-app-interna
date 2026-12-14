// O ExifInterface do Android tinha falhas de segurança nas versões antigas (anteriores à 7.0); com minSdk 26
// já não se aplicam, e a versão androidx seria uma dependência nova (fora do plano aprovado).
@file:SuppressLint("ExifInterface")

package pt.guimagua.interna.data.media

import android.annotation.SuppressLint

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import androidx.core.graphics.scale
import pt.guimagua.interna.domain.intervention.GpsExif
import pt.guimagua.interna.domain.intervention.GpsLocation
import pt.guimagua.interna.domain.intervention.PhotoRules
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import javax.inject.Inject

/**
 * Comprime a foto no dispositivo antes do envio (RNF-COM01, máx. 1,5 MB): lê-a já reduzida, endireita-a
 * pela orientação EXIF, limita o lado maior a 1920 px e baixa a qualidade JPEG até caber no limite.
 */
class PhotoCompressor @Inject constructor() {

    fun compress(source: File, target: File, location: GpsLocation?) {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(source.path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw IOException("Foto ilegível")

        val options = BitmapFactory.Options().apply { inSampleSize = PhotoRules.sampleSize(bounds.outWidth, bounds.outHeight) }
        val decoded = BitmapFactory.decodeFile(source.path, options) ?: throw IOException("Foto ilegível")
        var bitmap = scaled(rotated(decoded, orientationOf(source)))

        var bytes = encode(bitmap)
        var attempts = 0
        // Se nem a pior qualidade cabe no limite (caso raro), reduz as dimensões e tenta de novo.
        while (bytes == null && attempts < MAX_SHRINK_ATTEMPTS) {
            bitmap = bitmap.scale((bitmap.width * SHRINK).toInt(), (bitmap.height * SHRINK).toInt())
            bytes = encode(bitmap)
            attempts++
        }
        target.parentFile?.mkdirs()
        target.writeBytes(bytes ?: throw IOException("Foto demasiado grande"))
        location?.takeIf(GpsExif::isValid)?.let { writeGps(target, it) }
    }

    private fun encode(bitmap: Bitmap): ByteArray? = PhotoRules.qualities().firstNotNullOfOrNull { quality ->
        ByteArrayOutputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
            out.toByteArray().takeIf { it.size <= PhotoRules.MAX_BYTES }
        }
    }

    private fun scaled(bitmap: Bitmap): Bitmap {
        val (width, height) = PhotoRules.targetSize(bitmap.width, bitmap.height)
        return if (width == bitmap.width && height == bitmap.height) bitmap else bitmap.scale(width, height)
    }

    private fun orientationOf(file: File): Int =
        runCatching { ExifInterface(file.path).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL) }
            .getOrDefault(ExifInterface.ORIENTATION_NORMAL)

    private fun rotated(bitmap: Bitmap, orientation: Int): Bitmap {
        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> return bitmap
        }
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    /** Carimbo GPS nos metadados da foto. Se falhar, a foto segue sem ele. */
    private fun writeGps(file: File, location: GpsLocation) {
        runCatching {
            ExifInterface(file.path).apply {
                setAttribute(ExifInterface.TAG_GPS_LATITUDE, GpsExif.toRational(location.latitude))
                setAttribute(ExifInterface.TAG_GPS_LATITUDE_REF, GpsExif.latitudeRef(location.latitude))
                setAttribute(ExifInterface.TAG_GPS_LONGITUDE, GpsExif.toRational(location.longitude))
                setAttribute(ExifInterface.TAG_GPS_LONGITUDE_REF, GpsExif.longitudeRef(location.longitude))
                saveAttributes()
            }
        }
    }

    private companion object {
        const val MAX_SHRINK_ATTEMPTS = 3
        const val SHRINK = 0.75f
    }
}

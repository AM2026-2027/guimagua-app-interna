package pt.guimagua.interna.ui.intervention

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import pt.guimagua.interna.domain.intervention.PhotoRules

/** Miniatura de um ficheiro local, lida já reduzida e fora da thread principal. */
@Composable
fun LocalImage(
    preview: LocalPreview,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    /** Lado maior a ler, em píxeis: miniaturas por omissão; mais para ver a imagem em ecrã inteiro. */
    maxDimension: Int = THUMBNAIL_SIZE,
) {
    val bitmap by produceState<ImageBitmap?>(initialValue = null, preview, maxDimension) {
        value = withContext(Dispatchers.IO) { decodeThumbnail(preview.path, maxDimension) }
    }
    val image = bitmap
    if (image == null) {
        Box(modifier)
    } else {
        Image(bitmap = image, contentDescription = contentDescription, modifier = modifier, contentScale = contentScale)
    }
}

private fun decodeThumbnail(path: String, maxDimension: Int): ImageBitmap? = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    val options = BitmapFactory.Options().apply {
        inSampleSize = PhotoRules.sampleSize(bounds.outWidth, bounds.outHeight, maxDimension)
    }
    BitmapFactory.decodeFile(path, options)?.asImageBitmap()
}.getOrNull()

private const val THUMBNAIL_SIZE = 480

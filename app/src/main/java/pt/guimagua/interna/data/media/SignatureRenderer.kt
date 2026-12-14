package pt.guimagua.interna.data.media

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import androidx.core.graphics.createBitmap
import pt.guimagua.interna.domain.intervention.Signature
import java.io.File
import javax.inject.Inject

/** Desenha a assinatura num PNG com fundo branco, para o relatório da intervenção. */
class SignatureRenderer @Inject constructor() {

    fun render(signature: Signature, target: File) {
        val bitmap = createBitmap(signature.width, signature.height)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = STROKE_WIDTH
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        signature.strokes.filter { it.isNotEmpty() }.forEach { stroke ->
            if (stroke.size == 1) {
                canvas.drawPoint(stroke[0].x, stroke[0].y, paint)
            } else {
                val path = Path().apply {
                    moveTo(stroke[0].x, stroke[0].y)
                    stroke.drop(1).forEach { lineTo(it.x, it.y) }
                }
                canvas.drawPath(path, paint)
            }
        }
        target.parentFile?.mkdirs()
        target.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, it) }
        bitmap.recycle()
    }

    private companion object {
        const val STROKE_WIDTH = 6f

        /** O PNG ignora a qualidade (é sem perdas); o valor é só obrigatório na chamada. */
        const val PNG_QUALITY = 100
    }
}

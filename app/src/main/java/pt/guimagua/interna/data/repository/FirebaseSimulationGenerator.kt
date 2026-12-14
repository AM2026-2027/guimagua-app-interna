package pt.guimagua.interna.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.PromptBlockedException
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ResponseStoppedException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ServiceDisabledException
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.storage.FirebaseStorage
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import pt.guimagua.interna.data.media.EvidenceFiles
import pt.guimagua.interna.domain.intervention.PhotoRules
import pt.guimagua.interna.domain.repository.SimulationGenerator
import pt.guimagua.interna.domain.survey.SimulationError
import pt.guimagua.interna.domain.survey.SimulationException
import java.io.File
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException

/**
 * Simulação da piscina com o Firebase AI Logic (D-21): a app envia a foto do local e o pedido ao modelo
 * de imagem através do Firebase, sem chaves de API no código. Cada imagem gerada é cobrada ao projeto
 * (plano Blaze), por isso o limite por vistoria fica nas regras do domínio.
 */
@Singleton
class FirebaseSimulationGenerator @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val storage: FirebaseStorage,
    private val files: EvidenceFiles,
) : SimulationGenerator {

    // Criado só quando é preciso: o técnico nunca chega a usar o modelo.
    private val model: GenerativeModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.TEXT, ResponseModality.IMAGE)
            },
        )
    }

    override suspend fun generate(sitePhotoPath: String, prompt: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val source = loadSitePhoto(sitePhotoPath)
            val response = model.generateContent(
                content {
                    image(source)
                    text(prompt)
                },
            )
            val parts = response.candidates.firstOrNull()?.content?.parts.orEmpty()
            val image = parts.firstNotNullOfOrNull { part ->
                when (part) {
                    is ImagePart -> part.image
                    is InlineDataPart -> BitmapFactory.decodeByteArray(part.inlineData, 0, part.inlineData.size)
                    else -> null
                }
            } ?: throw SimulationException(SimulationError.NO_IMAGE)
            Result.success(save(image))
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            Result.failure(error as? SimulationException ?: SimulationException(error.toSimulationError(), error))
        }
    }

    override fun discard(localPath: String) {
        File(localPath).delete()
    }

    /** A cópia comprimida deste dispositivo, ou o ficheiro do Storage (ex.: foto tirada noutro telemóvel). */
    private suspend fun loadSitePhoto(storagePath: String): Bitmap {
        val preview = files.preview(storagePath)
        val bytes = try {
            if (preview.exists() && preview.length() > 0) {
                preview.readBytes()
            } else {
                storage.reference.child(storagePath).getBytes(PhotoRules.MAX_BYTES).await()
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            throw SimulationException(SimulationError.PHOTO_UNAVAILABLE, error)
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        val options = BitmapFactory.Options().apply {
            inSampleSize = PhotoRules.sampleSize(bounds.outWidth, bounds.outHeight, MAX_INPUT_DIMENSION)
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
            ?: throw SimulationException(SimulationError.PHOTO_UNAVAILABLE)
    }

    private fun save(image: Bitmap): String {
        val dir = File(context.cacheDir, SIMULATIONS_DIR).apply { mkdirs() }
        val file = File(dir, "simulation_${System.currentTimeMillis()}.jpg")
        file.outputStream().use { out ->
            if (!image.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)) throw IOException("Imagem inválida")
        }
        return file.path
    }

    private fun Throwable.toSimulationError(): SimulationError = when (this) {
        is QuotaExceededException -> SimulationError.QUOTA
        is PromptBlockedException, is ResponseStoppedException -> SimulationError.NO_IMAGE
        is ServiceDisabledException, is ServerException -> SimulationError.SERVICE_UNAVAILABLE
        is FirebaseNetworkException, is IOException -> SimulationError.OFFLINE
        else -> if (cause is IOException) SimulationError.OFFLINE else SimulationError.UNKNOWN
    }

    private companion object {
        /** Modelo de imagem do Gemini (Nano Banana 2), D-21. Mudar de modelo é só mudar este nome. */
        const val MODEL_NAME = "gemini-3.1-flash-image"

        /** A foto enviada ao modelo não precisa de mais do que isto (poupa dados móveis). */
        const val MAX_INPUT_DIMENSION = 1536
        const val JPEG_QUALITY = 90
        const val SIMULATIONS_DIR = "simulations"
    }
}

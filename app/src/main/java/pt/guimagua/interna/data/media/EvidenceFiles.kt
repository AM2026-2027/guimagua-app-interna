package pt.guimagua.interna.data.media

import android.content.Context
import androidx.core.content.FileProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/** Ficheiros locais das fotografias: o que a câmara grava e as cópias comprimidas (miniaturas). */
@Singleton
class EvidenceFiles @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    /** Ficheiro vazio para a câmara do sistema e o `content://` que lhe dá acesso (FileProvider). */
    fun newCapture(): Pair<File, String> {
        val dir = File(context.cacheDir, CAPTURES_DIR).apply { mkdirs() }
        val file = File.createTempFile("capture_", ".jpg", dir)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}$AUTHORITY_SUFFIX", file)
        return file to uri.toString()
    }

    /** Cópia local do ficheiro enviado, com o caminho do Storage achatado no nome. */
    fun preview(storagePath: String): File {
        val dir = File(context.cacheDir, PREVIEWS_DIR).apply { mkdirs() }
        return File(dir, storagePath.replace('/', '_'))
    }

    private companion object {
        // Têm de bater com res/xml/file_paths.xml e com o <provider> do AndroidManifest.xml.
        const val CAPTURES_DIR = "captures"
        const val PREVIEWS_DIR = "evidence"
        const val AUTHORITY_SUFFIX = ".fileprovider"
    }
}

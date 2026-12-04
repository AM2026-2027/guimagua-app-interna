package pt.guimagua.interna.domain.intervention

import kotlin.math.max
import kotlin.math.roundToInt

/** Tipo de fotografia da intervenção, deduzido do nome do ficheiro no Storage. */
enum class PhotoKind { BEFORE, AFTER, EXTRA }

data class EvidencePhoto(val path: String, val kind: PhotoKind)

/**
 * Fotografias da intervenção (card #101, D-09, RNF-COM01). Os caminhos seguem a D-09
 * (`appointments/{id}/photos/…`); "Antes" e "Depois" têm nomes fixos, por isso substituir uma foto grava
 * por cima da anterior e não deixa ficheiros órfãos no Storage.
 */
object PhotoRules {
    /** Tamanho máximo de cada foto depois de comprimida (RNF-COM01). */
    const val MAX_BYTES = 1_500_000L

    /** Lado maior da foto comprimida, em píxeis. */
    const val MAX_DIMENSION = 1920

    /** Fotos extra (casa das máquinas, filtros…), para não gastar a quota do Storage. */
    const val MAX_EXTRAS = 4

    const val START_QUALITY = 85
    const val MIN_QUALITY = 45
    const val QUALITY_STEP = 10

    private const val BEFORE_FILE = "before.jpg"
    private const val AFTER_FILE = "after.jpg"
    private const val EXTRA_PREFIX = "extra_"
    private const val SIGNATURE_FILE = "signature.png"

    fun folder(appointmentId: String): String = "appointments/$appointmentId/photos"

    fun storagePath(appointmentId: String, kind: PhotoKind, epochMillis: Long): String = when (kind) {
        PhotoKind.BEFORE -> "${folder(appointmentId)}/$BEFORE_FILE"
        PhotoKind.AFTER -> "${folder(appointmentId)}/$AFTER_FILE"
        PhotoKind.EXTRA -> "${folder(appointmentId)}/$EXTRA_PREFIX$epochMillis.jpg"
    }

    /** A assinatura fica na mesma pasta das fotos, para usar as mesmas regras do Storage (D-09). */
    fun signaturePath(appointmentId: String): String = "${folder(appointmentId)}/$SIGNATURE_FILE"

    /** Tipo da foto pelo nome do ficheiro; `null` para outros ficheiros (assinatura, vistoria…). */
    fun kindOf(path: String): PhotoKind? {
        val name = path.substringAfterLast('/')
        return when {
            name == BEFORE_FILE -> PhotoKind.BEFORE
            name == AFTER_FILE -> PhotoKind.AFTER
            name.startsWith(EXTRA_PREFIX) && name.endsWith(".jpg") -> PhotoKind.EXTRA
            else -> null
        }
    }

    /** Fotos da intervenção guardadas em `photo_paths`, sem repetidos. */
    fun evidence(paths: List<String>): List<EvidencePhoto> =
        paths.distinct().mapNotNull { path -> kindOf(path)?.let { EvidencePhoto(path, it) } }

    fun has(paths: List<String>, kind: PhotoKind): Boolean = evidence(paths).any { it.kind == kind }

    fun extras(paths: List<String>): List<String> =
        evidence(paths).filter { it.kind == PhotoKind.EXTRA }.map { it.path }

    fun canAddExtra(paths: List<String>): Boolean = extras(paths).size < MAX_EXTRAS

    /** Fotos "Antes" e "Depois" já enviadas (0 a 2), para o contador "2/2 anexadas". */
    fun requiredAttached(paths: List<String>): Int =
        listOf(PhotoKind.BEFORE, PhotoKind.AFTER).count { has(paths, it) }

    /**
     * `inSampleSize` para ler a foto já reduzida (potência de 2), sem ficar abaixo de [maxDimension].
     * Poupa memória: uma foto de 12 MP não precisa de ser lida inteira.
     */
    fun sampleSize(width: Int, height: Int, maxDimension: Int = MAX_DIMENSION): Int {
        val largest = max(width, height)
        var sample = 1
        while (largest / (sample * 2) >= maxDimension) sample *= 2
        return sample
    }

    /** Dimensões finais, com o lado maior até [maxDimension] e a mesma proporção. */
    fun targetSize(width: Int, height: Int, maxDimension: Int = MAX_DIMENSION): Pair<Int, Int> {
        val largest = max(width, height)
        if (largest <= maxDimension || largest <= 0) return width to height
        val scale = maxDimension.toDouble() / largest
        return (width * scale).roundToInt().coerceAtLeast(1) to (height * scale).roundToInt().coerceAtLeast(1)
    }

    /** Qualidades JPEG a experimentar, da melhor para a pior, até a foto caber em [MAX_BYTES]. */
    fun qualities(): List<Int> = (START_QUALITY downTo MIN_QUALITY step QUALITY_STEP).toList()
}

package pt.guimagua.interna.domain.intervention

/** Ponto da assinatura, em píxeis do quadro onde foi desenhada. */
data class SignaturePoint(val x: Float, val y: Float)

/** Assinatura desenhada no ecrã: traços e tamanho do quadro (para a desenhar à mesma escala no PNG). */
data class Signature(val strokes: List<List<SignaturePoint>>, val width: Int, val height: Int)

object SignatureRules {
    /** Menos pontos do que isto é um toque acidental, não uma assinatura. */
    const val MIN_POINTS = 8

    fun isValid(signature: Signature): Boolean =
        signature.width > 0 && signature.height > 0 && signature.strokes.sumOf { it.size } >= MIN_POINTS
}

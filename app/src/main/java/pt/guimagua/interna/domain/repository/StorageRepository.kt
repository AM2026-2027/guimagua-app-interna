package pt.guimagua.interna.domain.repository

enum class PhotoCategory { INTERVENTION, SURVEY }

/**
 * Ficheiros só no Firebase Storage (D-09). Todos os métodos devolvem o CAMINHO
 * (nunca um URL), que é o que se guarda no Firestore:
 *  - appointments/{id}/photos/...   (INTERVENTION)
 *  - appointments/{id}/survey/...   (SURVEY)
 *  - appointments/{id}/report.pdf
 *  - appointments/{id}/budget.pdf   (caminho novo)
 * A compressão das fotos é detalhe da implementação.
 */
interface StorageRepository {
    suspend fun uploadPhoto(appointmentId: String, category: PhotoCategory, imageBytes: ByteArray): Result<String>

    suspend fun uploadReportPdf(appointmentId: String, pdfBytes: ByteArray): Result<String>

    suspend fun uploadBudgetPdf(appointmentId: String, pdfBytes: ByteArray): Result<String>
}

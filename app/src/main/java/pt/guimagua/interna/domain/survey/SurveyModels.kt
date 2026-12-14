package pt.guimagua.interna.domain.survey

/** Tipo de projeto da vistoria comercial (`appointments.survey.project_type`, RF-COM01). */
enum class ProjectType(val firestoreValue: String) {
    NEW_BUILD("new_build"),
    RENOVATION("renovation"),
    NEW_CLIENT("new_client");

    companion object {
        fun fromFirestore(value: String?): ProjectType? = entries.firstOrNull { it.firestoreValue == value }
    }
}

/** Forma da piscina pretendida (`appointments.survey.pool_shape`). */
enum class PoolShape(val firestoreValue: String) {
    RECTANGULAR("rectangular"),
    FREEFORM("freeform"),
    ROMAN_STEPS("roman_steps");

    companion object {
        fun fromFirestore(value: String?): PoolShape? = entries.firstOrNull { it.firestoreValue == value }
    }
}

/**
 * Dados da vistoria guardados no agendamento (map `appointments.survey`, campo novo).
 * A foto do local e a simulação escolhida ficam em `photo_paths` (ver [SurveyRules.sitePhotoPath]).
 */
data class Survey(
    val projectType: ProjectType? = null,
    val poolShape: PoolShape? = null,
    val lengthM: Double? = null,
    val widthM: Double? = null,
    val clientWishes: String = "",
    /** Simulações já geradas nesta vistoria (cada uma tem custo, D-21). */
    val simulationsGenerated: Int = 0,
)

/** Motivos para não deixar concluir a vistoria. */
enum class SurveyBlocker {
    NOT_IN_PROGRESS,
    PROJECT_TYPE_MISSING,
    SITE_PHOTO_MISSING,
    DIMENSIONS_INVALID,
}

/** Motivos para não deixar gerar uma simulação. */
enum class SimulationBlocker {
    NOT_IN_PROGRESS,
    SITE_PHOTO_MISSING,
    LIMIT_REACHED,
}

/** Falhas da geração da simulação, sem expor tipos do Firebase. */
enum class SimulationError {
    /** Sem ligação à internet. */
    OFFLINE,

    /** Quota ou orçamento do projeto esgotado. */
    QUOTA,

    /** O modelo recusou o pedido ou não devolveu imagem. */
    NO_IMAGE,

    /** O serviço de IA não está ativo no projeto ou o modelo não existe. */
    SERVICE_UNAVAILABLE,

    /** Não foi possível ler a foto do local (nem a cópia local nem o Storage). */
    PHOTO_UNAVAILABLE,
    UNKNOWN,
}

class SimulationException(val error: SimulationError, cause: Throwable? = null) : Exception(error.name, cause)

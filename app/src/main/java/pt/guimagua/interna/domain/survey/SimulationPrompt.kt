package pt.guimagua.interna.domain.survey

/**
 * Texto enviado ao modelo de imagem junto com a foto do local (D-21). Fica em inglês, a língua em que
 * os modelos respondem melhor; os desejos do cliente seguem como foram escritos (PT-PT).
 * O pedido insiste em manter o espaço real: a simulação serve para o cliente ver a piscina no seu terreno.
 */
object SimulationPrompt {

    fun build(survey: Survey): String = buildString {
        append("Edit this real photo of a client's property. ")
        append(
            when (survey.projectType) {
                ProjectType.RENOVATION, ProjectType.NEW_CLIENT ->
                    "Show the existing swimming pool fully renovated, in the same place. "
                ProjectType.NEW_BUILD, null ->
                    "Add a newly built in-ground swimming pool in the open area of the photo. "
            },
        )
        append(shapeSentence(survey.poolShape))
        dimensionsSentence(survey.lengthM, survey.widthM)?.let(::append)
        append("Use crystal-clear blue water, a light stone coping and a simple paved surround. ")
        append(
            "Keep everything else exactly as it is: the house, walls, plants, terrain, perspective, " +
                "lighting, shadows and weather. Do not add people, text, logos or watermarks. ",
        )
        append("The result must look like a real photograph taken from the same spot.")
        survey.clientWishes.trim().takeIf { it.isNotEmpty() }?.let { wishes ->
            append(" Client wishes (in Portuguese): \"")
            append(wishes.replace("\"", "'"))
            append("\"")
        }
    }

    private fun shapeSentence(shape: PoolShape?): String = when (shape) {
        PoolShape.RECTANGULAR -> "The pool is rectangular. "
        PoolShape.FREEFORM -> "The pool has a freeform, organic shape with curved edges. "
        PoolShape.ROMAN_STEPS -> "The pool is rectangular with Roman steps (a rounded staircase) at one end. "
        null -> "Choose a pool shape that fits the space naturally. "
    }

    /** As medidas só entram quando as duas são conhecidas; uma só não ajuda a proporção. */
    private fun dimensionsSentence(lengthM: Double?, widthM: Double?): String? {
        if (lengthM == null || widthM == null) return null
        return "It measures about ${format(lengthM)} m by ${format(widthM)} m; keep a realistic scale. "
    }

    private fun format(value: Double): String =
        if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()
}

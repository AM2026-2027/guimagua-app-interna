package pt.guimagua.interna.domain.survey

import pt.guimagua.interna.domain.model.AppointmentStatus

/**
 * Regras da vistoria comercial (RF-COM01–03, D-21). A foto do local e a simulação escolhida seguem a D-09
 * (`appointments/{id}/survey/…`) com nomes fixos: substituir grava por cima e não deixa ficheiros órfãos.
 */
object SurveyRules {
    /** Limite das notas sobre o que o cliente pretende. */
    const val CLIENT_WISHES_MAX_LENGTH = 2000

    /** Simulações por vistoria: cada uma tem custo no Firebase AI Logic (D-21). */
    const val MAX_SIMULATIONS = 5

    /** Medidas aceites para a piscina pretendida, em metros. */
    const val MIN_DIMENSION_M = 1.0
    const val MAX_DIMENSION_M = 50.0

    private const val MAX_DIMENSION_INPUT = 5
    private const val SITE_FILE = "site.jpg"
    private const val SIMULATION_FILE = "simulation.jpg"

    fun folder(appointmentId: String): String = "appointments/$appointmentId/survey"

    fun sitePhotoPath(appointmentId: String): String = "${folder(appointmentId)}/$SITE_FILE"

    fun simulationPath(appointmentId: String): String = "${folder(appointmentId)}/$SIMULATION_FILE"

    fun hasSitePhoto(appointmentId: String, photoPaths: List<String>): Boolean = sitePhotoPath(appointmentId) in photoPaths

    fun hasSimulation(appointmentId: String, photoPaths: List<String>): Boolean = simulationPath(appointmentId) in photoPaths

    /** Só se escreve na vistoria enquanto está em curso (como na intervenção). */
    fun isEditable(status: AppointmentStatus?): Boolean = status == AppointmentStatus.IN_PROGRESS

    /** Deixa só algarismos e uma vírgula (ou ponto), com uma casa decimal; ex.: "8,5". */
    fun sanitizeDimension(input: String): String {
        val normalized = input.replace('.', ',').filter { it.isDigit() || it == ',' }
        val integer = normalized.substringBefore(',')
        if (!normalized.contains(',')) return integer.take(MAX_DIMENSION_INPUT)
        val decimals = normalized.substringAfter(',').replace(",", "").take(1)
        return "${integer.take(MAX_DIMENSION_INPUT)},$decimals"
    }

    /** Medida em metros, ou `null` se o campo estiver vazio ou não for um número. */
    fun parseDimension(input: String): Double? =
        input.trim().trimEnd(',').replace(',', '.').takeIf { it.isNotEmpty() }?.toDoubleOrNull()

    /** As medidas são opcionais; quando preenchidas, têm de estar entre 1 e 50 m. */
    fun isDimensionValid(input: String): Boolean {
        if (input.isBlank()) return true
        val value = parseDimension(input) ?: return false
        return value in MIN_DIMENSION_M..MAX_DIMENSION_M
    }

    /** Medida como texto para o campo (ex.: 8.5 → "8,5", 10.0 → "10"). */
    fun formatDimension(value: Double?): String {
        if (value == null) return ""
        val text = if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()
        return text.replace('.', ',')
    }

    /** O que falta para concluir: em curso, tipo de projeto, foto do local enviada e medidas válidas. */
    fun blockers(
        appointmentId: String,
        status: AppointmentStatus?,
        survey: Survey,
        photoPaths: List<String>,
        lengthInput: String,
        widthInput: String,
    ): List<SurveyBlocker> = buildList {
        if (!isEditable(status)) add(SurveyBlocker.NOT_IN_PROGRESS)
        if (survey.projectType == null) add(SurveyBlocker.PROJECT_TYPE_MISSING)
        if (!hasSitePhoto(appointmentId, photoPaths)) add(SurveyBlocker.SITE_PHOTO_MISSING)
        if (!isDimensionValid(lengthInput) || !isDimensionValid(widthInput)) add(SurveyBlocker.DIMENSIONS_INVALID)
    }

    /** Primeiro motivo que impede gerar uma simulação, ou `null` se pode avançar. */
    fun simulationBlocker(
        appointmentId: String,
        status: AppointmentStatus?,
        photoPaths: List<String>,
        simulationsGenerated: Int,
    ): SimulationBlocker? = when {
        !isEditable(status) -> SimulationBlocker.NOT_IN_PROGRESS
        !hasSitePhoto(appointmentId, photoPaths) -> SimulationBlocker.SITE_PHOTO_MISSING
        simulationsGenerated >= MAX_SIMULATIONS -> SimulationBlocker.LIMIT_REACHED
        else -> null
    }

    fun remainingSimulations(simulationsGenerated: Int): Int = (MAX_SIMULATIONS - simulationsGenerated).coerceAtLeast(0)
}

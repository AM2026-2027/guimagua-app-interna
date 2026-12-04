package pt.guimagua.interna.domain.intervention

import pt.guimagua.interna.domain.model.AlertThresholds
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Leituras da água registadas na intervenção. Os intervalos válidos vêm do dicionário de dados
 * (fora deles é erro de integridade); a salinidade não tem regra no dicionário e é opcional.
 */
enum class ReadingKind(val validRange: ClosedFloatingPointRange<Double>, val required: Boolean) {
    PH(6.8..8.2, required = true),
    CHLORINE(0.5..3.0, required = true),
    TEMPERATURE(0.0..45.0, required = true),
    SALINITY(0.0..10.0, required = false),
}

enum class ReadingError { REQUIRED, NOT_A_NUMBER, OUT_OF_RANGE }

/** Valores escritos pelo técnico, tal como estão nos campos (ainda por validar). */
data class ReadingsInput(
    val ph: String = "",
    val chlorine: String = "",
    val temperature: String = "",
    val salinity: String = "",
) {
    fun valueOf(kind: ReadingKind): String = when (kind) {
        ReadingKind.PH -> ph
        ReadingKind.CHLORINE -> chlorine
        ReadingKind.TEMPERATURE -> temperature
        ReadingKind.SALINITY -> salinity
    }

    fun with(kind: ReadingKind, value: String): ReadingsInput = when (kind) {
        ReadingKind.PH -> copy(ph = value)
        ReadingKind.CHLORINE -> copy(chlorine = value)
        ReadingKind.TEMPERATURE -> copy(temperature = value)
        ReadingKind.SALINITY -> copy(salinity = value)
    }
}

object ReadingRules {
    /** Comprimento máximo do que se escreve num campo (ex.: "45,25"). */
    const val MAX_INPUT_LENGTH = 6

    /** Passo dos botões −/+ do pH, como no protótipo. */
    const val PH_STEP = 0.1

    /** Valor de partida do pH quando o campo está vazio e se usa −/+. */
    private const val PH_START = 7.4

    /** Aceita vírgula ou ponto (o teclado em PT-PT usa vírgula). */
    fun parse(input: String): Double? =
        input.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }

    /** Só deixa escrever algarismos e um separador decimal. */
    fun sanitize(input: String): String {
        var separatorSeen = false
        return buildString {
            input.forEach { char ->
                when {
                    char.isDigit() -> append(char)
                    (char == ',' || char == '.') && !separatorSeen -> {
                        separatorSeen = true
                        append(',')
                    }
                }
            }
        }.take(MAX_INPUT_LENGTH)
    }

    /**
     * Erro do valor escrito. Com `requireValue = false` (enquanto o técnico escreve), um campo vazio não é erro;
     * a obrigatoriedade só se verifica ao concluir a intervenção.
     */
    fun validate(kind: ReadingKind, input: String, requireValue: Boolean = false): ReadingError? {
        if (input.isBlank()) return if (requireValue && kind.required) ReadingError.REQUIRED else null
        val value = parse(input) ?: return ReadingError.NOT_A_NUMBER
        return if (value in kind.validRange) null else ReadingError.OUT_OF_RANGE
    }

    /** Intervalo ideal configurado pelo admin (D-11), ou `null` se não houver limiar para esta leitura. */
    fun idealRange(kind: ReadingKind, thresholds: AlertThresholds?): ClosedFloatingPointRange<Double>? {
        if (thresholds == null) return null
        val (min, max) = when (kind) {
            ReadingKind.PH -> thresholds.phMin to thresholds.phMax
            ReadingKind.CHLORINE -> thresholds.chlorineMinPpm to thresholds.chlorineMaxPpm
            ReadingKind.TEMPERATURE -> thresholds.temperatureMinC to thresholds.temperatureMaxC
            ReadingKind.SALINITY -> null to null
        }
        return if (min != null && max != null && min <= max) min..max else null
    }

    /** Valor válido mas fora do ideal: só um aviso, não impede concluir. */
    fun isOutsideIdeal(kind: ReadingKind, input: String, thresholds: AlertThresholds?): Boolean {
        val value = parse(input) ?: return false
        if (value !in kind.validRange) return false
        val ideal = idealRange(kind, thresholds) ?: return false
        return value !in ideal
    }

    /** Botões −/+ do pH: soma o passo e mantém o valor dentro do intervalo válido. */
    fun stepPh(input: String, steps: Int): String {
        val current = parse(input) ?: PH_START
        val next = (current + steps * PH_STEP).coerceIn(ReadingKind.PH.validRange)
        return format(next)
    }

    /** Ex.: 7.35 → "7,35"; 7.4 → "7,4". */
    fun format(value: Double): String =
        BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString().replace('.', ',')
}

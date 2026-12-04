package pt.guimagua.interna.domain.intervention

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToLong

/** Localização do dispositivo no momento da foto. */
data class GpsLocation(val latitude: Double, val longitude: Double)

/**
 * Coordenadas no formato dos metadados EXIF das fotos ("graus/1,minutos/1,segundos×100/100"),
 * para a foto levar o carimbo GPS referido no protótipo.
 */
object GpsExif {
    fun isValid(location: GpsLocation): Boolean =
        location.latitude in -90.0..90.0 && location.longitude in -180.0..180.0 &&
            !location.latitude.isNaN() && !location.longitude.isNaN()

    fun latitudeRef(latitude: Double): String = if (latitude >= 0) "N" else "S"

    fun longitudeRef(longitude: Double): String = if (longitude >= 0) "E" else "W"

    /** Ex.: 41.4425 → "41/1,26/1,3300/100" (41° 26' 33,00"). */
    fun toRational(value: Double): String {
        var degrees = floor(abs(value)).toLong()
        val minutesFull = (abs(value) - degrees) * 60
        var minutes = floor(minutesFull).toLong()
        var hundredths = ((minutesFull - minutes) * 60 * 100).roundToLong()
        // Arredondar 59,995" dá 60": passa para o minuto (e o grau) seguinte.
        if (hundredths >= 6000) {
            hundredths -= 6000
            minutes += 1
        }
        if (minutes >= 60) {
            minutes -= 60
            degrees += 1
        }
        return "$degrees/1,$minutes/1,$hundredths/100"
    }
}

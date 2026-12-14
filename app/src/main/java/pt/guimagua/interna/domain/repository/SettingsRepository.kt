package pt.guimagua.interna.domain.repository

import pt.guimagua.interna.domain.model.AlertThresholds

interface SettingsRepository {
    /** Limiares de alerta (D-11), ou `null` se o admin ainda não os configurou. */
    suspend fun alertThresholds(): Result<AlertThresholds?>
}

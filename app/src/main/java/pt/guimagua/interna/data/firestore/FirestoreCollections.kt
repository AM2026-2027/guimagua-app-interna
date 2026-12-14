package pt.guimagua.interna.data.firestore

/** Nomes das coleções do Firestore (docs/modelo-dados.md do backoffice). */
object FirestoreCollections {
    const val USERS = "users"
    const val CLIENTS = "clients"
    const val POOLS = "pools"
    const val SERVICES = "services"
    const val CONSUMABLES = "consumables"
    const val APPOINTMENTS = "appointments"
    const val TICKETS = "tickets"
    const val POOL_READINGS = "pool_readings"
    const val SETTINGS = "settings"

    /** Documento único dentro de `settings` (D-11). */
    const val ALERT_THRESHOLDS_DOC = "alert_thresholds"
}

package pt.guimagua.interna.ui.agenda

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri

/**
 * Abre a morada numa app de navegação. O `geo:` deixa escolher entre o Google Maps e o Waze quando
 * os dois estão instalados; sem nenhuma app, abre o Google Maps no browser.
 */
fun Context.openInMaps(address: String) {
    val query = Uri.encode(address)
    try {
        startActivity(Intent(Intent.ACTION_VIEW, "geo:0,0?q=$query".toUri()))
    } catch (_: ActivityNotFoundException) {
        startOrIgnore(Intent(Intent.ACTION_VIEW, "https://www.google.com/maps/search/?api=1&query=$query".toUri()))
    }
}

/** Abre o marcador com o número já escrito (não precisa da permissão de chamadas). */
fun Context.dialPhone(phone: String) {
    startOrIgnore(Intent(Intent.ACTION_DIAL, "tel:${Uri.encode(phone)}".toUri()))
}

// Ex.: tablet sem marcador. Não há nada útil a fazer além de não rebentar a app.
private fun Context.startOrIgnore(intent: Intent) {
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
    }
}

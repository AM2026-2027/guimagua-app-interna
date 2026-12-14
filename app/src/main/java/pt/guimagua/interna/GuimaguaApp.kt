package pt.guimagua.interna

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import pt.guimagua.interna.core.di.AppCheckSetup

/** Ponto de entrada da app: inicializa o grafo de dependências do Hilt e o App Check (P-02). */
@HiltAndroidApp
class GuimaguaApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Antes de qualquer chamada ao Firebase, para os pedidos (incluindo o AI Logic) levarem o token.
        AppCheckSetup.install()
    }
}

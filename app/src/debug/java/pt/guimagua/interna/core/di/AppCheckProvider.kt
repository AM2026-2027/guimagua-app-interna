package pt.guimagua.interna.core.di

import com.google.firebase.appcheck.AppCheckProviderFactory
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

/**
 * Builds de debug: fornecedor de depuração. No primeiro arranque, o logcat mostra
 * "Enter this debug secret into the allow list in the Firebase Console": esse token regista-se
 * na consola (App Check › Apps › Gerir tokens de depuração), um por dispositivo. Não vai para o Git.
 */
fun appCheckProviderFactory(): AppCheckProviderFactory = DebugAppCheckProviderFactory.getInstance()

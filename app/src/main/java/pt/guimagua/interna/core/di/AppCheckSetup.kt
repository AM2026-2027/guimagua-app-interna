package pt.guimagua.interna.core.di

import com.google.firebase.Firebase
import com.google.firebase.appcheck.appCheck

/**
 * App Check (P-02): cada pedido ao Firebase leva um token que prova que vem desta app.
 * O fornecedor depende do tipo de build ([appCheckProviderFactory], em `src/debug` e `src/release`).
 * Enquanto a obrigatoriedade estiver desligada na consola, os pedidos sem token continuam a passar.
 */
object AppCheckSetup {
    fun install() {
        Firebase.appCheck.installAppCheckProviderFactory(appCheckProviderFactory())
    }
}

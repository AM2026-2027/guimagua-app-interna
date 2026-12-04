// Ficheiro de build da raiz: só declara os plugins, cada módulo aplica os que precisa.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.google.services) apply false
}

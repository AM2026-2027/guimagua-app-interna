plugins {
    alias(libs.plugins.android.application) apply false
    // Mantém outros alias que já lá tenhas (ex.: kotlin.compose) e adiciona apenas esta linha:
    id("com.google.gms.google-services") version "4.4.2" apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt) apply false

}
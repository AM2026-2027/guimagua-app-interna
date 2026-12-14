import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    // Precisa de app/google-services.json (descarregado da consola do Firebase, não vai para o Git).
    alias(libs.plugins.google.services)
    alias(libs.plugins.firebase.crashlytics)
}

// Base dos emails da equipa (D-16), igual ao VITE_STAFF_EMAIL_BASE do backoffice.
// Vem do local.properties (`staffEmailBase=...`), que não vai para o Git, ou da propriedade Gradle `staffEmailBase`.
val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}
val staffEmailBase: String = (localProperties.getProperty("staffEmailBase")
    ?: providers.gradleProperty("staffEmailBase").orNull
    ?: "")
    .trim()
    .trim('"', '\'')
    .trim()

android {
    namespace = "pt.guimagua.interna"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "pt.guimagua.interna"
        // 26 (Android 8): java.time disponível sem desugaring.
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"

        buildConfigField("String", "STAFF_EMAIL_BASE", "\"$staffEmailBase\"")
    }

    buildTypes {
        debug {
            // Os erros dos testes em debug não vão para o Crashlytics.
            manifestPlaceholders["crashlyticsEnabled"] = false
        }
        release {
            manifestPlaceholders["crashlyticsEnabled"] = true
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    testOptions {
        // Permite usar classes do SDK Android (ex.: Timestamp do Firebase) nos testes unitários na JVM.
        unitTests.isReturnDefaultValues = true
    }
    lint {
        // O CI falha com erros de lint; os avisos ficam no relatório.
        abortOnError = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.navigation.compose)

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.firebase.storage)
    implementation(libs.firebase.crashlytics)
    implementation(libs.firebase.ai)
    // P-02: App Check. Debug usa o fornecedor de depuração (token registado na consola); release usa o Play Integrity.
    implementation(libs.firebase.appcheck.playintegrity)
    debugImplementation(libs.firebase.appcheck.debug)
    implementation(libs.kotlinx.coroutines.play.services)

    testImplementation(libs.junit)
}

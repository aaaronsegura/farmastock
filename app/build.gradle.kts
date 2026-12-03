plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

// URL del backend y modo simulado, configurables en gradle.properties (ver README.md)
val apiBaseUrl: String = providers.gradleProperty("farmastock.apiUrl")
    .getOrElse("https://farmastock-api.onrender.com/")
val fakeBackendInDebug: Boolean = providers.gradleProperty("farmastock.fakeBackend")
    .getOrElse("false").toBoolean()

android {
    namespace = "cl.inacap.farmastock"
    compileSdk = 35

    defaultConfig {
        applicationId = "cl.inacap.farmastock"
        minSdk = 26 // java.time disponible sin desugaring
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Siempre HTTPS (RNF-05). Debe terminar en "/".
        require(apiBaseUrl.startsWith("https://") && apiBaseUrl.endsWith("/")) {
            "farmastock.apiUrl debe usar https:// y terminar en /"
        }
        buildConfigField("String", "API_BASE_URL", "\"$apiBaseUrl\"")
    }

    buildTypes {
        debug {
            // Por defecto usa la API real en Render. Con farmastock.fakeBackend=true vuelve al servidor simulado.
            buildConfigField("boolean", "USE_FAKE_BACKEND", fakeBackendInDebug.toString())
        }
        release {
            buildConfigField("boolean", "USE_FAKE_BACKEND", "false")
            isMinifyEnabled = false // activar con reglas ProGuard antes de la entrega final
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

// Exporta el esquema de Room (sirve como evidencia del modelo de datos y para migraciones)
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.google.material) // solo para el tema XML Material3 de la Activity

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    debugImplementation(libs.androidx.compose.ui.tooling)

    // DI
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.hilt.navigation.compose)

    // Tareas en segundo plano: sincronización y alertas diarias
    implementation(libs.androidx.work.runtime)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)

    // Room (fuente de verdad local / offline)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    // Red
    implementation(libs.retrofit)
    implementation(libs.retrofit.kotlinx.serialization)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)

    // Escaneo de códigos de barras (el modelo va empaquetado: funciona sin internet)
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    implementation(libs.mlkit.barcode.scanning)

    // Sesión cifrada
    implementation(libs.androidx.security.crypto)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.kotlinx.coroutines.test)
}

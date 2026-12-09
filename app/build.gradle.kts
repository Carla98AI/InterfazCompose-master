
/*
 * ARCHIVO: build.gradle.kts (Module :app)
 *
 * FUNCIÓN:
 * Configura la compilación de la aplicación Android.
 *
 * CONEXIÓN:
 * Jetpack Compose, Room, WorkManager,camara(106) Retrofit y Gson.
 *
 * IMPORTANTE:
 * Define las versiones de Android y las librerías
 * necesarias para ejecutar el proyecto Rincón Sur..
 */

import java.util.Properties
//firma: 38-43 -- 89–101: signingConfigs -- 106–136: conf debug y release.
//retrofit: 227 -> fittingroomapi.

// PLUGINS: habilitan herramientas para construir la app.
plugins {

    // ANDROID: permite compilar una aplicación Android.
    alias(libs.plugins.android.application)

    // KOTLIN: permite desarrollar la app con Kotlin.
    alias(libs.plugins.kotlin.android)

    // COMPOSE: habilita el compilador de Jetpack Compose.
    alias(libs.plugins.kotlin.compose)

    // KSP: genera código a partir de anotaciones.
    // CONEXIÓN: Room utiliza KSP para generar implementaciones.
    alias(libs.plugins.kotlin.ksp)

    // KOVER: mide la cobertura de las pruebas unitarias.
    alias(libs.plugins.kover)
}

// FIRMA: lee la ubicación y las claves del .jks desde keystore.properties.
// CONEXIÓN: keystore/rincon-sur-release.jks, en la raíz del proyecto.
val keystoreProperties = Properties().apply {
    val file = rootProject.file("keystore.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

// API BASE URL: dirección del backend Spring Boot.
// 10.0.2.2 es el computador visto desde el emulador. Para un teléfono físico:
// gradlew assembleRelease -PapiBaseUrl=http://IP_DEL_COMPUTADOR:8080/
val apiBaseUrl: String =
    (project.findProperty("apiBaseUrl") as String?) ?: "http://10.0.2.2:8080/"

// ANDROID: configuración general de la aplicación.
android {

    // NAMESPACE: espacio de nombres del código generado.
    namespace = "com.example.interfazcompose"

    // COMPILE SDK: versión de Android usada para compilar.
    compileSdk = 36

    // DEFAULT CONFIG: configuración base de la aplicación.
    defaultConfig {

        // APPLICATION ID: identificador único de la app.
        applicationId = "com.example.interfazcompose"

        // MIN SDK: Android mínimo compatible (API 24).
        minSdk = 24

        // TARGET SDK: versión objetivo de Android (API 36).
        targetSdk = 36

        // VERSION CODE: número interno de versión.
        versionCode = 3

        // VERSION NAME: versión visible para el usuario.
        versionName = "2.1"

        // TEST RUNNER: ejecuta pruebas instrumentadas.
        testInstrumentationRunner =
            "androidx.test.runner.AndroidJUnitRunner"

        // BUILDCONFIG: deja la URL del backend disponible en el código.
        // CONEXIÓN: ApiProvider en FittingRoomApi.kt.
        buildConfigField("String", "API_BASE_URL", "\"$apiBaseUrl\"")
    }


// SIGNING CONFIGS: firma digital del APK con el archivo .jks.
    signingConfigs {
        create("release") {
            storeFile = rootProject.file(
                keystoreProperties.getProperty(
                    "storeFile",
                    "keystore/rincon-sur-release.jks"
                )
            )
            storePassword = keystoreProperties.getProperty("storePassword")
            keyAlias = keystoreProperties.getProperty("keyAlias")
            keyPassword = keystoreProperties.getProperty("keyPassword")
        }
    }

// BUILD TYPES: configura las versiones de compilación.
    buildTypes {

        // DEBUG: configuración para desarrollo y pruebas.
        debug {

            // FIRMA: utiliza el mismo JKS que la versión release.
            // Evita conflictos de firma al ejecutar Run desde Android Studio.
            signingConfig = signingConfigs.getByName("release")

            // DEBUGGABLE: permite depurar la aplicación.
            isDebuggable = true

            // MINIFY: no reduce ni ofusca el código.
            isMinifyEnabled = false
        }

        // RELEASE: configuración para distribuir la app.
        release {

            // FIRMA: el APK release se firma con el .jks del proyecto.
            signingConfig = signingConfigs.getByName("release")

            // MINIFY: no reduce ni ofusca el código.
            isMinifyEnabled = false

            // PROGUARD: archivos de reglas de optimización.
            proguardFiles(
                getDefaultProguardFile(
                    "proguard-android-optimize.txt"
                ),
                "proguard-rules.pro"
            )
        }
    }


    // COMPILE OPTIONS: compatibilidad con Java 11.
    compileOptions {

        sourceCompatibility = JavaVersion.VERSION_11

        targetCompatibility = JavaVersion.VERSION_11
    }

    // KOTLIN OPTIONS: genera bytecode compatible con Java 11.
    kotlinOptions {
        jvmTarget = "11"
    }

    // BUILD FEATURES: habilita interfaces con Compose.
    buildFeatures {
        compose = true

        // BUILDCONFIG: genera la clase con API_BASE_URL.
        buildConfig = true
    }

    // TEST OPTIONS: las pruebas unitarias corren en la JVM, sin emulador.
    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

// KOVER: la cobertura se mide sobre la lógica de la app
// (ViewModel, Repository y reglas de dominio), no sobre pantallas Compose.
kover {
    reports {
        filters {
            includes {
                classes(
                    "com.example.interfazcompose.ui.viewmodel.*",
                    "com.example.interfazcompose.data.repository.*",
                    "com.example.interfazcompose.domain.*"
                )
            }
        }
    }
}

// DEPENDENCIES: librerías utilizadas por la aplicación.
dependencies {

    // ==========================================
// CÁMARA: DEPENDENCIAS
// ==========================================

// Funcionalidades principales de CameraX.
    implementation(libs.androidx.camera.core)

// Comunicación con el hardware de cámara.
    implementation(libs.androidx.camera.camera2)

// Vincula la cámara con el ciclo de vida.
    implementation(libs.androidx.camera.lifecycle)

// Componentes para visualizar la cámara.
    implementation(libs.androidx.camera.view)

    // CORE KTX(camara): funciones de Android adaptadas a Kotlin.
    implementation(libs.androidx.core.ktx)


    // ACTIVITY COMPOSE(camara): integra Compose con MainActivity.
    implementation(libs.androidx.activity.compose)

    // COMPOSE BOM: coordina versiones de librerías Compose.
    implementation(platform(libs.androidx.compose.bom))

    // ANIMATIONCOMPOSE UI: componentes base de la interfaz.
    implementation(libs.androidx.compose.ui)

    // ANIMATION GRAPHICS: herramientas gráficas para Compose.
    implementation(libs.androidx.compose.ui.graphics)

    // PREVIEW: permite previsualizar interfaces.
    implementation(libs.androidx.compose.ui.tooling.preview)

    // ANIMATION MATERIAL 3: componentes visuales de la aplicación.(importadas en home screen)
    implementation(libs.androidx.compose.material3)

    // ICONS: iconos para la interfaz de usuario.
    implementation(libs.androidx.compose.icons)

    //DEPENDENCIAS DE ROOM.

    // ROOM RUNTIME: motor de persistencia local.
    implementation(libs.androidx.room.runtime)

    // ROOM KTX: integración de Room con Kotlin y corrutinas.
    implementation(libs.androidx.room.ktx)

    // ROOM COMPILER: genera implementaciones de DAO y BD.
    ksp(libs.androidx.room.compiler)

    // LIFECYCLE-ROOM: componentes vinculados al ciclo de vida.
    implementation(libs.androidx.lifecycle.runtime.ktx)

    // WORKMANAGER: programa trabajos en segundo plano.
    // CONEXIÓN: OccupancyAlertWorker.kt.
    implementation(libs.androidx.work.runtime)

    // RETROFIT: permite realizar solicitudes HTTP al backend.
    // CONEXIÓN: FittingRoomApi.kt.
    implementation(libs.retrofit.core)

    // RETROFIT GSON: convierte JSON en objetos Kotlin.
    implementation(libs.retrofit.gson)

    // GSON: serializa y deserializa datos JSON.
    implementation(libs.gson)

    // JUNIT: pruebas unitarias.
    testImplementation(libs.junit)

    // MOCKK: crea dobles de prueba del DAO, la API y los repositorios.
    testImplementation(libs.mockk)

    // COROUTINES TEST: permite probar funciones suspend y StateFlow.
    testImplementation(libs.kotlinx.coroutines.test)

    // ANDROIDX JUNIT: pruebas instrumentadas de Android.
    androidTestImplementation(libs.androidx.junit)

    // ESPRESSO: pruebas de interacción con la interfaz.
    androidTestImplementation(libs.androidx.espresso.core)


    // COMPOSE TEST: pruebas de componentes Compose.
    androidTestImplementation(
        libs.androidx.compose.ui.test.junit4
    )

    // UI TOOLING: herramientas de diseño y depuración.
    debugImplementation(libs.androidx.compose.ui.tooling)

    // TEST MANIFEST: soporte para pruebas de Compose.
    debugImplementation(
        libs.androidx.compose.ui.test.manifest
    )
}


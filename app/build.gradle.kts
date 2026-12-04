import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

// Datos de la firma del APK release: ruta del .jks, alias y claves. Viven en keystore.properties, en la raíz
// del proyecto. Para el EFT la llave (app/junta-zaror-eft.jks) y este archivo van en el repositorio, como pide la
// pauta. Si el archivo no está, el release se genera sin firmar y se firma a mano desde Android Studio.
val propiedadesFirma = Properties().apply {
    val archivo = rootProject.file("keystore.properties")
    if (archivo.exists()) archivo.inputStream().use { load(it) }
}

android {
    namespace = "com.example.appjuntavecinos"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.appjuntavecinos"
        minSdk = 24
        // No visto en clase: con 37 y un emulador Android 17, el sistema bloquea las conexiones a la
        // red local (10.0.2.2) sin un permiso especial. El ejemplo del docente usa 36.
        targetSdk = 36
        versionCode = 3
        versionName = "1.2"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Dirección del servidor. Por defecto es la del emulador (10.0.2.2 es el computador visto desde él).
        // Para un teléfono real se compila con: gradlew assembleDebug -PurlServidor=http://IP-DEL-COMPUTADOR:9090/
        // No visto en clase: buildConfigField crea una constante en BuildConfig a partir de una propiedad de Gradle.
        val urlServidor = (project.findProperty("urlServidor") as String?) ?: "http://10.0.2.2:9090/"
        buildConfigField("String", "URL_SERVIDOR", "\"$urlServidor\"")
    }

    // La firma se vio en clase con el asistente de Android Studio. No visto en clase: escribirla aquí, para que
    // gradlew assembleRelease genere el APK ya firmado
    signingConfigs {
        create("release") {
            if (!propiedadesFirma.isEmpty) {
                storeFile = file(propiedadesFirma.getProperty("storeFile"))
                storePassword = propiedadesFirma.getProperty("storePassword")
                keyAlias = propiedadesFirma.getProperty("keyAlias")
                keyPassword = propiedadesFirma.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        // No visto en clase: JaCoCo viene incluido en el plugin de Android. Mide qué parte del código recorren las
        // pruebas unitarias. El informe se genera con: gradlew createDebugUnitTestCoverageReport
        debug {
            enableUnitTestCoverage = true
        }
        release {
            if (!propiedadesFirma.isEmpty) {
                signingConfig = signingConfigs.getByName("release")
            }
            optimization {
                enable = true
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    testOptions {
        unitTests.all {
            it.useJUnitPlatform()
        }
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material3.adaptive.navigation.suite)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3.windowsizeclass)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.coil.compose)
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.okhttp)
    // No visto en clase (lo integramos con permiso del docente): ZXing, lector de Google, CameraX y ML Kit, para el código QR.
    implementation(libs.zxing.core)
    implementation(libs.play.services.code.scanner)
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    implementation(libs.google.mlkit.barcode.scanning)
    testImplementation(libs.junit)
    // Visto en clase (Guía 15): Kotest para los ViewModel y la lógica, MockK para los objetos falsos y coroutines-test para probar corrutinas.
    testImplementation(libs.kotest.runner.junit5)
    testImplementation(libs.kotest.assertions.core)
    testImplementation(libs.mockk)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
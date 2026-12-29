import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// ---------------------------------------------------------------------------
// Versionamento dinâmico:
//   -PversionCode=123 -PversionName=0.3.2   (via CLI, usado no CI)
//   ou variáveis de ambiente VERSION_CODE / VERSION_NAME
//   fallback seguro para build local.
// ---------------------------------------------------------------------------
val versionCodeValue: Int =
    (project.findProperty("versionCode") as String?)?.toIntOrNull()
        ?: System.getenv("VERSION_CODE")?.toIntOrNull()
        ?: 5
val versionNameValue: String =
    (project.findProperty("versionName") as String?)
        ?: System.getenv("VERSION_NAME")
        ?: "0.5.0"

// ---------------------------------------------------------------------------
// Keystore de release: lida de variáveis de ambiente (CI/GitHub Secrets)
// ou de um arquivo local keystore.properties (NUNCA commitado):
//   KEYSTORE_PATH=/caminho/securelink-release.jks
//   KEYSTORE_PASSWORD=...
//   KEY_ALIAS=securelink
//   KEY_PASSWORD=...
// ---------------------------------------------------------------------------
val keystoreProps = Properties().apply {
    val propsFile = rootProject.file("keystore.properties")
    if (propsFile.exists()) {
        propsFile.inputStream().use { load(it) }
    }
}
fun signingProp(name: String): String? =
    System.getenv(name) ?: keystoreProps.getProperty(name)

android {
    namespace = "com.securelink"
    compileSdk = 34

    defaultConfig {
        // applicationId FIXO e único — trocar quebraria updates sobre versões instaladas
        applicationId = "com.securelink"
        minSdk = 24
        targetSdk = 34
        versionCode = versionCodeValue
        versionName = versionNameValue
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("release") {
            val ksPath = signingProp("KEYSTORE_PATH") ?: "keystore/release.jks"
            storeFile = file(ksPath)
            storePassword = signingProp("KEYSTORE_PASSWORD")
            keyAlias = signingProp("KEY_ALIAS")
            keyPassword = signingProp("KEY_PASSWORD")
            storeType = signingProp("KEYSTORE_TYPE") ?: "JKS"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            // Release público SEMPRE assinado com a keystore de release (secrets)
            signingConfig = signingConfigs.getByName("release")
        }
        debug {
            isMinifyEnabled = false
            isDebuggable = true
            // debug local usa a debug keystore padrão do Android (~/.android/debug.keystore)
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        viewBinding = true
    }

    packagingOptions {
        resources {
            excludes += "/META-INF/*"
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.appcompat:appcompat:1.6.1")
    implementation("com.google.android.material:material:1.11.0")
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.7.0")
    implementation("androidx.lifecycle:lifecycle-livedata-ktx:2.7.0")

    // Embedded PSL (ICANN + PRIVATE); no DNS or network lookups.
    implementation("com.google.guava:guava:33.5.0-android")

    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.7.3")

    // JSON parsing
    implementation("com.google.code.gson:gson:2.10.1")
    implementation("org.json:json:20231013")

    // WorkManager (atualização blocklist + check de navegador padrão)
    implementation("androidx.work:work-runtime-ktx:2.9.0")

    // QR Shield: ZXing (Apache-2.0) — scanner de câmera + decode offline de imagens
    implementation("com.journeyapps:zxing-android-embedded:4.3.0")
    implementation("com.google.zxing:core:3.5.3")

    // DataStore
    implementation("androidx.datastore:datastore-preferences:1.0.0")

    // Testes
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1")
}

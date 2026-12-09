plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Versión de la carcasa nativa. Si un bundle pide un "nativo" mayor que este,
// el móvil no lo aplica y hay que instalar un APK nuevo.
val nativo = 1

val ficheroFirma = rootProject.file("firma.jks")

android {
    namespace = "es.fran.lacuenta"
    compileSdk = 35

    defaultConfig {
        applicationId = "es.fran.lacuenta"
        minSdk = 26
        targetSdk = 35
        versionCode = nativo
        versionName = "1.$nativo"
        buildConfigField("int", "NATIVO", "$nativo")
    }

    buildFeatures { buildConfig = true }

    signingConfigs {
        if (ficheroFirma.exists()) {
            create("propia") {
                storeFile = ficheroFirma
                storePassword = System.getenv("FIRMA_PASS") ?: ""
                keyAlias = "lacuenta"
                keyPassword = System.getenv("FIRMA_PASS") ?: ""
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            // Con firma propia si hay keystore; si no, con la de depuración
            // para que el APK se pueda instalar igualmente.
            signingConfig = signingConfigs.findByName("propia")
                ?: signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.webkit:webkit:1.12.1")
}

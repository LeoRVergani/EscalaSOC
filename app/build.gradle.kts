import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
}

val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.exists()) {
        keystorePropertiesFile.inputStream().use { load(it) }
    }
}

// Config não-secreta do provedor Microsoft/Entra ID do Firebase Auth (seção 7 da FASE 7K-3C):
// Tenant ID não é segredo, mas ainda não temos um valor real (MICROSOFT_TENANT_PENDENTE) — sem
// este arquivo, o campo fica vazio e o app trata isso como "configuração ausente" em runtime.
val entraPropertiesFile = rootProject.file("entra.properties")
val entraProperties = Properties().apply {
    if (entraPropertiesFile.exists()) {
        entraPropertiesFile.inputStream().use { load(it) }
    }
}

// FASE 7K-3D: decide se o build debug fala com o Firebase Emulator (laboratório
// já validado, default) ou com o Firebase real de app/src/debug/google-services.json
// (hoje staging, escala-ici-staging). Não usa BuildConfig.DEBUG para essa decisão —
// DEBUG continua significando só "build depurável", nunca "usar Emulator".
val firebaseEnvPropertiesFile = rootProject.file("firebase-env.properties")
val firebaseEnvProperties = Properties().apply {
    if (firebaseEnvPropertiesFile.exists()) {
        firebaseEnvPropertiesFile.inputStream().use { load(it) }
    }
}
val firebaseUseEmulator = firebaseEnvProperties.getProperty("FIREBASE_USE_EMULATOR", "true")

android {
    namespace = "br.com.leorvergani.escalasoc"
    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "br.com.leorvergani.escalasoc"
        minSdk = 28
        targetSdk = 36
        versionCode = 37
        versionName = "1.20.8"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField(
            "String",
            "MICROSOFT_ENTRA_TENANT_ID",
            "\"${entraProperties.getProperty("tenantId", "")}\""
        )
    }

    signingConfigs {
        if (keystorePropertiesFile.exists()) {
            create("update") {
                storeFile = file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            // app/src/debug/google-services.json (hoje: escala-ici-staging) é
            // sempre a identidade Firebase do build debug. firebase-env.properties
            // decide só se o SDK é redirecionado para o Emulator local por cima
            // disso — ver EscalaIciFirebaseConfig.configureIfNeeded().
            buildConfigField("boolean", "FIREBASE_USE_EMULATOR", firebaseUseEmulator)
            if (keystorePropertiesFile.exists()) {
                signingConfig = signingConfigs.getByName("update")
            }
        }
        release {
            buildConfigField("boolean", "FIREBASE_USE_EMULATOR", "false")
            optimization {
                enable = false
            }
            if (keystorePropertiesFile.exists()) {
                signingConfig = signingConfigs.getByName("update")
            }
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
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.fragment)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.apache.poi)
    implementation(libs.apache.poi.ooxml)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.firestore)
    implementation(libs.firebase.auth)
    implementation(libs.msal) {
        exclude(group = "io.opentelemetry", module = "opentelemetry-bom")
        exclude(group = "com.microsoft.device.display", module = "display-mask")
    }
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}

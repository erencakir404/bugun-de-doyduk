import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
}

val keystorePropsFile = rootProject.file("keystore.properties")
val keystoreProps = Properties().apply {
    if (keystorePropsFile.exists()) {
        keystorePropsFile.inputStream().use { load(it) }
    }
}
fun escapeBuildConfig(raw: String): String =
    "\"" + raw.replace("\\", "\\\\").replace("\"", "\\\"") + "\""
// SIFIR-SIR MİMARİSİ (v0.17.0): Hiçbir AI33 API anahtarı veya ses kimliği APK/DEX içine gömülmez!
// Uzak ses sentezi yalnızca Firebase App Check (Play Integrity) doğrulamalı sunucu proxy'si üzerinden çalışır.
val defaultTtsProxyUrl = "https://europe-west3-bugun-de-doyduk.cloudfunctions.net/ttsProxy"
val appLastUpdateDate: String = LocalDate.now(ZoneId.of("Europe/Istanbul"))
    .format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))
val hasReleaseSigning = keystorePropsFile.exists() &&
    !keystoreProps.getProperty("storeFile").isNullOrBlank() &&
    !keystoreProps.getProperty("storePassword").isNullOrBlank() &&
    !keystoreProps.getProperty("keyAlias").isNullOrBlank() &&
    !keystoreProps.getProperty("keyPassword").isNullOrBlank()

android {
    namespace = "com.erencakir.bugundedoyduk"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.erencakir.bugundedoyduk"
        minSdk = 26
        targetSdk = 37
        versionCode = 31
        versionName = "0.19.0"

        buildConfigField("String", "DEFAULT_AI33_BASE_URL", escapeBuildConfig("https://api.ai33.pro"))
        buildConfigField("String", "DEFAULT_AI33_KEY_VAULT", escapeBuildConfig(""))
        buildConfigField("String", "DEFAULT_AI33_VOICE_VAULT", escapeBuildConfig(""))
        buildConfigField("String", "DEFAULT_AI33_VOICE_NAME", escapeBuildConfig(""))
        buildConfigField("String", "DEFAULT_AI33_SPEED", escapeBuildConfig("1.00"))
        buildConfigField("boolean", "DEFAULT_AI33_USE_REMOTE", "false")
        buildConfigField("String", "TTS_PROXY_URL", escapeBuildConfig(defaultTtsProxyUrl))
        buildConfigField("String", "APP_LAST_UPDATE_DATE", escapeBuildConfig(appLastUpdateDate))

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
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
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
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

    // Tersine mühendislik & SBOM sızıntı koruması: bağımlılık ağacını ve VCS/Kotlin meta verilerini APK'ya gömme
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    packaging {
        resources {
            excludes += setOf(
                "DebugProbesKt.bin",
                "kotlin/**",
                "**/*.kotlin_builtins",
                "**/*.kotlin_module",
                "META-INF/*.version",
                "META-INF/com/android/build/gradle/**",
                "META-INF/version-control-info.textproto"
            )
        }
    }
}

tasks.matching { it.name.contains("VersionControlInfo") }.configureEach {
    enabled = false
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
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
    implementation(libs.androidx.compose.material.icons.extended)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.work.runtime.ktx)

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.kotlinx.serialization.json)

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation("com.google.firebase:firebase-appcheck-playintegrity")
    implementation("com.google.firebase:firebase-functions")
    implementation("com.google.android.play:app-update:2.1.0")

    debugImplementation(libs.androidx.compose.ui.tooling)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}

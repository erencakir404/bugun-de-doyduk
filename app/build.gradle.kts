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
val ai33PropsFile = rootProject.file("ai33.properties")
val ai33Props = Properties().apply {
    if (ai33PropsFile.exists()) {
        ai33PropsFile.reader(Charsets.UTF_8).use { load(it) }
    }
}
fun escapeBuildConfig(raw: String): String =
    "\"" + raw.replace("\\", "\\\\").replace("\"", "\\\"") + "\""
val defaultAi33BaseUrl = ai33Props.getProperty("AI33_BASE_URL", "https://api.ai33.pro").trim()
val defaultAi33ApiKey = ai33Props.getProperty("AI33_API_KEY", "").trim()
val defaultAi33VoiceId = ai33Props.getProperty("AI33_VOICE_ID", "").trim()
val defaultAi33VoiceName = ai33Props.getProperty("AI33_VOICE_NAME", "").trim()
val defaultAi33Speed = ai33Props.getProperty("AI33_SPEED", "1.00").trim()
val defaultAi33UseRemote = ai33Props.getProperty("AI33_USE_REMOTE", "false").trim().equals("true", ignoreCase = true)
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
        versionCode = 10
        versionName = "0.10.0"

        buildConfigField("String", "DEFAULT_AI33_BASE_URL", escapeBuildConfig(defaultAi33BaseUrl))
        buildConfigField("String", "DEFAULT_AI33_API_KEY", escapeBuildConfig(defaultAi33ApiKey))
        buildConfigField("String", "DEFAULT_AI33_VOICE_ID", escapeBuildConfig(defaultAi33VoiceId))
        buildConfigField("String", "DEFAULT_AI33_VOICE_NAME", escapeBuildConfig(defaultAi33VoiceName))
        buildConfigField("String", "DEFAULT_AI33_SPEED", escapeBuildConfig(defaultAi33Speed))
        buildConfigField("boolean", "DEFAULT_AI33_USE_REMOTE", defaultAi33UseRemote.toString())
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

    debugImplementation(libs.androidx.compose.ui.tooling)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}

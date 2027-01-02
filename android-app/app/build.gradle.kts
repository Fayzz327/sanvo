plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

val preview = providers.gradleProperty("sanvoPreview").isPresent
val distribution = providers.gradleProperty("sanvoDistribution").isPresent
require(!(distribution && preview)) { "Choose either sanvoPreview or sanvoDistribution" }
val sanvoVersion = rootProject.file("../VERSION").readText().trim()
val parts = sanvoVersion.split(".").map { it.toInt() }
require(parts.size == 3 && parts.all { it in 0..99 }) { "Expected VERSION in x.y.z form (0-99)" }

android {
    namespace = "com.sanvo.app"
    compileSdk = 35

    defaultConfig {
        // The old com.sanvo.app APK used a temporary CI debug certificate.
        applicationId = when {
            preview -> "com.sanvo.app.preview.live"
            distribution -> "com.sanvo.app.savi"
            else -> "com.sanvo.app"
        }
        manifestPlaceholders["sanvoName"] = when {
            preview -> "Sanvo Live"
            distribution -> "Sanvo Savi"
            else -> "Sanvo"
        }
        minSdk = 26
        targetSdk = 35
        versionCode = parts[0] * 10000 + parts[1] * 100 + parts[2]
        versionName = sanvoVersion
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            // The distribution APK is signed outside Gradle on the release runner.
            if (!distribution) signingConfig = signingConfigs.getByName("debug")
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
        compose = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.6")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    implementation("androidx.work:work-runtime-ktx:2.9.1")
    implementation("com.google.mlkit:text-recognition:16.0.1")
    implementation("com.google.mlkit:text-recognition-korean:16.0.1")
    implementation("com.google.mlkit:text-recognition-japanese:16.0.1")
    implementation("com.google.mlkit:text-recognition-chinese:16.0.1")
    implementation("com.google.mlkit:translate:17.0.3")
    implementation("com.alphacephei:vosk-android:0.3.75@aar")
    implementation("net.java.dev.jna:jna:5.18.1@aar")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.8.1")
    testImplementation("junit:junit:4.13.2")
}

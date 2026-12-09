plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Versjonen står bare i package.json (den leser også samlesida). versionCode regnes ut av den.
val appVersion: String = Regex("\"version\"\\s*:\\s*\"([0-9]+\\.[0-9]+\\.[0-9]+)\"")
    .find(rootProject.file("package.json").readText())!!.groupValues[1]
val appVersionCode: Int = appVersion.split(".").map { it.toInt() }.let { (a, b, c) -> a * 10000 + b * 100 + c }

android {
    namespace = "no.kilemann.lommespilleren"
    compileSdk = 35

    defaultConfig {
        applicationId = "no.kilemann.lommespilleren"
        minSdk = 26
        targetSdk = 35
        versionCode = appVersionCode
        versionName = appVersion
    }

    // Fast nøkkel i repoet, så hver ny versjon kan installeres over den forrige (se README)
    signingConfigs {
        create("fast") {
            storeFile = rootProject.file("signing/lommespilleren.jks")
            storePassword = "lommespilleren"
            keyAlias = "lommespilleren"
            keyPassword = "lommespilleren"
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("fast")
        }
        debug { signingConfig = signingConfigs.getByName("fast") }
    }
    buildFeatures { buildConfig = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.media3:media3-exoplayer:1.5.1")
    implementation("androidx.media3:media3-session:1.5.1")
    testImplementation("junit:junit:4.13.2")
}

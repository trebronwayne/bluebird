import java.util.Properties
import java.io.FileInputStream

plugins {
    id("kotlin-kapt")
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

// Local signing fallback: reads from keystore.properties (kept out of git)
// when it exists on disk. In CI, this file won't exist, so it's ignored
// and the environment variables set in the workflow are used instead.
val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties()
val hasLocalKeystoreProperties = keystorePropertiesFile.exists()
if (hasLocalKeystoreProperties) {
    keystoreProperties.load(FileInputStream(keystorePropertiesFile))
}
// ── Two editions from one codebase ───────────────────────────────────────────────────────────────
//   foss  F-Droid, IzzyOnDroid and GitHub: no Firebase, no analytics, no crash upload, no update check.
//   full  Uptodown: adds Firebase Analytics, Crashlytics, Remote Config (update prompt) and Firestore
//         (feedback), all OFF until the person agrees (see EDITIONS.md).
// Everything Firebase lives in src/full and in the lines tagged FULL-FLAVOR-ONLY below, so the F-Droid recipe can
// delete exactly those (FDROID.md). Build: ./gradlew assembleFossRelease  or  ./gradlew assembleFullRelease
// (the full build needs app/src/full/google-services.json, which stays out of git). Always name the edition:
// a plain assembleRelease builds the full edition too, but without the Firebase plugin, so it has no Firebase config.
// FULL-FLAVOR-ONLY-BEGIN
val buildingFull = project.hasProperty("withFirebase") ||
    gradle.startParameter.taskNames.any { it.contains("full", ignoreCase = true) }
if (buildingFull) {
    apply(plugin = "com.google.gms.google-services")
    apply(plugin = "com.google.firebase.crashlytics")
}
// FULL-FLAVOR-ONLY-END

// F-Droid (and anyone building from source) has no keystore: release then builds UNSIGNED instead of failing.
val hasReleaseKeystore = hasLocalKeystoreProperties || !System.getenv("KEYSTORE_PATH").isNullOrBlank()

// Version comes from version.properties (kept in sync by the release workflow) and can be
// overridden on the command line: ./gradlew assembleRelease -PversionNameOverride=2.4.1 -PversionCodeOverride=16
val versionProps = Properties().apply {
    val f = rootProject.file("version.properties")
    if (f.exists()) FileInputStream(f).use { load(it) }
}
val appVersionName: String = (project.findProperty("versionNameOverride") as String?)
    ?: versionProps.getProperty("versionName", "2.4.0")
val appVersionCode: Int = (project.findProperty("versionCodeOverride") as String?)?.toInt()
    ?: versionProps.getProperty("versionCode", "15").toInt()

android {
    namespace = "io.github.norbertweb.bluebird"
    compileSdk = 36

    defaultConfig {
        applicationId = "io.github.trebronwayne.bluebird"
        minSdk = 26
        targetSdk = 36
        versionCode = appVersionCode
        versionName = appVersionName

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    flavorDimensions += "edition"
    productFlavors {
        create("foss") {
            dimension = "edition"
        }
        create("full") {
            dimension = "edition"
            // Keeps the Gson-serialised feedback outbox intact under R8.
            proguardFile("proguard-full.pro") // FULL-FLAVOR-ONLY
        }
    }

    signingConfigs {
        create("release") {
            if (hasLocalKeystoreProperties) {
                // Local build: read from keystore.properties
                storeFile = file(keystoreProperties["storeFile"] as String)
                storePassword = keystoreProperties["storePassword"] as String
                keyAlias = keystoreProperties["keyAlias"] as String
                keyPassword = keystoreProperties["keyPassword"] as String
            } else {
                // CI build: read from environment variables
                storeFile = System.getenv("KEYSTORE_PATH")?.let { file(it) }
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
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
            signingConfig = if (hasReleaseKeystore) signingConfigs.getByName("release") else null
        }
    }

    // F-Droid / IzzyOnDroid: do not embed Google's encrypted dependency-metadata blob in the APK or bundle.
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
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
configurations.all {
    resolutionStrategy {
        force("androidx.compose.material:material:1.7.8")
        force("androidx.compose.material:material-ripple:1.7.8")
    }
}


dependencies {
implementation("io.github.niyajali:fluentui-system-icons:1.0.1")

    // Already in Compose projects — confirm these are present:
    implementation("androidx.webkit:webkit:1.8.0")
// WebSettingsCompat dark mode
    implementation("androidx.activity:activity-compose:1.8.2")

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
 // All material icons have been swap with fluent system UI iconsimplementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.accompanist.systemuicontroller)
    implementation(libs.accompanist.permissions)
    implementation(libs.coil.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.gson)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.remote.creation.core)
    implementation(libs.androidx.room.ktx)
   // implementation(libs.androidx.compose.ui)
    debugImplementation(libs.androidx.ui.tooling)
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.0")
    implementation("com.google.accompanist:accompanist-drawablepainter:0.32.0")

    // Media3 — required by PlaybackService.kt and MediaPlayerScreen.kt
    implementation("androidx.media3:media3-exoplayer:1.4.1")
    implementation("androidx.media3:media3-session:1.4.1")
    implementation("androidx.media3:media3-ui:1.4.1")
    implementation("androidx.media3:media3-common:1.4.1")

    // Dominant-color extraction from album art for the Now Playing screen
    implementation("androidx.palette:palette-ktx:1.0.0")
    // Real backdrop blur behind glass panels (Taskbar, Start Menu, Action
    // Center, etc.) — see HazeBlurSetup.kt for the shared wrapper this
    // powers. Compose has no first-party blur-behind-content API, Haze is
    // the standard solution (works down to minSdk, no API 31+ requirement).
    implementation("dev.chrisbanes.haze:haze:1.6.10")
    implementation("dev.chrisbanes.haze:haze-materials:1.6.10")

    // The foss edition has no Firebase, no Google Play services, no analytics, no crash-reporting SDK and no
    // JitPack dependency: everything above comes from Google Maven or Maven Central (F-Droid / IzzyOnDroid).
    // The lines below belong to the Uptodown ("full") edition only and are removed by the F-Droid recipe.
    // FULL-FLAVOR-ONLY-BEGIN
    "fullImplementation"(platform("com.google.firebase:firebase-bom:33.5.1"))
    "fullImplementation"("com.google.firebase:firebase-analytics")
    "fullImplementation"("com.google.firebase:firebase-crashlytics")
    "fullImplementation"("com.google.firebase:firebase-firestore-ktx")
    "fullImplementation"("com.google.firebase:firebase-config-ktx")
    "fullImplementation"("androidx.work:work-runtime-ktx:2.9.1")
    // FULL-FLAVOR-ONLY-END
}

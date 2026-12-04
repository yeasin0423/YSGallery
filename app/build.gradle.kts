import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Release signing. The key lives outside the repository; the git-ignored keystore.properties in the project root
// says where. Without that file (e.g. on F-Droid's build server, which signs with its own key) the release
// build is left unsigned.
val keystoreProperties = Properties().apply {
    val file = rootProject.file("keystore.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

android {
    namespace = "com.gallery.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.gallery.app"
        minSdk = 29
        targetSdk = 34
        versionCode = 163
        versionName = "16.3"
        // True while this version is still in testing; set to false for the published release. The
        // About page shows it (and whether this is a debug build) next to the version.
        buildConfigField("boolean", "PRERELEASE", "false")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    signingConfigs {
        keystoreProperties.getProperty("storeFile")?.let { path ->
            create("release") {
                storeFile = file(path)
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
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
        buildConfig = true
    }

    packaging {
        // This prebuilt library has no usable debug symbols; keep it as-is instead of letting the
        // release build print an "Unable to strip" warning for it.
        jniLibs {
            keepDebugSymbols += "**/libandroidx.graphics.path.so"
            // NextLib's FFmpeg libraries ship without separate debug symbols, so stripReleaseDebugSymbols
            // cannot touch them; keeping them as-is avoids a warning for each one.
            keepDebugSymbols += listOf(
                "**/libavcodec.so",
                "**/libavutil.so",
                "**/libmedia3ext.so",
                "**/libswresample.so",
                "**/libswscale.so"
            )
        }
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.09.00")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.6")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.6")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.6")
    implementation("androidx.activity:activity-compose:1.9.2")

    // Compose UI & Material 3
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    // Coil 3 for Compose, Video Frame Decoder, and GIF decoder
    implementation("io.coil-kt.coil3:coil-compose:3.0.4")
    implementation("io.coil-kt.coil3:coil-video:3.0.4")
    implementation("io.coil-kt.coil3:coil-gif:3.0.4")

    // Real backdrop blur for the glass bars, sheets and dialogs (iOS Liquid Glass, One UI and
    // HyperOS frosted surfaces). 1.1.x is the last line built against Compose 1.7 / Kotlin 2.0.
    implementation("dev.chrisbanes.haze:haze-android:1.1.1")

    // Media3 ExoPlayer for native video playback
    implementation("androidx.media3:media3-exoplayer:1.4.1")
    // FFmpeg software decoders (H.264, HEVC, MPEG-2, VP8, VP9) for clips the phone's hardware
    // decoder cannot handle, such as some screen recordings. 0.8.2 is the release built against
    // Media3 1.4.x, so it stays binary-compatible with the 1.4.1 player above.
    implementation("com.github.anilbeesetti.nextlib:nextlib-media3ext:0.8.2")

    // ExifInterface for reading image camera metadata
    implementation("androidx.exifinterface:exifinterface:1.3.7")

    // Installs the baseline profile bundled in src/main/baseline-prof.txt so ART AOT-compiles the
    // scroll/startup hot paths. Without it a sideloaded APK installs with compiler filter "verify"
    // and runs fully interpreted - which was measured to be the dominant cause of scroll jank.
    implementation("androidx.profileinstaller:profileinstaller:1.4.1")

    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}

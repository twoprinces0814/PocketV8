import java.io.FileInputStream
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Release signing creds (keystore.properties at repo root; not committed in real projects).
val keystoreProperties = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) load(FileInputStream(f))
}

android {
    namespace = "com.example.pocketv8"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.pocketv8"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0-demo"

        externalNativeBuild {
            cmake {
                cppFlags("-std=c++17", "-O2")
                // C++ shared STL so we can use <atomic>, <array>, std::unique_ptr, etc.
                arguments("-DANDROID_STL=c++_shared")
            }
        }
        ndk {
            // Real devices are arm64; armeabi-v7a covers older phones; x86_64 for emulators.
            abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64")
        }
    }

    // Must match the NDK we install via sdkmanager (see tools/ + env.sh).
    ndkVersion = "27.2.12479018"

    buildFeatures {
        compose = true
        prefab = true   // lets CMake `find_package(oboe)` from the Maven dependency
        buildConfig = true
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }

    signingConfigs {
        create("release") {
            storeFile = rootProject.file(keystoreProperties.getProperty("storeFile"))
            storePassword = keystoreProperties.getProperty("storePassword")
            keyAlias = keystoreProperties.getProperty("keyAlias")
            keyPassword = keystoreProperties.getProperty("keyPassword")
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.10.01")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.datastore:datastore-preferences:1.1.1")
    implementation("androidx.activity:activity-compose:1.9.3")

    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")

    // Low-latency real-time audio. Prefab headers consumed by CMake.
    implementation("com.google.oboe:oboe:1.9.0")

    debugImplementation("androidx.compose.ui:ui-tooling")
}

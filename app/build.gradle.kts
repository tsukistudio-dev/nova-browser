plugins {
    id("com.android.application")
    kotlin("plugin.compose")
    id("com.google.devtools.ksp")
}

android {
    namespace = "dev.tsukistudio.nova"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "dev.tsukistudio.nova"
        minSdk = 26
        targetSdk = 35
        versionCode = 2
        versionName = "0.3.1"
        vectorDrawables { useSupportLibrary = true }

        ksp {
            arg("room.generateKotlin", "true")
        }
    }

    // AAB builds cannot run with ABI splits enabled (issuetracker.google.com/402800800),
    // so CI passes -Pnova.disableSplits=true for bundleRelease.
    splits {
        abi {
            isEnable = (providers.gradleProperty("nova.disableSplits").orNull ?: "false") != "true"
            reset()
            include("arm64-v8a", "armeabi-v7a", "x86_64")
            isUniversalApk = true
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
        }
        release {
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


    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(project(":icsopenvpn"))
    val composeBom = platform("androidx.compose:compose-bom:2026.11.01")
    implementation(composeBom)

    implementation("androidx.core:core-ktx:1.19.1")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.1")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.navigation:navigation-compose:2.10.2")
    implementation("androidx.datastore:datastore-preferences:1.3.0")

    implementation("androidx.room:room-runtime:2.8.5")
    implementation("androidx.room:room-ktx:2.8.5")
    ksp("androidx.room:room-compiler:2.8.5")

    // GeckoView browser engine (precompiled, Mozilla Maven; MPL-2.0)
    implementation("org.mozilla.geckoview:geckoview:160.0.20261116130455")

    // WireGuard userspace tunnel (official wireguard-android library, Apache-2.0)
    implementation("com.wireguard.android:tunnel:1.0.20260102")

    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    testImplementation("junit:junit:4.13.2")
}

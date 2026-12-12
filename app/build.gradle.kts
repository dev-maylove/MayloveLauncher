plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.maylove.launcher"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.maylove.launcher"
        minSdk = 26
        targetSdk = 35
        versionCode = 12
        versionName = "1.3.2"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    // APPLICATION RUNTIME: packaged in the launcher APK.
    // Keep every transitive AndroidX Core/Lifecycle artifact compatible with compileSdk 36.
    configurations.configureEach {
        resolutionStrategy.eachDependency {
            // Only pin the Core runtime artifacts. Do not force every module in
            // androidx.core to 1.17.0: core-viewtree is independently versioned
            // and does not publish a 1.17.0 release.
            if (requested.group == "androidx.core" &&
                requested.name in setOf("core", "core-ktx")
            ) {
                useVersion("1.17.0")
                because("AndroidX Core 1.18+ requires a newer compile SDK")
            }
            if (requested.group == "androidx.lifecycle") {
                useVersion("2.9.4")
                because("AndroidX Lifecycle 2.11.x requires compileSdk 37")
            }
        }
    }

    implementation(platform("androidx.compose:compose-bom:2026.06.01"))
    implementation("androidx.activity:activity-compose:1.12.4")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.9.4")
    implementation("androidx.core:core-ktx:1.17.0")
    // DEBUG-ONLY TOOLING: excluded from release runtime APK.
    debugImplementation("androidx.compose.ui:ui-tooling")

    // UNIT-TEST-ONLY DEPENDENCIES: not packaged in the application APK.
    testImplementation("junit:junit:4.13.2")
    // org.json di android.jar hanya stub pada unit test lokal; butuh implementasi asli untuk menguji ThemeSpec.
    testImplementation("org.json:json:20260814")
}

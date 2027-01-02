plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("androidx.baselineprofile")
}

android {
    namespace = "com.maylove.launcher"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.maylove.launcher"
        minSdk = 26
        targetSdk = 35
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        versionCode = 29
        versionName = "1.6.3"
    }

    // Release signing: baca keystore.properties di root proyek (jangan commit file ini).
    // Lihat keystore.properties.example dan scripts/termux-release.sh
    signingConfigs {
        create("release") {
            val propsFile = rootProject.file("keystore.properties")
            if (propsFile.exists()) {
                val props = propsFile.readLines()
                    .map { it.trim() }
                    .filter { it.isNotEmpty() && !it.startsWith("#") && it.contains("=") }
                    .associate {
                        val idx = it.indexOf('=')
                        it.substring(0, idx).trim() to it.substring(idx + 1).trim()
                    }
                val store = props["storeFile"]
                    ?: error("keystore.properties: storeFile wajib diisi")
                storeFile = rootProject.file(store)
                storePassword = props["storePassword"]
                    ?: error("keystore.properties: storePassword wajib diisi")
                keyAlias = props["keyAlias"]
                    ?: error("keystore.properties: keyAlias wajib diisi")
                keyPassword = props["keyPassword"]
                    ?: error("keystore.properties: keyPassword wajib diisi")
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
            // Prioritas: keystore.properties (release stabil, update aman) >
            // -PsignReleaseWithDebug (hanya uji, key beda per mesin → konflik update).
            val releaseSigning = signingConfigs.getByName("release")
            val releaseStore = releaseSigning.storeFile
            if (releaseStore != null && releaseStore.isFile) {
                signingConfig = releaseSigning
            } else if (providers.gradleProperty("signReleaseWithDebug").isPresent) {
                signingConfig = signingConfigs.getByName("debug")
            }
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

baselineProfile {
    // Profil dibuat manual di perangkat (lihat docs/PERFORMANCE_PROFILING.md) lalu di-commit ke
    // app/src/main/generated/baselineProfiles. Jangan dibuat otomatis pada build biasa/CI.
    automaticGenerationDuringBuild = false
    saveInSrc = true
    // Mengurutkan class di DEX berdasarkan startup profile sehingga start lebih sedikit page-fault.
    dexLayoutOptimization = true
}

dependencies {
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
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.4")
    implementation("androidx.core:core-ktx:1.17.0")
    implementation("androidx.datastore:datastore-preferences:1.1.7")
    // Memasang Baseline Profile saat instalasi/first-run (1.4.1+ wajib untuk benchmark-macro 1.4+).
    implementation("androidx.profileinstaller:profileinstaller:1.4.1")
    baselineProfile(project(":baselineprofile"))
    debugImplementation("androidx.compose.ui:ui-tooling")
    androidTestImplementation(platform("androidx.compose:compose-bom:2026.06.01"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
    debugImplementation("androidx.compose.ui:ui-test-manifest")

    testImplementation("junit:junit:4.13.2")
    // org.json di android.jar hanya stub pada unit test lokal; butuh implementasi asli untuk menguji ThemeSpec.
    testImplementation("org.json:json:20260814")
}

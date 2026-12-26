plugins {
    id("com.android.test")
    id("androidx.baselineprofile")
}

android {
    namespace = "com.maylove.launcher.baselineprofile"
    compileSdk = 36

    defaultConfig {
        // Pembuatan Baseline Profile & Macrobenchmark membutuhkan perangkat API 28+.
        minSdk = 28
        targetSdk = 35
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    targetProjectPath = ":app"
}

kotlin {
    jvmToolchain(17)
}

baselineProfile {
    // Perangkat/emulator yang tersambung via adb (API 28+; fisik non-root didukung di API 33+).
    useConnectedDevices = true
}

dependencies {
    implementation("androidx.test.ext:junit:1.2.1")
    implementation("androidx.test.uiautomator:uiautomator:2.3.0")
    implementation("androidx.benchmark:benchmark-macro-junit4:1.5.0")
}

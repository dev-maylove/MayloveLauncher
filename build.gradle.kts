plugins {
    alias(libs.plugins.android.application) apply false
    // AGP 9.x provides built-in Kotlin; the Compose compiler plugin remains explicit.
    alias(libs.plugins.kotlin.compose) apply false
}

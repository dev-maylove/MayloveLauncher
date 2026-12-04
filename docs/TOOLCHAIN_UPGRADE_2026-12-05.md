# Toolchain upgrade — 5 December 2026

Updated from the previous V2 toolchain pin to the latest stable versions verified against official release pages:

- Gradle 9.8.1 → 9.9.3
- Android Gradle Plugin 9.4.1 → 9.5.3
- JDK 25 → JDK 26 (latest JDK supported by stable Gradle 9.9.3; JDK 27 is not yet supported as a Gradle runtime)
- Kotlin / Compose compiler remain 2.5.0 (latest stable)
- Android Studio line: Rabbit 2 / 2026.2.2
- Android API platform remains compileSdk 37; Build Tools remain 36.0.0

AGP 9.x built-in Kotlin remains enabled. The legacy Kotlin Android plugin stays removed to avoid the previously observed ClassCastException. Java/Kotlin bytecode remains JVM 17 intentionally; the build runs on JDK 26. `targetSdk` remains 35 to avoid silently changing app runtime behavior.

CI now installs JDK 26 and Gradle 9.9.3 in both test and APK jobs.

Static checks and ZIP integrity checks are performed for this archive. Android Gradle sync, tests, and APK assembly have not been executed in this environment.

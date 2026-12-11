# Latest stable toolchain update — 2026-12-11

| Component | Version |
|---|---:|
| Gradle | 9.9.3 (requested) |
| Android Gradle Plugin | 9.5.3 |
| Kotlin | 2.5.0 |
| Compose Compiler Gradle Plugin | 2.5.0 |
| Compose BOM | 2026.12.00 |
| Activity Compose | 1.13.0 |
| Lifecycle Runtime KTX | 2.11.1 |
| Core KTX | 1.19.1 |
| JUnit | 4.13.2 |
| org.json (unit-test implementation) | 20260814 |
| compileSdk | 37 |
| targetSdk | 35 (intentionally unchanged) |
| JDK | 17 |

AGP 9+ supplies built-in Kotlin support. The legacy `org.jetbrains.kotlin.android` plugin was removed; the Compose compiler plugin remains and is aligned to Kotlin 2.5.0.

Compatibility caveat: Kotlin 2.5.0's published fully-tested Gradle range is 8.14–9.8.1. Gradle 9.9.3 is retained because it was explicitly requested, but this pair is outside the published fully-tested range. CI must confirm it.

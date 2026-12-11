# CI dependency compatibility fix

- Fixed `:app:checkDebugAarMetadata` failures reported by the 2026-12-11 workflow logs.
- Downgraded AndroidX Core from 1.19.1 to 1.17.0 (Core 1.18+ requires API 36.1; Core 1.19.1 requires API 37).
- Downgraded AndroidX Lifecycle from 2.11.1 to 2.9.4.
- Added resolution constraints so transitive Core/Lifecycle dependencies cannot silently select API-37-only artifacts.
- Kept compileSdk 36, targetSdk 35, Gradle 9.9.3, JDK 17, and setup-android v4.0.4.
- This addresses the AAR metadata errors shown in the supplied logs; a fresh GitHub Actions run is still required to validate compilation and unit tests.

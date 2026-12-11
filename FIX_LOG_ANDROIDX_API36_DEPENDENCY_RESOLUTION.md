# Fix log — AndroidX dependency resolution

## Error from workflow logs (2026-12-11)

Both `Build debug APK` and `Unit tests` failed while resolving `:app:debugRuntimeClasspath`:

`Could not find androidx.core:core-viewtree:1.17.0`

The previous resolution rule forced **every** module in the `androidx.core` group to version `1.17.0`. That incorrectly rewrote the independently-versioned `core-viewtree` dependency requested by AndroidX Activity/Navigation Event.

## Change

- Keep `androidx.core:core` and `androidx.core:core-ktx` pinned to `1.17.0` for the API 36 build.
- Do not force `androidx.core:core-viewtree`; let its owning AndroidX dependency select its published version.
- Keep Lifecycle pinned to `2.9.4`.
- Keep `compileSdk 36`, `targetSdk 35`, Gradle `9.9.3`, and `android-actions/setup-android@v4.0.4`.

## Validation

The workflow log's exact missing artifact was traced to the broad group-wide version override. The edited Gradle Kotlin DSL was checked for the targeted module condition and the ZIP archive was integrity-tested. A remote GitHub Actions run has not been executed from this environment; rerun the workflow to confirm dependency resolution and compilation.

# Dependency and license audit — MaYlove Launcher

## Audit scope and status

This document is based on the Gradle declarations in `app/build.gradle.kts`,
`build.gradle.kts`, `settings.gradle.kts`, `gradle/libs.versions.toml`, and the
CI workflow present in this source archive.

**Important limitation:** this archive does not contain `gradlew`, `gradlew.bat`,
or the Gradle wrapper distribution configuration. The exact resolved dependency
graph (including every transitive artifact) was therefore not generated during
this source review. The version and license inventory below separates known
direct declarations from transitive items that still require a release-time
resolution report. Do not treat this document as a substitute for that report.

## Declared application runtime dependencies

| Coordinate / declaration | Version in project | Scope | License family to verify |
|---|---:|---|---|
| `androidx.compose:compose-bom` | `2026.06.01` | platform | BOM metadata; inspect selected artifacts |
| `androidx.activity:activity-compose` | `1.12.4` | implementation | Apache-2.0 |
| `androidx.compose.ui:ui` | BOM-managed | implementation | Apache-2.0 |
| `androidx.compose.ui:ui-tooling-preview` | BOM-managed | implementation | Apache-2.0 |
| `androidx.compose.animation:animation` | BOM-managed | implementation | Apache-2.0 |
| `androidx.compose.material3:material3` | BOM-managed | implementation | Apache-2.0 |
| `androidx.compose.material:material-icons-extended` | BOM-managed | implementation | Apache-2.0 |
| `androidx.lifecycle:lifecycle-runtime-ktx` | `2.9.4` | implementation | Apache-2.0 |
| `androidx.core:core-ktx` | `1.17.0` | implementation | Apache-2.0 |

The Gradle resolution rules in `app/build.gradle.kts` also constrain AndroidX
Core (`core`, `core-ktx`) to `1.17.0` and AndroidX Lifecycle modules to `2.9.4`.
These constraints can affect selected transitive versions. Review the actual
resolved graph rather than assuming the requested version always wins.

Kotlin standard library and kotlinx.coroutines may enter the runtime graph
transitively. Record their exact selected versions from the resolved report.

## Test-only dependencies

| Coordinate | Version | Scope | License |
|---|---:|---|---|
| `junit:junit` | `4.13.2` | `testImplementation` | Eclipse Public License 1.0 (EPL-1.0) |
| `org.json:json` | `20260814` | `testImplementation` | JSON License (JSON.org) |

These are not declared as application runtime dependencies. `org.json` is used
as a test implementation because the Android SDK's `org.json` classes are stubs
for local JVM unit tests. Recheck the dependency graph if scopes change.

## Build tools and plugins

| Tool | Version | Where declared | Treatment |
|---|---:|---|---|
| Android Gradle Plugin | `9.5.3` | root `build.gradle.kts` | build tool/plugin |
| Kotlin Compose Gradle Plugin | `2.5.0` | root `build.gradle.kts` | build tool/plugin |
| Gradle | `9.9.4` | `.github/workflows/android.yml` | build system used by CI |

Build tools are not application runtime libraries. Their own distributions and
plugin dependencies can have separate notices; they are not represented as
licenses of the shipped APK. The archive's README mentions Gradle 9.9.3 for
creating a wrapper, while CI currently runs Gradle 9.9.4; reconcile this before
adding and committing a wrapper.

## License texts and attribution

- Apache License 2.0: <https://www.apache.org/licenses/LICENSE-2.0>
- Eclipse Public License 1.0: <https://www.eclipse.org/legal/epl-v10.html>
- JSON License: <https://www.json.org/license.html>

Do not label all third-party components Apache-2.0. In particular, JUnit 4.13.2
is identified under EPL-1.0 and `org.json:json` under the JSON.org license.
Retain upstream copyright and license notices when redistributing components.

## Reproducible pre-release audit procedure

Run from the project root using the same Gradle version, repositories, SDK,
and source revision intended for release:

```bash
gradle --version
gradle --no-daemon --stacktrace :app:dependencies --configuration releaseRuntimeClasspath
gradle --no-daemon --stacktrace :app:dependencies --configuration debugRuntimeClasspath
gradle --no-daemon --stacktrace :app:dependencies --configuration testDebugUnitTestRuntimeClasspath
gradle --no-daemon --stacktrace :app:dependencyInsight --dependency junit --configuration testDebugUnitTestRuntimeClasspath
gradle --no-daemon --stacktrace :app:dependencyInsight --dependency json --configuration testDebugUnitTestRuntimeClasspath
gradle --no-daemon --stacktrace :app:testDebugUnitTest
gradle --no-daemon --stacktrace :app:assembleRelease
```

If a configuration name is unavailable in the chosen Android Gradle Plugin
version, list configurations with `gradle :app:tasks --all` / Gradle tooling
and use the corresponding variant configuration. For each release candidate:

1. Save the full resolved dependency reports and the exact Git commit/build
   identifier with the release records.
2. Enumerate every resolved runtime artifact, including transitive dependencies.
3. Verify each artifact's POM/module metadata and upstream LICENSE/NOTICE file;
   do not infer a license solely from the group name.
4. Record artifact coordinate, selected version, direct/transitive status,
   license identifier, source URL, and whether attribution text is required.
5. Identify dual/multi-licensed artifacts and choose the applicable license
   only where the upstream terms permit that choice; otherwise include all
   required notices.
6. Include Apache-2.0, EPL-1.0, JSON License, and any additional license actually
   found in the resolved graph. Do not omit a license because it is test-only
   or a build tool; classify its scope accurately.
7. Rebuild after dependency changes, review the generated APK contents, and
   update the in-app bilingual notices and this document.
8. Have the release owner approve the inventory before publishing.

## Release gate checklist

- [ ] Confirm dependency versions from the exact release variant's resolved graph.
- [ ] Review direct and transitive runtime artifacts and their license texts.
- [ ] Review test-only and build-tool graphs separately.
- [ ] Confirm required copyright, NOTICE, attribution, and source-offer obligations.
- [ ] Confirm both Indonesian and English in-app legal notices match the audit.
- [ ] Confirm developer identity and support email are correct.
- [ ] Run unit tests and release build successfully.
- [ ] Archive reports and review evidence with the release.

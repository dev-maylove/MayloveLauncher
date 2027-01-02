# 1.6.3 (2027-01-02)

## Version unification
- `app/build.gradle.kts`: versionCode **29**, versionName **1.6.3**
- About / changelog UI already uses `BuildConfig.VERSION_NAME` / `VERSION_CODE`
- Privacy Policy headers (EN + ID) updated from 1.6.0 → 1.6.3
- Changelog text updated to list 1.6.3 notes
- README entry added

## Source hardening
- WallpaperSettingsPages: force-unwrap (`!!`) on photo/preset preview replaced with `?.takeIf { }?.let`
- HomeExtras: local `currentEvent` copy before `when` for safe smart-cast
- BackupManager: `oldValue!!` replaced with explicit null check

## Bitwise / control-flow clarity (1.6.3 deep pass)
- `NowPlaying.kt`: parentheses around all `actions and FLAG` comparisons so operator precedence is explicit and correct
- `LauncherNotificationListener.kt`: same for `FLAG_GROUP_SUMMARY` checks
- `QuickLock.lock()`: no longer relies on `Unit != null`; calls `lockNow()` then returns `true`

## Verification
- `scripts/detect-errors.py`: 0 error / 0 warning across 62 Kotlin files
- No remaining force-unwrap (`!!`) in `app/src/main`

No intentional functional behaviour change beyond safer expression evaluation and clearer lock result.

## Signing (update conflict fix)

- `app/build.gradle.kts` now loads `keystore.properties` for release signing.
- Same keystore on every build → in-place updates work without uninstall.
- `keystore.properties` and `*.jks` are gitignored.
- Termux helper: `scripts/termux-release.sh` (generate keystore + properties + assembleRelease + copy to Download).
- Debug override still available: `-PsignReleaseWithDebug` (not for distribution).

## CI signed release (MayloveLauncher-2 pass)

- `.github/workflows/android.yml`: decode `KEYSTORE_BASE64` + build signed `assembleRelease` when secrets present; upload artifact `maylove-launcher-release-signed`.
- `app/build.gradle.kts`: avoid `storeFile!!` when selecting release signing config.

# DataStore migration plan

## Status (18 Dec 2026)

| Store | Backend | Notes |
|-------|---------|-------|
| `AppFolderStore` | **DataStore Preferences** | Migrated. Legacy SP key `app_folders_v1` is imported once then cleared. |
| `LauncherSettings` | SharedPreferences | **Deferred** — large reactive surface (`mutableStateOf` + many keys). |
| Favorites / hidden apps | SharedPreferences (`launcher_preferences`) | Deferred with LauncherSettings. |
| BackupManager | SharedPreferences snapshot | Continues to export/import SP files until settings migrate. |

## Why LauncherSettings is not fully migrated in this sprint

1. **Regression risk**: dozens of UI bindings read properties synchronously during composition.
2. **API shape**: current class exposes mutable Compose state; DataStore is Flow-first.
3. **Backup contract**: `BackupManager` reads named SP files; migrating without a dual-read layer can break restore.

## Recommended phases

1. **Done**: Pilot DataStore on `AppFolderStore` (small JSON blob, isolated feature).
2. **Next**: Introduce `SettingsRepository` that exposes `StateFlow` per section (theme, productivity, gestures).
3. **Then**: Point `LauncherSettings` at the repository; keep SP dual-write for one release.
4. **Finally**: Drop SP write path; update `BackupManager` to export DataStore snapshots.

## Pilot API notes

`AppFolderStore` still exposes synchronous `listFolders()` via short `runBlocking` so existing Compose call sites stay simple. Folder payloads are tiny; if this ever grows, switch All Apps to `collectAsState` on a folder Flow.

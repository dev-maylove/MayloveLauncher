# DataStore migration plan

## Status (18 Dec 2026)

| Store | Backend | Notes |
|-------|---------|-------|
| `AppFolderStore` | **DataStore Preferences** | Migrated + included in backup format v2. |
| `SettingsDataStoreMirror` | DataStore Preferences | Phase-1 dual-write for `reduce_motion`, `app_language`, optional snapshot JSON. |
| `LauncherSettings` | SharedPreferences (source of truth) | UI still reads SP; selected keys mirrored to DataStore. |
| Favorites / hidden apps | SharedPreferences | Deferred. |
| BackupManager | SP files + `app_folders` blob | Format version **2**; imports v1–v2. |

## Backup format v2

- `data.launcher_settings` / `data.launcher_preferences` — same as v1
- `data.app_folders` — `{ "t":"s", "v":"<folders json>" }` from `AppFolderStore.encode`

## Next phases

1. Expand `SettingsDataStoreMirror` to all portable keys (dual-write).
2. Point read path at DataStore with SP fallback.
3. Drop SP writes after one stable release; update BackupManager accordingly.

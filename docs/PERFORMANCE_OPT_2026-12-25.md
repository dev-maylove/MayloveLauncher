# Performance optimizations (2026-12-25)

Static review + targeted code changes. Device Macrobenchmark still recommended
(`docs/PERFORMANCE_PROFILING.md`).

## Pass 1

### IconCache (`AppEntry.kt`)
- Decode size adaptive: **96 px** (low-RAM / low density), **128 px** (default), **144 px** (xxxhdpi+).
- IO parallelism **3** (was 4) to reduce PackageManager binder contention on fling.
- New `prefetch()` used after app list load so cold-open drawer hits cache for favorites + first ~16 apps.

### MainActivity
- After `loadApps()`, background prefetch of favorite icons + top apps (limit 28).
- Trim-memory comment corrected (budget is 6–16 MiB, not 3 MiB).
- `repository.invalidateAppsCache()` on package broadcast.

### WallpaperBackground
- Blur strength scaled down on `efficient` / `reduced` / `balanced` tiers.
- `FilterQuality` adaptive: Low / Medium / High by motion tier.
- Decode request size **1.25×** screen on low-RAM devices (was always 2×).

### HomeKit.fadingEdges
- Skips full-screen Offscreen compositing on efficient/reduced tiers.
- No-op when both edge sizes are zero.

### LoveShapeDrawer / FlowerAppIcon
- Tile flower artwork uses `FilterQuality.Low` on efficient/reduced during bloom/pan redraws.

### Build (`gradle.properties`)
- `android.enableR8.fullMode=true`
- `org.gradle.configuration-cache=true`, `kotlin.incremental=true`

## Pass 2

### UsageRepository
- TTL cache 30s for `weekly()` and `todayTotalMs()` (empty results not cached).

### AppRepository
- Apps list cache 2.5s; `invalidateAppsCache()` on package broadcast / drawer reorder.

### Live wallpaper
- Adaptive FPS: ~24 fps normal, ~12 fps on power-save / thermal moderate+.

### NotificationListener + HomeNotifications
- `notification_preview` pref cached 5s.
- Preview list capped at 12 newest items.

### Draw cost
- `glassBubble` shadow 8→6 dp.
- Notification dot: shadow removed.

## Pass 3 — balanced petal + Compose keys

### LoveShapeDrawer (tier `balanced`)
- Ripple / idle sway / fold 3D **only on `performance`**.
- Tile icon shadows only on performance.
- Bloom ~12% shorter on balanced; lighter stagger on balanced/efficient.
- Particle count: 8 / 14 / 26 (efficient / balanced / performance).
- `key(packageName)` on every petal for stable drag/menu state on reorder.

### Compose identity keys
- My Themes: `key(t.id)`.
- Hidden apps: `key(packageName)`.

### Settings navigation
- On efficient/reduced, `AnimatedContent` is fade-only (no slide + SizeTransform).

## Device steps still required
1. `./gradlew :app:generateBaselineProfile` then commit generated profiles.
2. `./gradlew :baselineprofile:connectedBenchmarkReleaseAndroidTest`
3. Test on low-RAM device + battery saver + thermal stress.

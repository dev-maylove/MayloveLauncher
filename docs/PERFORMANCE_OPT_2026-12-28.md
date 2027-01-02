# Performance optimizations (2026-12-28)

## Theme previews
- `StaticWallpaperLayer(lite=true)`: list/studio static previews use WallpaperCache only; never start IO decode on fling. Miss → default artwork.
- Preview custom photo decode request size **0.75×** screen (was 1×).
- `ThemePreview`: snap colors on reduced/efficient/`animate=false` (still uses duration-0 anim API for stable call order).
- Wash + scrim merged into **one** `drawWithCache` pass (fewer full-size Boxes).
- My Themes: full wallpaper only on **first** card (`wallpaperPreviewLimit = 1`).

## Home
- Theme color transition durations: reduced **0**, efficient **100**, balanced **200**, performance ≤ **280** ms.
- First-run entrance delay: **400** ms on reduced/efficient, **900** ms otherwise.

## Icons
- Low-RAM / low-density icon decode **80 px** (was 96) — ~30% less icon heap on constrained devices.

## Flower drawer
- Performance-tier sparkle particles **10** (was 16).

## Prior passes still apply
See `PERFORMANCE_OPT_2026-12-25.md` and `DEEP_REVIEW_2026-12-20.md` for IconCache parallelism, motion tiers, blur caps, settings nav fade-only, etc.

## Device verification still required
1. `./gradlew :app:generateBaselineProfile`
2. Macrobenchmark on low-RAM + battery saver
3. Scroll My Themes with custom wallpaper; apply Ready-Made; open Flower drawer

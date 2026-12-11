# Fix: small drawer base icon size

- CI log: APK build passed; unit tests had one failure, `small_drawers_keep_the_base_icon_size`.
- Root cause: the slot generator could return fewer than 20 positions at the base icon size, causing the layout fitter to shrink icons unnecessarily.
- Fix: use a tighter 1.0x slot pitch only for drawers with up to 20 apps; keep 1.32x collision spacing for larger drawers.
- Keeps the reference fan layout, default 2x view, flower button, premium connector palette, and existing animations unchanged.
- No Gradle, SDK, or dependency changes.

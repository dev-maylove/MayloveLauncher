# App Drawer Layout Cleanup

- Removed the golden-angle fallback placement that caused irregular, crowded lower rows.
- Each fan ring now uses its actual geometric capacity and uniform angular spacing.
- Dense layouts progressively reduce icon size to a sensible minimum before recalculating slots.
- Default drawer view is fit-to-screen (1x); pinch zoom and double-tap 2x remain available.
- Favorites remain ordered nearest the flower base.
- No Gradle, Android SDK, or dependency versions changed.

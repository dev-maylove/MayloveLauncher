# App Drawer Favorites — Drag and Drop

- Long-press a favorite flower tile, then drag it over another favorite tile to change its position.
- Favorite order is read from and persisted through the existing repository `moveFavorite(packageName, delta)` flow.
- The App Drawer sorts favorite tiles by the persisted favorite order, so the new order remains after closing/reopening the drawer and app restart.
- Non-favorite apps remain hidden from the default favorite view; search behavior is unchanged.
- Decorative 375 animated rays, flower button, and App Drawer search/settings controls are retained.
- No Gradle, SDK, or dependency changes.

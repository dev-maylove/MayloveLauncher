# App Drawer Favorites Drag & Drop — Fix V2

- Fixed the long-press gesture conflict: favorite tiles no longer register the competing long-press context-menu handler, allowing the drawer-level drag detector to receive the gesture.
- Added a live drag offset so the selected favorite tile visibly follows the user's finger.
- Lift feedback enlarges the dragged tile and adds elevation.
- Drop targeting continues to use the nearest favorite slot and persists reordering through the existing `onMoveFavorite` / repository `moveFavorite` callback.
- Drag offsets reset on drag end or cancellation.
- Existing favorite ordering, flower artwork, 375 animated decorative rays, drawer controls, and search behavior are preserved.
- Non-favorite app long-press context menu remains available.
- No Gradle, SDK, or dependency changes.

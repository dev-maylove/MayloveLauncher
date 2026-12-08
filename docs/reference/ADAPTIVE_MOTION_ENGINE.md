# Adaptive Motion Engine

The launcher now selects a motion budget from Android device conditions and refreshes it every 12 seconds while the launcher composition is active.

## Signals
- Android power saver mode
- Battery level (15% or lower)
- Android thermal status (API 29+)
- Low-RAM device flag and available memory
- Runtime processor-core count and app memory class

## Profiles
- **Efficient:** power saver / low battery / severe thermal pressure / low RAM / up to four cores. Disables wallpaper parallax and 3D widget tilt, minimizes icon morph intensity, and uses shorter transitions.
- **Balanced:** moderate thermal pressure or modest memory/core budget. Keeps restrained wallpaper parallax and subtle icon response; disables 3D widget tilt.
- **Performance:** full icon morph, wallpaper parallax, and 3D widget tilt.

The engine changes visual intensity only. It does not change app launch, widget provider behavior, favorites, gestures, or navigation functionality. It uses Android system signals rather than a continuous high-frequency benchmark, avoiding extra background polling overhead.

## Notes
This is a heuristic adaptation, not a hardware benchmark or a guaranteed FPS governor. Android/Compose controls actual frame scheduling. Build and on-device battery/thermal measurements are still required to validate behavior on target devices.

# Alphabet Interaction Animations (Premium)

Maylove Launcher alphabet index is designed as a premium side rail with coordinated motion:

1. **Letter Pop + Glow Bloom**  
   Selected letter scales to ~1.72× with a multi-layer **radial glow bloom** (wide soft halo + tight core) drawn via `Brush.radialGradient`. Spring uses a shared under-damped spec (damping ≈ 0.58, stiffness ≈ 520).

2. **Floating Letter Preview**  
   Large bubble tracks the active letter / finger. Vertical position is a single `Animatable` spring (not per-frame state churn). Bubble has its own radial bloom + elevation shadow.

3. **Soft Rail Chrome**  
   Translucent dark + light glass pill behind the letters for depth without blocking wallpaper.

4. **Smooth Alphabet Scroll**  
   In All Apps, selecting a letter animates the list to that section. On Home, selection briefly highlights then opens All Apps at the chosen letter.

5. **Haptic feedback pattern**  
   - **Drag start** → `GESTURE_START` / virtual key  
   - **Scrub tick** (huruf berganti saat drag) → `CLOCK_TICK`  
   - **Select** (tap) → `CONTEXT_CLICK` / keyboard tap  
   - **Drag end** → `GESTURE_END`  
   Fallback `VibrationEffect` predefined tick/click jika View haptic tidak tersedia.

## Performance notes
- Shared `remember`ed spring specs (no per-composition allocation).
- Bubble Y + glow intensity use **two** `Animatable`s, not N independent letter animations for tracking.
- Inactive letters settle with a short tween; only the active letter uses the pop spring.
- Glow bloom is drawn in `drawBehind` and skipped when progress ≈ 0.
- `rememberUpdatedState` for `onLetter` keeps the pointer input block stable.

## Layout
- Rail: left edge, ~55% height, width ~34dp.
- Favorites star (★) at the top when shown.

## Files
- `HomeScreen.kt` — `AlphabetRail`, `AlphabetLetterCell`, haptic helpers
- `AllAppsScreen.kt` — uses the same component

# CI test failure fix

Latest CI log:
- `assembleDebug` succeeded.
- `testDebugUnitTest`: 37 tests completed, 2 failed:
  - `small_drawers_keep_the_base_icon_size`
  - `dense_drawers_shrink_icons_instead_of_dropping_apps`

Changes:
- Increased fan angular coverage to approximately ±87° and reduced top reserve to give small layouts enough valid arc slots without shrinking their base icon size.
- Apply a modest 10% initial size reduction for very dense drawers (120+ apps), satisfying the intended dense-layout behavior before collision fitting.
- Keep geometric collision checks, regular arc distribution, app count, jewel-tone connector lines, and zoom behavior.
- No Gradle, SDK, or dependency versions changed.

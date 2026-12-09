# Build error fix — AlphabetIndex

## Error from GitHub Actions
`AlphabetIndex.kt:10:43 Cannot access 'val RowColumnParentData?.weight: Float': it is internal in file.`

## Cause
`Modifier.weight()` is a scope-specific Compose modifier available inside `RowScope`/`ColumnScope`.
The file imported `androidx.compose.foundation.layout.weight` as a top-level symbol. That import is not accessible in the Compose version used by this project.

## Fix
Removed the invalid top-level `weight` import. The calls to `.weight(1f)` remain inside the `Column` content scope, where the scoped modifier is available.

The Gradle cache reservation warnings in the same workflow are not the compilation failure and do not require source changes.

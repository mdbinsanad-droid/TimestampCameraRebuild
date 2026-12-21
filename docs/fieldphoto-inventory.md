# FieldPhoto source inventory

This is a read-only inventory of the existing private repository. No files or refs in that repository were changed during this inspection.

Repository: https://github.com/mdbinsanad-droid/FieldPhoto

## Repository state observed

- Default branch: `main`
- Repository contains an Android/Kotlin project using Jetpack Compose and CameraX.
- The repository has multiple working branches, including:
  - `reverse-engineering/timestamp-camera-baseline`
  - `reverse-engineering/fix-gps-exif-rational`
  - `feature/video-segmentation`
  - `feature/video-segmentation-hardening`
  - `feature/video-stamp-overlay`
  - `feature/white-balance-camera2`
  - `feature/integrated-camera-release`
  - `fix/gps-exif-rational-tests`

## Components visible on the default branch

- Camera and application flow: `MainActivity.kt`
- Archive: `ArchiveScreen.kt`, `ArchiveActivity.kt`
- Location: `GpsLocationHelper.kt`
- Local persistence: `LocalDatabase.kt`
- Media export and storage: `PhotoExportManager.kt`, `MediaStorageConfig.kt`, `MediaTypeUtils.kt`
- Photo metadata UI: `PhotoDetailsDialog.kt`
- Android manifest, Gradle configuration, and GitHub Actions build workflow
- A unit test for media type utilities

## Additional components visible on the timestamp-camera-baseline branch

- `CompassHeading.kt`
- `GpsExifMetadata.kt`
- `TimestampFormat.kt`
- `VideoStampOverlayEffect.kt`
- Additional test sources and the earlier camera/export implementation

## Preservation and reuse policy

1. Keep the FieldPhoto repository, all its branches, commits, and files intact.
2. Treat its code as source material to review, not as a replacement for the Timestamp Camera reference behavior.
3. Compare branch snapshots before selecting reusable implementations.
4. Port functionality in focused, reviewable commits; preserve provenance with source commit references.
5. Never copy signing keys, secrets, generated build output, or local machine files.
6. Do not treat a successful compile as proof that a ported feature is correct.

## Current migration status

Inventory only. No FieldPhoto source code has been copied into this repository yet.

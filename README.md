# TimestampCameraRebuild

A clean Android rebuild of **Timestamp Camera by Bian Di**, with the approved FieldPhoto capabilities integrated without weakening the original app's behavior.

> This repository is an independent rebuild project; it is not the original Timestamp Camera application and is not affiliated with its developer.

## Acceptance standard

The target is a verified 100% match to the reference application across screens, labels, option order, navigation, states, interactions, camera behavior, import flows, previews, and settings. Visual resemblance alone is not acceptance.

A feature is not complete merely because code exists or an APK builds. Completion requires:
- A documented reference comparison.
- Automated tests where applicable.
- Successful Android build and lint checks.
- Device-level verification for camera, media, permissions, and lifecycle behavior.

## Non-negotiable compatibility requirements

- Preserve the reference application's existing options and interaction patterns.
- Keep the approved date/time format list at exactly 31 entries; do not expand it to 61.
- Preserve valid original GPS coordinates in imported-image EXIF. If the imported image has no valid GPS coordinates, exported media must not receive the phone's current location.
- Preserve Arabic custom text and UTF-8 TXT import behavior.
- Keep FieldPhoto additions as additive capabilities; do not replace or regress the reference baseline.
- Do not claim full compatibility or request user installation of a test APK before evidence supports the 100% acceptance standard.

## Source preservation

The former project remains separately preserved at [FieldPhoto](https://github.com/mdbinsanad-droid/FieldPhoto). It is not modified by this repository's work. Its source, branches, commits, tests, and existing work must be inventoried and selectively reused after review; no blind overwrite or destructive migration is allowed.

Initial source references for review:
- FieldPhoto default branch: `main`
- FieldPhoto baseline research branch: `reverse-engineering/timestamp-camera-baseline`
- FieldPhoto GPS/EXIF work branch: `reverse-engineering/fix-gps-exif-rational`

## Project status

- Repository initialized.
- Android build scaffold is being established.
- Reference behavior inventory and source reuse review are in progress.
- No feature is currently declared complete.

# Reference compatibility acceptance matrix

The original Timestamp Camera application is the behavioral reference. Every row must be backed by a recorded reference observation and a corresponding implementation test before it can be marked complete.

| Area | Required comparison | Evidence required |
|---|---|---|
| Main camera screen | Layout, control placement, labels, icons, order, and initial state | Reference screenshots and screen-by-screen comparison |
| Camera operation | Capture, lens switching, flash, focus, zoom, orientation, and lifecycle behavior | Device tests and recorded outcomes |
| Timestamp overlay | Position, alignment, font, size, color, opacity, background, and preview | Golden-image comparisons |
| Date/time formats | Preserve the approved list of exactly 31 entries; no expansion to 61 | Exact ordered list comparison and unit tests |
| Location overlay | Address, coordinates, optional location fields, permission and unavailable-location states | Permission and location-state tests |
| Custom text | Searchable saved-text list, delete action, settings and close controls | UI interaction tests |
| Custom text settings | Sort by insertion time; import UTF-8 TXT; support Arabic text | Import fixtures and UI tests |
| Image import | Picker behavior, metadata handling, preview and export | Instrumented import tests |
| Imported-image GPS | Preserve valid source GPS; never inject current phone GPS when source GPS is absent or invalid | EXIF fixture tests |
| Video | Recording behavior, overlay, audio, saving, and playback | Device tests and media inspection |
| Settings/navigation | Exact groups, option labels, ordering, transitions, and persistence | Navigation and state-restoration tests |
| FieldPhoto additions | Integrate archive, local records, export, and field documentation without breaking reference behavior | Feature tests plus regression suite |

## Completion rule

A row remains **not verified** until its required evidence exists. A partial implementation, visual approximation, passing lint, or successful APK build does not satisfy full compatibility.

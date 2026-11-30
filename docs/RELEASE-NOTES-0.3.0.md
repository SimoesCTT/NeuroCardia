# NeuroCardia 0.3.0 — Release notes

## ECG recording navigation

- Added sample-index-based viewport management.
- Added 10-second, 30-second, 60-second, and full-recording views.
- Added previous/next paging through long ECG recordings.
- Kept R-peak overlays aligned to their absolute sample positions.
- Removed per-redraw copying of the selected waveform window; the renderer
  now reads the selected range from the source sample array.
- Added five unit tests for viewport range resolution and edge cases.

## Research and reproducibility direction

- Added `docs/ROADMAP-0.3.md` with staged engineering and research priorities.
- The roadmap prioritizes beat-level validation, signal-quality transparency,
  analysis provenance, and independent replication of the CSI residual.
- No DSP/HRV/CSI algorithm or clinical claim is changed by this release.

## Build and verification status

The source archive was statically reviewed and `git diff --check` completed
without whitespace errors. The Gradle wrapper could not download Gradle 8.9
in the execution environment because `services.gradle.org` was unreachable.
Consequently, Android compilation, JVM tests, the validation harness, and
device testing remain **not verified** for this package.

## Version

- Android `versionCode`: 2
- Android `versionName`: 0.3.0

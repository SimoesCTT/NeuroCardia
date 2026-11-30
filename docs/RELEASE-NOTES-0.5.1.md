# NeuroCardia 0.5.1 — Deterministic QRS robustness experiments

## What changed

- Added `qrs-robustness <wfdb-corpus-folder> [tolerance-ms=150] [output-folder]`
  to the JVM validation harness.
- Added eight deterministic scenarios: gain 0.5x, gain 2.0x, 0.2-RMS
  0.33-Hz baseline wander, additive noise at 5% and 15% of signal RMS,
  symmetric clipping at the 95th absolute-amplitude percentile, and windowed-sinc
  resampling at 0.8x and 1.2x sample rate.
- Noise is seeded from the record and scenario identifiers so reruns use the
  same perturbation. Resampling maps reference sample indices onto the new
  sample grid while retaining annotation type and manual status.
- The CSV reports per-record/per-scenario TP/FP/FN, sensitivity, positive
  predictive value, F1, timing error, and reference-beat breakdowns for
  NORMAL, ECTOPIC, and ARTIFACT categories.
- Added unit tests for deterministic noise, annotation preservation, clipping
  and baseline-wander coordinate stability, resampling time preservation,
  and finite/reproducible outputs for every scenario.

## Run

```bash
./gradlew :validation:run --args="qrs-robustness /path/to/wfdb-corpus 150"
```

Reports are written to `validation/reports/` unless another output folder is
provided.

## Interpretation limits

These are controlled signal transformations applied to recordings with source
reference annotations. They measure the detector's sensitivity to the listed
perturbations; they do not establish diagnostic accuracy, clinical suitability,
or robustness to every real-world artefact. The current WFDB reader still maps
original annotation symbols into NORMAL, ECTOPIC, and ARTIFACT categories.
No real PhysioNet corpus was available in this workspace, so no corpus-level
robustness scores are claimed.

## Verification status

The new perturbation and report implementation compiled with the available
Kotlin compiler when compiled against the exact IO/WFDB and Pan-Tompkins source
slice. A synthetic 10-second ECG fixture with 11 reference beats was run through
Pan-Tompkins under all eight scenarios; all 11 beats matched with zero false
positives and zero misses in that fixture. Five new regression-test methods
were also executed through a local assertion-compatible runner, but not through
the configured Gradle/JUnit runtime. The installed compiler is Kotlin 1.9.0 while this project pins
Kotlin 2.0.20; a whole-project command-line compilation is therefore not a
substitute for the configured Gradle build. The Gradle 8.9 distribution was
not available offline, and full Gradle/JUnit tests, Android APK build, device
smoke test, and real-corpus evaluation remain **not verified**.

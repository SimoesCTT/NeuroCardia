# NeuroCardia 0.6.0 — Beat-level HRV integrity

## What changed

- Added `hrv-integrity <wfdb-corpus-folder> [output-folder]` to the JVM
  validation harness.
- Compares reference HRV, computed from source annotations classified NORMAL,
  with HRV computed from Pan-Tompkins detected QRS events.
- Reports mean heart rate, mean RR, SDNN, RMSSD, pNN50, pNN20, SD1, SD2, and
  SD1/SD2, including absolute and relative metric error where both values are
  defined.
- Reports source NORMAL, ECTOPIC, and ARTIFACT counts.
- Adds controlled one-missed-beat and one-extra-beat event-stream scenarios.
- Keeps undefined metrics blank rather than substituting zero.

## Run

```bash
./gradlew :validation:run --args="hrv-integrity /path/to/wfdb-corpus"
```

CSV and text reports are written to `validation/reports/` unless an output
folder is provided.

## Interpretation limits

The reference series excludes intervals touching source ECTOPIC or ARTIFACT
annotations. Pan-Tompkins detects QRS complexes; it does not classify ectopic
beats. The detector-derived comparison therefore treats all detected events as
normal solely to expose how detection errors propagate into HRV metrics. It is
not a production ectopic-rejection pipeline and does not establish clinical
validity. The injected missed/extra beat cases are controlled sensitivity
experiments, not a model of every real detector failure.

## Verification status

The new validation implementation compiled with the available local Kotlin
compiler when compiled against the exact IO/WFDB and DSP source slice. The
configured Gradle/JUnit suite, Android APK build, physical-device test, and
real WFDB corpus evaluation remain **not verified** in this environment.

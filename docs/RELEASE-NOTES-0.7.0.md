# NeuroCardia 0.7.0 — QRS reference matching and NN integrity

## What changed

- The `hrv-integrity` command now performs chronological one-to-one matching
  between detected QRS locations and all supported WFDB source beat
  annotations using a default 150 ms tolerance. The tolerance is configurable.
- Per-record QRS output includes TP, FP, FN, sensitivity, positive predictive
  value, F1, mean/median absolute timing error, and matched/missed counts for
  NORMAL, broad non-NORMAL, and ARTIFACT annotations.
- A separate paired-NN report compares reference and detected RR intervals
  only when both adjacent source NORMAL beats have a matched detection. This
  prevents an interval from spanning over a missed reference beat.
- The paired-NN path uses reference beat classes as **validation-only oracle
  labels**. It isolates localization/timing error from beat-classification
  error; it is not a deployed beat classifier and must not be presented as
  app-side classification.
- The 0.6.0 raw detector-derived HRV and controlled missed/extra-beat scenarios
  remain available as distinct diagnostics.
- Default reports now go to `validation/reports/` when invoked with Gradle's
  `:validation:run` task, and the command prints absolute paths.

## Run

```bash
./gradlew :validation:test
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
./gradlew :validation:run --args="hrv-integrity /path/to/wfdb-corpus"
```

Optional output directory and tolerance (milliseconds):

```bash
./gradlew :validation:run --args="hrv-integrity /path/to/wfdb-corpus reports 150"
```

The command emits four files: the original HRV scenario CSV, a per-record QRS
matching CSV, a paired-NN HRV CSV, and a text summary with pooled micro metrics.

## Interpretation limits

The current WFDB reader maps `N`/`n` to NORMAL, `|` to ARTIFACT, and all other
supported beat symbols to a broad ECTOPIC bucket. That bucket includes paced,
bundle-branch, fusion, escape, and other non-normal symbols; it is not a
clinically specific ectopic label. Original WFDB symbols must be preserved in
a later release before symbol-specific conclusions are drawn.

The paired-NN report uses source classes as oracle labels only to isolate QRS
localization/timing error. It does not demonstrate that NeuroCardia can classify
beats. Raw detector HRV still treats all detected QRS events as normal and is
retained only as a diagnostic stress comparison. No result here establishes
clinical validity.

## Verification status

This source package includes new unit tests for one-to-one matching, class
counts, timing tolerance, undefined denominators, and prevention of NN interval
bridging across missed beats. Run the commands above on the Fedora host; no
full Gradle/JUnit, APK, device, or new real-corpus result is claimed by this
package until those commands have been executed and their outputs retained.


## User-host verification (2026-11-30)

The user ran and retained all four release-gate commands on Fedora:

- `:validation:test` — BUILD SUCCESSFUL
- `:app:testDebugUnitTest` — BUILD SUCCESSFUL
- `:app:assembleDebug` — BUILD SUCCESSFUL
- `:validation:run --args="hrv-integrity $HOME/physionet/mitdb"` — BUILD SUCCESSFUL

The MIT-BIH run evaluated 48/48 records and emitted 1,296 original HRV rows, 48 QRS rows, and 360 paired-NN rows. The retained QRS results were micro sensitivity 48.86%, PPV 46.31%, and F1 47.55%. This is a successful validation run, **not** an acceptable detector-performance result. Record-level performance is highly variable and requires the 0.7.1 investigation.

The exact logs and primary CSV/TXT outputs are preserved under `docs/validation/evidence/runs/0.7.0/`. The associated report is `docs/validation/REPORT-0.7.0-MITBIH-QRS-PAIRED-NN.md`. No clinical validity claim is made.

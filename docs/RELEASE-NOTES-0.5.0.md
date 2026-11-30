# NeuroCardia 0.5.0 — Reference-based QRS validation

## What changed

- Added `validation qrs-validation <wfdb-corpus-folder> [tolerance-ms=150] [output-folder]`.
- The harness loads WFDB signal data and source beat annotations, runs the current
  Pan-Tompkins detector, and performs chronological one-to-one matching in sample
  coordinates. The default matching window is ±150 ms and can be configured.
- Per-record output includes reference/detected counts, TP/FP/FN, sensitivity,
  positive predictive value, F1, and signed/absolute timing-error summaries.
- A separate CSV reports matched/missed reference annotations by the current
  `NORMAL`, `ECTOPIC`, and `ARTIFACT` mapping.
- A text summary reports pooled micro-averaged counts and explicitly lists
  records skipped because signal/reference data could not be loaded.
- Added unit tests for matching, timing error, duplicate detections, out-of-window
  events, empty inputs, and invalid sample rates.

## Interpretation limits

This is a QRS localization evaluation, not a diagnostic classifier evaluation.
The WFDB reader currently collapses original annotation symbols into three broad
beat categories; the beat-type table therefore does not preserve every original
WFDB symbol. The pooled metrics are micro-averaged and can be dominated by long
records. No claim is made here that a particular database run passed: corpus
execution and Gradle tests must be run in an environment with the required
Gradle distribution and local WFDB corpus.

## Verification status

The QRS evaluator and its WFDB/Pan-Tompkins CLI dependency slice compiled
successfully with the installed Kotlin compiler. A standalone smoke check passed
for normal matches, timing error, and duplicate-detection handling. The full
Gradle test task remains **not verified**: the Gradle 8.9 wrapper distribution
is not cached and the required download failed with `UnknownHostException` for
`services.gradle.org`. The added JUnit tests have therefore not been executed.
No real PhysioNet corpus was present in this workspace, so database-level
performance metrics have not been generated.

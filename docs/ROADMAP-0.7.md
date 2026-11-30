# NeuroCardia — Engineering and Research Roadmap (0.7.0)

This roadmap separates shipped engineering work from research hypotheses. A
feature is not a validated physiological marker merely because it can be
computed or visualized.

## 0.3.0 — Recording navigation foundation

Implemented in this source upgrade:

- Sample-index-based ECG viewport with bounded 10 s, 30 s, 60 s, and full
  recording ranges.
- Previous/next paging through long recordings.
- R-peak markers remain in the original recording coordinate system.
- Rendering reads the source array directly rather than copying each window.
- Unit tests cover viewport boundaries, short recordings, full-recording mode,
  and invalid sample-rate handling.

## 0.4 — Inspectability and provenance

Implemented in 0.4.0:
- Preserve input annotations separately from Pan-Tompkins output.
- Prevent short-recording detector bypass from passing reference annotations
  through as algorithm detections.
- Export a privacy-minimized JSON manifest with signal dimensions, exact
  source-reference annotation sample indices/types, detected peak sample
  indices, detector status, algorithm identifiers, quality metrics, and results.
- Distinguish source reference annotations from algorithm-detected beats in
  PDF reports.

Still planned:
1. Add a timeline overview/minimap so users can see where the current viewport
   sits within a long recording.
2. Add beat-level annotation overlays with separate visual channels for
   source/reference labels and algorithm detections.
3. Trace each metric to accepted/rejected intervals and excluded-beat counts.
4. Make quality warnings explain which signal-quality dimensions contributed
   to the warning. Quality scores must not be presented as a probability of
   clinical correctness.

## 0.5 — Robustness before new biomarkers

Implemented in 0.5.0:
1. A JVM beat-level QRS evaluation harness compares Pan-Tompkins detections to
   WFDB source annotations with chronological one-to-one matching and a
   configurable tolerance (default ±150 ms).
2. Timestamped per-record and pooled reports include sensitivity, positive
   predictive value, F1, TP/FP/FN, timing error, and reference beat-type counts.
3. Records without usable source annotations are explicitly skipped and listed.

Implemented in 0.5.1:
1. Added deterministic gain, baseline-wander, additive-noise, clipping, and
   0.8x/1.2x windowed-sinc resampling scenarios. Reference annotation
   times are preserved
   through transformations, and per-record reports include NORMAL, ECTOPIC,
   and ARTIFACT beat-type counts and sensitivity.
2. Added regression tests for deterministic noise, annotation preservation,
   resampling time-coordinate mapping, and finite transformed samples.

Implemented in 0.6.0:
1. Added reference-conditioned HRV comparison: reference NN intervals are
   computed only from NORMAL source annotations, dropping intervals touching
   ECTOPIC or ARTIFACT beats.
2. Added detector-derived HRV comparison for mean heart rate, mean RR, SDNN,
   RMSSD, pNN50, pNN20, SD1, SD2, and SD1/SD2, with absolute and relative
   metric errors.
3. Added deterministic single-missed-beat and single-extra-beat experiments
   to quantify downstream metric distortion.
4. Reports explicitly state that the current QRS detector does not classify
   ectopic beats; treating all detected QRS events as normal is a diagnostic
   comparison, not a validated NN-interval pipeline.

Still planned:
1. Extend robustness testing to controlled motion/muscle artefact, electrode
   dropout, saturation plateaus, and short-recording edge cases.
2. Preserve original WFDB annotation symbols end-to-end; current broad beat
   categories are insufficient for symbol-specific evaluation.
3. Quantify how ectopic/artifact exclusion and any correction strategy alter
   HRV metrics. Keep uncorrected and corrected series distinguishable.
4. Report uncertainty and insufficient-data states explicitly; do not fill
   unavailable metrics with zero.
5. Add regression fixtures for every corrected defect and preserve all current
   DSP and I/O tests.

Implemented in 0.7.0:
1. Added one-to-one QRS-to-reference matching against all supported WFDB beat
   annotations, reporting per-record and pooled TP/FP/FN, sensitivity, PPV,
   F1, and timing error.
2. Added a validation-only oracle-labelled paired-NN analysis, restricted to
   adjacent NORMAL reference beats that both matched; missed reference beats
   cannot be silently bridged.
3. Fixed the validation command's default output path and made emitted paths
   absolute in console output.

Still planned:
1. Preserve original WFDB annotation symbols end-to-end. The current reader
   groups all non-NORMAL, non-artifact symbols into a broad ECTOPIC bucket;
   this includes paced and bundle-branch beats and is not a specific clinical
   ectopic classification.
2. Develop and validate a real beat classifier separately from QRS detection.
   The oracle labels in 0.7.0 are for validation decomposition only and must
   never be used as a deployed classifier.
3. Report detector performance stratified by original WFDB symbol and rhythm
   context once symbol provenance is retained.
4. Quantify uncertainty and insufficient-data states explicitly.

## Research track — CSI and Kuramoto residual

The current companion residual paper reports a paired pilot corpus of nine
sinus and nine atrial-fibrillation recordings. It reports a narrow useful
coupling regime around K=2 and residual AUCs that differ across five tested
frequency-distribution arms; two arms do not show the reported separation.
The paper itself identifies the small corpus and distribution dependence as
limitations and calls for replication on the full reference databases.

The next research work should therefore be:

- Replicate on larger, independent reference cohorts with subject-level
  separation between development and evaluation data.
- Publish cohort selection, exclusions, preprocessing, parameter selection,
  and all negative results.
- Estimate confidence intervals and test calibration, not only point AUC.
- Freeze parameter choices before held-out evaluation; avoid optimizing K or
  frequency distributions on the evaluation cohort.
- Compare against conventional HRV baselines and assess incremental value
  using predeclared analysis.
- Keep the CSI and residual explicitly research-only until independent,
  adequately powered validation supports any stronger claim.

## Longer-term product direction

- Offline longitudinal comparison across a user's own imported recordings,
  with explicit date/time provenance and no cloud account.
- Optional live ECG acquisition only after a documented device/input protocol,
  signal synchronization checks, and hardware-specific validation.
- A reusable JVM analysis SDK with stable input/output contracts, so the same
  tested engine can serve Android and desktop tools.
- Optional on-device ML only as a separately versioned research module with
  dataset provenance, model-card documentation, calibration analysis, and a
  deterministic non-ML fallback.

## Release gate

A release is not considered complete until the Android build, all JVM unit
tests, validation harness, and device smoke test have been run and their logs
are retained. A build that could not run because dependencies were unavailable
must be marked **not verified**, never passed by assumption.


## 0.7.0 user-host verification disposition (2026-11-30)

Verified from retained Fedora logs:
- validation JVM test task: BUILD SUCCESSFUL;
- Android unit-test task: BUILD SUCCESSFUL;
- Android debug APK assembly: BUILD SUCCESSFUL;
- MIT-BIH `hrv-integrity` run: BUILD SUCCESSFUL, 48/48 records evaluated.

Measured pooled QRS matching: 51,606 TP, 59,837 FP, 54,016 FN; micro sensitivity 48.86%, PPV 46.31%, F1 47.55%. Record-level F1 ranged from 5.54% to 99.97%. The workflow is verified; detector performance is not accepted as satisfactory.

The 0.7.0 source and evidence remain the immutable baseline. The next engineering phase is 0.7.1 QRS diagnostics and root-cause investigation, specified in `docs/validation/INVESTIGATION-0.7.1-QRS.md`. Do not tune HRV metrics to mask QRS detection errors.


## 0.7.1 diagnostic instrumentation status (2026-11-30)

Implemented in the cumulative source tree:
- opt-in Pan-Tompkins trace with candidate threshold/state dispositions;
- search-back gap, window, selected sample/amplitude, and current-state limitations;
- refinement sample coordinates and localization offsets;
- record/channel/sampling/units and signal-stage summary statistics;
- original WFDB annotation symbols/codes linked to matched, missed, and FP detections;
- DSP regression coverage asserting diagnostic-mode output parity with `detect()`.

Targeted Kotlin compilation and a synthetic output-parity smoke check passed in the authoring environment. Full Gradle/JUnit validation is **not verified here** because the Gradle 8.9 distribution could not be downloaded (DNS failure). The next gate is the eight-record diagnostic run on Fedora; no QRS algorithm correction has been made or claimed.

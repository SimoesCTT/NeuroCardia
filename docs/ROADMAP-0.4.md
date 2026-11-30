# NeuroCardia — Engineering and Research Roadmap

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

1. Build a beat-level detector evaluation harness against reference annotations
   (sensitivity, positive predictive value, timing error, and failure cases).
2. Test across sample rates, gain/units, noise types, clipping, baseline wander,
   ectopy, and short recordings.
3. Quantify how ectopic/artifact exclusion and any correction strategy alter
   HRV metrics. Keep uncorrected and corrected series distinguishable.
4. Report uncertainty and insufficient-data states explicitly; do not fill
   unavailable metrics with zero.
5. Add regression fixtures for every corrected defect and preserve all current
   DSP and I/O tests.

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

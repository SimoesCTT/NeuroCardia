# NeuroCardia 0.7.0 — MIT-BIH QRS and paired-NN verification report

**Status:** user-host verified; analysis derived from retained run artifacts  
**Run timestamp:** 2026-11-30T16:18:22.280Z  
**Detector identifier:** `PanTompkins-5to15Hz-150ms-v1`  
**HRV identifier:** `Normal-beats-only-TaskForce1996-v1`  
**Matching tolerance:** 150 ms, chronological one-to-one  
**Dataset:** local MIT-BIH Arrhythmia Database corpus; 48 records evaluated

## Executive result

The 0.7.0 verification workflow completed successfully on the user's Fedora host:

- `:validation:test` — `BUILD SUCCESSFUL`
- `:app:testDebugUnitTest` — `BUILD SUCCESSFUL`
- `:app:assembleDebug` — `BUILD SUCCESSFUL`
- `:validation:run --args="hrv-integrity $HOME/physionet/mitdb"` — `BUILD SUCCESSFUL`

The MIT-BIH run evaluated 48/48 records and generated 1,296 original HRV rows, 48 QRS-match rows, and 360 paired-NN HRV rows.

**The key result is not a detector pass.** The QRS detector's pooled sensitivity was 48.86%, PPV was 46.31%, and F1 was 47.55%. Performance varied markedly by record. The detector therefore requires focused investigation before its QRS output is treated as reliable input to HRV analysis.

All eight original run artifacts supplied by the user were independently SHA-256 checked against the submitted `SHA256SUMS`; every hash matched. Derived analysis tables are also retained in this evidence directory and covered by its updated manifest.

## 1. QRS matching results

| Quantity | Result |
|---|---:|
| Reference annotations | 105,622 |
| Detector outputs | 111,443 |
| True positives | 51,606 |
| False positives | 59,837 |
| False negatives | 54,016 |
| Micro sensitivity | 48.8591% |
| Micro PPV | 46.3071% |
| Micro F1 | 47.5489% |
| Macro mean per-record sensitivity | 48.0551% |
| Macro mean per-record PPV | 46.2845% |
| Macro mean per-record F1 | 47.0256% |
| Median per-record sensitivity | 41.5666% |
| Median per-record PPV | 40.0577% |
| Median per-record F1 | 40.5883% |

The micro metrics are calculated from pooled TP/FP/FN counts. Macro metrics are unweighted means of the 48 per-record metrics. They answer different questions and should not be interchanged.

The pooled accounting identities hold for every record:

- `reference_beats = true_positives + false_negatives`
- `detected_beats = true_positives + false_positives`

### Per-record spread

Best F1 records:

| Record | Sensitivity | PPV | F1 |
|---|---:|---:|---:|
| 113 | 99.9443% | 100.0000% | 99.9721% |
| 123 | 99.7365% | 100.0000% | 99.8681% |
| 109 | 87.2778% | 87.2433% | 87.2605% |
| 100 | 84.0229% | 84.0229% | 84.0229% |
| 119 | 82.0151% | 81.9326% | 81.9738% |

Worst F1 records:

| Record | Sensitivity | PPV | F1 |
|---|---:|---:|---:|
| 102 | 5.5403% | 5.5327% | 5.5365% |
| 121 | 15.1401% | 15.0832% | 15.1116% |
| 231 | 17.6321% | 14.6020% | 15.9746% |
| 101 | 21.6202% | 21.5854% | 21.6028% |
| 122 | 21.6478% | 21.6478% | 21.6478% |

The spread is too large to summarize detector performance with one pooled score alone. Records 113 and 123 show that the implementation can perform very well under some record conditions; records 102, 121, 231, 101, and 122 show serious failure under others.

### Reference beat-type accounting

| Reader category | Matched | Missed |
|---|---:|---:|
| NORMAL | 36,164 | 35,638 |
| Broad ECTOPIC/non-NORMAL | 15,399 | 18,306 |
| ARTIFACT | 43 | 72 |

The reader currently collapses all supported non-NORMAL, non-artifact symbols into `BeatType.ECTOPIC`. This is a software grouping, not a specific clinical ectopic subtype. Original WFDB symbols are not retained in the current `EcgRecord` annotation model, so no symbol-specific clinical interpretation is justified.

## 2. Timing error

The report contains per-record mean and median absolute timing errors for matched detections. The TP-weighted mean of the per-record mean absolute timing errors is **53.03 ms**. The median of the 48 per-record median timing errors is **58.33 ms**.

These are summaries of matched detections only. They do not describe timing error for missed beats or false detections, and they do not explain the low sensitivity/PPV in the worst records.

## 3. Paired-NN HRV comparison

The paired-NN path compares RR intervals between adjacent source NORMAL annotations only when both reference beats have matched detections. It does not bridge a missed reference beat. Source beat classes are used as validation-only oracle labels.

There are 360 rows (40 records × 9 metrics). Eight records have no NORMAL source annotations and therefore have undefined reference HRV. For pNN50, 38 rather than 40 relative-error values are defined; the other two pNN50 reference values are zero or too close to zero for a meaningful relative percentage.

### Median absolute relative error

| Metric | Raw detector-output comparison | Paired-NN comparison |
|---|---:|---:|
| Heart rate | 0.852% | 0.153% |
| Mean RR | 0.851% | 0.153% |
| pNN20 | 27.045% | 10.365% |
| pNN50 | 117.216% | 71.132% |
| SDNN | 49.884% | 20.245% |
| RMSSD | 91.515% | 40.001% |
| SD1 | 91.515% | 40.001% |
| SD2 | 32.818% | 6.591% |
| SD1/SD2 | 70.548% | 24.507% |

The paired comparison reduces median relative error for every listed metric. This is evidence that conditioning the interval comparison on matched adjacent NORMAL reference beats isolates a cleaner timing/localization comparison than treating every detected QRS as a normal beat.

It is **not** an app-side beat classifier result. The detector currently labels every output annotation `NORMAL`, and the paired path imports reference beat classes as an oracle. It also evaluates only the subset of eligible adjacent NORMAL intervals whose two endpoints were both detected. It must not be presented as end-to-end HRV accuracy on the full recording.

pNN50 relative percentages are especially unstable when the reference pNN50 is near zero. Absolute errors and denominators should accompany relative percentages in future reporting.

## 4. Comparison with the 0.6.0 baseline

The 0.6.0 baseline compared reference HRV from source NORMAL annotations with HRV computed from all detector outputs treated as NORMAL. That comparison mixed beat detection, beat timing, and non-NORMAL contamination effects.

The 0.7.0 paired-NN comparison improves the experimental design by using one-to-one matches and reference beat classes to select only adjacent NORMAL intervals with both endpoints detected. Its lower median errors are therefore informative about the matched subset, but they are not a direct replacement for the 0.6.0 full-stream diagnostic. Both analyses remain preserved.

The 0.6.0 CSV files were byte-identical between the two historical exports; the differing summary timestamps did not constitute independent numerical replications. That caveat remains in force.

## 5. Source-code audit observations

A read-only inspection of the 0.7.0 source found these implementation characteristics in `dsp/.../PanTompkins.kt`:

1. The band-pass is fixed at 5–15 Hz using a cascaded second-order low-pass and high-pass biquad.
2. The derivative is a five-point finite difference; its output is squared and passed through a 150 ms moving-window integrator.
3. Adaptive thresholds are initialized from the first two seconds of integrated signal.
4. A 200 ms refractory interval and a 360 ms T-wave exclusion window are used.
5. Search-back is triggered from an RR estimate and selects the maximum integrated value in the gap; the recovered candidate does not pass through the same explicit local-peak/threshold path as primary candidates.
6. Refinement subtracts half the 150 ms integration window and searches ±50 ms around that estimate in the absolute band-passed signal. The causal filter cascade's frequency-dependent delay is not explicitly estimated in that correction.
7. All detector outputs are emitted as `BeatType.NORMAL`; no beat classifier is implemented here.

These are **inspection observations and investigation hypotheses**, not proven causes of the poor record-level scores. The aggregate CSV cannot determine whether the failures arise from filter response, threshold adaptation, search-back, signal polarity/morphology, lead selection, annotation semantics, or another issue. No detector code was changed in this evidence update.

## 6. Required 0.7.1 investigation

The next engineering step is a diagnostic-first QRS investigation:

1. Preserve 0.7.0 unchanged as the verified baseline.
2. Add reproducible per-record diagnostic exports for the selected channel, sample rate, signal range, band-pass range, integrated-signal range, primary candidates, search-back candidates, refined peaks, and reference annotations. Keep large waveform dumps opt-in.
3. Re-run records 102, 101, 121, 122, 231, and 228 alongside strong controls 113 and 123.
4. Inspect timing-offset distributions and candidate-to-reference residuals, not just aggregate TP/FP/FN.
5. Verify the selected channel and WFDB annotation/sample coordinate conventions per record before algorithm tuning.
6. Test filter and threshold behaviour on representative normal, ectopic, paced, and noisy segments; preserve original annotation symbols in the validation layer before symbol-stratified conclusions.
7. Change one algorithm component at a time, add regression fixtures for every confirmed defect, and rerun all 48 records plus existing unit tests.
8. Accept a detector correction only when the full per-record table, pooled metrics, timing distribution, and no-regression results are retained.

No numerical target is declared in advance from these results. Acceptance criteria should be predeclared before tuning and must include per-record guardrails so improvements on easy records cannot conceal regressions on difficult records.

## 7. Limitations

- This is a software validation experiment on MIT-BIH annotations, not a clinical validation study.
- The 150 ms matching tolerance is the configured experiment parameter; alternative tolerances were not evaluated in this run.
- The reader's `ECTOPIC` category is a broad non-NORMAL bucket and is not clinically specific.
- QRS matching counts every supported source annotation, regardless of beat class.
- Paired-NN results use oracle reference classes and only the subset of eligible adjacent NORMAL intervals whose endpoints were both matched.
- No Android device-side ECG acquisition or clinical workflow validation is evidenced by these logs.
- No diagnostic or treatment claims are supported.

## 8. Retained evidence and reproducibility

The directory `docs/validation/evidence/runs/0.7.0/` contains the four user-host logs, all four primary report exports, three derived summary CSVs, and a SHA-256 manifest.

The commands executed on the Fedora host were:

```bash
./gradlew :validation:test
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
./gradlew :validation:run --args="hrv-integrity $HOME/physionet/mitdb"
```

The logs establish successful Gradle task completion. They do not report an exact test-case count, so this report does not invent one.

**Milestone disposition:** 0.7.0 build, JVM test tasks, Android debug APK assembly, and 48-record validation run are verified from user-supplied logs. QRS detector performance is **not accepted as satisfactory**; 0.7.1 investigation is required.

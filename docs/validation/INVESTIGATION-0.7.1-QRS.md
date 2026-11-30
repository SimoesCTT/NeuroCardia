# NeuroCardia 0.7.1 — QRS detector investigation brief

**Parent baseline:** 0.7.0, verified 2026-11-30  
**Scope:** diagnose record-dependent QRS detection failures before modifying the detector  
**Status:** diagnostic instrumentation implemented; real-corpus traces pending; no algorithm correction claimed

## Why this work is required

The 0.7.0 MIT-BIH run evaluated 48/48 records at a 150 ms one-to-one matching tolerance:

- 105,622 reference annotations
- 111,443 detections
- 51,606 TP, 59,837 FP, 54,016 FN
- micro sensitivity 48.86%, PPV 46.31%, F1 47.55%

Record-level F1 ranges from 99.97% (record 113) and 99.87% (123) to 5.54% (102), 15.11% (121), and 15.97% (231). A global threshold or generic HRV adjustment is not an adequate response to this spread.

## Source audit: concrete areas to test

The 0.7.0 detector implementation is in:

`dsp/src/main/kotlin/com/simoesctt/neurocardia/dsp/PanTompkins.kt`

The following are test targets, not established root causes:

1. **Fixed band-pass:** 5–15 Hz biquad cascade. Check response, startup transient, phase/group delay, and sensitivity to morphology/lead.
2. **Threshold initialization:** SPKI/NPKI initialized from the first two seconds. Check whether startup rhythm/noise biases thresholds for the rest of a record.
3. **Candidate updates:** peaks within the refractory period do not visibly update the noise estimate in the same way as sub-threshold local maxima. Verify intended state transitions against the chosen Pan–Tompkins formulation.
4. **T-wave handling:** 200 ms refractory and 360 ms T-wave window. Inspect whether candidate suppression behaves correctly at different rates and morphologies.
5. **Search-back:** a missed-RR interval is searched by selecting the maximum integrated value between fixed margins. Check whether the chosen point is a true local candidate, whether threshold/state updates are coherent, and whether multiple missed beats can occur.
6. **Localization:** subtracts half the 150 ms integration window, then searches ±50 ms in the absolute band-passed signal. Measure residual timing bias by record and morphology; do not assume the causal biquad delay is covered by this shift.
7. **Signal and reference provenance:** verify channel 0, header sample rate, annotation sample positions, and physical conversion for each failure record. The current reader selects only the first channel and maps beat symbols into three broad categories.

## Diagnostic instrumentation now implemented

The opt-in `qrs-diagnostic` mode and `PanTompkins.diagnose()` trace are now in the 0.7.1 source. They leave the production `detect()` path unchanged and expose:

- record name, selected channel/description, sample rate, sample count, physical units, signal min/max/mean;
- fixed filter configuration (5–15 Hz cascaded biquads, Q=0.7071) and filtered min/max;
- integrated signal min/max and integration window in samples;
- primary local maxima and threshold values at decision time;
- candidate disposition: accepted, refractory, T-wave rejected, below threshold;
- search-back windows, chosen index, chosen integrated amplitude, and an explicit note that current recovery applies no new threshold and does not update SPKI/NPKI;
- refined sample index, half-integration-window shift, search bounds, and final refinement displacement;
- reference annotation sample index and original WFDB symbol;
- matched / missed / false-positive linkage and signed timing residual.

Keep full arrays optional to avoid huge files. The current trace writes six timestamped outputs: record metadata/summary, every integrated-signal local-maximum decision, search-back decisions, peak refinement, reference-to-detection linkage (including original WFDB symbol/code), and a text summary. Candidate rows can be large but do not include raw waveform arrays. The mode uses the same 150 ms one-to-one matcher as 0.7.0.

Run on the user's Fedora corpus:

```bash
./gradlew :validation:run --args="qrs-diagnostic $HOME/physionet/mitdb"
```

Optional output folder and record list:

```bash
./gradlew :validation:run --args="qrs-diagnostic $HOME/physionet/mitdb validation/reports 102,101,121,122,231,228,113,123"
```

The trace instrumentation was compiled with the installed Kotlin compiler, and a synthetic parity smoke check confirmed that `diagnose()` produced the same detected sample indices as `detect()` for a clean synthetic signal. The full Gradle/JUnit suite could not run in this build environment because the Gradle 8.9 distribution download failed with DNS resolution for `services.gradle.org`. This is not a test pass; Fedora-host verification is pending.

## Investigation set

| Role | Records |
|---|---|
| Poor detector output | 102, 101, 121, 122, 231, 228 |
| Strong controls | 113, 123 |
| Additional moderate controls | 100, 109, 119 |

For every record, inspect raw waveform and reference annotation alignment before interpreting algorithm stage traces. Preserve the same 0.7.0 input corpus and sample coordinates.

## Experimental discipline

- Keep 0.7.0 source and evidence immutable.
- Do not alter several detector stages in one patch.
- Establish a baseline diagnostic trace first.
- Confirm a suspected defect with a focused unit fixture.
- Change one factor at a time and rerun all DSP tests.
- Rerun the complete 48-record validation after each candidate correction.
- Compare per-record sensitivity, PPV, F1, signed/absolute timing error, and FP/FN counts.
- Retain failed experiments as evidence; do not delete or overwrite them.
- Predeclare acceptance criteria before tuning and include per-record non-regression guardrails.
- Do not optimize against the evaluation corpus and then describe it as independent validation.

## Exit criteria

The investigation is complete only when:

1. each severe record-level failure has a supported explanation or is explicitly unresolved;
2. confirmed defects have regression tests;
3. the full test suite, Android build, and 48-record validation are retained;
4. pooled and per-record metrics show the effect of each change;
5. no unsupported beat-classification or clinical claim is introduced.

No numerical performance target is asserted in advance. The next release must report the full record-level distribution, not only pooled F1.

## Explicit non-goals

- No HRV formula tuning to compensate for QRS errors.
- No use of source beat labels in the production detector.
- No inference that `BeatType.ECTOPIC` means a specific ectopic subtype.
- No claim of clinical validity or diagnostic performance.

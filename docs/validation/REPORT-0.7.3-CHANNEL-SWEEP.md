# NeuroCardia 0.7.3 — Channel-aware QRS investigation

## Interpretation of the earlier validation

The 0.6.0 HRV integrity work was useful and correct in flagging substantial disagreement between detector-derived interval series and the reference-derived series. Its scope and caveats remain as documented: the two series did not use identical beat populations, detector QRS events were treated as normal, and HRV disagreement alone could not identify the cause.

The catastrophic QRS matching results first reported by 0.7.1 were a separate issue: the WFDB annotation parser mishandled auxiliary annotation fields and corrupted some reference positions. The corrected 0.7.2 parser restores plausible annotation sample positions. The earlier 0.7.1 QRS scores must not be used as detector-performance evidence.

## 0.7.3 implementation

- Added explicit channel selection to `WfdbReader`; the existing `read()` method remains channel 0 for compatibility.
- Added `qrs-channel-sweep`, which processes every signal channel independently with the unchanged Pan–Tompkins detector.
- Reports primary-only and primary-plus-search-back matching separately.
- Computes pooled per-lead metrics from summed TP/FP/FN counts.
- No detector settings, automatic lead switching, or search-back policy were changed.

## Supplied eight-record diagnostic subset

The supplied records were 101, 102, 113, 121, 122, 123, 228 and 231. All 16 channel evaluations completed in the local Kotlin runner. The raw two-channel format-212 decoding also passed first-sample and signed checksum comparisons against the headers for both channels in all eight supplied records.

| Record | Lead | Primary F1 | F1 with search-back | Search-back additions |
|---|---|---:|---:|---:|
| 101 | MLII | 99.89% | 99.89% | 0 |
| 101 | V1 | 26.00% | 26.07% | 1 |
| 102 | V5 | 99.86% | 99.86% | 0 |
| 102 | V2 | 100.00% | 100.00% | 0 |
| 113 | MLII | 99.97% | 99.97% | 0 |
| 113 | V1 | 100.00% | 100.00% | 0 |
| 121 | MLII | 99.95% | 99.95% | 2 |
| 121 | V1 | 99.62% | 99.68% | 2 |
| 122 | MLII | 99.96% | 99.96% | 0 |
| 122 | V1 | 99.80% | 99.82% | 1 |
| 123 | MLII | 99.87% | 99.87% | 0 |
| 123 | V5 | 99.90% | 99.93% | 1 |
| 228 | MLII | 72.68% | 80.79% | 229 |
| 228 | V1 | 99.20% | 99.23% | 13 |
| 231 | MLII | 100.00% | 90.60% | 326 |
| 231 | V1 | 94.92% | 93.95% | 84 |

### Important observations

1. Record 228 is strongly lead-dependent in this detector configuration: V1 reaches 99.23% F1 versus 80.79% for MLII. This does not justify universally switching to V1; record 101 is the counterexample, with MLII at 99.89% and V1 at 26.07%.
2. Record 231's MLII primary detections achieve 100% F1 on this annotation set. Search-back adds 326 detections, all false positives, reducing F1 to 90.60%.
3. Search-back is not uniformly harmful. In record 228, it raises MLII F1 from 72.68% to 80.79%; in several other records it has little effect.
4. The pooled subset results are descriptive only. Different lead labels occur in different records, so pooled lead comparisons are not paired across a common full set of records.

## Verification limits

- The 16 channel evaluations were run against the eight records supplied in this conversation, not all 48 MIT-BIH records.
- The changed Kotlin source subset compiled successfully with the locally available Kotlin 1.9 compiler. The project's configured Gradle 8.9 wrapper could not be executed in this environment because `services.gradle.org` DNS resolution failed.
- Full Gradle/JUnit and Android build verification for 0.7.3 remains pending on the user's Fedora host.
- The channel checksum audit validates the raw format-212 demultiplexing for these eight records only.
- No detector correction or clinical-performance claim is made.

## Next validation

Run the complete 48-record channel sweep on Fedora. Review per-record and pooled per-lead results before deciding whether channel quality assessment or search-back changes are justified. Preserve the 0.7.2 and 0.7.3 outputs side by side.

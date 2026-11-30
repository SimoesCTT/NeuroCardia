# 0.7.2 WFDB Reference-Parser Correction — 8-Record Reassessment

**Status:** source correction prepared; real-record reader smoke validation completed locally; full Gradle/JUnit run remains pending on the user's Fedora host.

## Executive finding

The 0.7.1 QRS diagnostic reference counts and matching results were invalid for records containing WFDB auxiliary annotation fields. `WfdbAnnotations.parse` interpreted annotation codes 60–63 incorrectly and treated auxiliary records as time-bearing annotation cores. In particular, code 63 (AUX) carries a byte length followed by padded text bytes; those payload pairs must be consumed without advancing the annotation sample clock. Codes 60 (NUM), 61 (SUB), and 62 (CHN) are one-pair auxiliary fields and likewise do not advance time.

The prior parser instead treated code 60 as AUX, code 61 as channel, code 62 as number, and code 63 as subtype, and it added the time-delta bits from auxiliary words to the cumulative sample index. This desynchronized later annotations. The 0.7.1 diagnostic reported record 231 reference samples extending to 1,043,066 although the signal contains only 650,000 samples. That alone invalidates its previous QRS matching scores.

## Additional signal-decoder correction

WFDB format 212 stores two 12-bit samples in each three-byte group. The second sample is:

`((byte1 & 0xF0) << 4) | (byte2 & 0xFF)`

The previous implementation reversed the nibble/byte roles for channel 1. NeuroCardia currently processes channel 0, so this did not alter the first-channel detector input in the supplied run, but it made channel-1 reads and any plots based on them incorrect. The decoder has been corrected and both channels were checked against the per-signal checksums in all eight supplied headers.

## Corrected reader validation

The updated Kotlin reader was compiled directly and run against all eight uploaded `.hea`, `.dat`, and `.atr` sets. All annotation sample indices fall within the 650,000-sample signal, and both decoded signal channels match the checksum in their respective headers.

| Record | Correct annotation count | Annotation sample range | Channel 0 checksum | Channel 1 checksum |
|---|---:|---:|---:|---:|
| 101 | 1,869 | 83–649,751 | 29,832 | 19,589 |
| 102 | 2,187 | 136–649,852 | 36,962 | 13,743 |
| 121 | 1,863 | 163–649,878 | 6,097 | 6,929 |
| 122 | 2,478 | 93–649,905 | 50,671 | 19,763 |
| 228 | 2,077 | 160–649,761 | 43,150 | 36,845 |
| 231 | 1,571 | 180–649,862 | 31,762 | 53,358 |
| 113 | 1,795 | 170–649,994 | 33,184 | 24,178 |
| 123 | 1,518 | 70–649,689 | 22,856 | 34,893 |

Checksums are unsigned 16-bit representations of the signed header checksum values. All 16 channel checksum comparisons passed.

## Recomputed QRS matching using unchanged 0.7.1 detections

The detection samples from the original 0.7.1 refinement report were compared again against the corrected annotation sample positions using the same chronological one-to-one matcher and 150 ms tolerance. Detector output was not changed.

| Record | Reference | Detected | TP | FP | FN | F1 |
|---|---:|---:|---:|---:|---:|---:|
| 102 | 2,187 | 2,187 | 2,184 | 3 | 3 | 99.86% |
| 101 | 1,869 | 1,867 | 1,866 | 1 | 3 | 99.89% |
| 121 | 1,863 | 1,863 | 1,862 | 1 | 1 | 99.95% |
| 122 | 2,478 | 2,476 | 2,476 | 0 | 2 | 99.96% |
| 231 | 1,571 | 1,897 | 1,571 | 326 | 0 | 90.60% |
| 228 | 2,077 | 1,421 | 1,413 | 8 | 664 | 80.79% |
| 113 | 1,795 | 1,794 | 1,794 | 0 | 1 | 99.97% |
| 123 | 1,518 | 1,514 | 1,514 | 0 | 4 | 99.87% |

Across these eight selected records only: 14,680 TP, 339 FP, 678 FN; pooled F1 = 96.65%. This is a targeted diagnostic subset, not a full MIT-BIH corpus result and not a clinical-performance claim.

## What this changes

- The very poor 0.7.1 scores previously reported for 101, 102, 121, and 122 were artifacts of corrupted reference sample positions. With corrected annotations, these four records score approximately 99.86–99.96% F1 using the unchanged detector output.
- Controls 113 and 123 remain approximately 99.9% F1.
- Records 228 and 231 remain the genuine investigation targets in this subset. Record 228 has substantial missed-reference intervals; record 231 has 326 unmatched detections and no missed references under the corrected 150 ms matching. Their detailed waveform behavior still needs inspection before detector changes.
- The earlier three waveform plots for 101, 121, and 122 are not retained as evidence: their plotted raw amplitude ranges do not agree with the 0.7.1 channel-0 diagnostic metadata. The corrected format-212 decoder and channel checksums are now the required basis for new plots.

## Code changes in 0.7.2

1. Parse WFDB NUM/SUB/CHN/AUX fields as non-time-bearing auxiliary records.
2. Consume AUX payload according to its byte length, including pair padding.
3. Preserve SKIP handling separately from ordinary annotation cores.
4. Correct format-212 channel-1 nibble unpacking.
5. Add synthetic unit tests for auxiliary-field timing and format-212 second-channel decoding.
6. Write `qrs-diagnostic` reports to `validation/reports` rather than `validation/validation/reports`.
7. Preserve the Pan–Tompkins detector and its parameters unchanged.

## Verification limits and next step

- Direct Kotlin compilation of the updated WFDB reader passed.
- The updated Kotlin reader parsed all eight supplied annotation files, kept all sample indices within record bounds, and matched both channel checksums for all eight records.
- Full Gradle/JUnit tests could not be run in this environment because Gradle 8.9 was not cached and the wrapper distribution download failed with `UnknownHostException: services.gradle.org`.
- The original 0.7.1 diagnostic reports and waveform ZIP are preserved as evidence; they are not overwritten.

Next: run the new `:io:test`, `:validation:test`, `:dsp:test`, app unit tests, and app build on Fedora, then rerun the eight-record `qrs-diagnostic`. Only after the corrected report is available should 0.7.3 investigate record 228 and 231 detector behavior.

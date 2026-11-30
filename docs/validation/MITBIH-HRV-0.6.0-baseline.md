# MIT-BIH HRV integrity baseline — NeuroCardia 0.6.0

This note preserves the measurements reported from the user's Fedora 45 run
on 2026-11-30. The raw CSV and summary were generated locally and should be
retained alongside this source tree; the source package does not fabricate or
reconstruct those raw report files.

## Execution evidence

- Corpus: local MIT-BIH Arrhythmia Database (`~/physionet/mitdb`).
- Records discovered/evaluated: 48 / 48.
- Metric rows: 1,296 (CSV line count including header: 1,297).
- Original comparison: reference HRV from source NORMAL annotations versus
  HRV from all Pan-Tompkins detected QRS events treated as NORMAL.
- 40 records had defined relative-error values; 8 records had zero source
  NORMAL annotations and therefore no defined reference RMSSD comparison:
  107, 109, 111, 118, 124, 207, 214, 232.

## Median absolute relative error across the 40 defined records

| Metric | Detector output | One missed beat | One extra beat |
|---|---:|---:|---:|
| Heart rate | 0.85% | 0.85% | 0.85% |
| Mean RR | 0.85% | 0.85% | 0.85% |
| SDNN | 49.88% | 51.95% | 42.14% |
| RMSSD | 91.52% | 100.74% | 83.54% |
| pNN50 | 117.22% | 117.23% | 117.07% |
| SD1 | 91.52% | 100.74% | 83.54% |
| SD2 | 32.82% | 37.01% | 32.93% |

## High-error examples from detector output

| Record | Source NORMAL beats | Detected QRS | RMSSD relative error |
|---|---:|---:|---:|
| 228 | 1,391 | 1,421 | 3,154.88% |
| 233 | 2,213 | 3,076 | 1,232.66% |
| 116 | 2,298 | 2,391 | 977.00% |
| 231 | 314 | 1,897 | 950.35% |
| 119 | 1,541 | 1,987 | 908.80% |
| 106 | 1,113 | 2,040 | 464.20% |
| 205 | 2,565 | 2,643 | 403.14% |
| 223 | 2,026 | 2,605 | 397.00% |
| 102 | 99 | 2,187 | 301.95% |
| 200 | 1,056 | 2,617 | 300.60% |

## Correct interpretation

These counts are not a detector sensitivity/PPV result: the reference column
counts only NORMAL beats, while the detected column counts all QRS detections.
The WFDB reader groups all non-NORMAL supported beat symbols into a broad
ECTOPIC category, including paced and other beats. Therefore, large count
differences can reflect class composition as well as detector errors. The
0.6.0 HRV comparison is not a valid substitute for one-to-one QRS matching.

The eight zero-NORMAL records are undefined reference comparisons, not zero
error records. The 0.7.0 QRS matching report is intended to separate actual
missed/extra detections from reference beat-class composition.

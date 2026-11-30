# NeuroCardia 0.7.0 — QRS matching and paired-NN validation run

## Purpose

Run the 0.7.0 validation extension against the same local MIT-BIH corpus used
for the 0.6.0 baseline. This is the next experiment; it is not a claim that
the run has already passed.

## Preserve the 0.6.0 baseline

Use a separate extraction of the 0.7.0 source archive. Do not run the new
experiment from the 0.6.0 source checkout or overwrite the original reports.
The original 0.6.0 exports are retained under
`docs/validation/evidence/0.6.0/`.

## Fedora 45 commands

From the extracted `NeuroCardia` 0.7.0 project root:

```bash
export JAVA_HOME=/usr/lib/jvm/java-17-temurin-jdk
export PATH="$JAVA_HOME/bin:$PATH"

./gradlew :validation:test
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug

./gradlew :validation:run --args="hrv-integrity $HOME/physionet/mitdb"
```

The validation command defaults to a 150 ms one-to-one QRS matching tolerance.
It writes timestamped reports under `validation/reports/` and prints their
absolute paths. To use an explicit output directory and tolerance:

```bash
./gradlew :validation:run --args="hrv-integrity $HOME/physionet/mitdb reports 150"
```

## Expected outputs

- `hrv-integrity-*.csv` — original 0.6.0 HRV diagnostic scenarios.
- `qrs-match-*.csv` — per-record TP, FP, FN, sensitivity, PPV, F1, timing
  error, and broad reference-class match/miss counts.
- `hrv-integrity-paired-nn-*.csv` — paired reference/detected NN metrics.
- `hrv-integrity-summary-*.txt` — pooled micro metrics, run metadata, skipped
  records, and interpretation notes.

## Interpretation rules

1. QRS matching is one-to-one and includes all supported source beat
   annotations; it is not restricted to NORMAL reference beats.
2. Paired-NN metrics use source NORMAL labels as validation-only oracle labels.
   An interval is retained only when both adjacent NORMAL reference beats
   have matched detections. Never bridge a missed reference beat.
3. The reader's broad `ECTOPIC` bucket includes multiple non-NORMAL WFDB
   symbols. Do not infer a specific clinical beat subtype from that bucket.
4. Do not interpret oracle-labelled paired-NN results as an app-side beat
   classifier.
5. Report per-record results as well as pooled micro metrics. Investigate
   outliers and skipped records before making aggregate claims.
6. Preserve the complete raw output directory and exact command used.
   Do not overwrite or delete the 0.6.0 source exports.

## Evidence required to mark the run verified

Retain Gradle test output, app unit-test output, APK build output, the four
generated validation reports, and the exact run command. Mark a test or build
passed only when its actual output supports that status.


## Actual user-host run record (2026-11-30)

The commands above were executed on Fedora and retained under
`docs/validation/evidence/runs/0.7.0/`. All four Gradle tasks completed with
`BUILD SUCCESSFUL`. The MIT-BIH run evaluated 48/48 records and generated
1,296 original HRV rows, 48 QRS rows, and 360 paired-NN rows.

This run verifies that the workflow executes; it does not establish that
the detector meets a performance objective. Measured micro QRS sensitivity
was 48.86%, PPV 46.31%, and F1 47.55%, with large per-record variation.
See `REPORT-0.7.0-MITBIH-QRS-PAIRED-NN.md` and the 0.7.1 investigation brief.

# 0.7.0 user-host verification evidence

Run timestamp: 2026-11-30T16:18:22.280Z

Primary files:
- `validation-test.log`
- `app-test.log`
- `android-build.log`
- `mitbih-validation.log`
- `hrv-integrity-1796055502280.csv`
- `qrs-match-1796055502280.csv`
- `hrv-integrity-paired-nn-1796055502280.csv`
- `hrv-integrity-summary-1796055502280.txt`

Derived analysis:
- `qrs-record-analysis.csv` — all 48 per-record QRS rows sorted by F1
- `hrv-scenario-error-summary.csv` — per-scenario, per-metric relative-error summary
- `paired-nn-error-summary.csv` — paired-NN per-metric relative and absolute error summary

All eight primary files were checked against the SHA-256 values in the user's uploaded `SHA256SUMS`; all matched. `SHA256SUMS` in this directory covers all eleven data/log files.

The logs show successful Gradle task completion for validation tests, Android unit tests, debug APK assembly, and the 48-record MIT-BIH validation command. Exact test-case counts are not stated in the logs and are intentionally not inferred.

See `../../../REPORT-0.7.0-MITBIH-QRS-PAIRED-NN.md` for results and limitations, and `../../../INVESTIGATION-0.7.1-QRS.md` for the next engineering investigation.

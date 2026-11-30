# 0.7.1 reference-parser reassessment evidence

The six original 0.7.1 diagnostic exports and user-supplied eight-record WFDB archive are preserved here. The original diagnostic outputs must not be treated as valid QRS accuracy evidence because the 0.7.1 WFDB annotation reader misparsed NUM/SUB/CHN/AUX fields.

`corrected-qrs-reference-results.csv` reuses the original 0.7.1 detected sample positions but rematches them against the corrected annotation positions. `WFDB-READER-VERIFICATION.txt` records direct Kotlin reader compilation and all 16 signal-channel checksum checks.

The source correction and full interpretation are documented in `docs/validation/REPORT-0.7.2-WFDB-REFERENCE-PARSER-CORRECTION.md`.

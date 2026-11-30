# Preserved 0.6.0 experiment exports

This directory contains the four original user-supplied report files from the
30 November 2026 MIT-BIH HRV integrity runs. The CSVs are preserved byte for
byte; the two run timestamps are retained in their original filenames and
summary contents.

The two CSVs have identical SHA-256 values. They are separate recorded
executions but provide one identical numerical result set, not independent
numerical replications.

Verify the files from this directory with:

    sha256sum -c SHA256SUMS

The derived technical note is in
`docs/papers/MITBIH-HRV-Integrity-Baseline-0.6.0.pdf`. See
`../MITBIH-HRV-0.6.0-baseline.md` for tabulated baseline results and limits.

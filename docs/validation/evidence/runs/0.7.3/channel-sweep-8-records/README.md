# 0.7.3 channel sweep — supplied eight-record subset

Run timestamp: 2026-11-30T17:51:29.287Z (authoring environment UTC)

Records: 101, 102, 113, 121, 122, 123, 228, 231.

This run used the supplied MIT-BIH `.hea`, `.dat`, and `.atr` files. The unchanged Pan–Tompkins detector was run independently on both channels. Matching used the original WFDB annotations and a 150 ms one-to-one tolerance.

The CSV contains one row per record/channel and pooled rows by exact lead label. It separates primary-only detections from detections after search-back. Pooled rates are computed from summed TP/FP/FN counts.

This is an eight-record diagnostic subset, not a complete 48-record MIT-BIH corpus validation and not a clinical-performance result. No lead selection or detector parameter change was made.

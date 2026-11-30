# NeuroCardia 0.7.3 — Channel-aware QRS validation

## Purpose

0.7.3 adds a read-only, corpus-wide comparison of every signal channel in each WFDB record. It is a validation and investigation release; it does not change Pan–Tompkins filtering, thresholds, refractory behavior, search-back, or localization.

## Changes

- Added `WfdbReader.readChannel(basePath, channelIndex, attachAnnotations)` while preserving `WfdbReader.read()` as channel 0 for compatibility.
- Added `qrs-channel-sweep` validation mode. With no record list, it evaluates every `.hea`/`.dat` record discovered in the supplied corpus directory. An optional comma-separated list restricts the run for diagnostics.
- Exports per-record/per-lead and pooled-per-lead results, including primary-only and primary-plus-search-back TP/FP/FN, sensitivity, PPV, F1, mean absolute timing error, candidate counts, search-back additions, and signal amplitude statistics.
- Separates primary detections from search-back additions using the diagnostic trace; this is an accounting view and does not alter detector output.
- Adds a two-channel WFDB format-212 channel-selection regression test.
- Increments Android app metadata to versionCode 10 / versionName 0.7.3.

## Validation policy

- No automatic lead selection is introduced.
- No global search-back disable or threshold adjustment is introduced.
- Pooled rates are computed from summed TP/FP/FN, not by averaging per-record percentages.
- Channel labels are grouped by exact header description. Different leads remain separate groups.
- QRS matching remains one-to-one with the existing 150 ms tolerance by default.
- The report is diagnostic evidence, not a clinical-performance claim.

## Command

```bash
./gradlew :validation:run --args="qrs-channel-sweep /path/to/mitdb"
```

Optional output directory and record subset:

```bash
./gradlew :validation:run --args="qrs-channel-sweep /path/to/mitdb validation/reports 228,231,113"
```

## Verification status

Source changes and packaging are prepared from the Fedora-verified 0.7.2 build-fix archive. The current authoring environment cannot download the Gradle 8.9 distribution (`services.gradle.org` DNS unavailable), so 0.7.3 Gradle/JUnit and corpus-wide runtime verification must be performed on the Fedora host. No 0.7.3 test pass is claimed here.

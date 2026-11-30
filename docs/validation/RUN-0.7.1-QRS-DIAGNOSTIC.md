# 0.7.1 QRS diagnostic run protocol

## Preconditions

- Use the cumulative 0.7.1 source tree and the same MIT-BIH record corpus used
  for the 0.7.0 run.
- Do not modify `PanTompkins` thresholds, filters, or search-back behavior.
- The command reads `.hea`, `.dat`, and `.atr` files and writes reports only.

## Build and regression checks

```bash
export JAVA_HOME=/usr/lib/jvm/java-17-temurin-jdk
export PATH="$JAVA_HOME/bin:$PATH"
./gradlew :dsp:test
./gradlew :validation:test
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
```

## Eight-record diagnostic trace

```bash
./gradlew :validation:run --args="qrs-diagnostic $HOME/physionet/mitdb"
```

Default records: `102,101,121,122,231,228,113,123`.

To choose a different output folder or record list:

```bash
./gradlew :validation:run --args="qrs-diagnostic $HOME/physionet/mitdb validation/reports 102,101,121,122,231,228,113,123"
```

## Expected files

The command prints absolute paths for six timestamped files:

1. `qrs-diagnostic-records-*.csv` — sample rate, selected channel, units,
   signal-stage statistics, fixed filter/window parameters, and per-record
   one-to-one matching metrics.
2. `qrs-diagnostic-candidates-*.csv` — every integrated-signal local maximum,
   thresholds, SPKI/NPKI before/after, last accepted integrated sample, and
   disposition.
3. `qrs-diagnostic-searchback-*.csv` — each gap exceeding RR-miss threshold,
   its search interval, chosen sample, and integrated amplitude.
4. `qrs-diagnostic-refinement-*.csv` — integrated sample, half-window shift,
   search bounds, final sample, and refinement displacement.
5. `qrs-diagnostic-reference-linkage-*.csv` — original WFDB symbol/code,
   reference sample, matched detection and signed residual, or missed/FP status.
6. `qrs-diagnostic-summary-*.txt` — method and interpretation notes.

No raw waveform arrays are duplicated into CSV. Preserve all six files without
editing them. Also retain the command output and the four build/test task logs.

## Interpretation

The mode is observational. It runs the existing detector and compares its
output using one-to-one chronological matching at 150 ms. A high or low
threshold disposition is an algorithm-state description, not a clinical beat
classification. Search-back currently selects the maximum integrated value
inside the fixed interval without a new threshold check or SPKI/NPKI update.
The reference linkage retains original WFDB symbols so subsequent analysis can
separate morphology/symbol groups without changing production beat labels.

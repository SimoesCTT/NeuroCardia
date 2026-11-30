# NeuroCardia 0.7.1 — QRS diagnostic instrumentation

## Purpose

0.7.1 is a diagnostic-first investigation build responding to the highly
variable 0.7.0 MIT-BIH QRS matching results. It adds trace visibility without
intentionally changing the Pan-Tompkins detector's decisions or parameters.
No detector correction or performance improvement is claimed.

## Changes

- Added `PanTompkins.diagnose()` with input, band-pass, and integrated-signal
  summary statistics; fixed filter/window configuration; initial SPKI/NPKI;
  every integrated-signal local maximum; threshold values; SPKI/NPKI before
  and after each candidate; and candidate disposition.
- Added search-back trace rows with the RR-miss gap, search window, chosen
  integrated sample, and selected amplitude. The report explicitly records
  that the current search-back implementation applies no additional threshold
  and does not update SPKI/NPKI on recovery.
- Added refinement trace rows with integrated peak, half-window-shifted
  estimate, search bounds, selected band-pass maximum, and localization offsets.
- Added original WFDB annotation symbol/code linkage for matched, missed, and
  false-positive detections, preserving the source labels for analysis without
  changing the app's broad `BeatType` mapping.
- Added `qrs-diagnostic`, defaulting to records 102, 101, 121, 122, 231, 228,
  113, and 123.
- Added a DSP regression test requiring diagnostic output to match the normal
  detector output exactly on synthetic signals.
- Bumped Android package version metadata to 0.7.1 (versionCode 8).

## Run the diagnostic set

```bash
export JAVA_HOME=/usr/lib/jvm/java-17-temurin-jdk
export PATH="$JAVA_HOME/bin:$PATH"
./gradlew :dsp:test
./gradlew :validation:test
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
./gradlew :validation:run --args="qrs-diagnostic $HOME/physionet/mitdb"
```

The diagnostic command writes six timestamped files under
`validation/reports/`: record metadata, candidate decisions, search-back
windows, refinement details, reference/detection linkage, and a summary.
It does not export full waveform arrays.

## Verification status at package creation

- Targeted Kotlin compilation of the diagnostic detector, WFDB reader, matcher,
  and validation mode: successful.
- Synthetic smoke check: `diagnose()` and `detect()` returned identical sample
  indices (14 detections); trace output contained candidate and refinement rows.
- Full Gradle/JUnit suite: **not verified in this authoring environment**;
  Gradle 8.9 download failed because `services.gradle.org` could not be resolved.
- MIT-BIH 0.7.1 diagnostic run: pending Fedora-host execution.

## Interpretation and limits

This release is diagnostic instrumentation, not a detector fix. It makes no
claim that candidate dispositions are clinically meaningful beat classes,
that the algorithm is clinically validated, or that 0.7.0's poor records have
been corrected. The 0.7.0 reports and logs remain preserved as the baseline.

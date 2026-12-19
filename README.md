# NeuroCardia


<!-- payhip-funnel -->
> **▶ Get NeuroCardia ready to use:** [Buy on Payhip — instant download](https://payhip.com/b/xnpFW?utm_source=github&utm_medium=readme&utm_campaign=NeuroCardia) · Support: amexsimoes@gmail.com
> Prefer building from source? This repo has you covered — see the install/build docs below.
<!-- /payhip-funnel -->

## 0.7.1 — QRS diagnostic instrumentation

The 0.7.1 investigation build adds an opt-in `qrs-diagnostic` validation mode
and a trace API around the existing Pan-Tompkins pipeline. It records local
maxima and threshold/state decisions, search-back windows and selections,
refinement offsets, record/channel metadata, and original WFDB annotation
symbols with one-to-one match linkage. The detector's thresholds, filter,
search-back decisions, and production `detect()` path are not intentionally
changed. Diagnostic-mode parity is covered by a DSP regression test.

Run the eight-record investigation set on a local MIT-BIH checkout:

    ./gradlew :validation:run --args="qrs-diagnostic $HOME/physionet/mitdb"

The default set is 102, 101, 121, 122, 231, 228, 113, and 123. Timestamped
CSV/TXT reports are written to `validation/reports/`. See
`docs/RELEASE-NOTES-0.7.1.md` and `docs/validation/INVESTIGATION-0.7.1-QRS.md`.

## 0.7.0 — user-host verified; QRS investigation required

On 2026-11-30 the Fedora host completed the validation JVM tests, Android unit tests, debug APK assembly, and 48-record MIT-BIH validation run successfully. The retained QRS report measured 48.86% micro sensitivity, 46.31% micro PPV, and 47.55% micro F1, with substantial record-to-record variation. A successful run does not mean the detector passed its performance objective.

- Full measured results: `docs/validation/REPORT-0.7.0-MITBIH-QRS-PAIRED-NN.md`
- PDF report: `docs/validation/REPORT-0.7.0-MITBIH-QRS-PAIRED-NN.pdf`
- Original logs and report exports: `docs/validation/evidence/runs/0.7.0/`
- Next phase: `docs/validation/INVESTIGATION-0.7.1-QRS.md`

## 0.6.0 — Beat-level HRV integrity

- Adds a WFDB validation command comparing HRV metrics from source NORMAL
  annotations with metrics derived from Pan-Tompkins detections.
- Reports reference beat-class counts and per-metric absolute/relative error
  for mean heart rate, mean RR, SDNN, RMSSD, pNN50, pNN20, SD1, SD2, and SD1/SD2.
- Adds deterministic one-missed-beat and one-extra-beat experiments to show
  how event-stream errors alter downstream HRV measurements.
- Reference intervals touching ECTOPIC or ARTIFACT annotations are excluded.
  Detector-derived intervals are explicitly labelled as QRS-only: the detector
  does not classify ectopic beats.

Run against a local WFDB corpus:

    ./gradlew :validation:run --args="hrv-integrity /path/to/wfdb-corpus"

See `docs/RELEASE-NOTES-0.6.0.md` for interpretation limits and verification.

An open-source Android application for offline, on-device analysis of
single-lead ECG recordings.

NeuroCardia loads an ECG file, detects R-peaks, computes conventional
heart-rate-variability (HRV) metrics, assesses signal quality on four
independent axes, and produces a report. It does all of this on the
handset, with no network connection, no user accounts, and no
telemetry. It runs identically in airplane mode.

## 0.5.1 — QRS robustness experiments

- Adds a deterministic perturbation matrix to the JVM validation harness:
  gain changes, sinusoidal baseline wander, seeded additive noise, symmetric
  clipping, and 0.8x/1.2x windowed-sinc resampling.
- Source reference annotations are preserved for amplitude/noise/clipping
  transformations and mapped to the new sample grid for windowed-sinc resampling.
- Reports per-record/per-scenario TP/FP/FN, sensitivity, PPV, F1, timing error,
  and NORMAL/ECTOPIC/ARTIFACT reference-beat breakdowns.
- Synthetic perturbations are explicitly distinguished from validation on
  untouched clinical/reference recordings.

Run against a local WFDB corpus:

    ./gradlew :validation:run --args="qrs-robustness /path/to/wfdb-corpus 150"

See `docs/RELEASE-NOTES-0.5.1.md` for scope and verification status.

## 0.5.0 — Reference-based QRS validation

- Adds a JVM validation command that evaluates Pan-Tompkins detections
  against WFDB reference beat annotations using chronological one-to-one
  matching and a configurable timing tolerance (default 150 ms).
- Reports pooled and per-record sensitivity, positive predictive value,
  F1, false positives, and false negatives; per-record reports also include
  signed/absolute beat-timing error.
- Exports a beat-type breakdown for NORMAL, ECTOPIC, and ARTIFACT reference
  annotations. Reference beat classes are retained as supplied by the current
  WFDB reader's conservative classification mapping.
- Writes timestamped CSV and text reports. Records without readable reference
  annotations are explicitly skipped and listed rather than treated as empty
  ground truth.

Run against a local WFDB corpus:

    ./gradlew :validation:run --args="qrs-validation /path/to/mit-bih-arrhythmia-database-1.0.0 150"

This evaluates QRS localization only. It does not establish diagnostic
accuracy or clinical suitability. See `docs/RELEASE-NOTES-0.5.0.md`.



## 0.4.0 — Scientific traceability

- Preserves source WFDB annotations separately from algorithmic QRS detections.
- Prevents short-recording detector bypass from treating reference labels as detections.
- Adds a privacy-minimized JSON analysis manifest containing exact reference
  annotation and detected-peak sample positions, algorithm identifiers, and
  signal-quality/analysis metrics.
- Adds a versioned JSON Schema and PDF provenance counts.
- Adds tests for manifest serialization and annotation/detection separation.

See `docs/RELEASE-NOTES-0.4.0.md`.

## 0.3.0 — ECG viewport navigation

- Added bounded, sample-index-based waveform viewports for 10-second,
  30-second, 60-second, and full-recording views.
- Added previous/next navigation so long recordings can be inspected
  beyond the first window.
- R-peak overlays now remain aligned to their original recording sample
  indices while navigating.
- Waveform rendering reads the selected range directly from the source
  array instead of allocating a copied signal window on redraw.
- Added unit tests for viewport bounds, short recordings, full-recording
  mode, and invalid sample-rate handling.

This is a visualization and workflow improvement. It does not change the
underlying ECG detection, HRV, signal-quality, or CSI algorithms.

## WHAT IT DOES

- **Loads** single-lead ECG recordings from local files (WFDB, CSV).
- **Detects** R-peaks with a pure-Kotlin implementation of the
  Pan-Tompkins algorithm.
- **Computes** time-domain HRV (RMSSD, SDNN, pNN50), frequency-domain
  HRV (LF, HF, LF/HF), and Poincare features (SD1, SD2, SD1/SD2).
- **Scores** signal quality on four independent axes (signal-to-noise
  ratio, flatline fraction, clipping fraction, baseline wander
  fraction), with a composite verdict.
- **Exports** CSV, PDF, and privacy-minimized JSON analysis manifests.
- **Runs a research feature** — the Cardiac Synchronization Index
  (CSI), a phase-domain metric derived from a Kuramoto coupled-
  oscillator network driven by the RR tachogram. The CSI is a research
  feature, not a clinical diagnostic. See the companion residual paper
  for its scope and limitations.


## WHY IT EXISTS

Most open-source ECG and HRV tools assume a workstation, a network
connection, and a command-line interface. NeuroCardia's contribution
is the **deployment envelope**: offline, on-device, open-source ECG
analysis on commodity Android hardware. The algorithms are standard.
The delivery is not.


## MODULES

  :engine      — Kuramoto network (K is a per-call parameter)
  :io          — CSV and WFDB readers/writers, EcgRecord, MetricKeys
  :dsp         — Pan-Tompkins, HRV, CSI, SignalQuality
  :batch       — batch processing with all metrics
  :validation  — validation harness (JVM-only, runs in <1 s per mode)
  :app         — Android UI (Compose, thin shell)

The `:engine`, `:io`, `:dsp`, `:batch`, and `:validation` modules are
pure Kotlin/JVM with no Android dependency. They can be consumed by
any JVM project.


## BUILD

    ./gradlew :app:assembleDebug     # Android APK
    ./gradlew :validation:run        # JVM validation harness


## REPRODUCIBILITY

Every validation experiment runs from a single Gradle command:

    ./gradlew :validation:run --args="<mode> <args>"

Reports are written to `validation/reports/` with timestamped
filenames. The full analysis in the companion documents is reproducible
from the repository on any JVM, using publicly available PhysioNet
datasets, without network access at analysis time.


## DOCUMENTATION

  docs/papers/README.md                 Index of the research documents
  docs/papers/whitepaper.tex            Technical and regulatory overview
  docs/papers/kuramoto-engine.tex       Mathematics of the CSI
  docs/papers/sensitivity-analysis.tex  Validation protocol and results
  docs/papers/residual-paper.tex        The residual finding
  docs/ROADMAP-0.7.md                  Engineering and research roadmap
  docs/validation/MITBIH-HRV-0.6.0-baseline.md  User-run MIT-BIH baseline evidence
  docs/papers/MITBIH-HRV-Integrity-Baseline-0.6.0.pdf  Baseline technical note
  docs/validation/evidence/0.6.0/  Original CSV/TXT exports and SHA256SUMS
  docs/validation/RUN-0.7.0-QRS-AND-PAIRED-NN.md  Reproducible 0.7.0 run protocol
  docs/schemas/analysis-manifest-v1.schema.json  JSON export contract

## RELEASE SIGNING

Release signing credentials are never stored in the repository. To build a
signed release, provide these values through environment variables or local
Gradle properties (do not commit them):

    NEUROCARDIA_RELEASE_STORE_FILE
    NEUROCARDIA_RELEASE_STORE_PASSWORD
    NEUROCARDIA_RELEASE_KEY_ALIAS
    NEUROCARDIA_RELEASE_KEY_PASSWORD

For example, export the four variables in your local shell and run:

    ./gradlew :app:assembleRelease

If signing values are not supplied, Gradle produces an unsigned release APK.


## INTENDED USE

NeuroCardia is intended for research and educational use. It is not a
diagnostic device, does not replace standard ECG interpretation, and
does not produce clinical recommendations. The phase-domain CSI is a
research feature and is labeled as not-for-clinical-use in the
application. Every report includes a disclaimer requiring review by a
qualified clinician before any clinical decision.


## LICENSE

Software: GPL-3.0-or-later.
Documents: CC-BY-4.0.

## 0.7.2 WFDB reference parser correction

0.7.2 corrects WFDB NUM/SUB/CHN/AUX annotation parsing and format-212 second-channel unpacking. The Pan–Tompkins detector is unchanged. The corrected reader was checked against all eight supplied MIT-BIH headers: both channel checksums matched and all annotation samples were within signal bounds. Full Gradle/JUnit verification remains pending on the Fedora host. See `docs/validation/REPORT-0.7.2-WFDB-REFERENCE-PARSER-CORRECTION.md`.

## QRS channel comparison (0.7.3)

To compare all WFDB signal channels independently without changing the detector:

```bash
./gradlew :validation:run --args="qrs-channel-sweep /path/to/mitdb"
```

The report separates primary detections from search-back additions and writes per-record and pooled-per-lead metrics under `validation/reports/`. It does not automatically choose a lead or alter detector parameters. See `docs/RELEASE-NOTES-0.7.3.md`.

## Install

### Download an APK

Download the APK attached to a release on the
[Releases page](https://github.com/SimoesCTT/NeuroCardia/releases), transfer it to
your Android device if needed, and open it to install (you may need to allow
installing from your browser/file manager). Release-workflow APKs are unsigned unless the maintainer configures signing locally; a signed release build requires the maintainer's signing key.

### Build from source

Requirements: Android Studio, or JDK 17 plus the Android SDK.

```bash
git clone https://github.com/SimoesCTT/NeuroCardia.git
cd NeuroCardia
./gradlew assembleDebug
```

The debug APK is written under `app/build/outputs/apk/debug/`. You can also
open the project in Android Studio and run/build it from there.

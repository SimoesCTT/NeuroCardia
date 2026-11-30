# NeuroCardia 0.4.0 — Scientific traceability

## Preserved reference annotations

- The original input annotations are captured before QRS detection.
- Pan-Tompkins detections remain a separate result and continue to drive the
  current single-file HRV/CSI pipeline.
- Short recordings below the detector's minimum duration now produce an
  explicit empty detector output instead of passing source annotations
  through as if they were detections.
- PDF reports distinguish source reference annotations from algorithm-
  detected beats.

## Analysis provenance

- Added a shareable JSON analysis manifest.
- The manifest records input format, sample rate, sample count, duration,
  signal units, source annotation counts by type, detected beat count,
  detector execution status, algorithm identifiers, quality metrics, and
  analysis metrics. The manifest includes the exact source-reference
  annotation sample indices/types and the algorithm-detected peak sample
  indices, so the two series can be independently compared.
- Published the versioned JSON Schema at
  `docs/schemas/analysis-manifest-v1.schema.json`.
- The manifest deliberately excludes source filenames, local paths, Android
  URIs, patient identifiers, and free-form source metadata.
- JSON object keys are sorted for stable output; non-finite metric values are
  represented as JSON `null`.

## Tests added

- Manifest separation of source annotation and detector counts.
- Stable JSON serialization independent of map insertion order.
- Non-finite values serialized as `null`.
- JSON string escaping.
- Pan-Tompkins short-recording behavior does not pass through source
  reference annotations.

## Verification

`git diff --check` is run during packaging. The Gradle wrapper distribution
is not cached in this environment and `services.gradle.org` is unreachable.
Therefore the Android build and JVM test suites remain **not verified** here.

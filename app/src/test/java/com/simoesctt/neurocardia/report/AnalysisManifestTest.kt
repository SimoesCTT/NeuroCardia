package com.simoesctt.neurocardia.report

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AnalysisManifestTest {

    private fun sampleManifest() = AnalysisManifest(
        schemaVersion = 1,
        appVersion = "0.4.0",
        inputFormat = "WFDB",
        sampleRateHz = 360.0,
        sampleCount = 360_000,
        durationSeconds = 1_000.0,
        signalUnits = "MV",
        sourceReferenceAnnotations = listOf(
            ManifestAnnotation(100, "NORMAL", manual = false),
            ManifestAnnotation(520, "ECTOPIC", manual = false)
        ),
        detectedPeakSamples = listOf(940, 102, 519),
        detectorStatus = "executed",
        algorithmVersions = mapOf("qrs_detector" to "PanTompkins-v1"),
        qualityMetrics = mapOf("score" to 0.91, "snr_db" to 18.2),
        analysisMetrics = mapOf("heart_rate_bpm" to 72.0, "rmssd_ms" to 34.5)
    )

    @Test
    fun json_contains_input_and_detection_counts_separately() {
        val json = sampleManifest().toJson()

        assertTrue(json.contains("\"source_annotation_counts\""))
        assertTrue(json.contains("\"NORMAL\": 1"))
        assertTrue(json.contains("\"source_reference_annotations\":"))
        assertTrue(json.contains("\"sample_index\":100"))
        assertTrue(json.contains("\"detected_peak_samples\": [102, 519, 940]"))
        assertTrue(json.contains("\"detected_beat_count\": 3"))
        assertTrue(json.contains("\"detector_status\": \"executed\""))
        assertTrue(json.contains("\"qrs_detector\": \"PanTompkins-v1\""))
        assertFalse(json.contains("\"source_name\""))
        assertFalse(json.contains("\"patient_id\""))
    }

    @Test
    fun json_output_is_stable_across_map_insertion_order() {
        val first = sampleManifest()
        val second = first.copy(
            sourceReferenceAnnotations = first.sourceReferenceAnnotations.reversed(),
            detectedPeakSamples = first.detectedPeakSamples.reversed(),
            algorithmVersions = linkedMapOf("qrs_detector" to "PanTompkins-v1"),
            analysisMetrics = linkedMapOf(
                "rmssd_ms" to 34.5,
                "heart_rate_bpm" to 72.0
            )
        )

        assertTrue(first.toJson() == second.toJson())
    }

    @Test
    fun non_finite_values_are_encoded_as_json_null() {
        val json = sampleManifest().copy(
            qualityMetrics = mapOf("snr_db" to Double.NaN),
            analysisMetrics = mapOf("unknown" to Double.POSITIVE_INFINITY)
        ).toJson()

        assertTrue(json.contains("\"snr_db\": null"))
        assertTrue(json.contains("\"unknown\": null"))
        assertFalse(json.contains("NaN"))
        assertFalse(json.contains("Infinity"))
    }

    @Test
    fun strings_are_json_escaped() {
        val json = sampleManifest().copy(appVersion = "test\"\\line\nnext").toJson()

        assertTrue(json.contains("test\\\"\\\\line\\nnext"))
    }
}

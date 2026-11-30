package com.simoesctt.neurocardia.validation

import com.simoesctt.neurocardia.io.Annotation
import com.simoesctt.neurocardia.io.BeatType
import com.simoesctt.neurocardia.io.MetricKeys
import org.junit.Assert.*
import org.junit.Test

class HrvIntegrityTest {
    @Test fun reference_hrv_excludes_both_intervals_touching_ectopic_beats() {
        val annotations = listOf(
            Annotation(0), Annotation(250), Annotation(500, BeatType.ECTOPIC),
            Annotation(750), Annotation(1000, BeatType.ARTIFACT), Annotation(1250), Annotation(1500)
        )
        val snapshot = HrvIntegrity.fromReference(annotations, 250.0)
        assertEquals(listOf(1000.0, 1000.0), snapshot.rrIntervals)
        assertEquals(5, snapshot.beatCount)
    }

    @Test fun perfect_detected_normal_beats_match_reference_hrv() {
        val annotations = listOf(Annotation(0), Annotation(250), Annotation(500), Annotation(750), Annotation(1000))
        val result = HrvIntegrity.compare(annotations, listOf(0, 250, 500, 750, 1000), 250.0)
        assertEquals(0.0, result.deltas[MetricKeys.HEART_RATE_BPM]!!.absoluteError!!, 1e-12)
        assertEquals(0.0, result.deltas[MetricKeys.SDNN_MS]!!.absoluteError!!, 1e-12)
        assertEquals(0.0, result.deltas[MetricKeys.RMSSD_MS]!!.absoluteError!!, 1e-12)
    }

    @Test fun a_missed_beat_changes_the_rr_series_and_is_reported() {
        val peaks = listOf(0, 250, 500, 750, 1000, 1250)
        val missed = HrvIntegrity.withOneMissedBeat(peaks)
        assertEquals(5, missed.size)
        assertFalse(missed.contains(750))
        val before = HrvIntegrity.fromDetectedSamples(peaks, 250.0)
        val after = HrvIntegrity.fromDetectedSamples(missed, 250.0)
        assertNotEquals(before.rrIntervals, after.rrIntervals)
    }

    @Test fun an_extra_beat_is_inserted_at_midpoint_of_longest_interval() {
        val peaks = listOf(0, 250, 750, 1000)
        val extra = HrvIntegrity.withOneExtraBeat(peaks)
        assertEquals(listOf(0, 250, 500, 750, 1000), extra)
    }

    @Test fun insufficient_series_omits_undefined_metrics_instead_of_emitting_nan() {
        val result = HrvIntegrity.fromDetectedSamples(listOf(10, 20), 250.0)
        assertTrue(result.metrics.containsKey(MetricKeys.HEART_RATE_BPM))
        assertFalse(result.metrics.containsKey(MetricKeys.RMSSD_MS))
        assertTrue(result.metrics.values.all { it.isFinite() })
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejects_invalid_sample_rate() {
        HrvIntegrity.fromDetectedSamples(listOf(1, 2), 0.0)
    }
}

package com.simoesctt.neurocardia.validation

import com.simoesctt.neurocardia.io.Annotation
import com.simoesctt.neurocardia.io.BeatType
import org.junit.Assert.*
import org.junit.Test

class QrsReferenceMatcherTest {
    @Test fun qrs_matcher_counts_all_reference_classes_not_only_normal_beats() {
        val refs = listOf(
            Annotation(100, BeatType.NORMAL),
            Annotation(300, BeatType.ECTOPIC),
            Annotation(500, BeatType.ARTIFACT),
            Annotation(700, BeatType.NORMAL)
        )
        val result = QrsValidation.evaluate(refs, listOf(105, 295, 510, 900), 1000.0, 20.0)
        assertEquals(3, result.overall.truePositive)
        assertEquals(1, result.overall.falsePositive)
        assertEquals(1, result.overall.falseNegative)
        assertEquals(1, result.referenceCountsByType[BeatType.NORMAL]!!.truePositive)
        assertEquals(1, result.referenceCountsByType[BeatType.ECTOPIC]!!.truePositive)
        assertEquals(1, result.referenceCountsByType[BeatType.ARTIFACT]!!.truePositive)
        assertEquals(1, result.referenceCountsByType[BeatType.NORMAL]!!.falseNegative)
    }

    @Test fun paired_nn_intervals_do_not_bridge_over_a_missed_reference_beat() {
        val refs = listOf(
            Annotation(0), Annotation(250), Annotation(500), Annotation(750, BeatType.ECTOPIC),
            Annotation(1000), Annotation(1250)
        )
        val match = QrsValidation.evaluate(refs, listOf(2, 252, 1002, 1252), 250.0, 20.0)
        val (referenceRr, detectedRr) = QrsReferenceMatcher.pairedNormalIntervals(refs, match.matches, 250.0)
        assertEquals(listOf(1000.0, 1000.0), referenceRr)
        assertEquals(listOf(1000.0, 1000.0), detectedRr)
    }

    @Test fun timing_jitter_is_reflected_in_paired_detected_nn_intervals() {
        val refs = listOf(Annotation(0), Annotation(250), Annotation(500), Annotation(750))
        val match = QrsValidation.evaluate(refs, listOf(2, 253, 501, 752), 250.0, 20.0)
        val (referenceRr, detectedRr) = QrsReferenceMatcher.pairedNormalIntervals(refs, match.matches, 250.0)
        assertEquals(listOf(1000.0, 1000.0, 1000.0), referenceRr)
        assertEquals(listOf(1004.0, 992.0, 1004.0), detectedRr)
    }
}

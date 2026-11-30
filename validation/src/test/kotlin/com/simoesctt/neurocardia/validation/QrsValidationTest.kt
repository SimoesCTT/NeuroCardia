package com.simoesctt.neurocardia.validation

import com.simoesctt.neurocardia.io.Annotation
import com.simoesctt.neurocardia.io.BeatType
import org.junit.Assert.*
import org.junit.Test

class QrsValidationTest {
    @Test fun matchesWithinToleranceAndComputesTimingError() {
        val result = QrsValidation.evaluate(
            reference = listOf(Annotation(100, BeatType.NORMAL), Annotation(300, BeatType.ECTOPIC)),
            detectedSamples = listOf(105, 296), sampleRateHz = 1000.0, toleranceMs = 10.0
        )
        assertEquals(2, result.overall.truePositive)
        assertEquals(0, result.overall.falsePositive)
        assertEquals(0, result.overall.falseNegative)
        assertEquals(1.0, result.overall.sensitivity!!, 0.0)
        assertEquals(4.5, result.meanAbsoluteErrorMs!!, 0.000001)
        assertEquals(0.5, result.meanSignedErrorMs!!, 0.000001)
        assertEquals(1, result.referenceCountsByType[BeatType.NORMAL]!!.truePositive)
        assertEquals(1, result.referenceCountsByType[BeatType.ECTOPIC]!!.truePositive)
    }

    @Test fun duplicateDetectionsCannotMatchTheSameReferenceTwice() {
        val result = QrsValidation.evaluate(
            reference = listOf(Annotation(100)), detectedSamples = listOf(99, 101),
            sampleRateHz = 1000.0, toleranceMs = 5.0
        )
        assertEquals(1, result.overall.truePositive)
        assertEquals(1, result.overall.falsePositive)
        assertEquals(0, result.overall.falseNegative)
    }

    @Test fun detectionsOutsideToleranceBecomeFalsePositiveAndFalseNegative() {
        val result = QrsValidation.evaluate(
            reference = listOf(Annotation(100)), detectedSamples = listOf(120),
            sampleRateHz = 1000.0, toleranceMs = 10.0
        )
        assertEquals(0, result.overall.truePositive)
        assertEquals(1, result.overall.falsePositive)
        assertEquals(1, result.overall.falseNegative)
        assertNull(result.meanAbsoluteErrorMs)
    }

    @Test fun emptyReferenceAndDetectionSetsHaveUndefinedRates() {
        val result = QrsValidation.evaluate(emptyList(), emptyList(), 360.0)
        assertNull(result.overall.sensitivity)
        assertNull(result.overall.positivePredictiveValue)
        assertNull(result.overall.f1)
        assertTrue(result.matches.isEmpty())
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsInvalidSampleRate() {
        QrsValidation.evaluate(emptyList(), emptyList(), 0.0)
    }
}

package com.simoesctt.neurocardia.validation

import com.simoesctt.neurocardia.io.Annotation
import com.simoesctt.neurocardia.io.BeatType

/** Builds paired NN interval series from the canonical QrsValidation match output. */
object QrsReferenceMatcher {
    /**
     * Use source beat classes as validation-only oracle labels. Include an interval only when
     * two adjacent source NORMAL beats were both matched. This never bridges a missed beat.
     */
    fun pairedNormalIntervals(
        reference: List<Annotation>,
        matches: List<QrsValidation.Match>,
        sampleRateHz: Double
    ): Pair<List<Double>, List<Double>> {
        require(sampleRateHz.isFinite() && sampleRateHz > 0.0) { "sample rate must be finite and positive" }
        val refs = reference.sortedBy { it.sampleIndex }
        val detectedByReferenceIndex = matches.associate { it.referenceIndex to it.detectedSample }
        val referenceRr = mutableListOf<Double>()
        val detectedRr = mutableListOf<Double>()
        for (i in 1 until refs.size) {
            val previous = refs[i - 1]
            val current = refs[i]
            if (previous.type != BeatType.NORMAL || current.type != BeatType.NORMAL) continue
            val detectedPrevious = detectedByReferenceIndex[i - 1] ?: continue
            val detectedCurrent = detectedByReferenceIndex[i] ?: continue
            val referenceDelta = current.sampleIndex - previous.sampleIndex
            val detectedDelta = detectedCurrent - detectedPrevious
            if (referenceDelta <= 0 || detectedDelta <= 0) continue
            referenceRr += referenceDelta * 1000.0 / sampleRateHz
            detectedRr += detectedDelta * 1000.0 / sampleRateHz
        }
        return referenceRr to detectedRr
    }
}

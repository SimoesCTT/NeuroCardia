package com.simoesctt.neurocardia.validation

import com.simoesctt.neurocardia.io.Annotation
import com.simoesctt.neurocardia.io.BeatType
import kotlin.math.abs

/** One-to-one evaluation of detector peaks against source reference annotations. */
object QrsValidation {
    data class Match(val referenceIndex: Int, val referenceSample: Int, val detectedSample: Int, val referenceType: BeatType) {
        val errorSamples: Int get() = detectedSample - referenceSample
    }

    data class Counts(val truePositive: Int, val falsePositive: Int, val falseNegative: Int) {
        val sensitivity: Double? get() = ratio(truePositive, truePositive + falseNegative)
        val positivePredictiveValue: Double? get() = ratio(truePositive, truePositive + falsePositive)
        val f1: Double? get() {
            val p = positivePredictiveValue ?: return null
            val s = sensitivity ?: return null
            return if (p + s == 0.0) 0.0 else 2.0 * p * s / (p + s)
        }
    }

    data class Result(
        val toleranceSamples: Int,
        val matches: List<Match>,
        val falsePositiveSamples: List<Int>,
        val falseNegativeSamples: List<Int>,
        val referenceCountsByType: Map<BeatType, Counts>,
        val overall: Counts,
        val meanSignedErrorMs: Double?,
        val meanAbsoluteErrorMs: Double?,
        val medianAbsoluteErrorMs: Double?,
        val maxAbsoluteErrorMs: Double?
    )

    fun evaluate(
        reference: List<Annotation>,
        detectedSamples: List<Int>,
        sampleRateHz: Double,
        toleranceMs: Double = 150.0
    ): Result {
        require(sampleRateHz.isFinite() && sampleRateHz > 0.0) { "sample rate must be finite and positive" }
        require(toleranceMs.isFinite() && toleranceMs >= 0.0) { "tolerance must be finite and non-negative" }
        require(reference.all { it.sampleIndex >= 0 }) { "reference sample indices must be non-negative" }
        require(detectedSamples.all { it >= 0 }) { "detected sample indices must be non-negative" }

        val refs = reference.sortedBy { it.sampleIndex }
        val detections = detectedSamples.sorted()
        val toleranceInSamples = toleranceMs * sampleRateHz / 1000.0
        require(toleranceInSamples.isFinite() && toleranceInSamples <= Int.MAX_VALUE) {
            "matching tolerance is too large for sample-index arithmetic"
        }
        val tolerance = toleranceInSamples.toInt()
        val matches = mutableListOf<Match>()
        val fp = mutableListOf<Int>()
        val fn = mutableListOf<Int>()
        var ri = 0
        var di = 0

        // Monotonic one-to-one matching: neither a reference nor a detection
        // can be consumed more than once. Unmatched samples outside the window
        // are classified immediately, preserving duplicate detections as FPs.
        while (ri < refs.size && di < detections.size) {
            val r = refs[ri].sampleIndex
            val d = detections[di]
            when {
                d < r - tolerance -> { fp += d; di++ }
                r < d - tolerance -> { fn += r; ri++ }
                else -> { matches += Match(ri, r, d, refs[ri].type); ri++; di++ }
            }
        }
        while (di < detections.size) fp += detections[di++]
        while (ri < refs.size) fn += refs[ri++].sampleIndex

        val matchedByType = BeatType.values().associateWith { type ->
            val typedRefs = refs.count { it.type == type }
            val matched = matches.count { it.referenceType == type }
            Counts(matched, 0, typedRefs - matched)
        }
        val errorsMs = matches.map { it.errorSamples * 1000.0 / sampleRateHz }
        val absErrors = errorsMs.map(::abs).sorted()
        val median = when {
            absErrors.isEmpty() -> null
            absErrors.size % 2 == 1 -> absErrors[absErrors.size / 2]
            else -> (absErrors[absErrors.size / 2 - 1] + absErrors[absErrors.size / 2]) / 2.0
        }
        val tp = matches.size
        return Result(
            toleranceSamples = tolerance,
            matches = matches,
            falsePositiveSamples = fp,
            falseNegativeSamples = fn,
            referenceCountsByType = BeatType.values().associateWith { type ->
                val typed = matchedByType[type] ?: Counts(0, 0, 0)
                typed.copy(falsePositive = 0)
            },
            overall = Counts(tp, fp.size, fn.size),
            meanSignedErrorMs = errorsMs.takeIf { it.isNotEmpty() }?.average(),
            meanAbsoluteErrorMs = absErrors.takeIf { it.isNotEmpty() }?.average(),
            medianAbsoluteErrorMs = median,
            maxAbsoluteErrorMs = absErrors.maxOrNull()
        )
    }

    private fun ratio(numerator: Int, denominator: Int): Double? =
        if (denominator == 0) null else numerator.toDouble() / denominator
}

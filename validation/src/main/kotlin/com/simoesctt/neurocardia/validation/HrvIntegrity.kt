package com.simoesctt.neurocardia.validation

import com.simoesctt.neurocardia.dsp.Hrv
import com.simoesctt.neurocardia.io.Annotation
import com.simoesctt.neurocardia.io.BeatType
import kotlin.math.abs

/**
 * Reference-conditioned HRV comparison. Source ectopic/artifact annotations
 * are excluded by Hrv.normalRrIntervalsFrom. Detected QRS events are treated
 * as NORMAL only for this diagnostic comparison; this is deliberately exposed
 * as a limitation because the QRS detector is not an ectopic classifier.
 */
object HrvIntegrity {
    data class Snapshot(
        val rrIntervals: List<Double>,
        val metrics: Map<String, Double>,
        val beatCount: Int
    )

    data class MetricDelta(
        val reference: Double?,
        val measured: Double?,
        val absoluteError: Double?,
        val relativeErrorPercent: Double?
    )

    data class Comparison(
        val reference: Snapshot,
        val measured: Snapshot,
        val deltas: Map<String, MetricDelta>,
        val normalReferenceBeats: Int,
        val ectopicReferenceBeats: Int,
        val artifactReferenceBeats: Int
    )

    fun fromReference(annotations: List<Annotation>, sampleRateHz: Double): Snapshot {
        val rr = Hrv.normalRrIntervalsFrom(annotations, sampleRateHz)
        return Snapshot(rr, Hrv.computeAll(rr), annotations.count { it.type == BeatType.NORMAL })
    }

    fun fromDetectedSamples(samples: List<Int>, sampleRateHz: Double): Snapshot {
        require(sampleRateHz.isFinite() && sampleRateHz > 0.0) { "sample rate must be finite and positive" }
        require(samples.all { it >= 0 }) { "detected sample indices must be non-negative" }
        val sorted = samples.distinct().sorted()
        val annotations = sorted.map { Annotation(it, BeatType.NORMAL) }
        val rr = Hrv.normalRrIntervalsFrom(annotations, sampleRateHz)
        return Snapshot(rr, Hrv.computeAll(rr), sorted.size)
    }

    fun compare(reference: List<Annotation>, detectedSamples: List<Int>, sampleRateHz: Double): Comparison {
        require(sampleRateHz.isFinite() && sampleRateHz > 0.0) { "sample rate must be finite and positive" }
        val ref = fromReference(reference, sampleRateHz)
        val measured = fromDetectedSamples(detectedSamples, sampleRateHz)
        val keys = (ref.metrics.keys + measured.metrics.keys).toSortedSet()
        val deltas = keys.associateWith { key ->
            val a = ref.metrics[key]?.takeIf { it.isFinite() }
            val b = measured.metrics[key]?.takeIf { it.isFinite() }
            val error = if (a != null && b != null) abs(b - a) else null
            MetricDelta(a, b, error, if (error != null && a != null && abs(a) > 1e-12) error / abs(a) * 100.0 else null)
        }
        return Comparison(
            reference = ref,
            measured = measured,
            deltas = deltas,
            normalReferenceBeats = reference.count { it.type == BeatType.NORMAL },
            ectopicReferenceBeats = reference.count { it.type == BeatType.ECTOPIC },
            artifactReferenceBeats = reference.count { it.type == BeatType.ARTIFACT }
        )
    }

    /** Deterministic single-beat omission: removes the middle detected event. */
    fun withOneMissedBeat(samples: List<Int>): List<Int> =
        samples.sorted().let { sorted -> if (sorted.size < 4) sorted else sorted.filterIndexed { i, _ -> i != sorted.size / 2 } }

    /** Deterministic extra event: inserts a midpoint in the longest RR gap. */
    fun withOneExtraBeat(samples: List<Int>): List<Int> {
        val sorted = samples.distinct().sorted()
        if (sorted.size < 2) return sorted
        val gapIndex = (0 until sorted.lastIndex).maxByOrNull { sorted[it + 1] - sorted[it] } ?: return sorted
        val midpoint = sorted[gapIndex] + (sorted[gapIndex + 1] - sorted[gapIndex]) / 2
        return (sorted + midpoint).sorted()
    }
}

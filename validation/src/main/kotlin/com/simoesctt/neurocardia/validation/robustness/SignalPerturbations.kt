package com.simoesctt.neurocardia.validation.robustness

import com.simoesctt.neurocardia.io.Annotation
import com.simoesctt.neurocardia.io.EcgRecord
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/** Deterministic, label-preserving signal perturbations for robustness experiments. */
object SignalPerturbations {
    data class Scenario(val name: String, val apply: (EcgRecord, Long) -> EcgRecord)

    val scenarios: List<Scenario> = listOf(
        Scenario("gain_0.5") { r, _ -> gain(r, 0.5) },
        Scenario("gain_2.0") { r, _ -> gain(r, 2.0) },
        Scenario("baseline_wander_0.2rms") { r, _ -> baselineWander(r, 0.2, 0.33) },
        Scenario("noise_5pct_rms") { r, seed -> additiveNoise(r, 0.05, seed) },
        Scenario("noise_15pct_rms") { r, seed -> additiveNoise(r, 0.15, seed) },
        Scenario("clip_p95") { r, _ -> clipAtAbsolutePercentile(r, 0.95) },
        Scenario("resample_0.8x") { r, _ -> resample(r, 0.8) },
        Scenario("resample_1.2x") { r, _ -> resample(r, 1.2) }
    )

    fun gain(record: EcgRecord, factor: Double): EcgRecord {
        require(factor.isFinite() && factor > 0.0) { "gain factor must be finite and positive" }
        return replace(record, record.samples.map { it * factor }.toDoubleArray())
    }

    fun baselineWander(record: EcgRecord, amplitudeRms: Double, frequencyHz: Double): EcgRecord {
        require(amplitudeRms.isFinite() && amplitudeRms >= 0.0) { "baseline amplitude must be finite and non-negative" }
        require(frequencyHz.isFinite() && frequencyHz > 0.0 && frequencyHz < record.sampleRate / 2.0) {
            "baseline frequency must be between zero and Nyquist"
        }
        val amplitude = rms(record.samples) * amplitudeRms
        val output = DoubleArray(record.samples.size) { i ->
            record.samples[i] + amplitude * sin(2.0 * PI * frequencyHz * i / record.sampleRate)
        }
        return replace(record, output)
    }

    fun additiveNoise(record: EcgRecord, noiseRmsFraction: Double, seed: Long): EcgRecord {
        require(noiseRmsFraction.isFinite() && noiseRmsFraction >= 0.0) { "noise fraction must be finite and non-negative" }
        val random = Random(seed)
        val targetRms = rms(record.samples) * noiseRmsFraction
        val noise = DoubleArray(record.samples.size) { gaussian(random) }
        val rawRms = rms(noise)
        val scale = if (rawRms == 0.0) 0.0 else targetRms / rawRms
        return replace(record, DoubleArray(record.samples.size) { record.samples[it] + noise[it] * scale })
    }

    /** Clips symmetrically at the requested percentile of absolute sample amplitude. */
    fun clipAtAbsolutePercentile(record: EcgRecord, percentile: Double): EcgRecord {
        require(percentile.isFinite() && percentile > 0.0 && percentile <= 1.0) {
            "clip percentile must be in (0, 1]"
        }
        if (record.samples.isEmpty()) return replace(record, record.samples.copyOf())
        val sorted = record.samples.map { kotlin.math.abs(it) }.sorted()
        val index = floor((sorted.size - 1) * percentile).toInt()
        val limit = sorted[index]
        return replace(record, record.samples.map { it.coerceIn(-limit, limit) }.toDoubleArray())
    }

    /** Windowed-sinc resampling with anti-alias filtering when downsampling. */
    fun resample(record: EcgRecord, rateFactor: Double): EcgRecord {
        require(rateFactor.isFinite() && rateFactor > 0.0) { "rate factor must be finite and positive" }
        require(record.sampleRate * rateFactor >= 30.0) { "resampled rate is below the supported 30 Hz floor" }
        if (record.samples.isEmpty()) return EcgRecord(
            samples = DoubleArray(0), sampleRate = record.sampleRate * rateFactor,
            units = record.units, leadLabel = record.leadLabel, metadata = record.metadata,
            annotations = record.annotations, analysis = record.analysis
        )
        val newSize = (record.samples.size * rateFactor).roundToInt().coerceAtLeast(1)
        val output = DoubleArray(newSize)
        val cutoff = minOf(1.0, rateFactor) // normalized Nyquist cutoff in input-sample coordinates
        val radius = 16
        for (i in output.indices) {
            val sourcePosition = (i / rateFactor).coerceIn(0.0, record.samples.lastIndex.toDouble())
            val center = sourcePosition.toInt()
            var weighted = 0.0
            var weightSum = 0.0
            for (j in (center - radius + 1)..(center + radius)) {
                if (j !in record.samples.indices) continue
                val distance = sourcePosition - j
                val normalizedDistance = distance / radius
                if (kotlin.math.abs(normalizedDistance) > 1.0) continue
                val window = 0.5 + 0.5 * kotlin.math.cos(PI * normalizedDistance)
                val weight = cutoff * sinc(cutoff * distance) * window
                weighted += record.samples[j] * weight
                weightSum += weight
            }
            output[i] = if (kotlin.math.abs(weightSum) < 1e-12) record.samples[center] else weighted / weightSum
        }
        val annotations = record.annotations.map { ann ->
            Annotation((ann.sampleIndex * rateFactor).roundToInt(), ann.type, ann.manual)
        }.filter { it.sampleIndex in output.indices }
        return EcgRecord(
            samples = output, sampleRate = record.sampleRate * rateFactor,
            units = record.units, leadLabel = record.leadLabel, metadata = record.metadata,
            annotations = annotations, analysis = record.analysis
        )
    }

    private fun replace(record: EcgRecord, samples: DoubleArray) = EcgRecord(
        samples = samples, sampleRate = record.sampleRate, units = record.units,
        leadLabel = record.leadLabel, metadata = record.metadata,
        annotations = record.annotations, analysis = record.analysis
    )

    private fun rms(values: DoubleArray): Double {
        if (values.isEmpty()) return 0.0
        val mean = values.average()
        return kotlin.math.sqrt(values.sumOf { val centered = it - mean; centered * centered } / values.size)
    }

    private fun sinc(value: Double): Double =
        if (kotlin.math.abs(value) < 1e-12) 1.0 else sin(PI * value) / (PI * value)

    private fun gaussian(random: Random): Double {
        val u1 = random.nextDouble().coerceAtLeast(1e-15)
        val u2 = random.nextDouble()
        return kotlin.math.sqrt(-2.0 * kotlin.math.ln(u1)) * kotlin.math.cos(2.0 * PI * u2)
    }
}

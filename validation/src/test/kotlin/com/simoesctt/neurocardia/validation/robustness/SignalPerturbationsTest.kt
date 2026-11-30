package com.simoesctt.neurocardia.validation.robustness

import com.simoesctt.neurocardia.io.Annotation
import com.simoesctt.neurocardia.io.BeatType
import com.simoesctt.neurocardia.io.EcgRecord
import com.simoesctt.neurocardia.io.SignalUnit
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.roundToInt

class SignalPerturbationsTest {
    private fun record(): EcgRecord {
        val fs = 250.0
        val samples = DoubleArray(2500) { i ->
            val phase = (i % 250) - 125
            kotlin.math.exp(-(phase * phase) / (2.0 * 5.0 * 5.0))
        }
        return EcgRecord(
            samples = samples, sampleRate = fs, units = SignalUnit.MV,
            leadLabel = "II", metadata = mapOf("fixture" to "robustness"),
            annotations = listOf(Annotation(250, BeatType.NORMAL), Annotation(500, BeatType.ECTOPIC, true))
        )
    }

    @Test fun gain_preserves_reference_annotations_and_metadata() {
        val source = record()
        val changed = SignalPerturbations.gain(source, 2.0)
        assertEquals(source.annotations, changed.annotations)
        assertEquals(source.metadata, changed.metadata)
        assertEquals(source.samples[100] * 2.0, changed.samples[100], 1e-12)
        assertEquals(source.sampleRate, changed.sampleRate, 0.0)
    }

    @Test fun seeded_noise_is_reproducible() {
        val source = record()
        val a = SignalPerturbations.additiveNoise(source, 0.1, 1234L)
        val b = SignalPerturbations.additiveNoise(source, 0.1, 1234L)
        assertArrayEquals(a.samples, b.samples, 0.0)
        assertEquals(source.annotations, a.annotations)
    }

    @Test fun baseline_wander_and_clipping_keep_sample_coordinates() {
        val source = record()
        val wander = SignalPerturbations.baselineWander(source, 0.2, 0.33)
        val clipped = SignalPerturbations.clipAtAbsolutePercentile(source, 0.8)
        assertEquals(source.annotations, wander.annotations)
        assertEquals(source.annotations, clipped.annotations)
        assertTrue(clipped.samples.max() <= source.samples.max())
    }

    @Test fun resampling_preserves_annotation_times_and_updates_sample_rate() {
        val source = record()
        val changed = SignalPerturbations.resample(source, 1.2)
        assertEquals(300.0, changed.sampleRate, 1e-12)
        assertEquals(3000, changed.samples.size)
        assertEquals(listOf(300, 600), changed.annotations.map { it.sampleIndex })
        assertEquals(source.annotations.map { it.type }, changed.annotations.map { it.type })
        assertEquals(source.annotations.map { it.manual }, changed.annotations.map { it.manual })
        for (i in source.annotations.indices) {
            assertEquals(source.annotations[i].timeS(source.sampleRate), changed.annotations[i].timeS(changed.sampleRate), 0.002)
        }
    }

    @Test fun every_declared_scenario_is_deterministic_and_keeps_annotations() {
        val source = record()
        assertEquals(8, SignalPerturbations.scenarios.size)
        SignalPerturbations.scenarios.forEach { scenario ->
            val first = scenario.apply(source, 77L)
            val second = scenario.apply(source, 77L)
            val expectedAnnotations = when (scenario.name) {
                "resample_0.8x" -> source.annotations.map { it.copy(sampleIndex = (it.sampleIndex * 0.8).roundToInt()) }
                "resample_1.2x" -> source.annotations.map { it.copy(sampleIndex = (it.sampleIndex * 1.2).roundToInt()) }
                else -> source.annotations
            }
            assertEquals(scenario.name, expectedAnnotations, first.annotations)
            assertEquals(scenario.name, first.samples.toList(), second.samples.toList())
            assertTrue(scenario.name, first.samples.all { it.isFinite() })
        }
    }
}

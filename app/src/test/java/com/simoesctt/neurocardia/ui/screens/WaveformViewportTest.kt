package com.simoesctt.neurocardia.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Test

class WaveformViewportTest {

    @Test
    fun resolves_a_ten_second_window_at_requested_offset() {
        val viewport = WaveformViewport.resolve(
            totalSamples = 10_000,
            sampleRateHz = 250.0,
            windowSeconds = 10,
            requestedStartSample = 2_500
        )

        assertEquals(2_500, viewport.startSample)
        assertEquals(5_000, viewport.endSampleExclusive)
        assertEquals(2_500, viewport.sampleCount)
    }

    @Test
    fun clamps_viewport_to_the_last_complete_window() {
        val viewport = WaveformViewport.resolve(
            totalSamples = 10_000,
            sampleRateHz = 250.0,
            windowSeconds = 10,
            requestedStartSample = 99_999
        )

        assertEquals(7_500, viewport.startSample)
        assertEquals(10_000, viewport.endSampleExclusive)
    }

    @Test
    fun full_recording_ignores_requested_offset() {
        val viewport = WaveformViewport.resolve(
            totalSamples = 1_000,
            sampleRateHz = 250.0,
            windowSeconds = 0,
            requestedStartSample = 500
        )

        assertEquals(0, viewport.startSample)
        assertEquals(1_000, viewport.endSampleExclusive)
    }

    @Test
    fun short_recording_uses_all_available_samples() {
        val viewport = WaveformViewport.resolve(
            totalSamples = 100,
            sampleRateHz = 250.0,
            windowSeconds = 10,
            requestedStartSample = 50
        )

        assertEquals(0, viewport.startSample)
        assertEquals(100, viewport.sampleCount)
    }

    @Test
    fun empty_and_invalid_rate_inputs_are_safe() {
        val empty = WaveformViewport.resolve(0, 250.0, 10, 20)
        assertEquals(0, empty.sampleCount)

        val invalidRate = WaveformViewport.resolve(500, Double.NaN, 10, 200)
        assertEquals(0, invalidRate.startSample)
        assertEquals(500, invalidRate.sampleCount)
    }
}

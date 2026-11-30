package com.simoesctt.neurocardia.ui.screens

/**
 * A bounded sample range for ECG waveform rendering.
 *
 * The viewport is expressed in sample indices (end-exclusive), so rendering,
 * peak overlays, and time labels all use the same source-signal coordinate
 * system. No signal data is copied to create a viewport.
 */
internal data class WaveformViewport(
    val startSample: Int,
    val endSampleExclusive: Int,
    val totalSamples: Int
) {
    val sampleCount: Int
        get() = endSampleExclusive - startSample

    val maxStartSample: Int
        get() = (totalSamples - sampleCount).coerceAtLeast(0)

    companion object {
        fun resolve(
            totalSamples: Int,
            sampleRateHz: Double,
            windowSeconds: Int,
            requestedStartSample: Int
        ): WaveformViewport {
            val total = totalSamples.coerceAtLeast(0)
            if (total == 0) return WaveformViewport(0, 0, 0)

            val requestedCount = if (
                windowSeconds <= 0 ||
                !sampleRateHz.isFinite() ||
                sampleRateHz <= 0.0
            ) {
                total
            } else {
                (sampleRateHz * windowSeconds)
                    .toLong()
                    .coerceIn(1L, total.toLong())
                    .toInt()
            }

            val maxStart = (total - requestedCount).coerceAtLeast(0)
            val start = requestedStartSample.coerceIn(0, maxStart)
            return WaveformViewport(
                startSample = start,
                endSampleExclusive = start + requestedCount,
                totalSamples = total
            )
        }
    }
}

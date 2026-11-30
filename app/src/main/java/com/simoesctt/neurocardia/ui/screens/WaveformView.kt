package com.simoesctt.neurocardia.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.simoesctt.neurocardia.ui.theme.NeuroCardiaColors
import kotlin.math.abs

@Composable
fun WaveformView(
    samples: DoubleArray,
    rPeakSamples: IntArray,
    windowSamples: Int? = null,
    startSample: Int = 0,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (samples.isEmpty() || w <= 0f || h <= 0f) return@Canvas

        // Draw directly from the source array. A copied window would allocate
        // another potentially large signal buffer on every canvas redraw.
        val visibleCount = (windowSamples ?: samples.size)
            .coerceAtLeast(1)
            .coerceAtMost(samples.size)
        val maxStart = (samples.size - visibleCount).coerceAtLeast(0)
        val firstSample = startSample.coerceIn(0, maxStart)
        val endSampleExclusive = firstSample + visibleCount

        val gridColor = NeuroCardiaColors.CyanDim.copy(alpha = 0.15f)
        val gridStroke = 0.5.dp.toPx()
        drawLine(gridColor, Offset(0f, h * 0.25f), Offset(w, h * 0.25f), gridStroke)
        drawLine(gridColor, Offset(0f, h * 0.75f), Offset(w, h * 0.75f), gridStroke)

        val scaleAmplitude = percentileAbs(
            samples, firstSample, endSampleExclusive, 0.999
        ).coerceAtLeast(1e-9)
        val scale = (h * 0.45f / scaleAmplitude).toFloat()
        val centerY = h / 2f

        drawLine(
            NeuroCardiaColors.SignalMuted.copy(alpha = 0.3f),
            Offset(0f, centerY),
            Offset(w, centerY),
            gridStroke
        )

        val columnCount = w.toInt().coerceAtLeast(1)
        val samplesPerColumn = visibleCount.toFloat() / columnCount

        if (samplesPerColumn >= 1f) {
            // Min/max envelope preserves narrow QRS peaks when downsampling.
            val strokeWidth = 1.dp.toPx()
            for (col in 0 until columnCount) {
                val startIdx = firstSample + (col * samplesPerColumn).toInt()
                val endIdx = (firstSample + ((col + 1) * samplesPerColumn).toInt())
                    .coerceAtMost(endSampleExclusive)
                if (startIdx >= endIdx) continue

                var minVal = samples[startIdx]
                var maxVal = samples[startIdx]
                for (i in startIdx until endIdx) {
                    val value = samples[i]
                    if (value < minVal) minVal = value
                    if (value > maxVal) maxVal = value
                }

                val x = col.toFloat()
                val yTop = (centerY - (maxVal * scale).toFloat()).coerceIn(0f, h)
                val yBottom = (centerY - (minVal * scale).toFloat()).coerceIn(0f, h)
                drawLine(
                    color = NeuroCardiaColors.SignalWhite,
                    start = Offset(x, yTop),
                    end = Offset(x, yBottom),
                    strokeWidth = strokeWidth
                )
            }
        } else {
            // Polyline mode is used when there are fewer samples than pixels.
            val path = Path()
            val stepX = w / (visibleCount - 1).coerceAtLeast(1)
            for (i in 0 until visibleCount) {
                val x = i * stepX
                val y = (centerY - (samples[firstSample + i] * scale).toFloat())
                    .coerceIn(0f, h)
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(
                path = path,
                color = NeuroCardiaColors.SignalWhite,
                style = Stroke(width = 1.dp.toPx())
            )
        }

        val markerRadius = 2.5.dp.toPx()
        for (sampleIdx in rPeakSamples) {
            if (sampleIdx < firstSample || sampleIdx >= endSampleExclusive) continue
            val localIndex = sampleIdx - firstSample
            val x = if (visibleCount <= 1) {
                0f
            } else {
                (localIndex.toFloat() / (visibleCount - 1)) *
                    (w - 1f).coerceAtLeast(0f)
            }
            val y = (centerY - (samples[sampleIdx] * scale).toFloat()).coerceIn(0f, h)
            drawLine(
                color = NeuroCardiaColors.CyanGlow.copy(alpha = 0.5f),
                start = Offset(x, centerY),
                end = Offset(x, y),
                strokeWidth = 1.dp.toPx()
            )
            drawCircle(
                color = NeuroCardiaColors.CyanGlow,
                radius = markerRadius,
                center = Offset(x, y)
            )
        }
    }
}

/** Approximate quantile of absolute amplitude within the visible sample range. */
private fun percentileAbs(
    samples: DoubleArray,
    start: Int,
    endExclusive: Int,
    q: Double
): Double {
    val count = (endExclusive - start).coerceAtLeast(0)
    if (count == 0) return 0.0

    val sampledCount = minOf(count, 100_000)
    val stride = count.toDouble() / sampledCount
    val magnitudes = DoubleArray(sampledCount) { index ->
        abs(samples[start + (index * stride).toInt().coerceAtMost(count - 1)])
    }
    magnitudes.sort()
    if (magnitudes.size == 1) return magnitudes[0]

    val position = q.coerceIn(0.0, 1.0) * (magnitudes.size - 1)
    val lower = position.toInt().coerceIn(0, magnitudes.lastIndex)
    val upper = (lower + 1).coerceAtMost(magnitudes.lastIndex)
    val fraction = position - lower
    return magnitudes[lower] * (1.0 - fraction) + magnitudes[upper] * fraction
}

package com.simoesctt.neurocardia.report

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.simoesctt.neurocardia.BuildConfig
import com.simoesctt.neurocardia.ui.viewmodel.AnalysisResultBundle
import java.io.File

object ShareManifest {

    fun share(context: Context, bundle: AnalysisResultBundle) {
        val manifest = AnalysisManifest(
            schemaVersion = 1,
            appVersion = BuildConfig.VERSION_NAME,
            inputFormat = bundle.inputFormat,
            sampleRateHz = bundle.record.sampleRate,
            sampleCount = bundle.record.samples.size.toLong(),
            durationSeconds = bundle.record.durationS,
            signalUnits = bundle.record.units.name,
            sourceReferenceAnnotations = bundle.sourceAnnotations
                .sortedBy { it.sampleIndex }
                .map {
                    ManifestAnnotation(
                        sampleIndex = it.sampleIndex,
                        type = it.type.name,
                        manual = it.manual
                    )
                },
            detectedPeakSamples = bundle.record.annotations.map { it.sampleIndex },
            detectorStatus = bundle.detectorStatus,
            algorithmVersions = linkedMapOf(
                "qrs_detector" to "PanTompkins-5to15Hz-150ms-v1",
                "hrv" to "Normal-beats-only-TaskForce1996-v1",
                "csi" to "Kuramoto-N16-K2-dt50ms-v1"
            ),
            qualityMetrics = linkedMapOf(
                "score" to bundle.quality.score,
                "snr_db" to bundle.quality.snrDb,
                "flatline_fraction" to bundle.quality.flatlineFraction,
                "clipping_fraction" to bundle.quality.clippingFraction,
                "baseline_fraction" to bundle.quality.baselineFraction
            ),
            analysisMetrics = bundle.metrics
        )

        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val manifestFile = File(reportsDir, "neurocardia-analysis-manifest.json")
        manifestFile.writeText(manifest.toJson(), Charsets.UTF_8)

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            manifestFile
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "NeuroCardia analysis manifest")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(intent, "Share analysis manifest")
        )
    }
}

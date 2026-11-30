package com.simoesctt.neurocardia.validation.modes

import com.simoesctt.neurocardia.dsp.PanTompkins
import com.simoesctt.neurocardia.io.wfdb.WfdbReader
import com.simoesctt.neurocardia.validation.Corpus
import com.simoesctt.neurocardia.validation.QrsValidation
import java.io.File
import java.time.Instant
import java.util.Locale

object QrsValidationMode {
    fun run(args: List<String>) {
        require(args.isNotEmpty()) {
            "usage: qrs-validation <wfdb-corpus-folder> [tolerance-ms=150] [output-folder]"
        }
        val corpusDir = File(args[0])
        val toleranceMs = args.getOrNull(1)?.toDouble() ?: 150.0
        require(toleranceMs.isFinite() && toleranceMs >= 0.0) { "tolerance-ms must be finite and non-negative" }
        val outputDir = args.getOrNull(2)?.let(::File) ?: File("validation/reports")
        val records = Corpus.findIn(corpusDir)
        require(records.isNotEmpty()) { "no WFDB .hea/.dat records found in $corpusDir" }

        outputDir.mkdirs()
        val stamp = Instant.now().toEpochMilli()
        val perRecord = File(outputDir, "qrs-validation-records-$stamp.csv")
        val perType = File(outputDir, "qrs-validation-beat-types-$stamp.csv")
        val summary = File(outputDir, "qrs-validation-summary-$stamp.txt")
        val results = mutableListOf<Pair<String, QrsValidation.Result>>()
        val failures = mutableListOf<Pair<String, String>>()

        for (recordRef in records) {
            try {
                val source = WfdbReader.read(recordRef.basePath, attachAnnotations = true)
                require(source.annotations.isNotEmpty()) { "no supported beat annotations (.atr)" }
                val detected = PanTompkins.detect(source).annotations.map { it.sampleIndex }
                val result = QrsValidation.evaluate(
                    reference = source.annotations,
                    detectedSamples = detected,
                    sampleRateHz = source.sampleRate,
                    toleranceMs = toleranceMs
                )
                results += recordRef.name to result
                println("${recordRef.name}: TP=${result.overall.truePositive} FP=${result.overall.falsePositive} FN=${result.overall.falseNegative} Se=${pct(result.overall.sensitivity)} PPV=${pct(result.overall.positivePredictiveValue)}")
            } catch (e: Exception) {
                failures += recordRef.name to (e.message ?: e::class.java.simpleName)
                System.err.println("${recordRef.name}: SKIPPED — ${e.message}")
            }
        }

        perRecord.bufferedWriter().use { w ->
            w.appendLine("record,reference_beats,detected_beats,tp,fp,fn,sensitivity,positive_predictive_value,f1,mean_signed_error_ms,mean_absolute_error_ms,median_absolute_error_ms,max_absolute_error_ms,tolerance_ms")
            results.forEach { (name, r) ->
                val referenceCount = r.overall.truePositive + r.overall.falseNegative
                val detectedCount = r.overall.truePositive + r.overall.falsePositive
                w.appendLine(listOf(
                    csv(name), referenceCount, detectedCount, r.overall.truePositive, r.overall.falsePositive,
                    r.overall.falseNegative, number(r.overall.sensitivity), number(r.overall.positivePredictiveValue),
                    number(r.overall.f1), number(r.meanSignedErrorMs), number(r.meanAbsoluteErrorMs),
                    number(r.medianAbsoluteErrorMs), number(r.maxAbsoluteErrorMs), toleranceMs
                ).joinToString(","))
            }
        }
        perType.bufferedWriter().use { w ->
            w.appendLine("record,beat_type,reference_beats,matched_beats,missed_beats,sensitivity")
            results.forEach { (name, r) ->
                r.referenceCountsByType.forEach { (type, c) ->
                    val referenceCount = c.truePositive + c.falseNegative
                    if (referenceCount > 0) w.appendLine(listOf(csv(name), type.name, referenceCount, c.truePositive, c.falseNegative, number(c.sensitivity)).joinToString(","))
                }
            }
        }

        val totalTp = results.sumOf { it.second.overall.truePositive }
        val totalFp = results.sumOf { it.second.overall.falsePositive }
        val totalFn = results.sumOf { it.second.overall.falseNegative }
        val total = QrsValidation.Counts(totalTp, totalFp, totalFn)
        summary.bufferedWriter().use { w ->
            w.appendLine("NeuroCardia QRS detector validation")
            w.appendLine("Generated: ${Instant.ofEpochMilli(stamp)}")
            w.appendLine("Detector: PanTompkins-5to15Hz-150ms-v1")
            w.appendLine("Reference: WFDB beat annotations read from .atr files")
            w.appendLine("Matching: one-to-one chronological sample matching")
            w.appendLine("Tolerance: $toleranceMs ms")
            w.appendLine("Records discovered: ${records.size}")
            w.appendLine("Records evaluated: ${results.size}")
            w.appendLine("Records skipped: ${failures.size}")
            w.appendLine("TP: $totalTp")
            w.appendLine("FP: $totalFp")
            w.appendLine("FN: $totalFn")
            w.appendLine("Sensitivity: ${number(total.sensitivity)}")
            w.appendLine("Positive predictive value: ${number(total.positivePredictiveValue)}")
            w.appendLine("F1: ${number(total.f1)}")
            w.appendLine("Note: pooled beat counts are micro-averaged. These metrics evaluate beat localization only; they are not diagnostic-performance claims.")
            if (failures.isNotEmpty()) {
                w.appendLine("\nSkipped records:")
                failures.forEach { (name, reason) -> w.appendLine("- $name: $reason") }
            }
        }
        println("\nEvaluated ${results.size}/${records.size} records; pooled Se=${pct(total.sensitivity)} PPV=${pct(total.positivePredictiveValue)} F1=${pct(total.f1)}")
        println("Reports: ${perRecord.path}, ${perType.path}, ${summary.path}")
        if (results.isEmpty()) error("no records could be evaluated; see skipped-record messages")
    }

    private fun pct(value: Double?): String = value?.let { String.format(Locale.US, "%.2f%%", it * 100.0) } ?: "n/a"
    private fun number(value: Double?): String = value?.takeIf { it.isFinite() }?.let { String.format(Locale.US, "%.6f", it) } ?: ""
    private fun csv(value: String): String = "\"${value.replace("\"", "\"\"")}\""
}

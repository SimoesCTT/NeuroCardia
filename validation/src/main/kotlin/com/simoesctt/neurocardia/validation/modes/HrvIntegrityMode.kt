package com.simoesctt.neurocardia.validation.modes

import com.simoesctt.neurocardia.dsp.Hrv
import com.simoesctt.neurocardia.dsp.PanTompkins
import com.simoesctt.neurocardia.io.BeatType
import com.simoesctt.neurocardia.io.wfdb.WfdbReader
import com.simoesctt.neurocardia.validation.Corpus
import com.simoesctt.neurocardia.validation.HrvIntegrity
import com.simoesctt.neurocardia.validation.QrsReferenceMatcher
import com.simoesctt.neurocardia.validation.QrsValidation
import java.io.File
import java.time.Instant
import java.util.Locale

/** Reference-conditioned HRV plus one-to-one QRS detection validation. */
object HrvIntegrityMode {
    private data class Row(
        val record: String, val scenario: String, val metric: String,
        val ref: Double?, val value: Double?, val absError: Double?, val relError: Double?,
        val refBeats: Int, val measuredBeats: Int, val rrCount: Int
    )

    fun run(args: List<String>) {
        require(args.isNotEmpty()) {
            "usage: hrv-integrity <wfdb-corpus-folder> [output-folder] [tolerance-ms=150]"
        }
        val corpusDir = File(args[0])
        // Gradle's :validation:run executes with the validation module as its working directory.
        // Use ./reports there so output lands at validation/reports, not validation/validation/reports.
        val outputDir = args.getOrNull(1)?.let(::File) ?: File("reports")
        val toleranceMs = args.getOrNull(2)?.toDoubleOrNull() ?: 150.0
        require(toleranceMs.isFinite() && toleranceMs >= 0.0) { "tolerance-ms must be finite and non-negative" }
        val records = Corpus.findIn(corpusDir)
        require(records.isNotEmpty()) { "no WFDB .hea/.dat records found in $corpusDir" }
        outputDir.mkdirs()
        val stamp = Instant.now().toEpochMilli()
        val hrvCsv = File(outputDir, "hrv-integrity-$stamp.csv")
        val qrsCsv = File(outputDir, "qrs-match-$stamp.csv")
        val pairedCsv = File(outputDir, "hrv-integrity-paired-nn-$stamp.csv")
        val summary = File(outputDir, "hrv-integrity-summary-$stamp.txt")
        val rows = mutableListOf<Row>()
        data class QrsRow(val record: String, val result: QrsValidation.Result)
        val qrsRows = mutableListOf<QrsRow>()
        val pairedRows = mutableListOf<Triple<String, String, HrvIntegrity.MetricDelta>>()
        val notes = mutableListOf<String>()
        var processed = 0
        var noNormalReference = 0

        for (ref in records) {
            try {
                val record = WfdbReader.read(ref.basePath, attachAnnotations = true)
                require(record.annotations.isNotEmpty()) { "no supported source annotations (.atr)" }
                val detected = PanTompkins.detect(record).annotations.map { it.sampleIndex }.distinct().sorted()
                val comparison = HrvIntegrity.compare(record.annotations, detected, record.sampleRate)
                val scenarios = listOf(
                    "detector_output" to detected,
                    "detector_output_one_missed_beat" to HrvIntegrity.withOneMissedBeat(detected),
                    "detector_output_one_extra_beat" to HrvIntegrity.withOneExtraBeat(detected)
                )
                scenarios.forEach { (scenario, peaks) ->
                    val scenarioComparison = if (scenario == "detector_output") comparison
                        else HrvIntegrity.compare(record.annotations, peaks, record.sampleRate)
                    scenarioComparison.deltas.forEach { (metric, delta) ->
                        rows += Row(ref.name, scenario, metric, delta.reference, delta.measured,
                            delta.absoluteError, delta.relativeErrorPercent,
                            scenarioComparison.normalReferenceBeats, scenarioComparison.measured.beatCount,
                            scenarioComparison.measured.rrIntervals.size)
                    }
                }

                val match = QrsValidation.evaluate(record.annotations, detected, record.sampleRate, toleranceMs)
                qrsRows += QrsRow(ref.name, match)
                val (pairedReferenceRr, pairedDetectedRr) = QrsReferenceMatcher.pairedNormalIntervals(
                    record.annotations, match.matches, record.sampleRate
                )
                val pairedRefMetrics = Hrv.computeAll(pairedReferenceRr)
                val pairedDetectedMetrics = Hrv.computeAll(pairedDetectedRr)
                (pairedRefMetrics.keys + pairedDetectedMetrics.keys).toSortedSet().forEach { metric ->
                    val a = pairedRefMetrics[metric]?.takeIf { it.isFinite() }
                    val b = pairedDetectedMetrics[metric]?.takeIf { it.isFinite() }
                    val error = if (a != null && b != null) kotlin.math.abs(b - a) else null
                    val delta = HrvIntegrity.MetricDelta(
                        a, b, error,
                        if (error != null && a != null && kotlin.math.abs(a) > 1e-12) error / kotlin.math.abs(a) * 100.0 else null
                    )
                    pairedRows += Triple(ref.name, metric, delta)
                }
                if (record.annotations.none { it.type == BeatType.NORMAL }) noNormalReference++
                processed++
            } catch (e: Exception) {
                notes += "${ref.name}: ${e.message ?: e::class.java.simpleName}"
            }
        }

        hrvCsv.bufferedWriter().use { w ->
            w.appendLine("record,scenario,metric,reference_value,measured_value,absolute_error,relative_error_percent,source_normal_beats,measured_beats,measured_rr_intervals")
            rows.forEach { r ->
                w.appendLine(listOf(quote(r.record), quote(r.scenario), quote(r.metric), num(r.ref), num(r.value), num(r.absError), num(r.relError), r.refBeats, r.measuredBeats, r.rrCount).joinToString(","))
            }
        }
        qrsCsv.bufferedWriter().use { w ->
            w.appendLine("record,reference_beats,detected_beats,true_positives,false_positives,false_negatives,sensitivity,positive_predictive_value,f1,mean_abs_timing_error_ms,median_abs_timing_error_ms,matched_normal,matched_non_normal,matched_artifact,missed_normal,missed_non_normal,missed_artifact,tolerance_ms")
            qrsRows.forEach { row ->
                val r = row.result
                val counts = r.referenceCountsByType
                val normal = counts[BeatType.NORMAL]
                val nonNormal = counts[BeatType.ECTOPIC]
                val artifact = counts[BeatType.ARTIFACT]
                val c = r.overall
                w.appendLine(listOf(
                    quote(row.record), c.truePositive + c.falseNegative, c.truePositive + c.falsePositive,
                    c.truePositive, c.falsePositive, c.falseNegative,
                    num(c.sensitivity), num(c.positivePredictiveValue), num(c.f1),
                    num(r.meanAbsoluteErrorMs), num(r.medianAbsoluteErrorMs),
                    normal?.truePositive ?: 0, nonNormal?.truePositive ?: 0, artifact?.truePositive ?: 0,
                    normal?.falseNegative ?: 0, nonNormal?.falseNegative ?: 0, artifact?.falseNegative ?: 0,
                    num(toleranceMs)
                ).joinToString(","))
            }
        }
        pairedCsv.bufferedWriter().use { w ->
            w.appendLine("record,metric,paired_reference_value,paired_detected_value,absolute_error,relative_error_percent")
            pairedRows.forEach { (record, metric, d) ->
                w.appendLine(listOf(quote(record), quote(metric), num(d.reference), num(d.measured), num(d.absoluteError), num(d.relativeErrorPercent)).joinToString(","))
            }
        }

        val totalTp = qrsRows.sumOf { it.result.overall.truePositive }
        val totalFp = qrsRows.sumOf { it.result.overall.falsePositive }
        val totalFn = qrsRows.sumOf { it.result.overall.falseNegative }
        val totalReference = totalTp + totalFn
        val totalDetected = totalTp + totalFp
        val microSensitivity = ratio(totalTp, totalTp + totalFn)
        val microPpv = ratio(totalTp, totalTp + totalFp)
        val microF1 = if (microSensitivity != null && microPpv != null && microSensitivity + microPpv > 0.0)
            2.0 * microSensitivity * microPpv / (microSensitivity + microPpv) else null
        summary.bufferedWriter().use { w ->
            w.appendLine("NeuroCardia beat-level HRV and QRS reference-matching experiment")
            w.appendLine("Generated: ${Instant.ofEpochMilli(stamp)}")
            w.appendLine("HRV algorithm: Normal-beats-only-TaskForce1996-v1")
            w.appendLine("QRS detector: PanTompkins-5to15Hz-150ms-v1")
            w.appendLine("QRS matching tolerance: ${num(toleranceMs)} ms (one-to-one, all supported source beat annotations)")
            w.appendLine("Records discovered: ${records.size}")
            w.appendLine("Records evaluated: $processed")
            w.appendLine("Records without NORMAL source annotations: $noNormalReference")
            w.appendLine("Original HRV metric rows: ${rows.size}")
            w.appendLine("QRS totals: reference=$totalReference, detected=$totalDetected, TP=$totalTp, FP=$totalFp, FN=$totalFn")
            w.appendLine("Micro sensitivity: ${num(microSensitivity)}")
            w.appendLine("Micro positive predictive value: ${num(microPpv)}")
            w.appendLine("Micro F1: ${num(microF1)}")
            w.appendLine("Paired NN HRV rows: ${pairedRows.size}")
            w.appendLine("Original detector HRV comparison treats every detected QRS as NORMAL and is not a beat classifier.")
            w.appendLine("Paired NN comparison uses source beat classes as validation-only oracle labels; only adjacent NORMAL reference beats that were both matched are included. It is not an app-side classification result.")
            w.appendLine("BeatType.ECTOPIC in the current reader is a broad non-NORMAL bucket, including paced and other non-normal WFDB beat symbols; it must not be interpreted as a clinically specific ectopic class.")
            if (notes.isNotEmpty()) { w.appendLine("\nSkipped records:"); notes.forEach { w.appendLine("- $it") } }
        }
        println("Evaluated $processed/${records.size} records; wrote ${rows.size} original HRV rows and ${qrsRows.size} QRS rows")
        println("Reports: ${hrvCsv.absolutePath}, ${qrsCsv.absolutePath}, ${pairedCsv.absolutePath}, ${summary.absolutePath}")
        if (processed == 0) error("no HRV integrity evaluations completed")
    }

    private fun ratio(n: Int, d: Int): Double? = if (d == 0) null else n.toDouble() / d
    private fun num(value: Double?): String = value?.takeIf { it.isFinite() }?.let { String.format(Locale.US, "%.8f", it) } ?: ""
    private fun quote(value: String): String = "\"${value.replace("\"", "\"\"")}\""
}

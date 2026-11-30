package com.simoesctt.neurocardia.validation.modes

import com.simoesctt.neurocardia.dsp.PanTompkins
import com.simoesctt.neurocardia.io.BeatType
import com.simoesctt.neurocardia.io.wfdb.WfdbReader
import com.simoesctt.neurocardia.validation.Corpus
import com.simoesctt.neurocardia.validation.QrsValidation
import com.simoesctt.neurocardia.validation.robustness.SignalPerturbations
import java.io.File
import java.time.Instant
import java.util.Locale

/** Runs a fixed, deterministic perturbation matrix against the same source labels. */
object QrsRobustnessMode {
    private data class Row(val record: String, val scenario: String, val result: QrsValidation.Result)

    fun run(args: List<String>) {
        require(args.isNotEmpty()) {
            "usage: qrs-robustness <wfdb-corpus-folder> [tolerance-ms=150] [output-folder]"
        }
        val corpusDir = File(args[0])
        val toleranceMs = args.getOrNull(1)?.toDouble() ?: 150.0
        require(toleranceMs.isFinite() && toleranceMs >= 0.0) { "tolerance-ms must be finite and non-negative" }
        val outputDir = args.getOrNull(2)?.let(::File) ?: File("validation/reports")
        val records = Corpus.findIn(corpusDir)
        require(records.isNotEmpty()) { "no WFDB .hea/.dat records found in $corpusDir" }
        outputDir.mkdirs()
        val stamp = Instant.now().toEpochMilli()
        val csv = File(outputDir, "qrs-robustness-$stamp.csv")
        val summary = File(outputDir, "qrs-robustness-summary-$stamp.txt")
        val rows = mutableListOf<Row>()
        val failures = mutableListOf<String>()

        for (recordRef in records) {
            try {
                val source = WfdbReader.read(recordRef.basePath, attachAnnotations = true)
                require(source.annotations.isNotEmpty()) { "no supported reference beat annotations (.atr)" }
                for (scenario in SignalPerturbations.scenarios) {
                    try {
                        val seed = 0x4E435244L xor recordRef.name.hashCode().toLong() xor scenario.name.hashCode().toLong()
                        val perturbed = scenario.apply(source, seed)
                        val detected = PanTompkins.detect(perturbed).annotations.map { it.sampleIndex }
                        val result = QrsValidation.evaluate(
                            reference = perturbed.annotations, detectedSamples = detected,
                            sampleRateHz = perturbed.sampleRate, toleranceMs = toleranceMs
                        )
                        rows += Row(recordRef.name, scenario.name, result)
                    } catch (e: Exception) {
                        failures += "${recordRef.name}/${scenario.name}: ${e.message ?: e::class.java.simpleName}"
                    }
                }
            } catch (e: Exception) {
                failures += "${recordRef.name}: ${e.message ?: e::class.java.simpleName}"
            }
        }

        csv.bufferedWriter().use { w ->
            val typeColumns = BeatType.values().flatMap { type ->
                listOf("${type.name.lowercase()}_reference", "${type.name.lowercase()}_matched", "${type.name.lowercase()}_missed", "${type.name.lowercase()}_sensitivity")
            }
            w.appendLine((listOf("record", "scenario", "reference_beats", "detected_beats", "tp", "fp", "fn", "sensitivity", "positive_predictive_value", "f1", "mean_absolute_error_ms", "max_absolute_error_ms", "tolerance_ms") + typeColumns).joinToString(","))
            rows.forEach { row ->
                val r = row.result
                val typeValues = BeatType.values().flatMap { type ->
                    val counts = r.referenceCountsByType[type]
                    if (counts == null) listOf("0", "0", "0", "") else listOf(
                        (counts.truePositive + counts.falseNegative).toString(), counts.truePositive.toString(),
                        counts.falseNegative.toString(), number(counts.sensitivity)
                    )
                }
                w.appendLine((listOf(
                    quote(row.record), quote(row.scenario), r.overall.truePositive + r.overall.falseNegative,
                    r.overall.truePositive + r.overall.falsePositive, r.overall.truePositive,
                    r.overall.falsePositive, r.overall.falseNegative, number(r.overall.sensitivity),
                    number(r.overall.positivePredictiveValue), number(r.overall.f1),
                    number(r.meanAbsoluteErrorMs), number(r.maxAbsoluteErrorMs), number(toleranceMs)
                ) + typeValues).joinToString(","))
            }
        }

        summary.bufferedWriter().use { w ->
            w.appendLine("NeuroCardia QRS robustness experiment")
            w.appendLine("Generated: ${Instant.ofEpochMilli(stamp)}")
            w.appendLine("Detector: PanTompkins-5to15Hz-150ms-v1")
            w.appendLine("Matching tolerance: $toleranceMs ms")
            w.appendLine("Records discovered: ${records.size}")
            w.appendLine("Record/scenario evaluations completed: ${rows.size}")
            w.appendLine("Failures/skips: ${failures.size}")
            w.appendLine("Scenarios: ${SignalPerturbations.scenarios.joinToString { it.name }}")
            w.appendLine("Beat-type metrics: NORMAL, ECTOPIC, and ARTIFACT reference counts, matched counts, misses, and sensitivity are included per row.")
            w.appendLine("Noise is seeded per record/scenario for reproducibility. Perturbations do not alter source annotation identity; resampling maps annotation sample indices to the new sample grid.")
            w.appendLine("Interpretation: results quantify detector localization under these synthetic transformations only; they are not clinical-performance claims.")
            if (failures.isNotEmpty()) {
                w.appendLine("\nFailures/skips:")
                failures.forEach { w.appendLine("- $it") }
            }
        }
        println("Completed ${rows.size} record/scenario evaluations; ${failures.size} failures/skips")
        println("Reports: ${csv.path}, ${summary.path}")
        if (rows.isEmpty()) error("no robustness evaluations completed")
    }

    private fun number(value: Double?): String = value?.takeIf { it.isFinite() }
        ?.let { String.format(Locale.US, "%.6f", it) } ?: ""
    private fun quote(value: String): String = "\"${value.replace("\"", "\"\"")}\""
}

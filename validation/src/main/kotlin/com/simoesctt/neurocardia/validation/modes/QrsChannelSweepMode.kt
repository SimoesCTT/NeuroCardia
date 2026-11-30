package com.simoesctt.neurocardia.validation.modes

import com.simoesctt.neurocardia.dsp.PanTompkins
import com.simoesctt.neurocardia.io.wfdb.WfdbHeader
import com.simoesctt.neurocardia.io.wfdb.WfdbReader
import com.simoesctt.neurocardia.validation.Corpus
import com.simoesctt.neurocardia.validation.QrsValidation
import java.io.File
import java.time.Instant
import java.util.Locale
import kotlin.math.sqrt

/**
 * Corpus-wide, read-only channel comparison. Each lead is processed independently
 * with identical Pan-Tompkins parameters. Search-back and primary detections are
 * scored separately so recovery behavior cannot hide primary detector behavior.
 */
object QrsChannelSweepMode {
    private data class Row(
        val record: String,
        val channelIndex: Int,
        val lead: String,
        val units: String,
        val sampleCount: Int,
        val candidates: Int,
        val searchBackCount: Int,
        val primary: QrsValidation.Counts,
        val all: QrsValidation.Counts,
        val primaryMaeMs: Double?,
        val allMaeMs: Double?,
        val mean: Double,
        val standardDeviation: Double,
        val min: Double,
        val max: Double
    )

    fun run(args: List<String>) {
        require(args.isNotEmpty()) {
            "usage: qrs-channel-sweep <wfdb-corpus-folder> [output-folder] [record1,record2,...]"
        }
        val corpusDir = File(args[0])
        val outputDir = args.getOrNull(1)?.let(::File) ?: File("validation/reports")
        val requested = args.getOrNull(2)?.split(',')?.map(String::trim)?.filter(String::isNotEmpty)
        val available = Corpus.findIn(corpusDir).associateBy { it.name }
        val records = requested?.map { name ->
            require(available.containsKey(name)) { "record not found: $name" }
            available.getValue(name)
        } ?: available.values.toList()
        require(records.isNotEmpty()) { "no WFDB records found in $corpusDir" }
        outputDir.mkdirs()
        val stamp = Instant.now().toEpochMilli()
        val csvFile = File(outputDir, "qrs-channel-sweep-$stamp.csv")
        val summaryFile = File(outputDir, "qrs-channel-sweep-summary-$stamp.txt")
        val rows = mutableListOf<Row>()

        for (ref in records) {
            val header = WfdbHeader.parse(File("${ref.basePath}.hea"))
            val reference = WfdbReader.readChannel(ref.basePath, 0, attachAnnotations = true).annotations
            require(reference.isNotEmpty()) { "${ref.name}: no source annotations" }
            for (channelIndex in header.signals.indices) {
                val spec = header.signals[channelIndex]
                val signal = WfdbReader.readChannel(ref.basePath, channelIndex, attachAnnotations = false)
                require(signal.samples.size == header.nSamples) {
                    "${ref.name} channel $channelIndex: sample count mismatch"
                }
                val trace = PanTompkins.diagnose(signal)
                val backIntegrated = trace.searchBack.mapNotNull { it.chosenSample }.toSet()
                val primarySamples = trace.refinements
                    .filterNot { it.integratedSample in backIntegrated }
                    .map { it.refinedSample }.distinct().sorted()
                val allSamples = trace.record.annotations.map { it.sampleIndex }.distinct().sorted()
                val primaryResult = QrsValidation.evaluate(reference, primarySamples, header.sampleRate, 150.0)
                val allResult = QrsValidation.evaluate(reference, allSamples, header.sampleRate, 150.0)
                val mean = signal.samples.average()
                val variance = signal.samples.sumOf { (it - mean) * (it - mean) } / signal.samples.size
                rows += Row(
                    record = ref.name,
                    channelIndex = channelIndex,
                    lead = spec.description.ifBlank { "channel-$channelIndex" },
                    units = spec.units,
                    sampleCount = signal.samples.size,
                    candidates = trace.candidates.size,
                    searchBackCount = backIntegrated.size,
                    primary = primaryResult.overall,
                    all = allResult.overall,
                    primaryMaeMs = primaryResult.meanAbsoluteErrorMs,
                    allMaeMs = allResult.meanAbsoluteErrorMs,
                    mean = mean,
                    standardDeviation = sqrt(variance),
                    min = signal.samples.minOrNull() ?: Double.NaN,
                    max = signal.samples.maxOrNull() ?: Double.NaN
                )
                println("${ref.name} ch$channelIndex ${rows.last().lead}: primary F1=${pct(primaryResult.overall.f1)}, with search-back F1=${pct(allResult.overall.f1)}, search-back=${backIntegrated.size}")
            }
        }

        csvFile.bufferedWriter().use { w ->
            w.appendLine("row_type,record,channel_index,lead,units,sample_count,candidates,searchback_added,primary_tp,primary_fp,primary_fn,primary_sensitivity,primary_ppv,primary_f1,primary_mean_abs_error_ms,all_tp,all_fp,all_fn,all_sensitivity,all_ppv,all_f1,all_mean_abs_error_ms,signal_mean,signal_sd,signal_min,signal_max")
            rows.forEach { r -> w.appendLine(r.toCsv("RECORD")) }
            rows.groupBy { it.lead }.toSortedMap().forEach { (lead, group) ->
                val primary = sumCounts(group.map { it.primary })
                val all = sumCounts(group.map { it.all })
                val representative = group.first()
                val pooled = representative.copy(
                    record = "ALL",
                    primary = primary,
                    all = all,
                    candidates = group.sumOf { it.candidates },
                    searchBackCount = group.sumOf { it.searchBackCount },
                    sampleCount = group.sumOf { it.sampleCount },
                    primaryMaeMs = weightedMae(group.map { it.primary to it.primaryMaeMs }),
                    allMaeMs = weightedMae(group.map { it.all to it.allMaeMs })
                )
                w.appendLine(pooled.toCsv("POOLED_LEAD"))
            }
        }

        summaryFile.bufferedWriter().use { w ->
            w.appendLine("NeuroCardia 0.7.3 QRS channel sweep")
            w.appendLine("Generated: ${Instant.ofEpochMilli(stamp)}")
            w.appendLine("Records evaluated: ${records.size}")
            w.appendLine("Channel evaluations: ${rows.size}")
            w.appendLine("Detector: PanTompkins-5to15Hz-150ms-v1; unchanged")
            w.appendLine("Reference: original WFDB .atr annotations; chronological one-to-one matching; 150 ms tolerance")
            w.appendLine("Primary-only excludes refinements originating from search-back selections.")
            w.appendLine("All-detections includes primary and search-back detections.")
            w.appendLine("Lead labels are grouped by exact header description; pooled rows sum counts before computing rates.")
            w.appendLine("No channel is automatically selected and no detector parameter is changed.")
            w.appendLine("This is a diagnostic comparison, not clinical validation.")
            rows.groupBy { it.lead }.toSortedMap().forEach { (lead, group) ->
                val p = sumCounts(group.map { it.primary })
                val a = sumCounts(group.map { it.all })
                w.appendLine("$lead records=${group.size} primary(TP=${p.truePositive},FP=${p.falsePositive},FN=${p.falseNegative},F1=${pct(p.f1)}) all(TP=${a.truePositive},FP=${a.falsePositive},FN=${a.falseNegative},F1=${pct(a.f1)}) searchBack=${group.sumOf { it.searchBackCount }}")
            }
        }
        println("Channel sweep complete: ${rows.size} channel evaluations across ${records.size} records")
        println("CSV: ${csvFile.absolutePath}")
        println("Summary: ${summaryFile.absolutePath}")
    }

    private fun sumCounts(values: List<QrsValidation.Counts>) = QrsValidation.Counts(
        values.sumOf { it.truePositive }, values.sumOf { it.falsePositive }, values.sumOf { it.falseNegative }
    )

    private fun weightedMae(values: List<Pair<QrsValidation.Counts, Double?>>): Double? {
        val weighted = values.filter { it.second != null && it.first.truePositive > 0 }
        val denominator = weighted.sumOf { it.first.truePositive }
        if (denominator == 0) return null
        return weighted.sumOf { it.first.truePositive * it.second!! } / denominator
    }

    private fun pct(value: Double?): String = value?.let { String.format(Locale.US, "%.4f%%", it * 100.0) } ?: "undefined"
    private fun n(value: Double?): String = value?.takeIf { it.isFinite() }?.let { String.format(Locale.US, "%.8f", it) } ?: ""

    private fun Row.toCsv(type: String): String = listOf(
        type, csv(record), channelIndex, csv(lead), csv(units), sampleCount, candidates, searchBackCount,
        primary.truePositive, primary.falsePositive, primary.falseNegative,
        n(primary.sensitivity), n(primary.positivePredictiveValue), n(primary.f1), n(primaryMaeMs),
        all.truePositive, all.falsePositive, all.falseNegative,
        n(all.sensitivity), n(all.positivePredictiveValue), n(all.f1), n(allMaeMs),
        n(mean), n(standardDeviation), n(min), n(max)
    ).joinToString(",")

    private fun csv(value: String) = "\"${value.replace("\"", "\"\"")}\""
}

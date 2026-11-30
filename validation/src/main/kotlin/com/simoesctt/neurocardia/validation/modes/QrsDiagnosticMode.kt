package com.simoesctt.neurocardia.validation.modes

import com.simoesctt.neurocardia.dsp.PanTompkins
import com.simoesctt.neurocardia.io.BeatType
import com.simoesctt.neurocardia.io.wfdb.WfdbAnnotations
import com.simoesctt.neurocardia.io.wfdb.WfdbHeader
import com.simoesctt.neurocardia.io.wfdb.WfdbReader
import com.simoesctt.neurocardia.validation.Corpus
import com.simoesctt.neurocardia.validation.QrsValidation
import com.simoesctt.neurocardia.validation.projectRoot
import java.io.File
import java.time.Instant
import java.util.Locale

/** Diagnostic-only trace export. It does not alter detector parameters or output decisions. */
object QrsDiagnosticMode {
    private val defaultRecords = listOf("102", "101", "121", "122", "231", "228", "113", "123")

    fun run(args: List<String>) {
        require(args.isNotEmpty()) {
            "usage: qrs-diagnostic <wfdb-corpus-folder> [output-folder] [record1,record2,...]"
        }
        val corpusDir = File(args[0])
        val outputDir = args.getOrNull(1)?.let(::File) ?: File(projectRoot(), "validation/reports")
        val requested = args.getOrNull(2)?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() }
            ?: defaultRecords
        require(requested.isNotEmpty()) { "at least one record must be requested" }
        val available = Corpus.findIn(corpusDir).associateBy { it.name }
        val missing = requested.filterNot { available.containsKey(it) }
        require(missing.isEmpty()) { "requested records not found as WFDB .hea/.dat pairs: ${missing.joinToString()}" }
        val records = requested.map { available.getValue(it) }
        outputDir.mkdirs()
        val stamp = Instant.now().toEpochMilli()
        val metadataFile = File(outputDir, "qrs-diagnostic-records-$stamp.csv")
        val candidateFile = File(outputDir, "qrs-diagnostic-candidates-$stamp.csv")
        val searchBackFile = File(outputDir, "qrs-diagnostic-searchback-$stamp.csv")
        val refinementFile = File(outputDir, "qrs-diagnostic-refinement-$stamp.csv")
        val linkageFile = File(outputDir, "qrs-diagnostic-reference-linkage-$stamp.csv")
        val summaryFile = File(outputDir, "qrs-diagnostic-summary-$stamp.txt")
        var evaluated = 0

        metadataFile.bufferedWriter().use { metadata ->
            candidateFile.bufferedWriter().use { candidates ->
                searchBackFile.bufferedWriter().use { searchBack ->
                    refinementFile.bufferedWriter().use { refinement ->
                        linkageFile.bufferedWriter().use { linkage ->
                            metadata.appendLine("record,sample_rate_hz,sample_count,duration_s,channel,units,bandpass_low_cutoff_hz,bandpass_high_cutoff_hz,biquad_q,input_min,input_max,input_mean,bandpass_min,bandpass_max,bandpass_mean,integrated_min,integrated_max,integrated_mean,integration_window_samples,refractory_samples,t_wave_window_samples,initialization_samples,initial_spki,initial_npki,reference_count,detected_count,tp,fp,fn,sensitivity,positive_predictive_value,f1,mean_signed_error_ms,mean_absolute_error_ms,median_absolute_error_ms")
                            candidates.appendLine("record,candidate_sample,candidate_time_s,integrated_value,threshold1,threshold2,spki_before,npki_before,disposition,spki_after,npki_after,last_accepted_integrated_sample")
                            searchBack.appendLine("record,gap_index,previous_integrated_sample,current_integrated_sample,gap_seconds,rr_miss_seconds,search_start,search_end_exclusive,chosen_integrated_sample,chosen_integrated_value")
                            refinement.appendLine("record,peak_index,integrated_sample,approximate_sample,localization_shift_samples,search_start,search_end,refined_sample,refined_time_s,refined_minus_approx_samples,absolute_bandpass_at_refined,origin")
                            linkage.appendLine("record,row_type,reference_sample,reference_time_s,original_symbol,original_code,reference_type,detected_sample,detected_time_s,signed_error_samples,signed_error_ms,match_status")

                            for (ref in records) {
                                val source = WfdbReader.read(ref.basePath, attachAnnotations = true)
                                require(source.annotations.isNotEmpty()) { "${ref.name}: no supported source annotations in .atr" }
                                val header = WfdbHeader.parse(File("${ref.basePath}.hea"))
                                val rawAnnotations = WfdbAnnotations.read(File("${ref.basePath}.atr")).sortedBy { it.sample }
                                val reference = source.annotations.sortedBy { it.sampleIndex }
                                require(rawAnnotations.size == reference.size) {
                                    "${ref.name}: raw WFDB annotation count ${rawAnnotations.size} differs from reader count ${reference.size}"
                                }

                                val trace = PanTompkins.diagnose(source)
                                val detectedSamples = trace.record.annotations.map { it.sampleIndex }.distinct().sorted()
                                val match = QrsValidation.evaluate(reference, detectedSamples, source.sampleRate, 150.0)
                                val channel = header.signals.firstOrNull()?.description.orEmpty()
                                val units = header.signals.firstOrNull()?.units.orEmpty()
                                val duration = source.samples.size / source.sampleRate
                                val c = match.overall
                                metadata.appendLine(listOf(
                                    csv(ref.name), n(source.sampleRate), source.samples.size, n(duration), csv(channel), csv(units),
                                    "5.0", "15.0", "0.7071",
                                    n(trace.inputStats.min), n(trace.inputStats.max), n(trace.inputStats.mean),
                                    n(trace.bandpassStats.min), n(trace.bandpassStats.max), n(trace.bandpassStats.mean),
                                    n(trace.integratedStats.min), n(trace.integratedStats.max), n(trace.integratedStats.mean),
                                    trace.integrationWindowSamples, trace.refractorySamples, trace.tWaveWindowSamples,
                                    trace.initializationSamples, n(trace.initialSpki), n(trace.initialNpki),
                                    reference.size, detectedSamples.size, c.truePositive, c.falsePositive, c.falseNegative,
                                    n(c.sensitivity), n(c.positivePredictiveValue), n(c.f1),
                                    n(match.meanSignedErrorMs), n(match.meanAbsoluteErrorMs), n(match.medianAbsoluteErrorMs)
                                ).joinToString(","))

                                trace.candidates.forEach { item ->
                                    candidates.appendLine(listOf(
                                        csv(ref.name), item.sample, n(item.sample / source.sampleRate), n(item.integratedValue),
                                        n(item.threshold1), n(item.threshold2), n(item.spkiBefore), n(item.npkiBefore),
                                        csv(item.disposition), n(item.spkiAfter), n(item.npkiAfter), item.lastAcceptedIntegratedSample
                                    ).joinToString(","))
                                }
                                trace.searchBack.forEachIndexed { index, item ->
                                    searchBack.appendLine(listOf(
                                        csv(ref.name), index, item.previousIntegratedSample, item.currentIntegratedSample,
                                        n(item.gapSeconds), n(item.rrMissSeconds), item.searchStart, item.searchEndExclusive,
                                        item.chosenSample?.toString() ?: "", n(item.chosenValue)
                                    ).joinToString(","))
                                }
                                val searchBackSamples = trace.searchBack.mapNotNull { it.chosenSample }.toSet()
                                trace.refinements.forEachIndexed { index, item ->
                                    val origin = if (item.integratedSample in searchBackSamples) "search_back" else "primary_threshold"
                                    refinement.appendLine(listOf(
                                        csv(ref.name), index, item.integratedSample, item.approximateSample,
                                        item.integratedSample - item.approximateSample, item.searchStart, item.searchEnd, item.refinedSample,
                                        n(item.refinedSample / source.sampleRate), item.refinedSample - item.approximateSample,
                                        n(item.absoluteBandpassAtRefined), csv(origin)
                                    ).joinToString(","))
                                }

                                val matchedByReference = match.matches.associateBy { it.referenceIndex }
                                reference.forEachIndexed { index, annotation ->
                                    val raw = rawAnnotations[index]
                                    val matched = matchedByReference[index]
                                    val errorSamples = matched?.errorSamples
                                    linkage.appendLine(listOf(
                                        csv(ref.name), "REFERENCE", annotation.sampleIndex,
                                        n(annotation.sampleIndex / source.sampleRate), csv(raw.symbol), raw.code,
                                        annotation.type.name, matched?.detectedSample?.toString() ?: "",
                                        matched?.let { n(it.detectedSample / source.sampleRate) } ?: "",
                                        errorSamples?.toString() ?: "",
                                        errorSamples?.let { n(it * 1000.0 / source.sampleRate) } ?: "",
                                        if (matched == null) "MISSED" else "MATCHED"
                                    ).joinToString(","))
                                }
                                match.falsePositiveSamples.forEach { sample ->
                                    linkage.appendLine(listOf(
                                        csv(ref.name), "DETECTION_FP", "", "", "", "", "", sample,
                                        n(sample / source.sampleRate), "", "", "FALSE_POSITIVE"
                                    ).joinToString(","))
                                }
                                evaluated++
                                println("${ref.name}: candidates=${trace.candidates.size}, search-back=${trace.searchBack.size}, detected=${detectedSamples.size}, TP=${c.truePositive}, FP=${c.falsePositive}, FN=${c.falseNegative}")
                            }
                        }
                    }
                }
            }
        }

        summaryFile.bufferedWriter().use { w ->
            w.appendLine("NeuroCardia Pan-Tompkins diagnostic trace")
            w.appendLine("Generated: ${Instant.ofEpochMilli(stamp)}")
            w.appendLine("Detector: PanTompkins-5to15Hz-150ms-v1 (unchanged; diagnostic instrumentation only)")
            w.appendLine("Requested records: ${requested.joinToString(",")}")
            w.appendLine("Evaluated records: $evaluated/${requested.size}")
            w.appendLine("Filter: cascaded second-order low-pass 15 Hz then high-pass 5 Hz biquads; Q=0.7071")
            w.appendLine("Reference matching: chronological one-to-one, 150 ms tolerance")
            w.appendLine("Candidate disposition records every local maximum in the moving-window integrated signal.")
            w.appendLine("Search-back rows are emitted only for primary-detection gaps exceeding the detector's current RR-miss threshold.")
            w.appendLine("Search-back selection is the current implementation's maximum integrated value in [search_start, search_end); no new threshold is applied and SPKI/NPKI are not updated by recovery.")
            w.appendLine("Refinement rows report the integrated peak, half-window-shifted estimate, +/-50 ms search bounds, and selected absolute-bandpass maximum.")
            w.appendLine("Reference linkage preserves original WFDB annotation symbol/code alongside the reader's broad BeatType mapping.")
            w.appendLine("All output is diagnostic evidence, not a detector correction or clinical-performance claim.")
        }
        println("Diagnostic trace complete: $evaluated/${records.size} records")
        println("Reports: ${metadataFile.absolutePath}, ${candidateFile.absolutePath}, ${searchBackFile.absolutePath}, ${refinementFile.absolutePath}, ${linkageFile.absolutePath}, ${summaryFile.absolutePath}")
    }

    private fun n(value: Double?): String = value?.takeIf { it.isFinite() }?.let { String.format(Locale.US, "%.8f", it) } ?: ""
    private fun csv(value: String): String = "\"${value.replace("\"", "\"\"")}\""
}

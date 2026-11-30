package com.simoesctt.neurocardia.report

/**
 * Machine-readable, privacy-minimized description of one analysis run.
 *
 * Source filenames, filesystem paths, Android URIs, patient identifiers and
 * free-form WFDB metadata are intentionally excluded.
 */
data class ManifestAnnotation(
    val sampleIndex: Int,
    val type: String,
    val manual: Boolean
)

data class AnalysisManifest(
    val schemaVersion: Int,
    val appVersion: String,
    val inputFormat: String,
    val sampleRateHz: Double,
    val sampleCount: Long,
    val durationSeconds: Double,
    val signalUnits: String,
    val sourceReferenceAnnotations: List<ManifestAnnotation>,
    val detectedPeakSamples: List<Int>,
    val detectorStatus: String,
    val algorithmVersions: Map<String, String>,
    val qualityMetrics: Map<String, Double>,
    val analysisMetrics: Map<String, Double>
) {
    fun toJson(): String = buildString {
        val detectedSamplesJson = detectedPeakSamples.sorted()
            .joinToString(prefix = "[", postfix = "]")
        val referenceAnnotations = sourceReferenceAnnotations.sortedBy { it.sampleIndex }
        val referenceCounts = referenceAnnotations.groupingBy { it.type }.eachCount()
        appendLine("{")
        appendLine("  \"schema_version\": $schemaVersion,")
        appendLine("  \"app_version\": ${appVersion.jsonString()},")
        appendLine("  \"input_format\": ${inputFormat.jsonString()},")
        appendLine("  \"sample_rate_hz\": ${sampleRateHz.jsonNumber()},")
        appendLine("  \"sample_count\": $sampleCount,")
        appendLine("  \"duration_seconds\": ${durationSeconds.jsonNumber()},")
        appendLine("  \"signal_units\": ${signalUnits.jsonString()},")
        appendLine("  \"source_annotation_counts\": ${referenceCounts.toJsonIntObject()},")
        appendLine("  \"source_reference_annotations\": ${referenceAnnotations.toJsonArray()},")
        appendLine("  \"detected_peak_samples\": $detectedSamplesJson,")
        appendLine("  \"detected_beat_count\": ${detectedPeakSamples.size},")
        appendLine("  \"detector_status\": ${detectorStatus.jsonString()},")
        appendLine("  \"algorithm_versions\": ${algorithmVersions.toJsonStringObject()},")
        appendLine("  \"quality_metrics\": ${qualityMetrics.toJsonDoubleObject()},")
        appendLine("  \"analysis_metrics\": ${analysisMetrics.toJsonDoubleObject()}")
        append("}")
    }
}

private fun List<ManifestAnnotation>.toJsonArray(): String = joinToString(
    separator = ",",
    prefix = "[",
    postfix = "]"
) { annotation ->
    "{\"sample_index\":${annotation.sampleIndex}," +
        "\"type\":${annotation.type.jsonString()}," +
        "\"manual\":${annotation.manual}}"
}
private fun Map<String, Int>.toJsonIntObject(): String = buildString {
    append("{")
    toSortedMap().entries.forEachIndexed { index, entry ->
        if (index > 0) append(",")
        append("\n    ${entry.key.jsonString()}: ${entry.value}")
    }
    if (isNotEmpty()) append("\n  ")
    append("}")
}

private fun Map<String, String>.toJsonStringObject(): String = buildString {
    append("{")
    toSortedMap().entries.forEachIndexed { index, entry ->
        if (index > 0) append(",")
        append("\n    ${entry.key.jsonString()}: ${entry.value.jsonString()}")
    }
    if (isNotEmpty()) append("\n  ")
    append("}")
}

private fun Map<String, Double>.toJsonDoubleObject(): String = buildString {
    append("{")
    toSortedMap().entries.forEachIndexed { index, entry ->
        if (index > 0) append(",")
        append("\n    ${entry.key.jsonString()}: ${entry.value.jsonNumber()}")
    }
    if (isNotEmpty()) append("\n  ")
    append("}")
}

private fun String.jsonString(): String = buildString {
    append('"')
    for (character in this@jsonString) {
        when (character) {
            '"' -> append("\\\"")
            '\\' -> append("\\\\")
            '\b' -> append("\\b")
            '\u000C' -> append("\\f")
            '\n' -> append("\\n")
            '\r' -> append("\\r")
            '\t' -> append("\\t")
            else -> if (character.code < 0x20) {
                append("\\u%04x".format(character.code))
            } else {
                append(character)
            }
        }
    }
    append('"')
}

private fun Double.jsonNumber(): String =
    if (isFinite()) toString() else "null"

package com.simoesctt.neurocardia.io.wfdb

import java.io.File

/**
 * Reads the WFDB .atr annotation file.
 *
 * The file is a stream of byte pairs (little-endian 16-bit values).
 * Each annotation record is encoded as:
 *
 *   byte0 = low bits of the sample offset (or the full low byte of
 *           the offset when combined with the low 2 bits of byte1)
 *   byte1 = (code << 2) | (high 2 bits of offset)
 *
 * so:
 *   code      = byte1 >> 2
 *   offset    = byte0 | ((byte1 & 0x03) << 8)
 *
 * The offset is the number of samples since the previous annotation.
 *
 * A special "skip" record is signalled when byte1 >> 2 == 59. In that
 * case byte0 is unused and the next two byte pairs encode a 32-bit
 * signed little-endian time jump.
 *
 * After the core record, a variable number of "extra fields" may
 * follow. Each begins with a byte pair whose code (byte1 >> 2) is
 * greater than 59. Those fields carry subtype, channel, number, and
 * auxiliary text. We skip them here.
 *
 * Reference: https://physionet.org/physiotools/wag/annot-5.htm
 * This implementation mirrors the reference parser in wfdb-python's
 * annotation.py (proc_core_fields and proc_ann_bytes).
 */
object WfdbAnnotations {

    data class Annotation(
        val sample: Long,
        val code: Int,
        val symbol: String
    )

    /**
     * Standard WFDB annotation codes. Only codes that represent beats
     * or artifacts are included; rhythm markers, comments, and other
     * non-beat annotations are ignored by the reader.
     */
    private val beatCodes = mapOf(
        1 to "N",   // Normal beat
        2 to "L",   // Left bundle branch block beat
        3 to "R",   // Right bundle branch block beat
        4 to "a",   // Aberrated atrial premature beat
        5 to "V",   // Premature ventricular contraction
        6 to "F",   // Fusion of ventricular and normal beat
        7 to "J",   // Nodal (junctional) premature beat
        8 to "A",   // Atrial premature beat
        9 to "S",   // Supraventricular premature or ectopic beat
        10 to "E",  // Ventricular escape beat
        11 to "j",  // Nodal (junctional) escape beat
        12 to "/",  // Paced beat
        13 to "Q",  // Unclassifiable beat
        16 to "|",  // Isolated QRS-like artifact
        25 to "B",  // Bundle branch block beat (legacy extension)
        30 to "?",  // Unclassifiable beat (legacy extension)
        34 to "e",  // Atrial escape beat
        35 to "n",  // Supraventricular escape beat
        38 to "f",  // Fusion of paced and normal beat
        41 to "r"   // R-on-T premature ventricular contraction
    )

    fun read(atrFile: File): List<Annotation> {
        require(atrFile.isFile) { "atr file not found: $atrFile" }
        return parse(atrFile.readBytes())
    }

    /**
     * Parse an annotation byte stream. The stream is interpreted as a
     * sequence of byte pairs, which is equivalent to interpreting the
     * file as an array of little-endian 16-bit values. Reading raw
     * bytes and indexing in pairs of 2 matches the reference parser.
     */
    fun parse(bytes: ByteArray): List<Annotation> {
        require(bytes.size % 2 == 0) { "annotation file must contain complete byte pairs" }
        val nPairs = bytes.size / 2
        val result = ArrayList<Annotation>()
        var sampleTotal = 0L
        var bpi = 0

        fun byte0(pair: Int): Int = bytes[pair * 2].toInt() and 0xFF
        fun byte1(pair: Int): Int = bytes[pair * 2 + 1].toInt() and 0xFF

        while (bpi < nPairs) {
            val b0 = byte0(bpi)
            val b1 = byte1(bpi)
            val code = b1 ushr 2

            // SKIP (59) is a core timing record. Its following four bytes
            // encode a signed 32-bit sample-count increment; the next
            // annotation then supplies its own ordinary delta.
            if (code == 59) {
                require(bpi + 2 < nPairs) { "truncated WFDB SKIP record at pair $bpi" }
                val skipBits = (byte0(bpi + 1).toLong() shl 16) or
                    (byte1(bpi + 1).toLong() shl 24) or
                    byte0(bpi + 2).toLong() or
                    (byte1(bpi + 2).toLong() shl 8)
                val skip = if (skipBits > Int.MAX_VALUE) skipBits - 0x1_0000_0000L else skipBits
                sampleTotal += skip
                bpi += 3
                continue
            }

            // NUM (60), SUB (61), and CHN (62) are one-pair auxiliary
            // fields. AUX (63) stores a byte length followed by that many
            // bytes, padded to a whole number of pairs. None advances time.
            when (code) {
                60, 61, 62 -> {
                    bpi += 1
                    continue
                }
                63 -> {
                    val payloadPairs = (b0 + 1) / 2
                    require(bpi + payloadPairs < nPairs) {
                        "truncated WFDB AUX field at pair $bpi (length=$b0)"
                    }
                    bpi += 1 + payloadPairs
                    continue
                }
            }

            // Ordinary annotation core record: low 10 bits carry the
            // sample delta and the upper bits carry the annotation code.
            val sampleDiff = b0.toLong() + 256L * (b1 and 0x03).toLong()
            sampleTotal += sampleDiff
            val symbol = beatCodes[code]
            if (symbol != null) result.add(Annotation(sampleTotal, code, symbol))
            bpi += 1
        }

        return result
    }

}

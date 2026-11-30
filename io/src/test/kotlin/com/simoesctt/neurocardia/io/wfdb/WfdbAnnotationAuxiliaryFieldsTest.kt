package com.simoesctt.neurocardia.io.wfdb

import org.junit.Assert.assertEquals
import org.junit.Test

class WfdbAnnotationAuxiliaryFieldsTest {
    private fun pair(byte0: Int, code: Int, highTimeBits: Int = 0): List<Byte> = listOf(
        byte0.toByte(), ((code shl 2) or (highTimeBits and 0x03)).toByte()
    )

    @Test fun auxiliary_fields_do_not_advance_annotation_time() {
        val bytes = (pair(100, 1) +
            pair(0, 60) +                 // NUM
            pair(0, 61) +                 // SUB
            pair(0, 62) +                 // CHN
            pair(3, 63) +                 // AUX length = 3 bytes
            listOf(0x41, 0x42, 0x43, 0x00).map { it.toByte() } +
            pair(100, 5) +                // PVC, +100 samples
            pair(0, 0)).toByteArray()

        val parsed = WfdbAnnotations.parse(bytes)
        assertEquals(2, parsed.size)
        assertEquals(100L, parsed[0].sample)
        assertEquals("N", parsed[0].symbol)
        assertEquals(200L, parsed[1].sample)
        assertEquals("V", parsed[1].symbol)
    }

    @Test fun odd_length_auxiliary_field_consumes_padded_pair() {
        val bytes = (pair(25, 1) +
            pair(5, 63) +
            listOf(1, 2, 3, 4, 5, 0).map { it.toByte() } +
            pair(25, 1) + pair(0, 0)).toByteArray()

        val parsed = WfdbAnnotations.parse(bytes)
        assertEquals(listOf(25L, 50L), parsed.map { it.sample })
    }
}

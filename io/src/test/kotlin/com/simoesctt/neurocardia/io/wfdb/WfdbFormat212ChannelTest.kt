package com.simoesctt.neurocardia.io.wfdb

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class WfdbFormat212ChannelTest {
    @Test fun decodes_second_channel_high_nibble_from_middle_byte() {
        // 12-bit samples 0x123 and 0x456 pack as 23 41 56.
        val file = File.createTempFile("wfdb-212", ".dat")
        try {
            file.writeBytes(byteArrayOf(0x23, 0x41, 0x56))
            val spec = WfdbHeader.SignalSpec("test.dat", 212, 200.0, 0, "mV", "V1")
            val channel0 = WfdbSignalReader.readChannel(file, spec, 1, 0, 2)
            val channel1 = WfdbSignalReader.readChannel(file, spec, 1, 1, 2)
            assertEquals(0x123, channel0[0].toInt())
            assertEquals(0x456, channel1[0].toInt())
        } finally {
            file.delete()
        }
    }

    @Test fun sign_extends_negative_second_channel_sample() {
        val file = File.createTempFile("wfdb-212", ".dat")
        try {
            file.writeBytes(byteArrayOf(0x23, 0xF1.toByte(), 0xFF.toByte()))
            val spec = WfdbHeader.SignalSpec("test.dat", 212, 200.0, 0, "mV", "V1")
            val channel1 = WfdbSignalReader.readChannel(file, spec, 1, 1, 2)
            assertEquals(-1, channel1[0].toInt())
        } finally {
            file.delete()
        }
    }
    @Test fun reader_can_select_each_channel_without_changing_sample_alignment() {
        val dir = kotlin.io.path.createTempDirectory("wfdb-channel-select").toFile()
        try {
            // One simultaneous frame: channel 0 = 0x123, channel 1 = 0x456.
            File(dir, "record.dat").writeBytes(byteArrayOf(0x23, 0x41, 0x56))
            File(dir, "record.hea").writeText(
                "record 2 360 1\n" +
                "record.dat 212 200 11 1024 0 0 0 MLII\n" +
                "record.dat 212 200 11 1024 0 0 0 V1\n"
            )
            val first = WfdbReader.readChannel(File(dir, "record").absolutePath, 0, false)
            val second = WfdbReader.readChannel(File(dir, "record").absolutePath, 1, false)
            assertEquals("MLII", first.leadLabel)
            assertEquals("V1", second.leadLabel)
            assertEquals((0x123 - 1024) / 200.0, first.samples[0], 1e-9)
            assertEquals((0x456 - 1024) / 200.0, second.samples[0], 1e-9)
        } finally {
            dir.deleteRecursively()
        }
    }

}

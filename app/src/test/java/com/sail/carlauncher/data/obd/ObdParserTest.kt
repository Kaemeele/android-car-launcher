package com.sail.carlauncher.data.obd

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ObdParserTest {

    @Test
    fun parseVoltage_validAndNoisyResponses() {
        assertEquals(14.1f, ObdParser.parseVoltage("14.1V\r>"))
        assertEquals(12.6f, ObdParser.parseVoltage(" 12.6 v "))
        assertNull(ObdParser.parseVoltage("NO DATA"))
    }

    @Test
    fun parseCoolantTemp_validAndErrorResponses() {
        assertEquals(89, ObdParser.parseCoolantTemp("41 05 81 >"))
        assertEquals(85, ObdParser.parseCoolantTemp("SEARCHING...\r\n41 05 7D\r\n>"))
        assertNull(ObdParser.parseCoolantTemp("NO DATA"))
    }

    @Test
    fun parseRpm_validAndNoisyResponses() {
        assertEquals(850, ObdParser.parseRpm("41 0C 0D 48 >"))
        assertEquals(2000, ObdParser.parseRpm("BUS INIT: ...OK\r\n410C1F40>"))
        assertNull(ObdParser.parseRpm("41 0C 0D"))
        assertNull(ObdParser.parseRpm("UNABLE TO CONNECT"))
    }

    @Test
    fun parseVehicleSpeed_validAndErrorResponses() {
        assertEquals(64, ObdParser.parseVehicleSpeed("41 0D 40 >"))
        assertEquals(0, ObdParser.parseVehicleSpeed("410D00"))
        assertNull(ObdParser.parseVehicleSpeed("NO DATA"))
    }

    @Test
    fun parseIntakeTemp_validAndErrorResponses() {
        assertEquals(29, ObdParser.parseIntakeTemp("41 0F 45 >"))
        assertNull(ObdParser.parseIntakeTemp("SEARCHING..."))
    }

    @Test
    fun parseEngineLoad_validAndErrorResponses() {
        assertEquals(23, ObdParser.parseEngineLoad("41 04 3D >"))
        assertEquals(100, ObdParser.parseEngineLoad("41 04 FF"))
        assertNull(ObdParser.parseEngineLoad("NO DATA"))
    }

    @Test
    fun parseDtcCodes_validEmptyAndNoisyResponses() {
        assertEquals(listOf("P0133"), ObdParser.parseDtcCodes("43 01 33 00 00 >"))
        assertEquals(listOf("P0133", "C0245"), ObdParser.parseDtcCodes("SEARCHING...\r43 01 33 42 45 >"))
        assertTrue(ObdParser.parseDtcCodes("43 00 00 00 00 >").isEmpty())
        assertTrue(ObdParser.parseDtcCodes("NO DATA").isEmpty())
    }
}

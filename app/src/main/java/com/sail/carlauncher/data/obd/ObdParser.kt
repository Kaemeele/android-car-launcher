package com.sail.carlauncher.data.obd

data class ObdData(
    val isConnected: Boolean = false,
    val isSimulated: Boolean = false,
    val connectionStatus: String = "Simulación / Sin adaptador",
    val batteryVoltage: Float = 0f,
    val coolantTempC: Int = 0,
    val rpm: Int = 0,
    val ecuSpeedKmh: Int = 0,
    val intakeTempC: Int = 0,
    val engineLoadPercent: Int = 0,
    val dtcCodes: List<String> = emptyList()
)

object ObdParser {

    fun parseVoltage(raw: String): Float? {
        val cleaned = raw.replace("V", "", ignoreCase = true)
            .replace(">", "")
            .trim()
        return cleaned.toFloatOrNull()
    }

    fun parseCoolantTemp(raw: String): Int? {
        val bytes = extractHexBytes(raw, "4105")
        if (bytes.isEmpty()) return null
        return bytes[0] - 40
    }

    fun parseRpm(raw: String): Int? {
        val bytes = extractHexBytes(raw, "410C")
        if (bytes.size < 2) return null
        return ((bytes[0] * 256) + bytes[1]) / 4
    }

    fun parseVehicleSpeed(raw: String): Int? {
        val bytes = extractHexBytes(raw, "410D")
        if (bytes.isEmpty()) return null
        return bytes[0]
    }

    fun parseIntakeTemp(raw: String): Int? {
        val bytes = extractHexBytes(raw, "410F")
        if (bytes.isEmpty()) return null
        return bytes[0] - 40
    }

    fun parseEngineLoad(raw: String): Int? {
        val bytes = extractHexBytes(raw, "4104")
        if (bytes.isEmpty()) return null
        return (bytes[0] * 100) / 255
    }

    fun parseDtcCodes(raw: String): List<String> {
        val normalized = raw.replace("\\s+".toRegex(), "")
            .replace(">", "")
            .uppercase()
        val index = normalized.indexOf("43")
        if (index == -1) return emptyList()

        val payload = normalized.substring(index + 2)
        val result = mutableListOf<String>()
        var i = 0
        while (i + 3 < payload.length) {
            val b1 = payload.substring(i, i + 2).toIntOrNull(16) ?: break
            val b2 = payload.substring(i + 2, i + 4).toIntOrNull(16) ?: break
            if (b1 != 0 || b2 != 0) {
                val prefix = when ((b1 and 0xC0) shr 6) {
                    0 -> 'P'
                    1 -> 'C'
                    2 -> 'B'
                    else -> 'U'
                }
                val d1 = (b1 and 0x30) shr 4
                val d2 = b1 and 0x0F
                val d34 = b2.toString(16).uppercase().padStart(2, '0')
                result.add("$prefix$d1$d2$d34")
            }
            i += 4
        }
        return result.distinct()
    }

    private fun extractHexBytes(raw: String, header: String): List<Int> {
        val normalized = raw.replace("\\s+".toRegex(), "")
            .replace(">", "")
            .uppercase()
        val idx = normalized.indexOf(header)
        if (idx == -1) return emptyList()
        val dataPart = normalized.substring(idx + header.length)
        val bytes = mutableListOf<Int>()
        var i = 0
        while (i + 1 < dataPart.length) {
            val value = dataPart.substring(i, i + 2).toIntOrNull(16) ?: break
            bytes.add(value)
            i += 2
        }
        return bytes
    }
}

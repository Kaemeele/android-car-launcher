package com.sail.carlauncher.data.obd

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID
import kotlin.random.Random

data class BluetoothDeviceItem(
    val name: String,
    val address: String
)

interface ObdSource {
    val obdData: StateFlow<ObdData>
    fun start(scope: CoroutineScope, deviceAddress: String?)
    fun stop()
}

class Elm327Client(
    private val context: Context
) : ObdSource {

    private val sppUuid: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    private val bluetoothManager =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager?.adapter

    private val _obdData = MutableStateFlow(ObdData())
    override val obdData: StateFlow<ObdData> = _obdData.asStateFlow()

    private var socket: BluetoothSocket? = null
    private var pollingJob: Job? = null

    @SuppressLint("MissingPermission")
    fun getPairedDevices(): List<BluetoothDeviceItem> {
        if (!hasBluetoothConnectPermission() || bluetoothAdapter == null) return emptyList()
        return try {
            bluetoothAdapter.bondedDevices.orEmpty().map { device ->
                BluetoothDeviceItem(
                    name = device.name?.takeIf { it.isNotBlank() } ?: "Dispositivo Bluetooth",
                    address = device.address
                )
            }.sortedBy { it.name }
        } catch (_: SecurityException) {
            emptyList()
        }
    }

    @SuppressLint("MissingPermission")
    fun findPairedObdAddress(): String? {
        if (!hasBluetoothConnectPermission() || bluetoothAdapter == null) return null
        return try {
            val bonded = bluetoothAdapter.bondedDevices.orEmpty()
            val obdDevice = bonded.firstOrNull { device ->
                val name = device.name?.uppercase().orEmpty()
                name.contains("OBD") || name.contains("ELM") || name.contains("VLINK")
            }
            obdDevice?.address
        } catch (_: SecurityException) {
            null
        }
    }

    override fun start(scope: CoroutineScope, deviceAddress: String?) {
        stop()
        pollingJob = scope.launch(Dispatchers.IO) {
            if (!hasBluetoothConnectPermission() || bluetoothAdapter == null || deviceAddress.isNullOrBlank()) {
                _obdData.value = ObdData(
                    isConnected = false,
                    isSimulated = false,
                    connectionStatus = "Simulación / Sin adaptador"
                )
                return@launch
            }

            while (isActive) {
                try {
                    val device = bluetoothAdapter.getRemoteDevice(deviceAddress)
                    val connectedSocket = connectWithFallback(device)
                    socket = connectedSocket
                    val input = connectedSocket.inputStream
                    val output = connectedSocket.outputStream

                    sendCommand(output, input, "ATZ")
                    sendCommand(output, input, "ATE0")
                    sendCommand(output, input, "ATSP0")

                    _obdData.value = _obdData.value.copy(
                        isConnected = true,
                        isSimulated = false,
                        connectionStatus = "OBD2 Conectado"
                    )

                    var dtcCounter = 0
                    while (isActive && connectedSocket.isConnected) {
                        val voltRaw = sendCommand(output, input, "ATRV")
                        val coolantRaw = sendCommand(output, input, "0105")
                        val rpmRaw = sendCommand(output, input, "010C")
                        val speedRaw = sendCommand(output, input, "010D")
                        val intakeRaw = sendCommand(output, input, "010F")
                        val loadRaw = sendCommand(output, input, "0104")
                        val dtcs = if (dtcCounter % 15 == 0) {
                            ObdParser.parseDtcCodes(sendCommand(output, input, "03"))
                        } else {
                            _obdData.value.dtcCodes
                        }
                        dtcCounter++

                        _obdData.value = ObdData(
                            isConnected = true,
                            isSimulated = false,
                            connectionStatus = "OBD2 Conectado",
                            batteryVoltage = ObdParser.parseVoltage(voltRaw)
                                ?: _obdData.value.batteryVoltage,
                            coolantTempC = ObdParser.parseCoolantTemp(coolantRaw)
                                ?: _obdData.value.coolantTempC,
                            rpm = ObdParser.parseRpm(rpmRaw)
                                ?: _obdData.value.rpm,
                            ecuSpeedKmh = ObdParser.parseVehicleSpeed(speedRaw)
                                ?: _obdData.value.ecuSpeedKmh,
                            intakeTempC = ObdParser.parseIntakeTemp(intakeRaw)
                                ?: _obdData.value.intakeTempC,
                            engineLoadPercent = ObdParser.parseEngineLoad(loadRaw)
                                ?: _obdData.value.engineLoadPercent,
                            dtcCodes = dtcs
                        )
                        delay(1500L)
                    }
                } catch (_: SecurityException) {
                    closeSocket()
                    _obdData.value = ObdData(
                        isConnected = false,
                        isSimulated = false,
                        connectionStatus = "Simulación / Sin adaptador"
                    )
                    return@launch
                } catch (_: Exception) {
                    closeSocket()
                    _obdData.value = ObdData(
                        isConnected = false,
                        isSimulated = false,
                        connectionStatus = "Simulación / Sin adaptador"
                    )
                    delay(5000L)
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun connectWithFallback(device: BluetoothDevice): BluetoothSocket {
        if (hasBluetoothConnectPermission()) {
            bluetoothAdapter?.cancelDiscovery()
        }
        return try {
            val primary = device.createRfcommSocketToServiceRecord(sppUuid)
            primary.connect()
            primary
        } catch (_: IOException) {
            val method = device.javaClass.getMethod("createRfcommSocket", Int::class.javaPrimitiveType)
            val fallback = method.invoke(device, 1) as BluetoothSocket
            fallback.connect()
            fallback
        }
    }

    private fun sendCommand(output: OutputStream, input: InputStream, cmd: String): String {
        output.write("$cmd\r".toByteArray(Charsets.US_ASCII))
        output.flush()

        val sb = StringBuilder()
        val buffer = ByteArray(1024)
        val deadline = System.currentTimeMillis() + 2000L

        while (System.currentTimeMillis() < deadline) {
            if (input.available() > 0) {
                val read = input.read(buffer)
                if (read > 0) {
                    sb.append(String(buffer, 0, read, Charsets.US_ASCII))
                    if (sb.contains(">")) break
                }
            } else {
                Thread.sleep(40L)
            }
        }
        return sb.toString()
    }

    private fun hasBluetoothConnectPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun closeSocket() {
        try {
            socket?.close()
        } catch (_: IOException) {
        } finally {
            socket = null
        }
    }

    override fun stop() {
        pollingJob?.cancel()
        pollingJob = null
        closeSocket()
        _obdData.value = ObdData(
            isConnected = false,
            isSimulated = false,
            connectionStatus = "Simulación / Sin adaptador"
        )
    }
}

class MockObdSource : ObdSource {
    private val _obdData = MutableStateFlow(ObdData())
    override val obdData: StateFlow<ObdData> = _obdData.asStateFlow()
    private var job: Job? = null

    override fun start(scope: CoroutineScope, deviceAddress: String?) {
        stop()
        job = scope.launch(Dispatchers.IO) {
            var temp = 84
            while (isActive) {
                val voltage = 13.9f + Random.nextFloat() * 0.4f
                val rpm = 820 + Random.nextInt(0, 140)
                val speed = 0
                val intake = 27 + Random.nextInt(0, 4)
                val load = 21 + Random.nextInt(0, 8)
                if (temp < 90) temp += 1
                _obdData.value = ObdData(
                    isConnected = true,
                    isSimulated = true,
                    connectionStatus = "Simulación / Sin adaptador",
                    batteryVoltage = (voltage * 10f).toInt() / 10f,
                    coolantTempC = temp,
                    rpm = rpm,
                    ecuSpeedKmh = speed,
                    intakeTempC = intake,
                    engineLoadPercent = load,
                    dtcCodes = emptyList()
                )
                delay(2000L)
            }
        }
    }

    override fun stop() {
        job?.cancel()
        job = null
        _obdData.value = ObdData(
            isConnected = false,
            isSimulated = true,
            connectionStatus = "Simulación / Sin adaptador"
        )
    }
}

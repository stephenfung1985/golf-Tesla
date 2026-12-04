package com.golf7.teslahmi.obd

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID

data class ObdTelemetry(
    val isConnected: Boolean = false,
    val deviceName: String = "未连接",
    val speedKmh: Int = 0,
    val rpm: Int = 0,
    val coolantTempC: Int = 90,
    val fuelLevelPercent: Int = 0,
    val instantFuelLPer100Km: Float = 0f,
    val batteryVoltage: Float = 0f,
    val statusText: String = "待配对 (ELM327)"
)

data class PairedBluetoothItem(
    val name: String,
    val address: String
)

/**
 * 大众高尔夫 7 (MQB 平台) 蓝牙 OBD-II (ELM327) 实时数据读取引擎
 * 使用标准蓝牙 SPP 协议，无需破线即可读取真实车速、转速、水温、油量、瞬时油耗与电瓶电压。
 */
class Elm327BluetoothManager(private val context: Context) {

    companion object {
        private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    }

    private val _telemetry = MutableStateFlow(ObdTelemetry())
    val telemetry: StateFlow<ObdTelemetry> = _telemetry.asStateFlow()

    private var socket: BluetoothSocket? = null
    private var pollingJob: Job? = null

    private fun getAdapter(): BluetoothAdapter? {
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        return manager?.adapter
    }

    @SuppressLint("MissingPermission")
    fun listPairedDevices(): List<PairedBluetoothItem> {
        val adapter = getAdapter() ?: return emptyList()
        return runCatching {
            adapter.bondedDevices.map {
                PairedBluetoothItem(
                    name = it.name ?: "未知蓝牙设备",
                    address = it.address
                )
            }.sortedByDescending {
                val upper = it.name.uppercase()
                upper.contains("OBD") || upper.contains("ELM") || upper.contains("V-LINK") || upper.contains("KONNWEI")
            }
        }.getOrDefault(emptyList())
    }

    @SuppressLint("MissingPermission")
    fun connect(address: String, scope: CoroutineScope) {
        disconnect()
        val adapter = getAdapter()
        if (adapter == null || !adapter.isEnabled) {
            _telemetry.value = _telemetry.value.copy(statusText = "请先打开华为平板蓝牙")
            return
        }

        pollingJob = scope.launch(Dispatchers.IO) {
            try {
                val device: BluetoothDevice = adapter.getRemoteDevice(address)
                val name = device.name ?: address
                _telemetry.value = _telemetry.value.copy(statusText = "正在连接 $name ...")

                val btSocket = device.createRfcommSocketToServiceRecord(SPP_UUID)
                adapter.cancelDiscovery()
                btSocket.connect()
                socket = btSocket

                val input = btSocket.inputStream
                val output = btSocket.outputStream

                // ELM327 标准 AT 初始化序列
                sendCommand(output, input, "ATZ", 600)
                sendCommand(output, input, "ATE0", 150) // 关闭回显
                sendCommand(output, input, "ATL0", 150) // 关闭换行
                sendCommand(output, input, "ATS0", 150) // 关闭空格
                sendCommand(output, input, "ATSP0", 250) // 自动识别高尔夫7 CAN协议

                _telemetry.value = _telemetry.value.copy(
                    isConnected = true,
                    deviceName = name,
                    statusText = "已联机 · $name"
                )

                var cycle = 0
                while (isActive && btSocket.isConnected) {
                    val speed = parseSpeed(sendCommand(output, input, "010D", 100))
                    val rpm = parseRpm(sendCommand(output, input, "010C", 100))
                    val maf = parseMaf(sendCommand(output, input, "0110", 100))

                    // 基于空气流量 MAF 计算汽油车瞬时百公里油耗 (空燃比 14.7, 汽油密度 ~745g/L)
                    val lPerHour = (maf / 14.7f / 745f) * 3600f
                    val speedVal = speed ?: 0
                    val instantL100 = if (speedVal >= 5) {
                        ((lPerHour / speedVal) * 100f).coerceIn(0f, 35f)
                    } else {
                        0f
                    }

                    // 水温、油量、电瓶电压变化慢，每 6 轮查一次减轻总线负担
                    var coolant = _telemetry.value.coolantTempC
                    var fuelPct = _telemetry.value.fuelLevelPercent
                    var voltage = _telemetry.value.batteryVoltage

                    if (cycle % 6 == 0) {
                        parseCoolant(sendCommand(output, input, "0105", 100))?.let { coolant = it }
                        parseFuelLevel(sendCommand(output, input, "012F", 100))?.let { fuelPct = it }
                        parseVoltage(sendCommand(output, input, "ATRV", 100))?.let { voltage = it }
                    }

                    _telemetry.value = _telemetry.value.copy(
                        isConnected = true,
                        speedKmh = speed ?: _telemetry.value.speedKmh,
                        rpm = rpm ?: _telemetry.value.rpm,
                        coolantTempC = coolant,
                        fuelLevelPercent = fuelPct,
                        instantFuelLPer100Km = instantL100,
                        batteryVoltage = voltage
                    )

                    cycle++
                    delay(180)
                }
            } catch (e: Exception) {
                _telemetry.value = _telemetry.value.copy(
                    isConnected = false,
                    statusText = "连接中断：${e.message?.take(24) ?: "请检查 OBD 是否通电"}"
                )
                disconnectInternal()
            }
        }
    }

    fun disconnect() {
        pollingJob?.cancel()
        pollingJob = null
        disconnectInternal()
        _telemetry.value = ObdTelemetry(statusText = "已断开")
    }

    private fun disconnectInternal() {
        runCatching { socket?.close() }
        socket = null
    }

    private fun sendCommand(output: OutputStream, input: InputStream, cmd: String, waitMs: Long): String {
        output.write("$cmd\r".toByteArray(Charsets.US_ASCII))
        output.flush()
        Thread.sleep(waitMs)

        val sb = StringBuilder()
        val buffer = ByteArray(128)
        val deadline = System.currentTimeMillis() + 500
        while (System.currentTimeMillis() < deadline) {
            if (input.available() > 0) {
                val read = input.read(buffer)
                if (read > 0) {
                    val chunk = String(buffer, 0, read, Charsets.US_ASCII)
                    sb.append(chunk)
                    if (chunk.contains(">")) break
                }
            } else {
                Thread.sleep(15)
            }
        }
        return sb.toString().replace("\r", "").replace("\n", "").replace(">", "").trim()
    }

    private fun extractHexBytes(raw: String, header: String): List<Int>? {
        val clean = raw.uppercase().replace(" ", "")
        val idx = clean.indexOf(header)
        if (idx < 0) return null
        val payload = clean.substring(idx + header.length)
        if (payload.length < 2) return null
        val result = mutableListOf<Int>()
        var i = 0
        while (i + 1 < payload.length) {
            val byteVal = payload.substring(i, i + 2).toIntOrNull(16) ?: break
            result.add(byteVal)
            i += 2
        }
        return result
    }

    private fun parseSpeed(raw: String): Int? = extractHexBytes(raw, "410D")?.firstOrNull()

    private fun parseRpm(raw: String): Int? {
        val b = extractHexBytes(raw, "410C") ?: return null
        if (b.size < 2) return null
        return ((b[0] * 256) + b[1]) / 4
    }

    private fun parseCoolant(raw: String): Int? {
        val a = extractHexBytes(raw, "4105")?.firstOrNull() ?: return null
        return a - 40
    }

    private fun parseFuelLevel(raw: String): Int? {
        val a = extractHexBytes(raw, "412F")?.firstOrNull() ?: return null
        return ((a * 100f) / 255f).toInt().coerceIn(0, 100)
    }

    private fun parseMaf(raw: String): Float {
        val b = extractHexBytes(raw, "4110") ?: return 0f
        if (b.size < 2) return 0f
        return ((b[0] * 256) + b[1]) / 100f
    }

    private fun parseVoltage(raw: String): Float? {
        val match = Regex("""([0-9]+\.[0-9]+)""").find(raw)
        return match?.groupValues?.getOrNull(1)?.toFloatOrNull()
    }
}

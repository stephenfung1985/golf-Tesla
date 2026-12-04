package com.golf7.teslahmi.viewmodel

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.golf7.teslahmi.ai.CopilotAction
import com.golf7.teslahmi.ai.LlmCopilotClient
import com.golf7.teslahmi.navi.NaviGuidanceState
import com.golf7.teslahmi.navi.PoiCandidate
import com.golf7.teslahmi.obd.ObdTelemetry
import com.golf7.teslahmi.obd.PairedBluetoothItem
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.sin

enum class GearState { P, R, N, D }

enum class OverlayType {
    NONE,
    SEARCH_NAV,
    MUSIC,
    CINEMA,
    AI_VOICE,
    TRIP_STATS,
    SETTINGS
}

data class MediaTrack(
    val title: String,
    val artist: String,
    val source: String
)

data class GolfPaint(
    val name: String,
    val bodyColor: Color
)

val Golf7Paints = listOf(
    GolfPaint("极地白", Color(0xFFF2F3F5)),
    GolfPaint("锰石黑", Color(0xFF23262C)),
    GolfPaint("太平洋蓝", Color(0xFF2B5B9E)),
    GolfPaint("珊瑚红", Color(0xFFC82D35)),
    GolfPaint("钨银灰", Color(0xFF8C929C))
)

data class CarHmiUiState(
    val isDarkTheme: Boolean = false,
    val useFilament3D: Boolean = true,
    val speedKmh: Int = 0,
    val speedLimitKmh: Int = 80,
    val gear: GearState = GearState.P,
    val isBraking: Boolean = false,
    val isSimulatingDrive: Boolean = false,
    val latitude: Double = 39.9042,
    val longitude: Double = 116.4074,
    val activeOverlay: OverlayType = OverlayType.NONE,
    val isMediaExpanded: Boolean = false,
    val isPlaying: Boolean = true,
    val currentTrackIndex: Int = 0,
    val playlist: List<MediaTrack> = listOf(
        MediaTrack("夜曲", "周杰伦", "蓝牙媒体 · MIB"),
        MediaTrack("平凡之路", "朴树", "在线音乐"),
        MediaTrack("小宇宙 · 科技早知道", "播客频道", "在线播客"),
        MediaTrack("Hotel California", "Eagles", "蓝牙媒体 · MIB")
    ),
    val brightness: Float = 0.8f,
    val volume: Float = 0.65f,
    val selectedPaintIndex: Int = 0,
    val tripDistanceKm: Float = 12.4f,
    val tripAvgSpeedKmh: Int = 46,
    val outsideTempC: Int = 22,
    val searchQuery: String = "",
    val poiCandidates: List<PoiCandidate> = emptyList(),
    val naviGuidance: NaviGuidanceState = NaviGuidanceState(),
    val obd: ObdTelemetry = ObdTelemetry(),
    val pairedBtDevices: List<PairedBluetoothItem> = emptyList(),
    val isListeningVoice: Boolean = false,
    val aiUserTranscript: String = "",
    val aiReplyText: String = "点击麦克风或下方快捷指令，控制导航、音乐与车况查询",
    val isAiThinking: Boolean = false,
    val toastMessage: String? = null
) {
    val isDriving: Boolean get() = speedKmh >= 5 || gear == GearState.D
    val currentTrack: MediaTrack get() = playlist[currentTrackIndex % playlist.size]
    val selectedPaint: GolfPaint get() = Golf7Paints[selectedPaintIndex % Golf7Paints.size]
}

class CarHmiViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(CarHmiUiState())
    val uiState: StateFlow<CarHmiUiState> = _uiState.asStateFlow()

    private val llmClient = LlmCopilotClient()
    private var simulationJob: Job? = null

    fun toggleTheme(dark: Boolean? = null) {
        _uiState.update { it.copy(isDarkTheme = dark ?: !it.isDarkTheme) }
    }

    fun toggleFilament3D() {
        _uiState.update { it.copy(useFilament3D = !it.useFilament3D) }
    }

    fun openOverlay(type: OverlayType) {
        _uiState.update { state ->
            val next = if (state.activeOverlay == type) OverlayType.NONE else type
            state.copy(activeOverlay = next)
        }
    }

    fun closeOverlay() {
        _uiState.update { it.copy(activeOverlay = OverlayType.NONE) }
    }

    fun toggleMediaExpanded(expanded: Boolean? = null) {
        _uiState.update { it.copy(isMediaExpanded = expanded ?: !it.isMediaExpanded) }
    }

    fun togglePlayPause() {
        _uiState.update { it.copy(isPlaying = !it.isPlaying) }
    }

    fun setPlaying(playing: Boolean) {
        _uiState.update { it.copy(isPlaying = playing) }
    }

    fun nextTrack() {
        _uiState.update {
            it.copy(
                currentTrackIndex = (it.currentTrackIndex + 1) % it.playlist.size,
                isPlaying = true
            )
        }
    }

    fun prevTrack() {
        _uiState.update {
            val prev = if (it.currentTrackIndex - 1 < 0) it.playlist.lastIndex else it.currentTrackIndex - 1
            it.copy(currentTrackIndex = prev, isPlaying = true)
        }
    }

    fun selectTrack(index: Int) {
        _uiState.update { it.copy(currentTrackIndex = index, isPlaying = true) }
    }

    fun setBrightness(value: Float) {
        _uiState.update { it.copy(brightness = value.coerceIn(0.1f, 1.0f)) }
    }

    fun setVolume(value: Float) {
        _uiState.update { it.copy(volume = value.coerceIn(0.0f, 1.0f)) }
    }

    fun selectPaint(index: Int) {
        _uiState.update { it.copy(selectedPaintIndex = index) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun updatePoiCandidates(list: List<PoiCandidate>) {
        _uiState.update { it.copy(poiCandidates = list) }
    }

    fun updateNaviGuidance(guidance: NaviGuidanceState) {
        _uiState.update { it.copy(naviGuidance = guidance) }
    }

    fun updatePairedDevices(devices: List<PairedBluetoothItem>) {
        _uiState.update { it.copy(pairedBtDevices = devices) }
    }

    fun updateObdTelemetry(telemetry: ObdTelemetry) {
        _uiState.update { prev ->
            if (telemetry.isConnected && !prev.isSimulatingDrive) {
                val braking = (prev.speedKmh - telemetry.speedKmh) >= 4
                val gear = if (telemetry.speedKmh >= 3) GearState.D else GearState.P
                prev.copy(
                    obd = telemetry,
                    speedKmh = telemetry.speedKmh,
                    gear = gear,
                    isBraking = braking
                )
            } else {
                prev.copy(obd = telemetry)
            }
        }
    }

    fun onGpsLocationUpdate(speedMetersPerSec: Float, lat: Double, lon: Double) {
        if (_uiState.value.isSimulatingDrive) return
        val kmh = (speedMetersPerSec * 3.6f).toInt().coerceAtLeast(0)
        _uiState.update { prev ->
            // 如果 OBD 已连接，以 OBD 真实车速为准，GPS 仅更新经纬度
            if (prev.obd.isConnected) {
                prev.copy(latitude = lat, longitude = lon)
            } else {
                val braking = (prev.speedKmh - kmh) >= 4
                val newGear = if (kmh >= 3) GearState.D else GearState.P
                prev.copy(
                    speedKmh = kmh,
                    gear = newGear,
                    isBraking = braking,
                    latitude = lat,
                    longitude = lon
                )
            }
        }
    }

    fun setVoiceListening(listening: Boolean) {
        _uiState.update { it.copy(isListeningVoice = listening) }
    }

    fun setVoicePartial(text: String) {
        _uiState.update { it.copy(aiUserTranscript = text) }
    }

    fun showToast(msg: String) {
        _uiState.update { it.copy(toastMessage = msg) }
        viewModelScope.launch {
            delay(2600)
            _uiState.update { it.copy(toastMessage = null) }
        }
    }

    /** 执行 AI 语音副驾（Function Calling + TTS 播报 + 实际车控联动） */
    fun submitAiCommand(
        text: String,
        onTriggerNav: (String) -> Unit,
        onSpeakReply: (String) -> Unit
    ) {
        if (text.isBlank()) return
        _uiState.update {
            it.copy(
                aiUserTranscript = text,
                isAiThinking = true,
                aiReplyText = "思考中..."
            )
        }
        viewModelScope.launch {
            val state = _uiState.value
            val action = llmClient.processCommand(text, state.obd, state.speedKmh)
            val reply = when (action) {
                is CopilotAction.NavigateTo -> {
                    onTriggerNav(action.destination)
                    closeOverlay()
                    action.reply
                }
                is CopilotAction.MediaControl -> {
                    when (action.command) {
                        "next" -> nextTrack()
                        "prev" -> prevTrack()
                        "pause" -> setPlaying(false)
                        else -> setPlaying(true)
                    }
                    action.reply
                }
                is CopilotAction.SetTheme -> {
                    toggleTheme(action.dark)
                    action.reply
                }
                is CopilotAction.SpeakOnly -> action.reply
            }
            _uiState.update {
                it.copy(
                    isAiThinking = false,
                    aiReplyText = reply
                )
            }
            onSpeakReply(reply)
        }
    }

    fun toggleDriveSimulation() {
        if (_uiState.value.isSimulatingDrive) {
            simulationJob?.cancel()
            _uiState.update {
                it.copy(
                    isSimulatingDrive = false,
                    speedKmh = 0,
                    gear = GearState.P,
                    isBraking = false
                )
            }
            showToast("已切换回 P 档驻车态")
        } else {
            _uiState.update {
                it.copy(
                    isSimulatingDrive = true,
                    gear = GearState.D
                )
            }
            showToast("模拟行车已启动：自动切换至 SR 动态视角")
            simulationJob = viewModelScope.launch {
                var tick = 0
                while (true) {
                    val targetSpeed = (45 + 32 * sin(tick * 0.12)).toInt().coerceAtLeast(8)
                    _uiState.update { prev ->
                        val braking = targetSpeed < prev.speedKmh
                        prev.copy(
                            speedKmh = targetSpeed,
                            gear = GearState.D,
                            isBraking = braking,
                            tripDistanceKm = prev.tripDistanceKm + (targetSpeed / 3600f) * 0.5f,
                            activeOverlay = if (prev.activeOverlay == OverlayType.CINEMA) OverlayType.NONE else prev.activeOverlay
                        )
                    }
                    tick++
                    delay(500)
                }
            }
        }
    }
}

package com.golf7.teslahmi

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import com.golf7.teslahmi.ai.VoiceAssistantManager
import com.golf7.teslahmi.navi.AMapNaviController
import com.golf7.teslahmi.obd.Elm327BluetoothManager
import com.golf7.teslahmi.ui.TeslaMainScreen
import com.golf7.teslahmi.ui.theme.TeslaHmiTheme
import com.golf7.teslahmi.viewmodel.CarHmiViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity(), LocationListener {

    private val viewModel: CarHmiViewModel by viewModels()
    private var locationManager: LocationManager? = null

    private lateinit var naviController: AMapNaviController
    private lateinit var obdManager: Elm327BluetoothManager
    private lateinit var voiceManager: VoiceAssistantManager

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { granted ->
        if (granted[Manifest.permission.ACCESS_FINE_LOCATION] == true) {
            startGpsTracking()
        }
        viewModel.updatePairedDevices(obdManager.listPairedDevices())
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        hideSystemBars()

        // 1. 初始化高德原生 3D 导航引擎（含隐私合规）
        naviController = AMapNaviController(this).also { it.initPrivacyAndEngine() }

        // 2. 初始化蓝牙 ELM327 OBD-II 管理器
        obdManager = Elm327BluetoothManager(this)

        // 3. 初始化 AI 语音识别 + TTS 播报
        voiceManager = VoiceAssistantManager(
            context = this,
            onPartialResult = { viewModel.setVoicePartial(it) },
            onFinalResult = { text -> triggerAiCommand(text) },
            onListeningChanged = { viewModel.setVoiceListening(it) },
            onErrorMessage = { viewModel.showToast(it) }
        )

        // 监听各模块状态流并同步至 ViewModel
        lifecycleScope.launch {
            naviController.guidance.collect { viewModel.updateNaviGuidance(it) }
        }
        lifecycleScope.launch {
            naviController.poiResults.collect { viewModel.updatePoiCandidates(it) }
        }
        lifecycleScope.launch {
            obdManager.telemetry.collect { viewModel.updateObdTelemetry(it) }
        }

        requestAllPermissions()

        setContent {
            val state by viewModel.uiState.collectAsState()
            TeslaHmiTheme(darkTheme = state.isDarkTheme) {
                TeslaMainScreen(
                    state = state,
                    viewModel = viewModel,
                    onApplyBrightness = { applyScreenBrightness(it) },
                    onApplyVolume = { applyMediaVolume(it) },
                    onSearchPoi = { keyword ->
                        naviController.searchPoi(keyword, state.latitude, state.longitude)
                    },
                    onSelectPoi = { poi ->
                        naviController.startDriveRoute(
                            startLat = state.latitude,
                            startLon = state.longitude,
                            endLat = poi.lat,
                            endLon = poi.lon,
                            destName = poi.title
                        )
                        viewModel.closeOverlay()
                        viewModel.showToast("已开始导航：${poi.title}")
                    },
                    onCancelNav = { naviController.stopNavigation() },
                    onRefreshBtDevices = {
                        viewModel.updatePairedDevices(obdManager.listPairedDevices())
                    },
                    onConnectObd = { address ->
                        obdManager.connect(address, lifecycleScope)
                    },
                    onDisconnectObd = { obdManager.disconnect() },
                    onStartVoice = { voiceManager.startListening() },
                    onSubmitAiText = { text -> triggerAiCommand(text) }
                )
            }
        }
    }

    private fun triggerAiCommand(text: String) {
        val state = viewModel.uiState.value
        viewModel.submitAiCommand(
            text = text,
            onTriggerNav = { dest ->
                naviController.searchPoi(dest, state.latitude, state.longitude)
                naviController.startDriveRoute(
                    startLat = state.latitude,
                    startLon = state.longitude,
                    endLat = state.latitude + 0.015,
                    endLon = state.longitude + 0.015,
                    destName = dest
                )
            },
            onSpeakReply = { reply -> voiceManager.speak(reply) }
        )
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    private fun hideSystemBars() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    }

    private fun applyScreenBrightness(value: Float) {
        val params = window.attributes
        params.screenBrightness = value.coerceIn(0.08f, 1.0f)
        window.attributes = params
    }

    private fun applyMediaVolume(value: Float) {
        val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        val target = (maxVol * value.coerceIn(0f, 1f)).toInt()
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
    }

    private fun requestAllPermissions() {
        val perms = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.RECORD_AUDIO
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            perms.add(Manifest.permission.BLUETOOTH_CONNECT)
            perms.add(Manifest.permission.BLUETOOTH_SCAN)
        }
        val missing = perms.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isEmpty()) {
            startGpsTracking()
            viewModel.updatePairedDevices(obdManager.listPairedDevices())
        } else {
            permissionLauncher.launch(missing.toTypedArray())
        }
    }

    @SuppressLint("MissingPermission")
    private fun startGpsTracking() {
        locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        runCatching {
            locationManager?.requestLocationUpdates(LocationManager.GPS_PROVIDER, 800L, 1f, this)
        }
    }

    override fun onLocationChanged(location: Location) {
        viewModel.onGpsLocationUpdate(location.speed, location.latitude, location.longitude)
    }

    override fun onDestroy() {
        super.onDestroy()
        locationManager?.removeUpdates(this)
        obdManager.disconnect()
        voiceManager.release()
        naviController.release()
    }
}

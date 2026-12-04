package com.golf7.teslahmi.ui.components

import android.annotation.SuppressLint
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.golf7.teslahmi.BuildConfig
import com.golf7.teslahmi.navi.PoiCandidate
import com.golf7.teslahmi.ui.theme.LocalTeslaPalette
import com.golf7.teslahmi.viewmodel.CarHmiUiState
import com.golf7.teslahmi.viewmodel.Golf7Paints
import com.golf7.teslahmi.viewmodel.OverlayType

@Composable
fun FloatingOverlayHost(
    state: CarHmiUiState,
    onClose: () -> Unit,
    onUpdateSearch: (String) -> Unit,
    onSearchPoi: (String) -> Unit,
    onSelectPoi: (PoiCandidate) -> Unit,
    onToggleTheme: () -> Unit,
    onToggleFilament3D: () -> Unit,
    onSelectPaint: (Int) -> Unit,
    onToggleSimulation: () -> Unit,
    onSelectTrack: (Int) -> Unit,
    onRefreshBtDevices: () -> Unit,
    onConnectObd: (String) -> Unit,
    onDisconnectObd: () -> Unit,
    onStartVoice: () -> Unit,
    onSubmitAiText: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (state.activeOverlay == OverlayType.NONE) return

    val palette = LocalTeslaPalette.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.25f))
            .clickable(onClick = onClose)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(18.dp))
                .background(palette.cardBg)
                .border(1.dp, palette.cardBorder, RoundedCornerShape(18.dp))
                .clickable(enabled = false) {}
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when (state.activeOverlay) {
                        OverlayType.SEARCH_NAV -> "高德 3D 导航与 POI 搜索"
                        OverlayType.MUSIC -> "在线音频中心"
                        OverlayType.CINEMA -> "驻车影院与极简浏览器"
                        OverlayType.AI_VOICE -> "AI 大模型语音副驾"
                        OverlayType.TRIP_STATS -> "高尔夫 7 实时 OBD 车况与行程"
                        OverlayType.SETTINGS -> "车辆与车机系统设置"
                        OverlayType.NONE -> ""
                    },
                    color = palette.textPrimary,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.SemiBold
                )
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, contentDescription = "关闭", tint = palette.textSecondary)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            when (state.activeOverlay) {
                OverlayType.SEARCH_NAV -> SearchNavOverlay(
                    query = state.searchQuery,
                    pois = state.poiCandidates,
                    onQueryChange = onUpdateSearch,
                    onSearchPoi = onSearchPoi,
                    onSelectPoi = onSelectPoi
                )
                OverlayType.MUSIC -> MusicOverlay(state = state, onSelectTrack = onSelectTrack)
                OverlayType.CINEMA -> CinemaOverlay(isDriving = state.isDriving)
                OverlayType.AI_VOICE -> AiVoiceOverlay(
                    state = state,
                    onStartVoice = onStartVoice,
                    onSubmitText = onSubmitAiText
                )
                OverlayType.TRIP_STATS -> TripStatsObdOverlay(
                    state = state,
                    onRefreshBt = onRefreshBtDevices,
                    onConnectObd = onConnectObd,
                    onDisconnectObd = onDisconnectObd
                )
                OverlayType.SETTINGS -> SettingsOverlay(
                    state = state,
                    onToggleTheme = onToggleTheme,
                    onToggleFilament3D = onToggleFilament3D,
                    onSelectPaint = onSelectPaint,
                    onToggleSimulation = onToggleSimulation
                )
                OverlayType.NONE -> Unit
            }
        }
    }
}

@Composable
private fun SearchNavOverlay(
    query: String,
    pois: List<PoiCandidate>,
    onQueryChange: (String) -> Unit,
    onSearchPoi: (String) -> Unit,
    onSelectPoi: (PoiCandidate) -> Unit
) {
    val palette = LocalTeslaPalette.current
    val quickPlaces = listOf("中石化加油站", "停车场", "万达广场", "回家")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text("搜索目的地、加油站或商圈...") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = { if (query.isNotBlank()) onSearchPoi(query) },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accentBlue)
            ) {
                Text("搜索")
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            quickPlaces.forEach { place ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.drivingPanelBg)
                        .border(1.dp, palette.cardBorder, RoundedCornerShape(10.dp))
                        .clickable {
                            onQueryChange(place)
                            onSearchPoi(place)
                        }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(place, color = palette.textPrimary, fontSize = 13.sp)
                }
            }
        }

        if (pois.isNotEmpty()) {
            Text("点击目的地立即启动高德语音导航", color = palette.textSecondary, fontSize = 12.sp)
            pois.forEach { poi ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.drivingPanelBg)
                        .clickable { onSelectPoi(poi) }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(poi.title, color = palette.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Text(poi.address, color = palette.textSecondary, fontSize = 12.sp)
                    }
                    Text("出发 →", color = palette.accentBlue, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun MusicOverlay(state: CarHmiUiState, onSelectTrack: (Int) -> Unit) {
    val palette = LocalTeslaPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        state.playlist.forEachIndexed { index, track ->
            val active = index == state.currentTrackIndex
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (active) palette.accentBlue.copy(alpha = 0.14f) else palette.drivingPanelBg)
                    .clickable { onSelectTrack(index) }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(track.title, color = if (active) palette.accentBlue else palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    Text(track.artist, color = palette.textSecondary, fontSize = 12.sp)
                }
                Text(track.source, color = palette.textSecondary, fontSize = 12.sp)
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun CinemaOverlay(isDriving: Boolean) {
    val palette = LocalTeslaPalette.current
    if (isDriving) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("车辆行驶中，已自动锁定驻车影院（挂入 P 档解锁）", color = palette.alertRed, fontSize = 16.sp, fontWeight = FontWeight.Medium)
        }
        return
    }
    var currentUrl by remember { mutableStateOf("https://m.bilibili.com") }
    Column(modifier = Modifier.fillMaxSize()) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf("B站" to "https://m.bilibili.com", "百度" to "https://www.baidu.com").forEach { (label, url) ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (currentUrl == url) palette.accentBlue else palette.drivingPanelBg)
                        .clickable { currentUrl = url }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(label, color = if (currentUrl == url) Color.White else palette.textPrimary, fontSize = 13.sp)
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    webViewClient = WebViewClient()
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    loadUrl(currentUrl)
                }
            },
            update = { it.loadUrl(currentUrl) },
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(12.dp))
        )
    }
}

@Composable
private fun AiVoiceOverlay(
    state: CarHmiUiState,
    onStartVoice: () -> Unit,
    onSubmitText: (String) -> Unit
) {
    val palette = LocalTeslaPalette.current
    var draft by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(top = 12.dp)) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(if (state.isListeningVoice) palette.alertRed.copy(alpha = 0.2f) else palette.accentBlue.copy(alpha = 0.16f))
                    .clickable(onClick = onStartVoice),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Mic,
                    contentDescription = "语音唤醒",
                    tint = if (state.isListeningVoice) palette.alertRed else palette.accentBlue,
                    modifier = Modifier.size(34.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            if (state.aiUserTranscript.isNotBlank()) {
                Text("“${state.aiUserTranscript}”", color = palette.textSecondary, fontSize = 14.sp)
                Spacer(modifier = Modifier.height(6.dp))
            }
            Text(
                text = state.aiReplyText,
                color = palette.textPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("导航去中石化加油站", "切换下一首歌", "切换夜间模式", "查一下油量和水温").forEach { cmd ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(palette.drivingPanelBg)
                            .border(1.dp, palette.cardBorder, RoundedCornerShape(50))
                            .clickable { onSubmitText(cmd) }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(cmd, color = palette.textSecondary, fontSize = 12.sp)
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text("或直接输入指令与大模型副驾对话...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        if (draft.isNotBlank()) {
                            onSubmitText(draft)
                            draft = ""
                        }
                    }
                ) {
                    Icon(Icons.Rounded.Send, contentDescription = "发送", tint = palette.accentBlue)
                }
            }
        }
    }
}

@Composable
private fun TripStatsObdOverlay(
    state: CarHmiUiState,
    onRefreshBt: () -> Unit,
    onConnectObd: (String) -> Unit,
    onDisconnectObd: () -> Unit
) {
    val palette = LocalTeslaPalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard("发动机转速", "${state.obd.rpm} RPM", Modifier.weight(1f))
            StatCard("瞬时油耗", String.format("%.1f L/100km", state.obd.instantFuelLPer100Km), Modifier.weight(1f))
            StatCard("剩余油量", "${state.obd.fuelLevelPercent}%", Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard("冷却液水温", "${state.obd.coolantTempC} °C", Modifier.weight(1f))
            StatCard("电瓶电压", String.format("%.1f V", state.obd.batteryVoltage), Modifier.weight(1f))
            StatCard("本次里程", String.format("%.1f km", state.tripDistanceKm), Modifier.weight(1f))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("蓝牙 ELM327 状态：${state.obd.statusText}", color = palette.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (state.obd.isConnected) {
                    Button(onClick = onDisconnectObd, colors = ButtonDefaults.buttonColors(containerColor = palette.alertRed)) {
                        Text("断开 OBD")
                    }
                }
                Button(onClick = onRefreshBt, colors = ButtonDefaults.buttonColors(containerColor = palette.accentBlue)) {
                    Text("扫描已配对蓝牙")
                }
            }
        }

        state.pairedBtDevices.forEach { dev ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.drivingPanelBg)
                    .clickable { onConnectObd(dev.address) }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Bluetooth, contentDescription = null, tint = palette.accentBlue, modifier = Modifier.size(18.dp))
                    Column {
                        Text(dev.name, color = palette.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text(dev.address, color = palette.textSecondary, fontSize = 11.sp)
                    }
                }
                Text("连接", color = palette.accentBlue, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun StatCard(title: String, value: String, modifier: Modifier = Modifier) {
    val palette = LocalTeslaPalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(palette.drivingPanelBg)
            .padding(14.dp)
    ) {
        Text(title, color = palette.textSecondary, fontSize = 12.sp)
        Spacer(modifier = Modifier.height(4.dp))
        Text(value, color = palette.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SettingsOverlay(
    state: CarHmiUiState,
    onToggleTheme: () -> Unit,
    onToggleFilament3D: () -> Unit,
    onSelectPaint: (Int) -> Unit,
    onToggleSimulation: () -> Unit
) {
    val palette = LocalTeslaPalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SettingSwitchRow("夜间深色模式", "极简纯白 / 深炭黑双套高对比度主题", state.isDarkTheme, onToggleTheme)
        SettingSwitchRow("Google Filament 真 3D 车模引擎", "开启后支持 P 档 360° 拖拽与 PBR 金属漆渲染", state.useFilament3D, onToggleFilament3D)
        SettingSwitchRow("室内模拟行车演示", "模拟车速、SR 车道流动与刹车灯反馈", state.isSimulatingDrive, onToggleSimulation)

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("高尔夫 7 车模原厂漆面", color = palette.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Golf7Paints.forEachIndexed { idx, paint ->
                    val selected = idx == state.selectedPaintIndex
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { onSelectPaint(idx) }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(paint.bodyColor)
                                .border(if (selected) 3.dp else 1.dp, if (selected) palette.accentBlue else palette.cardBorder, CircleShape)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(paint.name, color = palette.textSecondary, fontSize = 11.sp)
                    }
                }
            }
        }

        // Key 配置状态提示
        val amapStatus = if (BuildConfig.AMAP_API_KEY.isNotBlank()) "高德原生 3D SDK 已激活" else "未填 AMAP_API_KEY（当前为 Web 备用底图）"
        val llmStatus = if (BuildConfig.LLM_API_KEY.isNotBlank()) "大模型已接入 (${BuildConfig.LLM_MODEL})" else "未填 LLM_API_KEY（当前为本地离线指令模式）"
        Text(
            text = "引擎状态：$amapStatus  |  $llmStatus",
            color = palette.textSecondary,
            fontSize = 12.sp
        )
    }
}

@Composable
private fun SettingSwitchRow(title: String, subtitle: String, checked: Boolean, onToggle: () -> Unit) {
    val palette = LocalTeslaPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = palette.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = palette.textSecondary, fontSize = 12.sp)
        }
        Switch(checked = checked, onCheckedChange = { onToggle() })
    }
}

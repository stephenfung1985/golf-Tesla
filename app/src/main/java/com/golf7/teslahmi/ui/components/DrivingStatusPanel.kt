package com.golf7.teslahmi.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.golf7.teslahmi.ui.theme.LocalTeslaPalette
import com.golf7.teslahmi.viewmodel.CarHmiUiState
import com.golf7.teslahmi.viewmodel.GearState
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DrivingStatusPanel(
    state: CarHmiUiState,
    onToggleTheme: () -> Unit,
    onOpenTripStats: () -> Unit,
    onToggleSimulation: () -> Unit,
    onToggleMediaExpanded: (Boolean?) -> Unit,
    onTogglePlayPause: () -> Unit,
    onNextTrack: () -> Unit,
    onPrevTrack: () -> Unit,
    onSelectTrack: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalTeslaPalette.current
    var currentTime by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
        while (true) {
            currentTime = sdf.format(Date())
            delay(15_000)
        }
    }

    Column(
        modifier = modifier
            .fillMaxHeight()
            .background(palette.drivingPanelBg)
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        // 1. 顶部：档位 + 超大车速 + OBD 油量/转速 + 限速牌
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GearState.entries.forEach { gear ->
                        val active = state.gear == gear
                        Text(
                            text = gear.name,
                            fontSize = 15.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                            color = if (active) palette.textPrimary else palette.textSecondary.copy(alpha = 0.45f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = state.speedKmh.toString(),
                        style = MaterialTheme.typography.displayLarge,
                        color = if (state.speedKmh > state.speedLimitKmh) palette.alertRed else palette.textPrimary
                    )
                    Text(
                        text = "km/h",
                        fontSize = 13.sp,
                        color = palette.textSecondary,
                        modifier = Modifier.padding(start = 6.dp, bottom = 14.dp)
                    )
                }

                // OBD 实时微条（类似特斯拉左上角电量条）
                if (state.obd.isConnected) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalGasStation,
                            contentDescription = null,
                            tint = if (state.obd.fuelLevelPercent < 15) palette.alertRed else palette.okGreen,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${state.obd.fuelLevelPercent}%  ·  ${state.obd.rpm} RPM",
                            color = palette.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "$currentTime  ${state.outsideTempC}°C",
                    fontSize = 13.sp,
                    color = palette.textSecondary,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(3.5.dp, Color(0xFFE31937), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = state.speedLimitKmh.toString(),
                        color = Color(0xFF171A20),
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            }
        }

        // 2. 中部：Filament 真 3D / 2D 高尔夫 7 视觉区
        Golf7VisualStage(
            useFilament3D = state.useFilament3D,
            isDriving = state.isDriving,
            speedKmh = state.speedKmh,
            isBraking = state.isBraking,
            carColor = state.selectedPaint.bodyColor,
            onToggleTheme = onToggleTheme,
            onOpenTripStats = onOpenTripStats,
            onToggleSimulation = onToggleSimulation,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        )

        // 3. 底部：上滑渐进展开迷你媒体卡
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(palette.cardBg)
                .border(1.dp, palette.cardBorder, RoundedCornerShape(14.dp))
                .animateContentSize()
                .pointerInput(Unit) {
                    detectVerticalDragGestures { _, dragAmount ->
                        if (dragAmount < -18) onToggleMediaExpanded(true)
                        if (dragAmount > 18) onToggleMediaExpanded(false)
                    }
                }
                .clickable { onToggleMediaExpanded(null) }
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(34.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(50))
                    .background(palette.textSecondary.copy(alpha = 0.35f))
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.accentBlue.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = palette.accentBlue, modifier = Modifier.size(22.dp))
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.currentTrack.title,
                        color = palette.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${state.currentTrack.artist} · ${state.currentTrack.source}",
                        color = palette.textSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onPrevTrack, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "上一首", tint = palette.textPrimary)
                }
                IconButton(onClick = onTogglePlayPause, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "播放/暂停",
                        tint = palette.textPrimary
                    )
                }
                IconButton(onClick = onNextTrack, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = "下一首", tint = palette.textPrimary)
                }
            }

            AnimatedVisibility(visible = state.isMediaExpanded) {
                Column(modifier = Modifier.padding(top = 10.dp)) {
                    state.playlist.forEachIndexed { idx, track ->
                        val selected = idx == state.currentTrackIndex
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) palette.accentBlue.copy(alpha = 0.12f) else Color.Transparent)
                                .clickable { onSelectTrack(idx) }
                                .padding(horizontal = 8.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = track.title,
                                color = if (selected) palette.accentBlue else palette.textPrimary,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                            )
                            Text(track.artist, color = palette.textSecondary, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

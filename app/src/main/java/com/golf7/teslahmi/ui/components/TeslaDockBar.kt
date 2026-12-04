package com.golf7.teslahmi.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.golf7.teslahmi.ui.theme.LocalTeslaPalette
import com.golf7.teslahmi.viewmodel.OverlayType

@Composable
fun TeslaDockBar(
    activeOverlay: OverlayType,
    brightness: Float,
    volume: Float,
    onSelectOverlay: (OverlayType) -> Unit,
    onChangeBrightness: (Float) -> Unit,
    onChangeVolume: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalTeslaPalette.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(66.dp)
            .background(palette.dockBg)
            .padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        DockIcon(Icons.Rounded.DirectionsCar, activeOverlay == OverlayType.SETTINGS) { onSelectOverlay(OverlayType.SETTINGS) }

        Row(horizontalArrangement = Arrangement.spacedBy(26.dp), verticalAlignment = Alignment.CenterVertically) {
            DockIcon(Icons.Rounded.Map, activeOverlay == OverlayType.SEARCH_NAV) { onSelectOverlay(OverlayType.SEARCH_NAV) }
            DockIcon(Icons.Rounded.MusicNote, activeOverlay == OverlayType.MUSIC) { onSelectOverlay(OverlayType.MUSIC) }
            DockIcon(Icons.Rounded.Movie, activeOverlay == OverlayType.CINEMA) { onSelectOverlay(OverlayType.CINEMA) }
            DockIcon(Icons.Rounded.GraphicEq, activeOverlay == OverlayType.AI_VOICE) { onSelectOverlay(OverlayType.AI_VOICE) }
            DockIcon(Icons.Rounded.Speed, activeOverlay == OverlayType.TRIP_STATS) { onSelectOverlay(OverlayType.TRIP_STATS) }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
            DockDragSlider(Icons.Rounded.Brightness6, (brightness * 100).toInt()) { onChangeBrightness(brightness + it) }
            DockDragSlider(Icons.Rounded.VolumeUp, (volume * 100).toInt()) { onChangeVolume(volume + it) }
        }
    }
}

@Composable
private fun DockIcon(icon: ImageVector, active: Boolean, onClick: () -> Unit) {
    val palette = LocalTeslaPalette.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Icon(icon, contentDescription = null, tint = if (active) palette.accentBlue else palette.textPrimary, modifier = Modifier.size(26.dp))
        Spacer(modifier = Modifier.height(3.dp))
        Box(modifier = Modifier.size(4.dp).clip(CircleShape).background(if (active) palette.accentBlue else palette.dockBg))
    }
}

@Composable
private fun DockDragSlider(icon: ImageVector, percent: Int, onStep: (Float) -> Unit) {
    val palette = LocalTeslaPalette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .pointerInput(Unit) {
                detectHorizontalDragGestures { _, dragAmount -> onStep(dragAmount / 280f) }
            }
            .padding(horizontal = 6.dp, vertical = 8.dp)
    ) {
        Icon(Icons.Rounded.ChevronLeft, contentDescription = "减小", tint = palette.textSecondary, modifier = Modifier.size(20.dp).clickable { onStep(-0.1f) })
        Spacer(modifier = Modifier.width(4.dp))
        Icon(icon, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text("$percent%", color = palette.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.width(40.dp))
        Icon(Icons.Rounded.ChevronRight, contentDescription = "增大", tint = palette.textSecondary, modifier = Modifier.size(20.dp).clickable { onStep(0.1f) })
    }
}

package com.golf7.teslahmi.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.golf7.teslahmi.render3d.Golf7FilamentView
import com.golf7.teslahmi.ui.theme.LocalTeslaPalette

@Composable
fun Golf7VisualStage(
    useFilament3D: Boolean,
    isDriving: Boolean,
    speedKmh: Int,
    isBraking: Boolean,
    carColor: Color,
    onToggleTheme: () -> Unit,
    onOpenTripStats: () -> Unit,
    onToggleSimulation: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalTeslaPalette.current

    Box(modifier = modifier.fillMaxSize()) {
        if (useFilament3D) {
            // 真 3D PBR 渲染视口（支持 P 档 360° 手指拖拽旋转 + 实时车漆材质）
            Golf7FilamentView(
                isDarkTheme = palette.isDark,
                isDriving = isDriving,
                carColor = carColor,
                modifier = Modifier.fillMaxSize()
            )
            // 行车态在 3D 视口上叠加极简 SR 蓝色轨迹提示
            if (isDriving) {
                SrOverlayLines(speedKmh = speedKmh)
            }
        } else {
            // 极简 2D 矢量 SR 视图（超低功耗备用）
            VectorGolf7Canvas(
                isDriving = isDriving,
                speedKmh = speedKmh,
                isBraking = isBraking,
                carColor = carColor
            )
        }

        // 驻车态 (P 档) 悬浮特斯拉风格胶囊热区
        if (!isDriving) {
            HotspotCapsule(
                label = "模拟行车",
                onClick = onToggleSimulation,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp)
            )
            HotspotCapsule(
                label = if (palette.isDark) "切换日间" else "切换夜间",
                onClick = onToggleTheme,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 6.dp)
            )
            HotspotCapsule(
                label = "行程 / OBD",
                onClick = onOpenTripStats,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp)
            )
        } else {
            HotspotCapsule(
                label = "驻车 P",
                onClick = onToggleSimulation,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp)
            )
        }
    }
}

@Composable
private fun SrOverlayLines(speedKmh: Int) {
    val palette = LocalTeslaPalette.current
    val infiniteTransition = rememberInfiniteTransition(label = "sr3d")
    val laneOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 120f,
        animationSpec = infiniteRepeatable(
            animation = tween((1800 - speedKmh * 12).coerceIn(320, 1600), easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "lane3d"
    )
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val dash = PathEffect.dashPathEffect(floatArrayOf(30f, 24f), phase = -laneOffset)
        drawLine(
            color = palette.accentBlue.copy(alpha = 0.65f),
            start = Offset(cx - w * 0.14f, h * 0.10f),
            end = Offset(cx - w * 0.42f, h * 0.95f),
            strokeWidth = 3f,
            pathEffect = dash
        )
        drawLine(
            color = palette.accentBlue.copy(alpha = 0.65f),
            start = Offset(cx + w * 0.14f, h * 0.10f),
            end = Offset(cx + w * 0.42f, h * 0.95f),
            strokeWidth = 3f,
            pathEffect = dash
        )
    }
}

@Composable
private fun VectorGolf7Canvas(
    isDriving: Boolean,
    speedKmh: Int,
    isBraking: Boolean,
    carColor: Color
) {
    val palette = LocalTeslaPalette.current
    val carScale by animateFloatAsState(
        targetValue = if (isDriving) 0.72f else 1.02f,
        animationSpec = tween(550),
        label = "carScale"
    )
    val carVerticalBias by animateFloatAsState(
        targetValue = if (isDriving) 0.66f else 0.50f,
        animationSpec = tween(550),
        label = "carBias"
    )
    val infiniteTransition = rememberInfiniteTransition(label = "roadMotion")
    val laneOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 120f,
        animationSpec = infiniteRepeatable(
            animation = tween((1800 - speedKmh * 12).coerceIn(320, 1600), easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "laneOffset"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val centerX = w / 2f

        if (isDriving) {
            val horizonY = h * 0.08f
            val roadTopHalfW = w * 0.14f
            val roadBottomHalfW = w * 0.44f
            val roadPath = Path().apply {
                moveTo(centerX - roadTopHalfW, horizonY)
                lineTo(centerX + roadTopHalfW, horizonY)
                lineTo(centerX + roadBottomHalfW, h)
                lineTo(centerX - roadBottomHalfW, h)
                close()
            }
            drawPath(roadPath, color = palette.roadSurface)
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(34f, 26f), phase = -laneOffset)
            drawLine(palette.laneLine, Offset(centerX - roadTopHalfW, horizonY), Offset(centerX - roadBottomHalfW, h), 3f, pathEffect = dashEffect)
            drawLine(palette.laneLine, Offset(centerX + roadTopHalfW, horizonY), Offset(centerX + roadBottomHalfW, h), 3f, pathEffect = dashEffect)
        }

        val carW = 104f * carScale
        val carH = 216f * carScale
        val carLeft = centerX - carW / 2f
        val carTop = h * carVerticalBias - carH / 2f

        drawRoundRect(
            color = carColor,
            topLeft = Offset(carLeft, carTop),
            size = Size(carW, carH),
            cornerRadius = CornerRadius(28f * carScale, 28f * carScale)
        )
        drawRoundRect(
            color = if (palette.isDark) Color.White.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.15f),
            topLeft = Offset(carLeft, carTop),
            size = Size(carW, carH),
            cornerRadius = CornerRadius(28f * carScale, 28f * carScale),
            style = Stroke(width = 2f)
        )
        drawRoundRect(
            color = Color(0xFF1E222A),
            topLeft = Offset(carLeft + carW * 0.12f, carTop + carH * 0.23f),
            size = Size(carW * 0.76f, carH * 0.19f),
            cornerRadius = CornerRadius(14f * carScale, 14f * carScale)
        )
        val tailLightColor = if (isBraking) Color(0xFFFF1E27) else Color(0x99A81820)
        drawRoundRect(tailLightColor, Offset(carLeft + carW * 0.08f, carTop + carH - 9f), Size(carW * 0.28f, 7f), CornerRadius(4f, 4f))
        drawRoundRect(tailLightColor, Offset(carLeft + carW * 0.64f, carTop + carH - 9f), Size(carW * 0.28f, 7f), CornerRadius(4f, 4f))
    }
}

@Composable
private fun HotspotCapsule(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalTeslaPalette.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(palette.cardBg)
            .border(1.dp, palette.cardBorder, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            color = palette.textPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

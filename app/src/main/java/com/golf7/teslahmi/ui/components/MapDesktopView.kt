package com.golf7.teslahmi.ui.components

import android.annotation.SuppressLint
import android.os.Bundle
import android.webkit.WebSettings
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.amap.api.maps.AMap
import com.amap.api.maps.CameraUpdateFactory
import com.amap.api.maps.TextureMapView
import com.amap.api.maps.model.LatLng
import com.amap.api.maps.model.MyLocationStyle
import com.golf7.teslahmi.BuildConfig
import com.golf7.teslahmi.navi.NaviGuidanceState
import com.golf7.teslahmi.ui.theme.LocalTeslaPalette

/**
 * 右侧 2/3“地图即桌面”底层：
 * - 当 local.properties 已配置 AMAP_API_KEY：自动启用高德原生 3D TextureMapView（支持3D建筑、实时路况、原生蓝点与实时语音导航）
 * - 未配置 AMAP_API_KEY 时：自动平滑回退到 Web 矢量高德底图，确保开箱即用不白屏
 */
@Composable
fun MapDesktopView(
    isDarkTheme: Boolean,
    lat: Double,
    lon: Double,
    guidance: NaviGuidanceState,
    onOpenSearch: () -> Unit,
    onCancelNav: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalTeslaPalette.current
    val useNativeAmap = BuildConfig.AMAP_API_KEY.isNotBlank()

    Box(modifier = modifier.fillMaxSize()) {
        if (useNativeAmap) {
            NativeAMap3DLayer(isDarkTheme = isDarkTheme, lat = lat, lon = lon)
        } else {
            WebFallbackMapLayer(isDarkTheme = isDarkTheme, lat = lat, lon = lon)
        }

        // 左上角悬浮：特斯拉风格搜索栏 / 实时路口引导卡
        if (!guidance.isNavigating) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(18.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.cardBg)
                    .border(1.dp, palette.cardBorder, RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenSearch)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Search, contentDescription = "导航", tint = palette.textSecondary, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Text("导航", color = palette.textSecondary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            }
        } else {
            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(18.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.cardBg)
                    .border(1.dp, palette.cardBorder, RoundedCornerShape(14.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Rounded.Navigation, contentDescription = null, tint = palette.accentBlue, modifier = Modifier.size(26.dp))
                    Column {
                        Text(
                            text = "${guidance.stepRetainDistanceM}米后 · ${guidance.nextRoadName.ifBlank { guidance.destinationName.orEmpty() }}",
                            color = palette.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp
                        )
                        val mins = (guidance.pathRetainTimeSec / 60).coerceAtLeast(1)
                        val km = String.format("%.1f", guidance.pathRetainDistanceM / 1000f)
                        Text(
                            text = "前往 ${guidance.destinationName.orEmpty()} · 剩余 $km 公里 · 约 $mins 分钟",
                            color = palette.okGreen,
                            fontSize = 12.sp
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "结束导航",
                        tint = palette.textSecondary,
                        modifier = Modifier
                            .size(22.dp)
                            .clickable(onClick = onCancelNav)
                    )
                }
                if (guidance.cameraTip != null) {
                    Text(
                        text = guidance.cameraTip,
                        color = palette.alertRed,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun NativeAMap3DLayer(
    isDarkTheme: Boolean,
    lat: Double,
    lon: Double
) {
    val context = LocalContext.current
    val mapView = remember {
        TextureMapView(context).apply {
            onCreate(Bundle())
            map.apply {
                uiSettings.isZoomControlsEnabled = false
                uiSettings.isCompassEnabled = false
                uiSettings.isScaleControlsEnabled = false
                isTrafficEnabled = true
                showBuildings(true)
                myLocationStyle = MyLocationStyle().apply {
                    myLocationType(MyLocationStyle.LOCATION_TYPE_LOCATION_ROTATE_NO_CENTER)
                    interval(1500)
                }
                isMyLocationEnabled = true
                moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(lat, lon), 16f))
            }
        }
    }

    DisposableEffect(Unit) {
        mapView.onResume()
        onDispose {
            mapView.onPause()
            mapView.onDestroy()
        }
    }

    AndroidView(
        factory = { mapView },
        update = { view ->
            view.map.mapType = if (isDarkTheme) AMap.MAP_TYPE_NIGHT else AMap.MAP_TYPE_NORMAL
        },
        modifier = Modifier.fillMaxSize()
    )
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun WebFallbackMapLayer(
    isDarkTheme: Boolean,
    lat: Double,
    lon: Double
) {
    val mapThemeCss = if (isDarkTheme) "filter: invert(92%) hue-rotate(180deg) brightness(95%) contrast(95%);" else ""
    val htmlContent = """
        <!DOCTYPE html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
          <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css" />
          <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
          <style>
            html, body, #map { margin: 0; padding: 0; width: 100%; height: 100%; background: ${if (isDarkTheme) "#121316" else "#F4F5F7"}; }
            .leaflet-tile-pane { $mapThemeCss }
            .leaflet-control-attribution { display: none; }
          </style>
        </head>
        <body>
          <div id="map"></div>
          <script>
            var map = L.map('map', { zoomControl: false }).setView([$lat, $lon], 15);
            L.tileLayer('https://webrd0{s}.is.autonavi.com/appmaptile?lang=zh_cn&size=1&scale=1&style=8&x={x}&y={y}&z={z}', {
              subdomains: ['1', '2', '3', '4'], maxZoom: 18
            }).addTo(map);
            L.circleMarker([$lat, $lon], { radius: 9, fillColor: '#3E6AE1', color: '#FFFFFF', weight: 3, fillOpacity: 1 }).addTo(map);
          </script>
        </body>
        </html>
    """.trimIndent()

    AndroidView(
        factory = { ctx ->
            WebView(ctx).apply {
                webViewClient = WebViewClient()
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.cacheMode = WebSettings.LOAD_DEFAULT
                loadDataWithBaseURL("https://autonavi.com", htmlContent, "text/html", "UTF-8", null)
            }
        },
        update = { it.loadDataWithBaseURL("https://autonavi.com", htmlContent, "text/html", "UTF-8", null) },
        modifier = Modifier.fillMaxSize()
    )
}

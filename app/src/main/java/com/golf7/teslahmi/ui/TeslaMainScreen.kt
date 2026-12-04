package com.golf7.teslahmi.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.golf7.teslahmi.navi.PoiCandidate
import com.golf7.teslahmi.ui.components.DrivingStatusPanel
import com.golf7.teslahmi.ui.components.FloatingOverlayHost
import com.golf7.teslahmi.ui.components.MapDesktopView
import com.golf7.teslahmi.ui.components.TeslaDockBar
import com.golf7.teslahmi.ui.theme.LocalTeslaPalette
import com.golf7.teslahmi.viewmodel.CarHmiUiState
import com.golf7.teslahmi.viewmodel.CarHmiViewModel
import com.golf7.teslahmi.viewmodel.OverlayType

@Composable
fun TeslaMainScreen(
    state: CarHmiUiState,
    viewModel: CarHmiViewModel,
    onApplyBrightness: (Float) -> Unit,
    onApplyVolume: (Float) -> Unit,
    onSearchPoi: (String) -> Unit,
    onSelectPoi: (PoiCandidate) -> Unit,
    onCancelNav: () -> Unit,
    onRefreshBtDevices: () -> Unit,
    onConnectObd: (String) -> Unit,
    onDisconnectObd: () -> Unit,
    onStartVoice: () -> Unit,
    onSubmitAiText: (String) -> Unit
) {
    val palette = LocalTeslaPalette.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            DrivingStatusPanel(
                state = state,
                onToggleTheme = { viewModel.toggleTheme() },
                onOpenTripStats = {
                    onRefreshBtDevices()
                    viewModel.openOverlay(OverlayType.TRIP_STATS)
                },
                onToggleSimulation = { viewModel.toggleDriveSimulation() },
                onToggleMediaExpanded = { viewModel.toggleMediaExpanded(it) },
                onTogglePlayPause = { viewModel.togglePlayPause() },
                onNextTrack = { viewModel.nextTrack() },
                onPrevTrack = { viewModel.prevTrack() },
                onSelectTrack = { viewModel.selectTrack(it) },
                modifier = Modifier.weight(0.34f)
            )

            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(1.dp)
                    .background(palette.cardBorder)
            )

            Box(
                modifier = Modifier
                    .weight(0.66f)
                    .fillMaxHeight()
            ) {
                MapDesktopView(
                    isDarkTheme = state.isDarkTheme,
                    lat = state.latitude,
                    lon = state.longitude,
                    guidance = state.naviGuidance,
                    onOpenSearch = { viewModel.openOverlay(OverlayType.SEARCH_NAV) },
                    onCancelNav = onCancelNav
                )

                FloatingOverlayHost(
                    state = state,
                    onClose = { viewModel.closeOverlay() },
                    onUpdateSearch = { viewModel.updateSearchQuery(it) },
                    onSearchPoi = onSearchPoi,
                    onSelectPoi = onSelectPoi,
                    onToggleTheme = { viewModel.toggleTheme() },
                    onToggleFilament3D = { viewModel.toggleFilament3D() },
                    onSelectPaint = { viewModel.selectPaint(it) },
                    onToggleSimulation = { viewModel.toggleDriveSimulation() },
                    onSelectTrack = { viewModel.selectTrack(it) },
                    onRefreshBtDevices = onRefreshBtDevices,
                    onConnectObd = onConnectObd,
                    onDisconnectObd = onDisconnectObd,
                    onStartVoice = onStartVoice,
                    onSubmitAiText = onSubmitAiText
                )

                androidx.compose.animation.AnimatedVisibility(
                    visible = state.toastMessage != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 18.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(palette.textPrimary)
                            .padding(horizontal = 18.dp, vertical = 9.dp)
                    ) {
                        Text(state.toastMessage.orEmpty(), color = palette.background, fontSize = 13.sp)
                    }
                }
            }
        }

        TeslaDockBar(
            activeOverlay = state.activeOverlay,
            brightness = state.brightness,
            volume = state.volume,
            onSelectOverlay = { type ->
                if (type == OverlayType.TRIP_STATS) onRefreshBtDevices()
                viewModel.openOverlay(type)
            },
            onChangeBrightness = {
                viewModel.setBrightness(it)
                onApplyBrightness(it)
            },
            onChangeVolume = {
                viewModel.setVolume(it)
                onApplyVolume(it)
            }
        )
    }
}

package com.golf7.teslahmi.navi

import android.content.Context
import com.amap.api.location.AMapLocationClient
import com.amap.api.maps.MapsInitializer
import com.amap.api.navi.AMapNavi
import com.amap.api.navi.AMapNaviListener
import com.amap.api.navi.enums.NaviType
import com.amap.api.navi.model.AMapCalcRouteResult
import com.amap.api.navi.model.AMapLaneInfo
import com.amap.api.navi.model.AMapModelCross
import com.amap.api.navi.model.AMapNaviCameraInfo
import com.amap.api.navi.model.AMapNaviCross
import com.amap.api.navi.model.AMapNaviLocation
import com.amap.api.navi.model.AMapNaviRouteNotifyData
import com.amap.api.navi.model.AMapNaviTrafficFacilityInfo
import com.amap.api.navi.model.AMapServiceAreaInfo
import com.amap.api.navi.model.AimLessModeCongestionInfo
import com.amap.api.navi.model.AimLessModeStat
import com.amap.api.navi.model.NaviInfo
import com.amap.api.navi.model.NaviLatLng
import com.amap.api.services.core.AMapException
import com.amap.api.services.core.LatLonPoint
import com.amap.api.services.core.ServiceSettings
import com.amap.api.services.poisearch.PoiResultV2
import com.amap.api.services.poisearch.PoiSearchV2
import com.golf7.teslahmi.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class NaviGuidanceState(
    val isNavigating: Boolean = false,
    val destinationName: String? = null,
    val nextRoadName: String = "",
    val stepRetainDistanceM: Int = 0,
    val pathRetainDistanceM: Int = 0,
    val pathRetainTimeSec: Int = 0,
    val cameraTip: String? = null
)

data class PoiCandidate(
    val title: String,
    val address: String,
    val lat: Double,
    val lon: Double
)

/**
 * 高德原生 3D 导航引擎封装：
 * 1. 自动完成高德隐私合规初始化（避免白屏/崩溃）
 * 2. POI 实时搜索（PoiSearchV2）
 * 3. 驾车路径规划、实时语音播报（内置 TTS）、电子眼提示与路口引导
 */
class AMapNaviController(private val context: Context) {

    val hasApiKey: Boolean get() = BuildConfig.AMAP_API_KEY.isNotBlank()

    private var aMapNavi: AMapNavi? = null

    private val _guidance = MutableStateFlow(NaviGuidanceState())
    val guidance: StateFlow<NaviGuidanceState> = _guidance.asStateFlow()

    private val _poiResults = MutableStateFlow<List<PoiCandidate>>(emptyList())
    val poiResults: StateFlow<List<PoiCandidate>> = _poiResults.asStateFlow()

    fun initPrivacyAndEngine() {
        // 高德 SDK v8+ 必须在任何调用前同意隐私合规
        MapsInitializer.updatePrivacyShow(context, true, true)
        MapsInitializer.updatePrivacyAgree(context, true)
        AMapLocationClient.updatePrivacyShow(context, true, true)
        AMapLocationClient.updatePrivacyAgree(context, true)
        ServiceSettings.updatePrivacyShow(context, true, true)
        ServiceSettings.updatePrivacyAgree(context, true)

        if (!hasApiKey) return

        runCatching {
            aMapNavi = AMapNavi.getInstance(context.applicationContext)?.apply {
                setUseInnerVoice(true, true) // 开启高德内置实时语音播报
                addAMapNaviListener(naviListener)
            }
        }
    }

    fun searchPoi(keyword: String, centerLat: Double, centerLon: Double) {
        if (!hasApiKey || keyword.isBlank()) {
            // 无 Key 时返回模拟候选，便于室内直接测试 UI 流程
            _poiResults.value = listOf(
                PoiCandidate(keyword, "实时搜索（填入 AMAP_API_KEY 后切换真实高德 POI）", centerLat + 0.015, centerLon + 0.015),
                PoiCandidate("${keyword} · 中石化加油站", "距当前约 2.3 公里", centerLat + 0.01, centerLon - 0.01)
            )
            return
        }

        runCatching {
            val query = PoiSearchV2.Query(keyword, "", "")
            query.pageSize = 6
            query.pageNum = 1
            val search = PoiSearchV2(context, query)
            search.bound = PoiSearchV2.SearchBound(LatLonPoint(centerLat, centerLon), 20000)
            search.setOnPoiSearchListener(object : PoiSearchV2.OnPoiSearchListener {
                override fun onPoiSearched(result: PoiResultV2?, rCode: Int) {
                    if (rCode == AMapException.CODE_AMAP_SUCCESS && result != null) {
                        _poiResults.value = result.pois.map { poi ->
                            PoiCandidate(
                                title = poi.title.orEmpty(),
                                address = poi.snippet.orEmpty(),
                                lat = poi.latLonPoint.latitude,
                                lon = poi.latLonPoint.longitude
                            )
                        }
                    }
                }
                override fun onPoiItemSearched(item: com.amap.api.services.core.PoiItemV2?, rCode: Int) {}
            })
            search.searchPOIAsyn()
        }
    }

    fun startDriveRoute(
        startLat: Double,
        startLon: Double,
        endLat: Double,
        endLon: Double,
        destName: String
    ) {
        _guidance.value = NaviGuidanceState(
            isNavigating = true,
            destinationName = destName,
            nextRoadName = "正在规划最佳路线...",
            stepRetainDistanceM = 350,
            pathRetainDistanceM = 8400,
            pathRetainTimeSec = 960
        )

        if (!hasApiKey || aMapNavi == null) return

        runCatching {
            val startList = listOf(NaviLatLng(startLat, startLon))
            val endList = listOf(NaviLatLng(endLat, endLon))
            val strategy = aMapNavi?.strategyConvert(true, false, false, false, false) ?: 0
            aMapNavi?.calculateDriveRoute(startList, endList, emptyList(), strategy)
        }
    }

    fun stopNavigation() {
        runCatching { aMapNavi?.stopNavi() }
        _guidance.value = NaviGuidanceState()
    }

    fun release() {
        runCatching {
            aMapNavi?.removeAMapNaviListener(naviListener)
            AMapNavi.destroy()
        }
    }

    private val naviListener = object : AMapNaviListener {
        override fun onCalculateRouteSuccess(result: AMapCalcRouteResult?) {
            runCatching { aMapNavi?.startNavi(NaviType.GPS) }
        }

        override fun onNaviInfoUpdate(naviInfo: NaviInfo?) {
            naviInfo ?: return
            _guidance.value = _guidance.value.copy(
                isNavigating = true,
                nextRoadName = naviInfo.nextRoadName.orEmpty(),
                stepRetainDistanceM = naviInfo.curStepRetainDistance,
                pathRetainDistanceM = naviInfo.pathRetainDistance,
                pathRetainTimeSec = naviInfo.pathRetainTime
            )
        }

        override fun updateCameraInfo(infoArray: Array<out AMapNaviCameraInfo>?) {
            val cam = infoArray?.firstOrNull()
            val tip = if (cam != null && cam.cameraSpeed > 0) {
                "前方 ${cam.cameraDistance}m 测速限速 ${cam.cameraSpeed}"
            } else null
            _guidance.value = _guidance.value.copy(cameraTip = tip)
        }

        // 以下为 AMapNaviListener 接口空实现
        override fun onInitNaviFailure() {}
        override fun onInitNaviSuccess() {}
        override fun onStartNavi(type: Int) {}
        override fun onTrafficStatusUpdate() {}
        override fun onLocationChange(location: AMapNaviLocation?) {}
        override fun onGetNavigationText(type: Int, text: String?) {}
        override fun onGetNavigationText(text: String?) {}
        override fun onEndEmulatorNavi() {}
        override fun onArriveDestination() { stopNavigation() }
        override fun onCalculateRouteFailure(errorInfo: Int) {}
        override fun onReCalculateRouteForYaw() {}
        override fun onReCalculateRouteForTrafficJam() {}
        override fun onArrivedWayPoint(wayID: Int) {}
        override fun onGpsOpenStatus(enabled: Boolean) {}
        override fun updateIntervalCameraInfo(start: AMapNaviCameraInfo?, end: AMapNaviCameraInfo?, status: Int) {}
        override fun onServiceAreaUpdate(infoArray: Array<out AMapServiceAreaInfo>?) {}
        override fun showCross(cross: AMapNaviCross?) {}
        override fun hideCross() {}
        override fun showModeCross(modelCross: AMapModelCross?) {}
        override fun hideModeCross() {}
        override fun showLaneInfo(laneInfos: Array<out AMapLaneInfo>?, laneBackgroundInfo: ByteArray?, laneRecommendedInfo: ByteArray?) {}
        override fun showLaneInfo(laneInfo: AMapLaneInfo?) {}
        override fun hideLaneInfo() {}
        override fun onCalculateRouteSuccess(ids: IntArray?) {}
        override fun notifyParallelRoad(parallelRoadType: Int) {}
        override fun OnUpdateTrafficFacility(infos: Array<out AMapNaviTrafficFacilityInfo>?) {}
        override fun OnUpdateTrafficFacility(info: AMapNaviTrafficFacilityInfo?) {}
        override fun updateAimlessModeStatistics(stat: AimLessModeStat?) {}
        override fun updateAimlessModeCongestionInfo(info: AimLessModeCongestionInfo?) {}
        override fun onPlayRing(type: Int) {}
        override fun onCalculateRouteFailure(result: AMapCalcRouteResult?) {}
        override fun onNaviRouteNotify(notifyData: AMapNaviRouteNotifyData?) {}
        override fun onGpsSignalWeak(isWeak: Boolean) {}
    }
}

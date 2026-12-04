package com.golf7.teslahmi.render3d

import android.annotation.SuppressLint
import android.content.Context
import android.view.Choreographer
import android.view.TextureView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.filament.EntityManager
import com.google.android.filament.LightManager
import com.google.android.filament.Skybox
import com.google.android.filament.utils.Float3
import com.google.android.filament.utils.ModelViewer
import com.google.android.filament.utils.Utils
import java.nio.ByteBuffer

/**
 * 基于 Google Filament 的真 3D 高尔夫 7 PBR 渲染视口：
 * - 直接加载 assets/models/golf7.glb（已内置轻量低面数高尔夫7模型，可直接替换为高精度 .glb）
 * - P 档支持单指 360° 拖拽旋转与双指缩放
 * - 动态同步 5 款原厂车身漆色 PBR 材质
 * - 自动适配特斯拉日/夜间纯白与深炭黑背景色
 */
@SuppressLint("ClickableViewAccessibility")
@Composable
fun Golf7FilamentView(
    isDarkTheme: Boolean,
    isDriving: Boolean,
    carColor: Color,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val holder = remember { FilamentSceneHolder(context) }

    LaunchedEffect(isDarkTheme) {
        holder.updateBackdrop(isDarkTheme)
    }

    LaunchedEffect(carColor) {
        holder.updateCarBodyColor(carColor)
    }

    LaunchedEffect(isDriving) {
        holder.setDrivingCameraMode(isDriving)
    }

    DisposableEffect(Unit) {
        holder.startLoop()
        onDispose { holder.destroy() }
    }

    AndroidView(
        factory = { holder.createTextureView() },
        modifier = modifier
    )
}

private class FilamentSceneHolder(private val context: Context) {

    companion object {
        private var filamentInitialized = false
        fun ensureInit() {
            if (!filamentInitialized) {
                Utils.init()
                filamentInitialized = true
            }
        }
    }

    private var textureView: TextureView? = null
    private var modelViewer: ModelViewer? = null
    private var skybox: Skybox? = null
    private var isDrivingMode = false

    private val choreographer = Choreographer.getInstance()
    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            choreographer.postFrameCallback(this)
            modelViewer?.render(frameTimeNanos)
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    fun createTextureView(): TextureView {
        ensureInit()
        val tv = TextureView(context)
        textureView = tv

        val viewer = ModelViewer(tv)
        modelViewer = viewer

        // 支持 P 档 360° 手势旋转
        tv.setOnTouchListener { _, event ->
            if (!isDrivingMode) {
                viewer.onTouchEvent(event)
            }
            true
        }

        // 添加车展级三点照明（主光 + 轮廓补光）
        val engine = viewer.engine
        val lightEntity = EntityManager.get().create()
        LightManager.Builder(LightManager.Type.DIRECTIONAL)
            .color(1.0f, 0.98f, 0.96f)
            .intensity(95_000.0f)
            .direction(-0.4f, -1.0f, -0.5f)
            .castShadows(false)
            .build(engine, lightEntity)
        viewer.scene.addEntity(lightEntity)

        val rimLight = EntityManager.get().create()
        LightManager.Builder(LightManager.Type.DIRECTIONAL)
            .color(0.85f, 0.90f, 1.0f)
            .intensity(45_000.0f)
            .direction(0.6f, -0.5f, 0.7f)
            .build(engine, rimLight)
        viewer.scene.addEntity(rimLight)

        // 加载高尔夫 7 GLB 模型
        runCatching {
            val bytes = context.assets.open("models/golf7.glb").use { it.readBytes() }
            val buffer = ByteBuffer.allocateDirect(bytes.size).apply {
                put(bytes)
                rewind()
            }
            viewer.loadModelGlb(buffer)
            viewer.transformToUnitCube(Float3(0f, -0.05f, 0f))
        }

        updateBackdrop(isDark = false)
        return tv
    }

    fun updateBackdrop(isDark: Boolean) {
        val viewer = modelViewer ?: return
        val engine = viewer.engine
        skybox?.let { engine.destroySkybox(it) }
        val newSkybox = if (isDark) {
            Skybox.Builder().color(0.07f, 0.075f, 0.086f, 1.0f).build(engine)
        } else {
            Skybox.Builder().color(0.96f, 0.965f, 0.97f, 1.0f).build(engine)
        }
        skybox = newSkybox
        viewer.scene.skybox = newSkybox
    }

    fun updateCarBodyColor(color: Color) {
        val instance = modelViewer?.asset?.instance ?: return
        instance.materialInstances.forEach { mat ->
            if (mat.name == "CarBody") {
                runCatching {
                    mat.setParameter("baseColorFactor", color.red, color.green, color.blue, 1.0f)
                }
            }
        }
    }

    fun setDrivingCameraMode(driving: Boolean) {
        isDrivingMode = driving
        // 切换至行车模式时复位视角，保持 SR 俯视正前方观感
        if (driving) {
            modelViewer?.transformToUnitCube(Float3(0f, -0.18f, 0f))
        } else {
            modelViewer?.transformToUnitCube(Float3(0f, -0.05f, 0f))
        }
    }

    fun startLoop() {
        choreographer.postFrameCallback(frameCallback)
    }

    fun destroy() {
        choreographer.removeFrameCallback(frameCallback)
        modelViewer?.let { viewer ->
            skybox?.let { viewer.engine.destroySkybox(it) }
        }
        modelViewer = null
        textureView = null
    }
}

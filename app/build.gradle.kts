import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

fun propOrDefault(key: String, default: String = ""): String =
    localProps.getProperty(key, default).trim()

android {
    namespace = "com.golf7.teslahmi"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.golf7.teslahmi"
        minSdk = 26
        targetSdk = 34
        versionCode = 2
        versionName = "2.0.0-Phase2"

        val amapKey = propOrDefault("AMAP_API_KEY", "")
        val llmBaseUrl = propOrDefault("LLM_API_BASE_URL", "https://api.deepseek.com/v1")
        val llmApiKey = propOrDefault("LLM_API_KEY", "")
        val llmModel = propOrDefault("LLM_MODEL", "deepseek-chat")

        manifestPlaceholders["AMAP_API_KEY"] = amapKey
        buildConfigField("String", "AMAP_API_KEY", "\"$amapKey\"")
        buildConfigField("String", "LLM_API_BASE_URL", "\"$llmBaseUrl\"")
        buildConfigField("String", "LLM_API_KEY", "\"$llmApiKey\"")
        buildConfigField("String", "LLM_MODEL", "\"$llmModel\"")

        ndk {
            // 华为平板主流架构：ARM64 + ARMv7
            abiFilters += listOf("arm64-v8a", "armeabi-v7a")
        }

        vectorDrawables {
            useSupportLibrary = true
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.14"
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.06.00")
    implementation(composeBom)

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.3")
    implementation("androidx.activity:activity-compose:1.9.0")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")

    // 1. 高德原生 3D 地图 + 导航 + 定位 + 搜索一体化 SDK（避免类冲突）
    implementation("com.amap.api:navi-3dmap-location-search:latest.integration")

    // 2. Google Filament 实时 PBR 3D 渲染引擎（加载高尔夫 7 .glb 模型）
    implementation("com.google.android.filament:filament-android:1.57.1")
    implementation("com.google.android.filament:gltfio-android:1.57.1")
    implementation("com.google.android.filament:filament-utils-android:1.57.1")

    // 3. OkHttp（用于 AI 大模型 Function Calling 网络请求）
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    debugImplementation("androidx.compose.ui:ui-tooling")
}

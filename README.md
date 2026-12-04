# Golf 7 Tesla-Style HMI v2.0 (Phase 2 完整进阶版)

面向 **大众高尔夫 7 + 华为平板（HarmonyOS）** 的外置车机 App，严格复刻特斯拉 V11/V12 三区交互规范，**零 GMS 依赖**。本版本已完整集成 Phase 2 三大核心能力：

## 新增三大核心模块
1. **高德原生 3D 导航 SDK (`com.golf7.teslahmi.navi`)**
   - 集成 `com.amap.api:navi-3dmap-location-search` 一体化 SDK，自动处理隐私合规。
   - 支持原生 3D 建筑、实时路况、POI 搜索、驾车路径规划、实时路口引导卡片、电子眼测速提示与内置语音播报。
   - **平滑降级**：未填高德 Key 时自动回退 Web 矢量底图，开箱不白屏。
2. **Google Filament 真 3D 高尔夫 7 车模 (`com.golf7.teslahmi.render3d`)**
   - 集成 `filament-android` + `gltfio-android` PBR 实时渲染引擎。
   - 已在 `app/src/main/assets/models/golf7.glb` 内置一套可立即运行的极简高尔夫 7 两厢掀背 3D 模型（支持 P 档单指 360° 拖拽旋转、5 款原厂金属漆实时换色）。
   - **升级高精度模型**：只需将外部下载的高精度高尔夫 7 `.glb` 文件重命名为 `golf7.glb` 覆盖原路径即可自动生效。
3. **蓝牙 OBD-II (ELM327) + 大模型语音副驾 (`com.golf7.teslahmi.obd` & `com.golf7.teslahmi.ai`)**
   - **OBD-II**：支持高尔夫 7 MQB 平台蓝牙 ELM327（SPP 协议），实时读取真实车速、转速（RPM）、冷却液水温、剩余油量（%）、电瓶电压与基于 MAF 计算的瞬时百公里油耗（L/100km）。
   - **AI 语音副驾**：支持原生语音识别（ASR）+ 中文 TTS 播报 + OpenAI 兼容接口（DeepSeek / 通义千问等）**Function Calling**，一句话即可控制高德导航、切歌、切换日夜间主题或播报真实 OBD 车况；未填 Key 时自动启用本地离线指令引擎。

## 快速配置与编译 APK（华为平板直接安装）
1. 用 **Android Studio** 打开 `Golf7TeslaHMI_v2` 文件夹。
2. 打开根目录 `local.properties`（可参考 `local.properties.example`），按需追加以下配置：
   ```properties
   AMAP_API_KEY=你的高德Android_Key
   LLM_API_BASE_URL=https://api.deepseek.com/v1
   LLM_API_KEY=你的DeepSeek或通义千问API_Key
   LLM_MODEL=deepseek-chat
   ```
   > 提示：即便暂时不填 Key，也可以直接编译安装，所有界面、3D 车模、OBD 连接和离线语音指令均可立即运行。
3. 点击 **Build -> Build Bundle(s) / APK(s) -> Build APK(s)**（或在终端运行 `./gradlew assembleDebug`）。
4. 将 `app/build/outputs/apk/debug/app-debug.apk` 传至华为平板安装即可。

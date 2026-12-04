package com.golf7.teslahmi.ai

import com.golf7.teslahmi.BuildConfig
import com.golf7.teslahmi.obd.ObdTelemetry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

sealed class CopilotAction {
    data class NavigateTo(val destination: String, val reply: String) : CopilotAction()
    data class MediaControl(val command: String, val reply: String) : CopilotAction()
    data class SetTheme(val dark: Boolean, val reply: String) : CopilotAction()
    data class SpeakOnly(val reply: String) : CopilotAction()
}

/**
 * 大模型语音副驾客户端（支持 OpenAI / DeepSeek / 通义千问 Function Calling）
 * 未配置 API Key 时自动启用本地离线语义指令引擎，确保核心车控指令零延迟可用。
 */
class LlmCopilotClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    suspend fun processCommand(
        userText: String,
        telemetry: ObdTelemetry,
        currentSpeedKmh: Int
    ): CopilotAction = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.LLM_API_KEY
        if (apiKey.isBlank()) {
            return@withContext processOfflineFallback(userText, telemetry, currentSpeedKmh)
        }

        try {
            val baseUrl = BuildConfig.LLM_API_BASE_URL.trimEnd('/')
            val systemPrompt = """
                你是大众高尔夫7车载极简AI语音副驾。请用简短、自然、适合驾驶时听取的中文回复（不超过30字）。
                当前实时车况：车速 ${currentSpeedKmh}km/h，OBD连接=${telemetry.isConnected}，转速=${telemetry.rpm}RPM，剩余油量=${telemetry.fuelLevelPercent}%，水温=${telemetry.coolantTempC}°C，电瓶=${telemetry.batteryVoltage}V。
                如果用户想导航、控制音乐或切换日夜间模式，请直接调用对应工具。
            """.trimIndent()

            val tools = JSONArray().apply {
                put(toolDef("navigate_to", "规划并启动高德导航前往目的地", mapOf("destination" to "目的地名称")))
                put(toolDef("control_media", "控制车机音乐播放", mapOf("action" to "取值: play, pause, next, prev")))
                put(toolDef("set_theme", "切换车机日间或夜间主题", mapOf("mode" to "取值: day 或 night")))
            }

            val payload = JSONObject().apply {
                put("model", BuildConfig.LLM_MODEL)
                put("messages", JSONArray().apply {
                    put(JSONObject().put("role", "system").put("content", systemPrompt))
                    put(JSONObject().put("role", "user").put("content", userText))
                })
                put("tools", tools)
                put("tool_choice", "auto")
                put("temperature", 0.3)
            }

            val req = Request.Builder()
                .url("$baseUrl/chat/completions")
                .addHeader("Authorization", "Bearer $apiKey")
                .addHeader("Content-Type", "application/json")
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()

            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext processOfflineFallback(userText, telemetry, currentSpeedKmh)
                }
                val body = resp.body?.string().orEmpty()
                val json = JSONObject(body)
                val message = json.getJSONArray("choices").getJSONObject(0).getJSONObject("message")

                val toolCalls = message.optJSONArray("tool_calls")
                if (toolCalls != null && toolCalls.length() > 0) {
                    val fn = toolCalls.getJSONObject(0).getJSONObject("function")
                    val name = fn.getString("name")
                    val args = JSONObject(fn.optString("arguments", "{}"))
                    return@withContext when (name) {
                        "navigate_to" -> {
                            val dest = args.optString("destination", "附近加油站")
                            CopilotAction.NavigateTo(dest, "好的，正在为您规划前往${dest}的路线。")
                        }
                        "control_media" -> {
                            val act = args.optString("action", "next")
                            val reply = when (act) {
                                "next" -> "已为您切换下一首。"
                                "prev" -> "已为您切换上一首。"
                                "pause" -> "已暂停播放。"
                                else -> "继续为您播放音乐。"
                            }
                            CopilotAction.MediaControl(act, reply)
                        }
                        "set_theme" -> {
                            val dark = args.optString("mode") == "night"
                            CopilotAction.SetTheme(dark, if (dark) "已切换至夜间深色模式。" else "已切换至日间极简模式。")
                        }
                        else -> CopilotAction.SpeakOnly("指令已收到。")
                    }
                }

                val textReply = message.optString("content", "我在听，请讲。").trim()
                CopilotAction.SpeakOnly(textReply)
            }
        } catch (_: Exception) {
            processOfflineFallback(userText, telemetry, currentSpeedKmh)
        }
    }

    private fun toolDef(name: String, desc: String, params: Map<String, String>): JSONObject {
        val props = JSONObject()
        val required = JSONArray()
        params.forEach { (k, v) ->
            props.put(k, JSONObject().put("type", "string").put("description", v))
            required.put(k)
        }
        return JSONObject().put("type", "function").put(
            "function",
            JSONObject()
                .put("name", name)
                .put("description", desc)
                .put(
                    "parameters",
                    JSONObject()
                        .put("type", "object")
                        .put("properties", props)
                        .put("required", required)
                )
        )
    }

    private fun processOfflineFallback(
        input: String,
        telemetry: ObdTelemetry,
        speedKmh: Int
    ): CopilotAction {
        val text = input.trim()
        return when {
            text.contains("导航") || text.contains("去") -> {
                val dest = text
                    .replace("帮我", "")
                    .replace("导航到", "")
                    .replace("导航去", "")
                    .replace("导航", "")
                    .replace("我想去", "")
                    .replace("去", "")
                    .trim()
                    .ifBlank { "附近加油站" }
                CopilotAction.NavigateTo(dest, "好的，马上为您导航前往$dest。")
            }
            text.contains("下一首") || text.contains("切歌") ->
                CopilotAction.MediaControl("next", "已切换下一首。")
            text.contains("上一首") ->
                CopilotAction.MediaControl("prev", "已切换上一首。")
            text.contains("暂停") || text.contains("闭嘴") || text.contains("静音") ->
                CopilotAction.MediaControl("pause", "已暂停音乐。")
            text.contains("播放") || text.contains("听歌") ->
                CopilotAction.MediaControl("play", "已继续播放。")
            text.contains("夜间") || text.contains("深色") || text.contains("黑") ->
                CopilotAction.SetTheme(true, "已切换到夜间深色模式。")
            text.contains("日间") || text.contains("白天") || text.contains("浅色") ->
                CopilotAction.SetTheme(false, "已切换到日间模式。")
            text.contains("油") || text.contains("车况") || text.contains("水温") || text.contains("电瓶") -> {
                if (telemetry.isConnected) {
                    CopilotAction.SpeakOnly(
                        "当前油量 ${telemetry.fuelLevelPercent}%，水温 ${telemetry.coolantTempC}度，电瓶电压 ${String.format("%.1f", telemetry.batteryVoltage)}伏，一切正常。"
                    )
                } else {
                    CopilotAction.SpeakOnly("当前车速 ${speedKmh}公里每小时，尚未连接 OBD 模块，连接 ELM327 后可播报精准油量与水温。")
                }
            }
            else -> CopilotAction.SpeakOnly("收到“$text”。在 local.properties 填入 DeepSeek API Key 后即可解锁完整大模型对话。")
        }
    }
}

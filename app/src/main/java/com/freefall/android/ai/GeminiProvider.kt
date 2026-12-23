package com.freefall.android.ai

import com.freefall.android.data.model.AiProviderType
import com.freefall.android.data.model.AutomationPlan
import com.freefall.android.data.model.ProviderTestResult
import com.freefall.android.data.model.ScreenSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

class GeminiProvider(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()
) : AiProvider {

    override val type: AiProviderType = AiProviderType.GEMINI
    private val json = Json { ignoreUnknownKeys = true }
    private val mediaType = "application/json; charset=utf-8".toMediaType()

    override suspend fun planActions(
        userCommand: String,
        screenSnapshot: ScreenSnapshot?,
        config: AiRequestConfig
    ): AutomationPlan {
        val systemPrompt = PromptTemplates.buildPlanningSystemPrompt(config.language, config.mode)
        val userPrompt = PromptTemplates.buildPlanningUserPrompt(userCommand, screenSnapshot)
        val raw = generateContent(systemPrompt, userPrompt, config)
        return ActionPlanParser.parseOrFallback(raw, "Gemini (${config.model})", userCommand)
    }

    override suspend fun chat(
        userMessage: String,
        screenSnapshot: ScreenSnapshot?,
        config: AiRequestConfig
    ): String {
        val systemPrompt = PromptTemplates.buildChatSystemPrompt(config.language)
        val prompt = if (screenSnapshot != null) {
            "$userMessage\n\nKonteks skrin:\n${screenSnapshot.toCompactElementTable(25)}"
        } else {
            userMessage
        }
        return generateContent(systemPrompt, prompt, config)
    }

    override suspend fun testConnection(config: AiRequestConfig): ProviderTestResult = withContext(Dispatchers.IO) {
        if (config.apiKey.isBlank()) {
            return@withContext ProviderTestResult(type, false, 0, "API key Gemini belum dimasukkan.")
        }
        val start = System.currentTimeMillis()
        runCatching {
            val reply = generateContent(
                "Reply with OK only.",
                "Ping",
                config
            )
            val latency = System.currentTimeMillis() - start
            ProviderTestResult(type, true, latency, "Berjaya disambungkan ke Gemini (${config.model}): ${reply.take(40)}")
        }.getOrElse { e ->
            ProviderTestResult(type, false, System.currentTimeMillis() - start, "Gagal: ${e.message}")
        }
    }

    private suspend fun generateContent(
        systemPrompt: String,
        userPrompt: String,
        config: AiRequestConfig
    ): String = withContext(Dispatchers.IO) {
        require(config.apiKey.isNotBlank()) { "API key Gemini diperlukan." }
        val baseUrl = config.baseUrl.ifBlank { type.defaultBaseUrl }.trimEnd('/')
        val url = "$baseUrl/v1beta/models/${config.model}:generateContent?key=${config.apiKey}"

        val bodyJson = buildJsonObject {
            put("systemInstruction", buildJsonObject {
                put("parts", buildJsonArray {
                    add(buildJsonObject { put("text", systemPrompt) })
                })
            })
            put("contents", buildJsonArray {
                add(buildJsonObject {
                    put("role", "user")
                    put("parts", buildJsonArray {
                        add(buildJsonObject { put("text", userPrompt) })
                    })
                })
            })
        }.toString()

        val request = Request.Builder()
            .url(url)
            .post(bodyJson.toRequestBody(mediaType))
            .build()

        client.newCall(request).execute().use { response ->
            val respBody = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("HTTP ${response.code}: ${respBody.take(200)}")
            }
            val root = json.parseToJsonElement(respBody).jsonObject
            root["candidates"]?.jsonArray?.firstOrNull()
                ?.jsonObject?.get("content")?.jsonObject
                ?.get("parts")?.jsonArray?.firstOrNull()
                ?.jsonObject?.get("text")?.jsonPrimitive?.contentOrNull
                ?: throw IllegalStateException("Tiada teks respons daripada Gemini")
        }
    }
}

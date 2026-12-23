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

class ClaudeProvider(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()
) : AiProvider {

    override val type: AiProviderType = AiProviderType.CLAUDE
    private val json = Json { ignoreUnknownKeys = true }
    private val mediaType = "application/json; charset=utf-8".toMediaType()

    override suspend fun planActions(
        userCommand: String,
        screenSnapshot: ScreenSnapshot?,
        config: AiRequestConfig
    ): AutomationPlan {
        val systemPrompt = PromptTemplates.buildPlanningSystemPrompt(config.language, config.mode)
        val userPrompt = PromptTemplates.buildPlanningUserPrompt(userCommand, screenSnapshot)
        val raw = sendMessage(systemPrompt, userPrompt, config)
        return ActionPlanParser.parseOrFallback(raw, "Claude (${config.model})", userCommand)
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
        return sendMessage(systemPrompt, prompt, config)
    }

    override suspend fun testConnection(config: AiRequestConfig): ProviderTestResult = withContext(Dispatchers.IO) {
        if (config.apiKey.isBlank()) {
            return@withContext ProviderTestResult(type, false, 0, "API key Claude belum dimasukkan.")
        }
        val start = System.currentTimeMillis()
        runCatching {
            val reply = sendMessage("Reply OK.", "Ping", config)
            ProviderTestResult(type, true, System.currentTimeMillis() - start, "Berjaya disambungkan ke Claude: ${reply.take(40)}")
        }.getOrElse { e ->
            ProviderTestResult(type, false, System.currentTimeMillis() - start, "Gagal: ${e.message}")
        }
    }

    private suspend fun sendMessage(
        systemPrompt: String,
        userPrompt: String,
        config: AiRequestConfig
    ): String = withContext(Dispatchers.IO) {
        require(config.apiKey.isNotBlank()) { "API key Anthropic Claude diperlukan." }
        val baseUrl = config.baseUrl.ifBlank { type.defaultBaseUrl }.trimEnd('/')
        val bodyJson = buildJsonObject {
            put("model", config.model)
            put("max_tokens", 1024)
            put("system", systemPrompt)
            put("messages", buildJsonArray {
                add(buildJsonObject {
                    put("role", "user")
                    put("content", userPrompt)
                })
            })
        }.toString()

        val request = Request.Builder()
            .url("$baseUrl/messages")
            .header("x-api-key", config.apiKey)
            .header("anthropic-version", "2023-06-01")
            .post(bodyJson.toRequestBody(mediaType))
            .build()

        client.newCall(request).execute().use { response ->
            val respBody = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("HTTP ${response.code}: ${respBody.take(200)}")
            }
            val root = json.parseToJsonElement(respBody).jsonObject
            root["content"]?.jsonArray?.firstOrNull()
                ?.jsonObject?.get("text")?.jsonPrimitive?.contentOrNull
                ?: throw IllegalStateException("Tiada teks respons daripada Claude")
        }
    }
}

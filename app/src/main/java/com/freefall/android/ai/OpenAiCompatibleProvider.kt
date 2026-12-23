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

/**
 * Supports OpenAI, OpenRouter, and Ollama (via /v1/chat/completions or /api/chat).
 */
class OpenAiCompatibleProvider(
    override val type: AiProviderType,
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()
) : AiProvider {

    private val json = Json { ignoreUnknownKeys = true }
    private val mediaType = "application/json; charset=utf-8".toMediaType()

    override suspend fun planActions(
        userCommand: String,
        screenSnapshot: ScreenSnapshot?,
        config: AiRequestConfig
    ): AutomationPlan {
        val systemPrompt = PromptTemplates.buildPlanningSystemPrompt(config.language, config.mode)
        val userPrompt = PromptTemplates.buildPlanningUserPrompt(userCommand, screenSnapshot)
        val raw = sendChat(systemPrompt, userPrompt, config)
        return ActionPlanParser.parseOrFallback(raw, "${type.displayName} (${config.model})", userCommand)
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
        return sendChat(systemPrompt, prompt, config)
    }

    override suspend fun testConnection(config: AiRequestConfig): ProviderTestResult = withContext(Dispatchers.IO) {
        if (type.requiresApiKey && config.apiKey.isBlank()) {
            return@withContext ProviderTestResult(type, false, 0, "API key ${type.displayName} belum dimasukkan.")
        }
        val start = System.currentTimeMillis()
        runCatching {
            val reply = sendChat("Reply OK.", "Ping", config)
            ProviderTestResult(
                type,
                true,
                System.currentTimeMillis() - start,
                "Berjaya disambungkan (${config.model}): ${reply.take(40)}"
            )
        }.getOrElse { e ->
            ProviderTestResult(type, false, System.currentTimeMillis() - start, "Gagal: ${e.message}")
        }
    }

    private suspend fun sendChat(
        systemPrompt: String,
        userPrompt: String,
        config: AiRequestConfig
    ): String = withContext(Dispatchers.IO) {
        if (type.requiresApiKey) {
            require(config.apiKey.isNotBlank()) { "API key ${type.displayName} diperlukan." }
        }
        val baseUrl = config.baseUrl.ifBlank { type.defaultBaseUrl }.trimEnd('/')
        val isOllama = type == AiProviderType.OLLAMA
        val endpoint = if (isOllama) "$baseUrl/api/chat" else "$baseUrl/chat/completions"

        val bodyJson = buildJsonObject {
            put("model", config.model)
            if (isOllama) put("stream", false)
            put("messages", buildJsonArray {
                add(buildJsonObject {
                    put("role", "system")
                    put("content", systemPrompt)
                })
                add(buildJsonObject {
                    put("role", "user")
                    put("content", userPrompt)
                })
            })
        }.toString()

        val reqBuilder = Request.Builder()
            .url(endpoint)
            .post(bodyJson.toRequestBody(mediaType))

        if (config.apiKey.isNotBlank()) {
            reqBuilder.header("Authorization", "Bearer ${config.apiKey}")
        }
        if (type == AiProviderType.OPENROUTER) {
            reqBuilder.header("HTTP-Referer", "https://github.com/freefall-android-ai")
            reqBuilder.header("X-Title", "Freefall Android AI")
        }

        client.newCall(reqBuilder.build()).execute().use { response ->
            val respBody = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("HTTP ${response.code}: ${respBody.take(200)}")
            }
            val root = json.parseToJsonElement(respBody).jsonObject
            if (isOllama) {
                root["message"]?.jsonObject?.get("content")?.jsonPrimitive?.contentOrNull
                    ?: throw IllegalStateException("Tiada respons daripada Ollama")
            } else {
                root["choices"]?.jsonArray?.firstOrNull()
                    ?.jsonObject?.get("message")?.jsonObject
                    ?.get("content")?.jsonPrimitive?.contentOrNull
                    ?: throw IllegalStateException("Tiada respons daripada ${type.displayName}")
            }
        }
    }
}

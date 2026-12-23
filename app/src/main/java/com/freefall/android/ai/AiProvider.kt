package com.freefall.android.ai

import com.freefall.android.data.model.ActionStep
import com.freefall.android.data.model.ActionType
import com.freefall.android.data.model.AiProviderType
import com.freefall.android.data.model.AssistantLanguage
import com.freefall.android.data.model.AutomationPlan
import com.freefall.android.data.model.OperationMode
import com.freefall.android.data.model.ProviderTestResult
import com.freefall.android.data.model.ScreenSnapshot
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

data class AiRequestConfig(
    val provider: AiProviderType,
    val model: String,
    val apiKey: String,
    val baseUrl: String,
    val language: AssistantLanguage,
    val mode: OperationMode
)

interface AiProvider {
    val type: AiProviderType

    suspend fun planActions(
        userCommand: String,
        screenSnapshot: ScreenSnapshot?,
        config: AiRequestConfig
    ): AutomationPlan

    suspend fun chat(
        userMessage: String,
        screenSnapshot: ScreenSnapshot?,
        config: AiRequestConfig
    ): String

    suspend fun testConnection(config: AiRequestConfig): ProviderTestResult
}

object ActionPlanParser {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    fun parseOrFallback(
        rawText: String,
        providerLabel: String,
        fallbackCommand: String
    ): AutomationPlan {
        val cleaned = extractJsonObject(rawText)
        if (cleaned != null) {
            runCatching {
                val root = json.parseToJsonElement(cleaned).jsonObject
                val intent = root["intentSummary"]?.jsonPrimitive?.contentOrNull
                    ?: "Arahan: $fallbackCommand"
                val reply = root["assistantReply"]?.jsonPrimitive?.contentOrNull
                    ?: rawText.take(300)
                val confidence = root["confidence"]?.jsonPrimitive?.floatOrNull ?: 0.8f
                val stepsArr: JsonArray = root["steps"]?.jsonArray ?: JsonArray(emptyList())
                val steps = stepsArr.mapIndexedNotNull { idx, elem ->
                    parseStep(idx + 1, elem.jsonObject)
                }
                return AutomationPlan(
                    intentSummary = intent,
                    assistantReply = reply,
                    steps = steps,
                    providerUsed = providerLabel,
                    confidence = confidence
                )
            }
        }
        return AutomationPlan(
            intentSummary = "Respons perbualan AI",
            assistantReply = rawText.trim().ifBlank { "Maaf, saya tidak menerima jawapan daripada model AI." },
            steps = listOf(
                ActionStep(
                    stepIndex = 1,
                    type = ActionType.SPEAK_RESPONSE,
                    description = "Sampaikan jawapan kepada pengguna",
                    expectedOutcome = "Pengguna menerima jawapan AI"
                )
            ),
            providerUsed = providerLabel,
            confidence = 0.6f
        )
    }

    private fun parseStep(defaultIndex: Int, obj: JsonObject): ActionStep? {
        val rawType = obj["type"]?.jsonPrimitive?.contentOrNull?.uppercase() ?: return null
        val type = runCatching { ActionType.valueOf(rawType) }.getOrNull() ?: return null
        return ActionStep(
            stepIndex = obj["stepIndex"]?.jsonPrimitive?.intOrNull ?: defaultIndex,
            type = type,
            targetNodeId = obj["targetNodeId"]?.jsonPrimitive?.intOrNull,
            targetText = obj["targetText"]?.jsonPrimitive?.contentOrNull,
            packageName = obj["packageName"]?.jsonPrimitive?.contentOrNull,
            inputText = obj["inputText"]?.jsonPrimitive?.contentOrNull,
            x = obj["x"]?.jsonPrimitive?.intOrNull,
            y = obj["y"]?.jsonPrimitive?.intOrNull,
            description = obj["description"]?.jsonPrimitive?.contentOrNull ?: type.name,
            expectedOutcome = obj["expectedOutcome"]?.jsonPrimitive?.contentOrNull ?: ""
        )
    }

    internal fun extractJsonObject(text: String): String? {
        val trimmed = text.trim()
        val fenceRegex = Regex("```(?:json)?\\s*(\\{[\\s\\S]*?\\})\\s*```")
        fenceRegex.find(trimmed)?.groupValues?.getOrNull(1)?.let { return it }
        val start = trimmed.indexOf('{')
        val end = trimmed.lastIndexOf('}')
        if (start >= 0 && end > start) {
            return trimmed.substring(start, end + 1)
        }
        return null
    }
}

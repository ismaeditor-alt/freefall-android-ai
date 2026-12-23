package com.freefall.android.data.model

import kotlinx.serialization.Serializable

enum class OperationMode(
    val titleMs: String,
    val titleEn: String,
    val descriptionMs: String
) {
    GUIDE(
        titleMs = "Guide Mode",
        titleEn = "Guide Mode",
        descriptionMs = "AI memberikan panduan langkah demi langkah tanpa mengawal skrin."
    ),
    DRIVE(
        titleMs = "Drive Mode",
        titleEn = "Drive Mode",
        descriptionMs = "AI mengendalikan telefon dengan kebenaran pengguna & pengesahan skrin."
    ),
    BACKGROUND(
        titleMs = "Background Mode",
        titleEn = "Background Mode",
        descriptionMs = "AI menjalankan tugasan latar belakang yang dibenarkan Android."
    ),
    DRY_RUN(
        titleMs = "Dry Run Mode",
        titleEn = "Dry Run Mode",
        descriptionMs = "AI menunjukkan pelan tindakan tanpa melaksanakannya pada skrin."
    )
}

enum class AiProviderType(
    val displayName: String,
    val defaultModel: String,
    val isPaidApi: Boolean,
    val costTier: String,
    val requiresApiKey: Boolean,
    val defaultBaseUrl: String = ""
) {
    LOCAL_ON_DEVICE(
        displayName = "Local On-Device AI (Percuma)",
        defaultModel = "freefall-local-ms-en-v1",
        isPaidApi = false,
        costTier = "Percuma / Offline",
        requiresApiKey = false
    ),
    OLLAMA(
        displayName = "Ollama (Pelayan Tempatan/LAN)",
        defaultModel = "llama3.2:3b",
        isPaidApi = false,
        costTier = "Percuma / Self-Hosted",
        requiresApiKey = false,
        defaultBaseUrl = "http://192.168.1.100:11434"
    ),
    GEMINI(
        displayName = "Google Gemini",
        defaultModel = "gemini-2.5-flash",
        isPaidApi = false,
        costTier = "Free Tier / Kos Rendah",
        requiresApiKey = true,
        defaultBaseUrl = "https://generativelanguage.googleapis.com"
    ),
    OPENROUTER(
        displayName = "OpenRouter",
        defaultModel = "meta-llama/llama-3.3-70b-instruct:free",
        isPaidApi = false,
        costTier = "Model Percuma & Berbayar",
        requiresApiKey = true,
        defaultBaseUrl = "https://openrouter.ai/api/v1"
    ),
    OPENAI(
        displayName = "OpenAI",
        defaultModel = "gpt-4o-mini",
        isPaidApi = true,
        costTier = "Berbayar (Perlu Kelulusan)",
        requiresApiKey = true,
        defaultBaseUrl = "https://api.openai.com/v1"
    ),
    CLAUDE(
        displayName = "Anthropic Claude",
        defaultModel = "claude-3-5-haiku-latest",
        isPaidApi = true,
        costTier = "Berbayar (Perlu Kelulusan)",
        requiresApiKey = true,
        defaultBaseUrl = "https://api.anthropic.com/v1"
    )
}

enum class AppThemeMode(val label: String) {
    SYSTEM("Ikut Sistem"),
    DARK("Dark Mode"),
    LIGHT("Light Mode")
}

enum class AssistantLanguage(val bcp47: String, val label: String) {
    MALAY("ms-MY", "Bahasa Melayu"),
    ENGLISH("en-US", "English")
}

@Serializable
enum class ActionType {
    OPEN_APP,
    TAP_NODE,
    TAP_COORDINATES,
    SCROLL_DOWN,
    SCROLL_UP,
    TYPE_TEXT,
    READ_SCREEN,
    PRESS_BACK,
    PRESS_HOME,
    OPEN_URL,
    FIND_FILE,
    TAKE_SCREENSHOT,
    WAIT,
    SPEAK_RESPONSE,
    COMPLETE
}

enum class RiskLevel {
    SAFE,
    NEEDS_CONFIRMATION,
    BLOCKED
}

@Serializable
data class ActionStep(
    val stepIndex: Int,
    val type: ActionType,
    val targetNodeId: Int? = null,
    val targetText: String? = null,
    val packageName: String? = null,
    val inputText: String? = null,
    val x: Int? = null,
    val y: Int? = null,
    val description: String = "",
    val expectedOutcome: String = ""
)

@Serializable
data class AutomationPlan(
    val intentSummary: String,
    val assistantReply: String,
    val steps: List<ActionStep> = emptyList(),
    val providerUsed: String = "",
    val confidence: Float = 0.85f
)

data class SafetyDecision(
    val riskLevel: RiskLevel,
    val reason: String
)

@Serializable
data class ScreenNode(
    val id: Int,
    val text: String,
    val contentDescription: String,
    val className: String,
    val viewId: String,
    val boundsLeft: Int,
    val boundsTop: Int,
    val boundsRight: Int,
    val boundsBottom: Int,
    val clickable: Boolean,
    val scrollable: Boolean,
    val editable: Boolean,
    val isPasswordMasked: Boolean = false
) {
    val centerX: Int get() = (boundsLeft + boundsRight) / 2
    val centerY: Int get() = (boundsTop + boundsBottom) / 2
    val label: String
        get() = when {
            isPasswordMasked -> "[REDACTED_SENSITIVE_FIELD]"
            text.isNotBlank() -> text
            contentDescription.isNotBlank() -> contentDescription
            else -> className.substringAfterLast('.')
        }
}

@Serializable
data class ScreenSnapshot(
    val packageName: String,
    val windowTitle: String,
    val timestampMs: Long,
    val isProtectedApp: Boolean,
    val protectionReason: String? = null,
    val nodes: List<ScreenNode> = emptyList()
) {
    fun toCompactElementTable(maxNodes: Int = 60): String {
        if (isProtectedApp) {
            return "PROTECTED_SCREEN: $packageName (${protectionReason ?: "Sekatan keselamatan aktif"})"
        }
        val sb = StringBuilder()
        sb.appendLine("APP: $packageName | TITLE: $windowTitle | NODES: ${nodes.size}")
        nodes.take(maxNodes).forEach { node ->
            val flags = buildList {
                if (node.clickable) add("click")
                if (node.scrollable) add("scroll")
                if (node.editable) add("edit")
                if (node.isPasswordMasked) add("MASKED")
            }.joinToString(",")
            sb.appendLine("[#${node.id}] (${node.label.take(60)}) {$flags} @(${node.centerX},${node.centerY})")
        }
        return sb.toString()
    }
}

data class PendingConfirmation(
    val id: String,
    val command: String,
    val step: ActionStep,
    val reason: String
)

enum class AiRuntimeState(val labelMs: String) {
    IDLE("Sedia"),
    LISTENING("Mendengar..."),
    OBSERVING_SCREEN("AI Sedang Melihat Skrin"),
    PLANNING("Merancang Tindakan..."),
    CONTROLLING_SCREEN("AI Sedang Mengawal Skrin"),
    WAITING_CONFIRMATION("Menunggu Pengesahan Anda"),
    SPEAKING("Menjawab..."),
    STOPPED("Dihentikan (Emergency Stop)")
}

data class VoiceUiState(
    val isListening: Boolean = false,
    val wakeWordActive: Boolean = false,
    val continuousConversation: Boolean = false,
    val partialTranscript: String = "",
    val lastTranscript: String = "",
    val amplitudeDb: Float = 0f,
    val errorMessage: String? = null
)

data class ProviderTestResult(
    val provider: AiProviderType,
    val success: Boolean,
    val latencyMs: Long,
    val message: String
)

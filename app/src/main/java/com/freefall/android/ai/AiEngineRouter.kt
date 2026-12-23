package com.freefall.android.ai

import com.freefall.android.data.model.AiProviderType
import com.freefall.android.data.model.AutomationPlan
import com.freefall.android.data.model.ProviderTestResult
import com.freefall.android.data.model.ScreenSnapshot
import com.freefall.android.data.prefs.AppSettings
import com.freefall.android.data.security.KeystoreManager

/**
 * Modular router across all 6 AI providers.
 * Enforces the paid-API approval policy: paid providers (OpenAI / Claude) are blocked
 * unless the user explicitly enables `allowPaidApis` in AI Model Settings.
 */
class AiEngineRouter(
    private val keystoreManager: KeystoreManager
) {
    private val providers: Map<AiProviderType, AiProvider> = mapOf(
        AiProviderType.LOCAL_ON_DEVICE to LocalOnDeviceProvider(),
        AiProviderType.OLLAMA to OpenAiCompatibleProvider(AiProviderType.OLLAMA),
        AiProviderType.GEMINI to GeminiProvider(),
        AiProviderType.OPENROUTER to OpenAiCompatibleProvider(AiProviderType.OPENROUTER),
        AiProviderType.OPENAI to OpenAiCompatibleProvider(AiProviderType.OPENAI),
        AiProviderType.CLAUDE to ClaudeProvider()
    )

    private fun buildConfig(settings: AppSettings, providerType: AiProviderType): AiRequestConfig {
        val baseUrl = if (providerType == AiProviderType.OLLAMA) {
            settings.ollamaBaseUrl
        } else {
            providerType.defaultBaseUrl
        }
        return AiRequestConfig(
            provider = providerType,
            model = settings.selectedModels[providerType] ?: providerType.defaultModel,
            apiKey = keystoreManager.getApiKey(providerType),
            baseUrl = baseUrl,
            language = settings.language,
            mode = settings.operationMode
        )
    }

    private fun resolveSafeProvider(settings: AppSettings): Pair<AiProvider, AiRequestConfig> {
        val requested = settings.activeProvider
        if (requested.isPaidApi && !settings.allowPaidApis) {
            val local = providers.getValue(AiProviderType.LOCAL_ON_DEVICE)
            return local to buildConfig(settings, AiProviderType.LOCAL_ON_DEVICE)
        }
        if (requested.requiresApiKey && keystoreManager.getApiKey(requested).isBlank()) {
            val local = providers.getValue(AiProviderType.LOCAL_ON_DEVICE)
            return local to buildConfig(settings, AiProviderType.LOCAL_ON_DEVICE)
        }
        return providers.getValue(requested) to buildConfig(settings, requested)
    }

    suspend fun planActions(
        userCommand: String,
        screenSnapshot: ScreenSnapshot?,
        settings: AppSettings
    ): AutomationPlan {
        val (provider, config) = resolveSafeProvider(settings)
        return runCatching {
            provider.planActions(userCommand, screenSnapshot, config)
        }.getOrElse { error ->
            val fallback = providers.getValue(AiProviderType.LOCAL_ON_DEVICE)
            val plan = fallback.planActions(
                userCommand,
                screenSnapshot,
                buildConfig(settings, AiProviderType.LOCAL_ON_DEVICE)
            )
            plan.copy(
                assistantReply = "Fallback ke Local AI (${error.message?.take(60)}). ${plan.assistantReply}"
            )
        }
    }

    suspend fun chat(
        userMessage: String,
        screenSnapshot: ScreenSnapshot?,
        settings: AppSettings
    ): Pair<String, String> {
        val (provider, config) = resolveSafeProvider(settings)
        return runCatching {
            val reply = provider.chat(userMessage, screenSnapshot, config)
            reply to "${provider.type.displayName} (${config.model})"
        }.getOrElse { error ->
            val local = providers.getValue(AiProviderType.LOCAL_ON_DEVICE)
            val reply = local.chat(userMessage, screenSnapshot, buildConfig(settings, AiProviderType.LOCAL_ON_DEVICE))
            "Sambungan ${provider.type.displayName} gagal (${error.message?.take(80)}).\n\n$reply" to "Local Fallback"
        }
    }

    suspend fun testConnection(
        providerType: AiProviderType,
        settings: AppSettings
    ): ProviderTestResult {
        if (providerType.isPaidApi && !settings.allowPaidApis) {
            return ProviderTestResult(
                provider = providerType,
                success = false,
                latencyMs = 0,
                message = "Disekat: Aktifkan 'Benarkan API Berbayar' terlebih dahulu untuk menguji ${providerType.displayName}."
            )
        }
        val provider = providers.getValue(providerType)
        return provider.testConnection(buildConfig(settings, providerType))
    }
}

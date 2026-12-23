package com.freefall.android.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.freefall.android.data.model.AiProviderType
import com.freefall.android.data.model.AppThemeMode
import com.freefall.android.data.model.AssistantLanguage
import com.freefall.android.data.model.OperationMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "freefall_settings")

data class AppSettings(
    val operationMode: OperationMode = OperationMode.DRY_RUN,
    val activeProvider: AiProviderType = AiProviderType.LOCAL_ON_DEVICE,
    val selectedModels: Map<AiProviderType, String> = AiProviderType.entries.associateWith { it.defaultModel },
    val ollamaBaseUrl: String = AiProviderType.OLLAMA.defaultBaseUrl,
    val allowPaidApis: Boolean = false,
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val language: AssistantLanguage = AssistantLanguage.MALAY,
    val wakeWordEnabled: Boolean = false,
    val continuousConversation: Boolean = false,
    val speakResponses: Boolean = true,
    val showFloatingAssistant: Boolean = false,
    val blockBankingApps: Boolean = true,
    val maskPasswordsAndOtp: Boolean = true,
    val confirmSensitiveActions: Boolean = true,
    val samsungOneUiLayout: Boolean = true
) {
    fun activeModelName(): String = selectedModels[activeProvider] ?: activeProvider.defaultModel
}

class PreferencesRepository(private val context: Context) {

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        val mode = prefs[KEY_MODE]?.let { runCatching { OperationMode.valueOf(it) }.getOrNull() }
            ?: OperationMode.DRY_RUN
        val provider = prefs[KEY_PROVIDER]?.let { runCatching { AiProviderType.valueOf(it) }.getOrNull() }
            ?: AiProviderType.LOCAL_ON_DEVICE
        val theme = prefs[KEY_THEME]?.let { runCatching { AppThemeMode.valueOf(it) }.getOrNull() }
            ?: AppThemeMode.DARK
        val lang = prefs[KEY_LANGUAGE]?.let { runCatching { AssistantLanguage.valueOf(it) }.getOrNull() }
            ?: AssistantLanguage.MALAY

        val models = AiProviderType.entries.associateWith { type ->
            prefs[stringPreferencesKey("model_${type.name}")] ?: type.defaultModel
        }

        AppSettings(
            operationMode = mode,
            activeProvider = provider,
            selectedModels = models,
            ollamaBaseUrl = prefs[KEY_OLLAMA_URL] ?: AiProviderType.OLLAMA.defaultBaseUrl,
            allowPaidApis = prefs[KEY_ALLOW_PAID_APIS] ?: false,
            themeMode = theme,
            language = lang,
            wakeWordEnabled = prefs[KEY_WAKE_WORD] ?: false,
            continuousConversation = prefs[KEY_CONTINUOUS_CONV] ?: false,
            speakResponses = prefs[KEY_SPEAK_RESPONSES] ?: true,
            showFloatingAssistant = prefs[KEY_FLOATING_ASSISTANT] ?: false,
            blockBankingApps = prefs[KEY_BLOCK_BANKING] ?: true,
            maskPasswordsAndOtp = prefs[KEY_MASK_PASSWORDS] ?: true,
            confirmSensitiveActions = prefs[KEY_CONFIRM_SENSITIVE] ?: true,
            samsungOneUiLayout = prefs[KEY_SAMSUNG_ONE_UI] ?: true
        )
    }

    suspend fun setOperationMode(mode: OperationMode) {
        context.dataStore.edit { it[KEY_MODE] = mode.name }
    }

    suspend fun setActiveProvider(provider: AiProviderType) {
        context.dataStore.edit { it[KEY_PROVIDER] = provider.name }
    }

    suspend fun setModelForProvider(provider: AiProviderType, model: String) {
        context.dataStore.edit { it[stringPreferencesKey("model_${provider.name}")] = model.trim() }
    }

    suspend fun setOllamaBaseUrl(url: String) {
        context.dataStore.edit { it[KEY_OLLAMA_URL] = url.trim().trimEnd('/') }
    }

    suspend fun setAllowPaidApis(allowed: Boolean) {
        context.dataStore.edit { it[KEY_ALLOW_PAID_APIS] = allowed }
    }

    suspend fun setThemeMode(theme: AppThemeMode) {
        context.dataStore.edit { it[KEY_THEME] = theme.name }
    }

    suspend fun setLanguage(language: AssistantLanguage) {
        context.dataStore.edit { it[KEY_LANGUAGE] = language.name }
    }

    suspend fun setWakeWordEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_WAKE_WORD] = enabled }
    }

    suspend fun setContinuousConversation(enabled: Boolean) {
        context.dataStore.edit { it[KEY_CONTINUOUS_CONV] = enabled }
    }

    suspend fun setSpeakResponses(enabled: Boolean) {
        context.dataStore.edit { it[KEY_SPEAK_RESPONSES] = enabled }
    }

    suspend fun setShowFloatingAssistant(enabled: Boolean) {
        context.dataStore.edit { it[KEY_FLOATING_ASSISTANT] = enabled }
    }

    suspend fun setBlockBankingApps(enabled: Boolean) {
        context.dataStore.edit { it[KEY_BLOCK_BANKING] = enabled }
    }

    suspend fun setMaskPasswordsAndOtp(enabled: Boolean) {
        context.dataStore.edit { it[KEY_MASK_PASSWORDS] = enabled }
    }

    suspend fun setConfirmSensitiveActions(enabled: Boolean) {
        context.dataStore.edit { it[KEY_CONFIRM_SENSITIVE] = enabled }
    }

    suspend fun setSamsungOneUiLayout(enabled: Boolean) {
        context.dataStore.edit { it[KEY_SAMSUNG_ONE_UI] = enabled }
    }

    companion object {
        private val KEY_MODE = stringPreferencesKey("operation_mode")
        private val KEY_PROVIDER = stringPreferencesKey("active_provider")
        private val KEY_OLLAMA_URL = stringPreferencesKey("ollama_base_url")
        private val KEY_ALLOW_PAID_APIS = booleanPreferencesKey("allow_paid_apis")
        private val KEY_THEME = stringPreferencesKey("theme_mode")
        private val KEY_LANGUAGE = stringPreferencesKey("assistant_language")
        private val KEY_WAKE_WORD = booleanPreferencesKey("wake_word_enabled")
        private val KEY_CONTINUOUS_CONV = booleanPreferencesKey("continuous_conversation")
        private val KEY_SPEAK_RESPONSES = booleanPreferencesKey("speak_responses")
        private val KEY_FLOATING_ASSISTANT = booleanPreferencesKey("show_floating_assistant")
        private val KEY_BLOCK_BANKING = booleanPreferencesKey("block_banking_apps")
        private val KEY_MASK_PASSWORDS = booleanPreferencesKey("mask_passwords_otp")
        private val KEY_CONFIRM_SENSITIVE = booleanPreferencesKey("confirm_sensitive_actions")
        private val KEY_SAMSUNG_ONE_UI = booleanPreferencesKey("samsung_one_ui_layout")
    }
}

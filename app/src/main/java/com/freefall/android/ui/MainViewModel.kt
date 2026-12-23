package com.freefall.android.ui

import android.app.Application
import android.content.Intent
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.freefall.android.FreefallApp
import com.freefall.android.automation.AutomationRunResult
import com.freefall.android.automation.FreefallAccessibilityService
import com.freefall.android.automation.ScreenCaptureService
import com.freefall.android.data.db.AutomationRoutineEntity
import com.freefall.android.data.db.ChatMessageEntity
import com.freefall.android.data.db.TaskEntity
import com.freefall.android.data.model.AiProviderType
import com.freefall.android.data.model.AiRuntimeState
import com.freefall.android.data.model.AppThemeMode
import com.freefall.android.data.model.AssistantLanguage
import com.freefall.android.data.model.AutomationPlan
import com.freefall.android.data.model.OperationMode
import com.freefall.android.data.model.PendingConfirmation
import com.freefall.android.data.model.ProviderTestResult
import com.freefall.android.data.model.ScreenSnapshot
import com.freefall.android.data.model.VoiceUiState
import com.freefall.android.data.prefs.AppSettings
import com.freefall.android.util.PermissionHelper
import com.freefall.android.util.PermissionStatusSnapshot
import com.freefall.android.util.UpdateCheckResult
import com.freefall.android.util.UpdateChecker
import com.freefall.android.voice.FloatingJarvisService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as FreefallApp
    private val prefs = app.preferencesRepository
    private val db = app.database

    val settings: StateFlow<AppSettings> = prefs.settingsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        AppSettings()
    )

    val runtimeState: StateFlow<AiRuntimeState> = app.automationEngine.runtimeState
    val lastPlan: StateFlow<AutomationPlan?> = app.automationEngine.lastPlan
    val pendingConfirmation: StateFlow<PendingConfirmation?> = app.automationEngine.pendingConfirmation
    val voiceState: StateFlow<VoiceUiState> = app.voiceEngine.voiceState
    val accessibilityConnected: StateFlow<Boolean> = FreefallAccessibilityService.isConnected
    val latestScreenSnapshot: StateFlow<ScreenSnapshot?> = FreefallAccessibilityService.latestSnapshot
    val floatingServiceRunning: StateFlow<Boolean> = FloatingJarvisService.isRunning
    val lastScreenshotPath: StateFlow<String?> = ScreenCaptureService.lastScreenshotPath
    val lastCaptureStatus: StateFlow<String> = ScreenCaptureService.lastCaptureStatus

    val recentTasks: StateFlow<List<TaskEntity>> = db.taskDao().observeRecentTasks().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val chatMessages: StateFlow<List<ChatMessageEntity>> = db.chatDao().observeMessages().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val routines: StateFlow<List<AutomationRoutineEntity>> = db.routineDao().observeRoutines().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    private val _lastRunResult = MutableStateFlow<AutomationRunResult?>(null)
    val lastRunResult: StateFlow<AutomationRunResult?> = _lastRunResult.asStateFlow()

    private val _providerTestResults = MutableStateFlow<Map<AiProviderType, ProviderTestResult>>(emptyMap())
    val providerTestResults: StateFlow<Map<AiProviderType, ProviderTestResult>> = _providerTestResults.asStateFlow()

    private val _testingProvider = MutableStateFlow<AiProviderType?>(null)
    val testingProvider: StateFlow<AiProviderType?> = _testingProvider.asStateFlow()

    private val _permissionSnapshot = MutableStateFlow(PermissionHelper.inspect(application))
    val permissionSnapshot: StateFlow<PermissionStatusSnapshot> = _permissionSnapshot.asStateFlow()

    private val _updateResult = MutableStateFlow<UpdateCheckResult?>(null)
    val updateResult: StateFlow<UpdateCheckResult?> = _updateResult.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    fun refreshPermissions() {
        _permissionSnapshot.value = PermissionHelper.inspect(app)
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun triggerEmergencyStop() {
        app.triggerEmergencyStop()
        _statusBanner.value = "EMERGENCY STOP: Semua tindakan AI, suara, dan kawalan skrin telah dihentikan."
    }

    fun respondConfirmation(approved: Boolean) {
        app.automationEngine.respondToConfirmation(approved)
    }

    fun runAutomationCommand(command: String) {
        if (command.isBlank()) return
        viewModelScope.launch {
            val current = settings.value
            val result = app.automationEngine.runCommand(command.trim(), current)
            _lastRunResult.value = result
        }
    }

    fun sendChatMessage(message: String) {
        if (message.isBlank()) return
        viewModelScope.launch {
            val current = settings.value
            db.chatDao().insertMessage(
                ChatMessageEntity(role = "USER", content = message.trim(), mode = current.operationMode.name)
            )
            val snapshot = FreefallAccessibilityService.latestSnapshot.value
            val (reply, providerLabel) = app.aiRouter.chat(message.trim(), snapshot, current)
            db.chatDao().insertMessage(
                ChatMessageEntity(
                    role = "ASSISTANT",
                    content = reply,
                    providerUsed = providerLabel,
                    mode = current.operationMode.name
                )
            )
            if (current.speakResponses) {
                app.voiceEngine.speak(reply)
            }
        }
    }

    fun startVoiceListening() {
        val current = settings.value
        app.voiceEngine.setLanguage(current.language)
        app.voiceEngine.setModes(current.wakeWordEnabled, current.continuousConversation)
        app.voiceEngine.startListening(current.language)
    }

    fun stopVoiceListening() {
        app.voiceEngine.stopListening()
    }

    fun refreshScreenSnapshot() {
        val current = settings.value
        val snap = FreefallAccessibilityService.instance?.refreshSnapshot(
            blockBankingEnabled = current.blockBankingApps,
            maskPasswordsEnabled = current.maskPasswordsAndOtp
        )
        if (snap == null) {
            _statusBanner.value = "Accessibility Service belum aktif. Aktifkan di Permission Center untuk membaca skrin."
        }
    }

    fun setOperationMode(mode: OperationMode) = viewModelScope.launch {
        prefs.setOperationMode(mode)
    }

    fun setActiveProvider(provider: AiProviderType) = viewModelScope.launch {
        prefs.setActiveProvider(provider)
    }

    fun setModelForProvider(provider: AiProviderType, model: String) = viewModelScope.launch {
        prefs.setModelForProvider(provider, model)
    }

    fun saveApiKey(provider: AiProviderType, key: String) {
        app.keystoreManager.saveApiKey(provider, key)
        _statusBanner.value = "API key ${provider.displayName} disimpan selamat dalam Android Keystore."
    }

    fun getMaskedApiKey(provider: AiProviderType): String = app.keystoreManager.getMaskedKey(provider)

    fun setOllamaBaseUrl(url: String) = viewModelScope.launch {
        prefs.setOllamaBaseUrl(url)
    }

    fun setAllowPaidApis(allowed: Boolean) = viewModelScope.launch {
        prefs.setAllowPaidApis(allowed)
    }

    fun testProviderConnection(provider: AiProviderType) {
        viewModelScope.launch {
            _testingProvider.value = provider
            val result = app.aiRouter.testConnection(provider, settings.value)
            _providerTestResults.value = _providerTestResults.value + (provider to result)
            _testingProvider.value = null
        }
    }

    fun setThemeMode(theme: AppThemeMode) = viewModelScope.launch {
        prefs.setThemeMode(theme)
    }

    fun setLanguage(lang: AssistantLanguage) = viewModelScope.launch {
        prefs.setLanguage(lang)
        app.voiceEngine.setLanguage(lang)
    }

    fun setWakeWordEnabled(enabled: Boolean) = viewModelScope.launch {
        prefs.setWakeWordEnabled(enabled)
        app.voiceEngine.setModes(enabled, settings.value.continuousConversation)
    }

    fun setContinuousConversation(enabled: Boolean) = viewModelScope.launch {
        prefs.setContinuousConversation(enabled)
        app.voiceEngine.setModes(settings.value.wakeWordEnabled, enabled)
    }

    fun setSpeakResponses(enabled: Boolean) = viewModelScope.launch {
        prefs.setSpeakResponses(enabled)
    }

    fun setBlockBankingApps(enabled: Boolean) = viewModelScope.launch {
        prefs.setBlockBankingApps(enabled)
        FreefallAccessibilityService.blockBankingFlag = enabled
    }

    fun setMaskPasswordsAndOtp(enabled: Boolean) = viewModelScope.launch {
        prefs.setMaskPasswordsAndOtp(enabled)
        FreefallAccessibilityService.maskPasswordsFlag = enabled
    }

    fun setConfirmSensitiveActions(enabled: Boolean) = viewModelScope.launch {
        prefs.setConfirmSensitiveActions(enabled)
    }

    fun setSamsungOneUiLayout(enabled: Boolean) = viewModelScope.launch {
        prefs.setSamsungOneUiLayout(enabled)
    }

    fun toggleFloatingAssistant(enable: Boolean) {
        viewModelScope.launch {
            prefs.setShowFloatingAssistant(enable)
        }
        val intent = Intent(app, FloatingJarvisService::class.java)
        if (enable) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                app.startForegroundService(intent)
            } else {
                app.startService(intent)
            }
        } else {
            app.stopService(intent)
        }
    }

    fun addRoutine(title: String, prompt: String, mode: OperationMode) = viewModelScope.launch {
        if (title.isBlank() || prompt.isBlank()) return@launch
        db.routineDao().upsertRoutine(
            AutomationRoutineEntity(
                title = title.trim(),
                voiceTrigger = prompt.trim(),
                commandPrompt = prompt.trim(),
                preferredMode = mode.name
            )
        )
    }

    fun deleteRoutine(id: Long) = viewModelScope.launch {
        db.routineDao().deleteRoutine(id)
    }

    fun clearAllHistory() = viewModelScope.launch {
        db.taskDao().clearAllSteps()
        db.taskDao().clearAllTasks()
        db.chatDao().clearAll()
        _statusBanner.value = "Semua sejarah tugasan dan perbualan telah dipadam."
    }

    fun clearAllApiKeys() {
        app.keystoreManager.clearAllKeys()
        _statusBanner.value = "Semua API key dalam Android Keystore telah dipadam."
    }

    fun checkUpdates() = viewModelScope.launch {
        _updateResult.value = UpdateChecker.checkLatestRelease()
    }
}

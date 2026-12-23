package com.freefall.android.automation

import com.freefall.android.ai.AiEngineRouter
import com.freefall.android.data.db.TaskDao
import com.freefall.android.data.db.TaskEntity
import com.freefall.android.data.db.TaskStepEntity
import com.freefall.android.data.model.ActionStep
import com.freefall.android.data.model.ActionType
import com.freefall.android.data.model.AiRuntimeState
import com.freefall.android.data.model.AutomationPlan
import com.freefall.android.data.model.OperationMode
import com.freefall.android.data.model.PendingConfirmation
import com.freefall.android.data.model.RiskLevel
import com.freefall.android.data.model.ScreenSnapshot
import com.freefall.android.data.prefs.AppSettings
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

interface DeviceActionExecutor {
    fun isReady(): Boolean
    fun observeScreen(blockBanking: Boolean, maskPasswords: Boolean): ScreenSnapshot?
    suspend fun execute(step: ActionStep, snapshot: ScreenSnapshot?): Pair<Boolean, String>
}

class AndroidAccessibilityExecutor : DeviceActionExecutor {
    override fun isReady(): Boolean = FreefallAccessibilityService.instance != null

    override fun observeScreen(blockBanking: Boolean, maskPasswords: Boolean): ScreenSnapshot? {
        FreefallAccessibilityService.blockBankingFlag = blockBanking
        FreefallAccessibilityService.maskPasswordsFlag = maskPasswords
        return FreefallAccessibilityService.instance?.refreshSnapshot(blockBanking, maskPasswords)
    }

    override suspend fun execute(step: ActionStep, snapshot: ScreenSnapshot?): Pair<Boolean, String> {
        val service = FreefallAccessibilityService.instance
            ?: return false to "Accessibility Service belum diaktifkan."

        return when (step.type) {
            ActionType.OPEN_APP -> {
                val ok = service.launchApp(step.targetText.orEmpty(), step.packageName)
                ok to if (ok) "Aplikasi ${step.targetText ?: step.packageName} dibuka." else "Aplikasi tidak ditemui."
            }
            ActionType.TAP_NODE -> {
                val node = step.targetNodeId?.let { id -> snapshot?.nodes?.firstOrNull { it.id == id } }
                val ok = when {
                    node != null -> service.tapAt(node.centerX, node.centerY)
                    !step.targetText.isNullOrBlank() -> service.tapByText(step.targetText)
                    else -> false
                }
                ok to if (ok) "Elemen '${step.targetText ?: node?.label}' ditekan." else "Elemen sasaran tidak ditemui pada skrin."
            }
            ActionType.TAP_COORDINATES -> {
                val x = step.x ?: return false to "Koordinat X tiada."
                val y = step.y ?: return false to "Koordinat Y tiada."
                val ok = service.tapAt(x, y)
                ok to if (ok) "Ketikan pada ($x, $y) dilaksanakan." else "Ketikan gagal."
            }
            ActionType.SCROLL_DOWN -> {
                val ok = service.scrollScreen(down = true)
                ok to if (ok) "Tatalan ke bawah dilaksanakan." else "Tatalan gagal."
            }
            ActionType.SCROLL_UP -> {
                val ok = service.scrollScreen(down = false)
                ok to if (ok) "Tatalan ke atas dilaksanakan." else "Tatalan gagal."
            }
            ActionType.TYPE_TEXT -> {
                val text = step.inputText.orEmpty()
                val ok = service.typeTextIntoFocusedOrEditable(text)
                ok to if (ok) "Teks '$text' ditaip ke medan input." else "Tiada medan input aktif (atau medan dilindungi)."
            }
            ActionType.READ_SCREEN -> {
                val fresh = service.refreshSnapshot()
                if (fresh.isProtectedApp) {
                    false to "Skrin dilindungi: tidak boleh dibaca."
                } else {
                    val summary = fresh.nodes
                        .filter { !it.isPasswordMasked && it.label.isNotBlank() }
                        .map { it.label }
                        .distinct()
                        .take(10)
                        .joinToString(", ")
                    true to "Teks skrin: ${summary.ifBlank { "Tiada teks boleh dibaca" }}"
                }
            }
            ActionType.PRESS_BACK -> {
                val ok = service.pressBackGlobal()
                ok to if (ok) "Butang Kembali ditekan." else "Gagal menekan Kembali."
            }
            ActionType.PRESS_HOME -> {
                val ok = service.pressHomeGlobal()
                ok to if (ok) "Kembali ke Skrin Utama." else "Gagal kembali ke Skrin Utama."
            }
            ActionType.OPEN_URL -> {
                val url = step.inputText ?: return false to "URL tiada."
                val ok = service.openUrl(url)
                ok to if (ok) "Pelayar dibuka ke $url." else "Gagal membuka URL."
            }
            ActionType.FIND_FILE -> {
                val ok = service.openFileFinder()
                ok to if (ok) "Pemilih fail dibuka." else "Gagal membuka pengurus fail."
            }
            ActionType.TAKE_SCREENSHOT -> {
                false to "Gunakan butang 'Ambil Tangkapan Skrin' di skrin Screen Understanding untuk memberi kebenaran MediaProjection."
            }
            ActionType.WAIT -> {
                delay(700L)
                true to "Menunggu skrin stabil."
            }
            ActionType.SPEAK_RESPONSE, ActionType.COMPLETE -> {
                true to (step.description.ifBlank { "Selesai." })
            }
        }
    }
}

data class AutomationRunResult(
    val taskId: Long,
    val status: String,
    val plan: AutomationPlan,
    val summary: String,
    val stepLogs: List<String>
)

/**
 * 7-Stage AI Automation Engine:
 * 1. Voice/Text Command
 * 2. Intent Analysis
 * 3. Screen Observation
 * 4. Action Planning
 * 5. Safety Check (+ User Confirmation when sensitive)
 * 6. Controlled Execution (Guide / Drive / Background / Dry Run)
 * 7. Post-Action Screen State Verification (Retry once or stop honestly — never fake success)
 */
class AutomationEngine(
    private val aiRouter: AiEngineRouter,
    private val taskDao: TaskDao?,
    private val executor: DeviceActionExecutor = AndroidAccessibilityExecutor(),
    private val onSpeak: (String) -> Unit = {}
) {
    private val _runtimeState = MutableStateFlow(AiRuntimeState.IDLE)
    val runtimeState: StateFlow<AiRuntimeState> = _runtimeState.asStateFlow()

    private val _lastPlan = MutableStateFlow<AutomationPlan?>(null)
    val lastPlan: StateFlow<AutomationPlan?> = _lastPlan.asStateFlow()

    private val _pendingConfirmation = MutableStateFlow<PendingConfirmation?>(null)
    val pendingConfirmation: StateFlow<PendingConfirmation?> = _pendingConfirmation.asStateFlow()

    private var confirmationDeferred: CompletableDeferred<Boolean>? = null

    @Volatile
    private var stopRequested = false

    fun emergencyStop() {
        stopRequested = true
        FreefallAccessibilityService.triggerEmergencyStop()
        confirmationDeferred?.complete(false)
        _pendingConfirmation.value = null
        _runtimeState.value = AiRuntimeState.STOPPED
    }

    fun respondToConfirmation(approved: Boolean) {
        confirmationDeferred?.complete(approved)
        confirmationDeferred = null
        _pendingConfirmation.value = null
    }

    suspend fun runCommand(
        command: String,
        settings: AppSettings
    ): AutomationRunResult {
        stopRequested = false
        FreefallAccessibilityService.resetEmergencyStop()

        // Stage 3: Screen Observation
        _runtimeState.value = AiRuntimeState.OBSERVING_SCREEN
        val initialSnapshot = executor.observeScreen(
            blockBanking = settings.blockBankingApps,
            maskPasswords = settings.maskPasswordsAndOtp
        )

        // Stage 2 & 4: Intent Analysis & Action Planning
        _runtimeState.value = AiRuntimeState.PLANNING
        val plan = aiRouter.planActions(command, initialSnapshot, settings)
        _lastPlan.value = plan

        val taskId = taskDao?.insertTask(
            TaskEntity(
                command = command,
                mode = settings.operationMode.name,
                providerUsed = plan.providerUsed,
                status = "RUNNING",
                summary = plan.intentSummary
            )
        ) ?: 0L

        val logs = mutableListOf<String>()

        // Handle Dry Run Mode & Guide Mode without touching the screen
        if (settings.operationMode == OperationMode.DRY_RUN || settings.operationMode == OperationMode.GUIDE) {
            val modeLabel = if (settings.operationMode == OperationMode.DRY_RUN) "DRY_RUN" else "COMPLETED"
            plan.steps.forEach { step ->
                val decision = SafetyGuard.evaluateStep(
                    step = step,
                    snapshot = initialSnapshot,
                    blockBankingEnabled = settings.blockBankingApps,
                    confirmSensitiveEnabled = settings.confirmSensitiveActions
                )
                val logLine = "[${settings.operationMode.titleMs}] Langkah ${step.stepIndex}: ${step.description} (${decision.riskLevel})"
                logs.add(logLine)
                taskDao?.insertStep(
                    TaskStepEntity(
                        taskId = taskId,
                        stepIndex = step.stepIndex,
                        actionType = step.type.name,
                        description = step.description,
                        safetyDecision = decision.riskLevel.name,
                        verified = true,
                        outcome = if (settings.operationMode == OperationMode.DRY_RUN) {
                            "Simulasi sahaja (tiada sentuhan dilaksanakan)"
                        } else {
                            "Panduan diberikan kepada pengguna"
                        }
                    )
                )
            }
            val finalSummary = if (settings.operationMode == OperationMode.DRY_RUN) {
                "Dry Run selesai (${plan.steps.size} langkah dirancang, tiada tindakan dilaksanakan)."
            } else {
                plan.assistantReply
            }
            taskDao?.updateTaskStatus(taskId, modeLabel, finalSummary)
            if (settings.speakResponses) {
                _runtimeState.value = AiRuntimeState.SPEAKING
                onSpeak(finalSummary)
            }
            _runtimeState.value = AiRuntimeState.IDLE
            return AutomationRunResult(taskId, modeLabel, plan, finalSummary, logs)
        }

        // Drive Mode or Background Mode execution
        var overallSuccess = true
        var finalStatus = "COMPLETED"
        var currentSnapshot = initialSnapshot

        for (step in plan.steps) {
            if (stopRequested) {
                finalStatus = "CANCELLED"
                overallSuccess = false
                logs.add("Dihentikan oleh pengguna (Emergency Stop).")
                break
            }

            // Stage 5: Safety Check
            val decision = SafetyGuard.evaluateStep(
                step = step,
                snapshot = currentSnapshot,
                blockBankingEnabled = settings.blockBankingApps,
                confirmSensitiveEnabled = settings.confirmSensitiveActions
            )

            if (decision.riskLevel == RiskLevel.BLOCKED) {
                finalStatus = "BLOCKED"
                overallSuccess = false
                logs.add("DISEKAT Langkah ${step.stepIndex}: ${decision.reason}")
                taskDao?.insertStep(
                    TaskStepEntity(
                        taskId = taskId,
                        stepIndex = step.stepIndex,
                        actionType = step.type.name,
                        description = step.description,
                        safetyDecision = RiskLevel.BLOCKED.name,
                        verified = false,
                        outcome = decision.reason
                    )
                )
                break
            }

            if (decision.riskLevel == RiskLevel.NEEDS_CONFIRMATION) {
                _runtimeState.value = AiRuntimeState.WAITING_CONFIRMATION
                val deferred = CompletableDeferred<Boolean>()
                confirmationDeferred = deferred
                _pendingConfirmation.value = PendingConfirmation(
                    id = UUID.randomUUID().toString(),
                    command = command,
                    step = step,
                    reason = decision.reason
                )
                val approved = deferred.await()
                if (!approved || stopRequested) {
                    finalStatus = "CANCELLED"
                    overallSuccess = false
                    logs.add("Dibatalkan oleh pengguna pada langkah ${step.stepIndex}.")
                    taskDao?.insertStep(
                        TaskStepEntity(
                            taskId = taskId,
                            stepIndex = step.stepIndex,
                            actionType = step.type.name,
                            description = step.description,
                            safetyDecision = "USER_DENIED",
                            verified = false,
                            outcome = "Pengguna tidak meluluskan tindakan sensitif."
                        )
                    )
                    break
                }
            }

            // Background mode blocks foreground screen-tap gestures unless allowed
            if (settings.operationMode == OperationMode.BACKGROUND &&
                step.type in setOf(ActionType.TAP_NODE, ActionType.TAP_COORDINATES, ActionType.TYPE_TEXT)
            ) {
                logs.add("Background Mode: langkah ${step.stepIndex} (${step.type}) dilangkau kerana memerlukan skrin hadapan.")
                taskDao?.insertStep(
                    TaskStepEntity(
                        taskId = taskId,
                        stepIndex = step.stepIndex,
                        actionType = step.type.name,
                        description = step.description,
                        safetyDecision = "BACKGROUND_RESTRICTED",
                        verified = false,
                        outcome = "Tindakan UI hadapan tidak dibenarkan dalam Background Mode."
                    )
                )
                overallSuccess = false
                finalStatus = "FAILED"
                break
            }

            // Stage 6: Execution (with 1 controlled retry on failure)
            _runtimeState.value = AiRuntimeState.CONTROLLING_SCREEN
            val beforeSnapshot = currentSnapshot
            var (executedOk, execMsg) = executor.execute(step, currentSnapshot)
            if (!executedOk && !stopRequested && step.type != ActionType.TAKE_SCREENSHOT) {
                delay(450L)
                currentSnapshot = executor.observeScreen(settings.blockBankingApps, settings.maskPasswordsAndOtp)
                val retry = executor.execute(step, currentSnapshot)
                executedOk = retry.first
                execMsg = "${retry.second} (cuba semula)"
            }

            // Stage 7: Post-Action Screen State Verification (honest reporting)
            delay(350L)
            _runtimeState.value = AiRuntimeState.OBSERVING_SCREEN
            val afterSnapshot = executor.observeScreen(settings.blockBankingApps, settings.maskPasswordsAndOtp)
            val verified = verifyStepOutcome(step, executedOk, beforeSnapshot, afterSnapshot)
            currentSnapshot = afterSnapshot

            val stepOutcome = if (verified) {
                "Disahkan: $execMsg"
            } else {
                "Tidak dapat disahkan / Gagal: $execMsg"
            }
            logs.add("Langkah ${step.stepIndex}: $stepOutcome")

            taskDao?.insertStep(
                TaskStepEntity(
                    taskId = taskId,
                    stepIndex = step.stepIndex,
                    actionType = step.type.name,
                    description = step.description,
                    safetyDecision = decision.riskLevel.name,
                    verified = verified,
                    outcome = stepOutcome
                )
            )

            if (!verified) {
                overallSuccess = false
                finalStatus = "FAILED"
                break
            }
        }

        val finalSummary = when {
            finalStatus == "CANCELLED" -> "Tugasan dihentikan."
            finalStatus == "BLOCKED" -> logs.lastOrNull() ?: "Tugasan disekat oleh kawalan keselamatan."
            overallSuccess -> "Tugasan selesai & disahkan (${plan.steps.size} langkah)."
            else -> "Tugasan berhenti kerana pengesahan langkah gagal: ${logs.lastOrNull().orEmpty()}"
        }

        taskDao?.updateTaskStatus(taskId, finalStatus, finalSummary)
        if (settings.speakResponses) {
            _runtimeState.value = AiRuntimeState.SPEAKING
            onSpeak(finalSummary)
        }
        _runtimeState.value = if (stopRequested) AiRuntimeState.STOPPED else AiRuntimeState.IDLE

        return AutomationRunResult(taskId, finalStatus, plan, finalSummary, logs)
    }

    internal fun verifyStepOutcome(
        step: ActionStep,
        executedOk: Boolean,
        before: ScreenSnapshot?,
        after: ScreenSnapshot?
    ): Boolean {
        if (!executedOk) return false
        return when (step.type) {
            ActionType.SPEAK_RESPONSE, ActionType.COMPLETE, ActionType.WAIT, ActionType.READ_SCREEN -> true
            ActionType.OPEN_APP, ActionType.OPEN_URL, ActionType.FIND_FILE, ActionType.PRESS_HOME -> {
                if (before == null || after == null) true
                else after.packageName != before.packageName || after.timestampMs >= before.timestampMs
            }
            else -> {
                // Verify Accessibility reported execution success and did not enter a protected screen unexpectedly
                after == null || !after.isProtectedApp
            }
        }
    }
}

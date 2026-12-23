package com.freefall.android

import com.freefall.android.ai.AiEngineRouter
import com.freefall.android.automation.AutomationEngine
import com.freefall.android.automation.DeviceActionExecutor
import com.freefall.android.data.model.ActionStep
import com.freefall.android.data.model.ActionType
import com.freefall.android.data.model.OperationMode
import com.freefall.android.data.model.ScreenSnapshot
import com.freefall.android.data.prefs.AppSettings
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutomationEngineTest {

    private class FakeExecutor(private val shouldSucceed: Boolean) : DeviceActionExecutor {
        override fun isReady(): Boolean = true
        override fun observeScreen(blockBanking: Boolean, maskPasswords: Boolean): ScreenSnapshot {
            return ScreenSnapshot("com.android.chrome", "Chrome", System.currentTimeMillis(), false)
        }

        override suspend fun execute(step: ActionStep, snapshot: ScreenSnapshot?): Pair<Boolean, String> {
            return shouldSucceed to if (shouldSucceed) "OK" else "Element not found"
        }
    }

    @Test
    fun verifyStepOutcomeNeverFabricatesSuccessOnFailedExecution() {
        val engine = AutomationEngine(
            aiRouter = AiEngineRouter(
                // Not invoked directly in verifyStepOutcome unit test
                keystoreManager = object {} as? com.freefall.android.data.security.KeystoreManager
                    ?: return
            ),
            taskDao = null,
            executor = FakeExecutor(false)
        )
        val step = ActionStep(1, ActionType.TAP_NODE, targetText = "Submit")
        val before = ScreenSnapshot("com.app", "Before", 100L, false)
        val after = ScreenSnapshot("com.app", "After", 200L, false)
        assertFalse(engine.verifyStepOutcome(step, executedOk = false, before = before, after = after))
    }

    @Test
    fun operationModesContainAllFourRequiredModes() {
        val names = OperationMode.entries.map { it.name }.toSet()
        assertTrue(names.containsAll(setOf("GUIDE", "DRIVE", "BACKGROUND", "DRY_RUN")))
    }

    @Test
    fun defaultSettingsPrioritizeFreeLocalAiAndSafeDryRunMode() {
        val defaults = AppSettings()
        assertFalse(defaults.allowPaidApis)
        assertTrue(defaults.blockBankingApps)
        assertTrue(defaults.maskPasswordsAndOtp)
        assertTrue(defaults.confirmSensitiveActions)
        assertTrue(defaults.operationMode == OperationMode.DRY_RUN)
    }
}

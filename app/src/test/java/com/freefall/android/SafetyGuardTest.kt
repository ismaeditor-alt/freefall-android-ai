package com.freefall.android

import com.freefall.android.automation.SafetyGuard
import com.freefall.android.data.model.ActionStep
import com.freefall.android.data.model.ActionType
import com.freefall.android.data.model.RiskLevel
import com.freefall.android.data.model.ScreenNode
import com.freefall.android.data.model.ScreenSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SafetyGuardTest {

    @Test
    fun blocksMalaysianBankingAndWalletApps() {
        assertTrue(SafetyGuard.isProtectedPackage("com.maybank2u.life"))
        assertTrue(SafetyGuard.isProtectedPackage("my.com.tngdigital.ewallet"))
        assertTrue(SafetyGuard.isProtectedPackage("com.cimbmalaysia.octo"))
        assertTrue(SafetyGuard.isProtectedPackage("com.x8bit.bitwarden"))
        assertFalse(SafetyGuard.isProtectedPackage("com.android.chrome"))
    }

    @Test
    fun detectsPasswordPinAndOtpFields() {
        assertTrue(SafetyGuard.isSensitiveField(true, "input", "", ""))
        assertTrue(SafetyGuard.isSensitiveField(false, "et_otp_code", "Masukkan OTP", ""))
        assertTrue(SafetyGuard.isSensitiveField(false, "pin_field", "6-digit PIN", ""))
        assertFalse(SafetyGuard.isSensitiveField(false, "search_box", "Cari berita", "cuaca hari ini"))
    }

    @Test
    fun blocksActionsOnProtectedScreen() {
        val protectedSnap = ScreenSnapshot(
            packageName = "com.maybank2u.life",
            windowTitle = "Protected Screen",
            timestampMs = 1L,
            isProtectedApp = true,
            protectionReason = "Banking app"
        )
        val step = ActionStep(1, ActionType.TAP_NODE, targetText = "Transfer", description = "Tap Transfer")
        val decision = SafetyGuard.evaluateStep(step, protectedSnap)
        assertEquals(RiskLevel.BLOCKED, decision.riskLevel)
    }

    @Test
    fun requiresConfirmationForSendingMessagesPaymentsAndDeletions() {
        val normalSnap = ScreenSnapshot("com.whatsapp", "WhatsApp", 1L, false)
        val sendStep = ActionStep(1, ActionType.TAP_NODE, targetText = "Hantar", description = "Hantar mesej")
        val payStep = ActionStep(2, ActionType.TAP_NODE, targetText = "Bayar", description = "Bayar pesanan")
        val deleteStep = ActionStep(3, ActionType.TAP_NODE, targetText = "Padam", description = "Padam fail")

        assertEquals(RiskLevel.NEEDS_CONFIRMATION, SafetyGuard.evaluateStep(sendStep, normalSnap).riskLevel)
        assertEquals(RiskLevel.NEEDS_CONFIRMATION, SafetyGuard.evaluateStep(payStep, normalSnap).riskLevel)
        assertEquals(RiskLevel.NEEDS_CONFIRMATION, SafetyGuard.evaluateStep(deleteStep, normalSnap).riskLevel)
    }

    @Test
    fun blocksTypingIntoMaskedPasswordNode() {
        val snap = ScreenSnapshot(
            packageName = "com.example.app",
            windowTitle = "Login",
            timestampMs = 1L,
            isProtectedApp = false,
            nodes = listOf(
                ScreenNode(1, "", "", "EditText", "et_password", 0, 0, 100, 40, true, false, true, isPasswordMasked = true)
            )
        )
        val step = ActionStep(1, ActionType.TYPE_TEXT, targetNodeId = 1, inputText = "123456", description = "Taip")
        assertEquals(RiskLevel.BLOCKED, SafetyGuard.evaluateStep(step, snap).riskLevel)
    }
}

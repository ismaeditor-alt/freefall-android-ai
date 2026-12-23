package com.freefall.android.automation

import com.freefall.android.data.model.ActionStep
import com.freefall.android.data.model.ActionType
import com.freefall.android.data.model.RiskLevel
import com.freefall.android.data.model.SafetyDecision
import com.freefall.android.data.model.ScreenSnapshot

/**
 * Central safety & privacy policy enforcement engine.
 * - Blocks banking, e-wallet, password manager, and authenticator apps.
 * - Masks and blocks password, PIN, OTP, TAC, and CVV fields.
 * - Requires explicit user confirmation before sending messages, payments,
 *   deleting files, or modifying sensitive settings.
 */
object SafetyGuard {

    val protectedPackageKeywords: Set<String> = setOf(
        "maybank", "m2u", "mae", "cimb", "octo", "pbebank", "publicbank",
        "rhb", "hlb", "hongleong", "bankislam", "ambank", "affin", "bsn",
        "alliancebank", "uob", "ocbc", "hsbc", "scb", "tngdigital", "ewallet",
        "boost", "spay", "samsungpay", "spayfw", "google.android.apps.walletnfcrel",
        "paypal", "wise", "revolut", "binance", "luno", "bitwarden", "1password",
        "keepass", "dashlane", "lastpass", "authenticator", "authy", "duo.mobile"
    )

    private val sensitiveFieldKeywords = listOf(
        "password", "kata laluan", "passcode", "pin", "otp", "tac",
        "cvv", "cvc", "secret", "verification code", "kod pengesahan", "kad kredit"
    )

    private val confirmationKeywords = listOf(
        "send", "hantar", "pay", "bayar", "transfer", "pindah wang", "checkout",
        "confirm order", "beli", "purchase", "delete", "padam", "buang",
        "remove", "uninstall", "nyahpasang", "factory reset", "format",
        "clear data", "padam data", "revoke", "change password", "tukar kata laluan"
    )

    fun isProtectedPackage(packageName: String, blockBankingEnabled: Boolean = true): Boolean {
        if (!blockBankingEnabled) return false
        val lower = packageName.lowercase()
        return protectedPackageKeywords.any { lower.contains(it) }
    }

    fun isSensitiveField(
        isPasswordFlag: Boolean,
        viewId: String,
        hintOrDesc: String,
        text: String
    ): Boolean {
        if (isPasswordFlag) return true
        val combined = "$viewId $hintOrDesc $text".lowercase()
        return sensitiveFieldKeywords.any { combined.contains(it) }
    }

    fun evaluateStep(
        step: ActionStep,
        snapshot: ScreenSnapshot?,
        blockBankingEnabled: Boolean = true,
        confirmSensitiveEnabled: Boolean = true
    ): SafetyDecision {
        // 1. Block any interaction on protected/banking screens
        if (snapshot != null && snapshot.isProtectedApp && blockBankingEnabled) {
            return SafetyDecision(
                riskLevel = RiskLevel.BLOCKED,
                reason = "Skrin dilindungi (${snapshot.packageName}): Freefall AI menghormati sekatan aplikasi perbankan & skrin sensitif."
            )
        }

        // 2. Block opening protected packages directly in Drive mode
        val targetPkg = step.packageName.orEmpty()
        if (targetPkg.isNotBlank() && isProtectedPackage(targetPkg, blockBankingEnabled)) {
            return SafetyDecision(
                riskLevel = RiskLevel.BLOCKED,
                reason = "Aplikasi perbankan/dompet ($targetPkg) disekat daripada kawalan automatik demi keselamatan."
            )
        }

        // 3. Block interacting with masked password / PIN / OTP nodes
        if (step.targetNodeId != null && snapshot != null) {
            val targetNode = snapshot.nodes.firstOrNull { it.id == step.targetNodeId }
            if (targetNode != null && targetNode.isPasswordMasked) {
                return SafetyDecision(
                    riskLevel = RiskLevel.BLOCKED,
                    reason = "Medan kata laluan/PIN/OTP disekat. Sila masukkan secara manual."
                )
            }
        }

        val combinedIntent = listOfNotNull(
            step.description,
            step.targetText,
            step.inputText
        ).joinToString(" ").lowercase()

        if (sensitiveFieldKeywords.any { combinedIntent.contains(it) } && step.type == ActionType.TYPE_TEXT) {
            return SafetyDecision(
                riskLevel = RiskLevel.BLOCKED,
                reason = "AI tidak dibenarkan menaip atau membaca kata laluan, PIN atau OTP."
            )
        }

        // 4. Require explicit user confirmation for high-impact actions
        if (confirmSensitiveEnabled) {
            val matchedRisk = confirmationKeywords.firstOrNull { combinedIntent.contains(it) }
            if (matchedRisk != null) {
                return SafetyDecision(
                    riskLevel = RiskLevel.NEEDS_CONFIRMATION,
                    reason = "Tindakan sensitif dikesan ('$matchedRisk'): memerlukan pengesahan anda sebelum dilaksanakan."
                )
            }
            if (step.type == ActionType.TAKE_SCREENSHOT) {
                return SafetyDecision(
                    riskLevel = RiskLevel.NEEDS_CONFIRMATION,
                    reason = "Tangkapan skrin memerlukan kebenaran eksplisit anda."
                )
            }
        }

        return SafetyDecision(
            riskLevel = RiskLevel.SAFE,
            reason = "Tindakan selamat dan dibenarkan."
        )
    }
}

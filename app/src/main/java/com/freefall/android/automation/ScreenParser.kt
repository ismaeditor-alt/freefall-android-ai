package com.freefall.android.automation

import android.graphics.Rect
import android.view.accessibility.AccessibilityNodeInfo
import com.freefall.android.data.model.ScreenNode
import com.freefall.android.data.model.ScreenSnapshot

/**
 * Converts Android's AccessibilityNodeInfo hierarchy into Freefall's compact
 * ElementTable format while masking passwords, PINs, OTPs, and protected apps.
 */
object ScreenParser {

    fun parseWindow(
        rootNode: AccessibilityNodeInfo?,
        packageName: String,
        windowTitle: String,
        blockBankingEnabled: Boolean,
        maskPasswordsEnabled: Boolean
    ): ScreenSnapshot {
        val now = System.currentTimeMillis()
        if (SafetyGuard.isProtectedPackage(packageName, blockBankingEnabled)) {
            return ScreenSnapshot(
                packageName = packageName,
                windowTitle = "Protected Screen",
                timestampMs = now,
                isProtectedApp = true,
                protectionReason = "Aplikasi perbankan / kewangan / pengurus kata laluan dilindungi",
                nodes = emptyList()
            )
        }

        if (rootNode == null) {
            return ScreenSnapshot(
                packageName = packageName,
                windowTitle = windowTitle,
                timestampMs = now,
                isProtectedApp = false,
                nodes = emptyList()
            )
        }

        val collected = mutableListOf<ScreenNode>()
        var nextId = 1
        traverse(
            node = rootNode,
            out = collected,
            nextIdProvider = { nextId++ },
            maskPasswordsEnabled = maskPasswordsEnabled,
            depth = 0
        )

        return ScreenSnapshot(
            packageName = packageName,
            windowTitle = windowTitle,
            timestampMs = now,
            isProtectedApp = false,
            nodes = collected
        )
    }

    private fun traverse(
        node: AccessibilityNodeInfo,
        out: MutableList<ScreenNode>,
        nextIdProvider: () -> Int,
        maskPasswordsEnabled: Boolean,
        depth: Int
    ) {
        if (depth > 20 || out.size >= 120) return
        if (!node.isVisibleToUser) return

        val rawText = node.text?.toString()?.trim().orEmpty()
        val rawDesc = node.contentDescription?.toString()?.trim().orEmpty()
        val viewId = node.viewIdResourceName?.substringAfterLast('/').orEmpty()
        val className = node.className?.toString().orEmpty()

        val sensitive = maskPasswordsEnabled && SafetyGuard.isSensitiveField(
            isPasswordFlag = node.isPassword,
            viewId = viewId,
            hintOrDesc = rawDesc,
            text = rawText
        )

        val isUseful = node.isClickable || node.isScrollable || node.isEditable ||
            rawText.isNotBlank() || rawDesc.isNotBlank() || sensitive

        if (isUseful) {
            val rect = Rect()
            node.getBoundsInScreen(rect)
            if (rect.width() > 0 && rect.height() > 0) {
                out.add(
                    ScreenNode(
                        id = nextIdProvider(),
                        text = if (sensitive) "" else rawText.take(120),
                        contentDescription = if (sensitive) "" else rawDesc.take(120),
                        className = className,
                        viewId = viewId,
                        boundsLeft = rect.left,
                        boundsTop = rect.top,
                        boundsRight = rect.right,
                        boundsBottom = rect.bottom,
                        clickable = node.isClickable,
                        scrollable = node.isScrollable,
                        editable = node.isEditable,
                        isPasswordMasked = sensitive
                    )
                )
            }
        }

        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            traverse(child, out, nextIdProvider, maskPasswordsEnabled, depth + 1)
        }
    }
}

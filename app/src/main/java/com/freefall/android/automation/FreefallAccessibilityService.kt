package com.freefall.android.automation

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.graphics.Path
import android.net.Uri
import android.os.Bundle
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.freefall.android.data.model.ScreenSnapshot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume

/**
 * Native Android AccessibilityService powering Freefall Android AI's
 * screen understanding, button clicking, scrolling, typing, and global navigation.
 * Requires no root and strictly enforces SafetyGuard + Emergency Stop.
 */
class FreefallAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        _isConnected.value = true
        refreshSnapshot()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (emergencyStopped.get()) return
        val pkg = event.packageName?.toString().orEmpty()
        if (pkg.isNotBlank()) {
            lastPackageName = pkg
        }
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED ||
            event.eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED
        ) {
            refreshSnapshot()
        }
    }

    override fun onInterrupt() {
        // Respect system interruption immediately
    }

    override fun onDestroy() {
        super.onDestroy()
        if (instance === this) {
            instance = null
        }
        _isConnected.value = false
    }

    fun refreshSnapshot(
        blockBankingEnabled: Boolean = blockBankingFlag,
        maskPasswordsEnabled: Boolean = maskPasswordsFlag
    ): ScreenSnapshot {
        val root = rootInActiveWindow
        val pkg = root?.packageName?.toString() ?: lastPackageName
        val title = windows.firstOrNull { it.isActive }?.title?.toString() ?: pkg
        val snapshot = ScreenParser.parseWindow(
            rootNode = root,
            packageName = pkg,
            windowTitle = title,
            blockBankingEnabled = blockBankingEnabled,
            maskPasswordsEnabled = maskPasswordsEnabled
        )
        _latestSnapshot.value = snapshot
        return snapshot
    }

    suspend fun tapAt(x: Int, y: Int): Boolean {
        if (emergencyStopped.get()) return false
        val path = Path().apply { moveTo(x.toFloat(), y.toFloat()) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0L, 60L))
            .build()
        return dispatchGestureSuspend(gesture)
    }

    fun tapByText(targetText: String): Boolean {
        if (emergencyStopped.get()) return false
        val root = rootInActiveWindow ?: return false
        val matches = root.findAccessibilityNodeInfosByText(targetText)
        for (node in matches) {
            if (node.isPassword) continue
            var clickableNode: AccessibilityNodeInfo? = node
            while (clickableNode != null && !clickableNode.isClickable) {
                clickableNode = clickableNode.parent
            }
            if (clickableNode != null && clickableNode.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                return true
            }
        }
        return false
    }

    suspend fun scrollScreen(down: Boolean): Boolean {
        if (emergencyStopped.get()) return false
        val dm = resources.displayMetrics
        val centerX = dm.widthPixels / 2f
        val startY = if (down) dm.heightPixels * 0.72f else dm.heightPixels * 0.28f
        val endY = if (down) dm.heightPixels * 0.25f else dm.heightPixels * 0.75f

        val path = Path().apply {
            moveTo(centerX, startY)
            lineTo(centerX, endY)
        }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0L, 320L))
            .build()
        return dispatchGestureSuspend(gesture)
    }

    fun typeTextIntoFocusedOrEditable(text: String): Boolean {
        if (emergencyStopped.get()) return false
        val root = rootInActiveWindow ?: return false
        val target = findEditableNode(root) ?: return false
        if (target.isPassword) return false
        target.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        }
        return target.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
    }

    fun pressBackGlobal(): Boolean {
        if (emergencyStopped.get()) return false
        return performGlobalAction(GLOBAL_ACTION_BACK)
    }

    fun pressHomeGlobal(): Boolean {
        if (emergencyStopped.get()) return false
        return performGlobalAction(GLOBAL_ACTION_HOME)
    }

    fun launchApp(appNameOrPackage: String, explicitPackage: String? = null): Boolean {
        if (emergencyStopped.get()) return false
        val pm = packageManager

        if (!explicitPackage.isNullOrBlank()) {
            val intent = pm.getLaunchIntentForPackage(explicitPackage)
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(intent)
                return true
            }
        }

        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val apps = pm.queryIntentActivities(launcherIntent, 0)
        val match = apps.firstOrNull { info ->
            val label = info.loadLabel(pm)?.toString().orEmpty()
            label.equals(appNameOrPackage, ignoreCase = true) ||
                label.contains(appNameOrPackage, ignoreCase = true) ||
                info.activityInfo.packageName.contains(appNameOrPackage, ignoreCase = true)
        } ?: return false

        val launch = pm.getLaunchIntentForPackage(match.activityInfo.packageName) ?: return false
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(launch)
        return true
    }

    fun openUrl(url: String): Boolean {
        if (emergencyStopped.get()) return false
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun openFileFinder(): Boolean {
        if (emergencyStopped.get()) return false
        return runCatching {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "*/*"
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(intent)
            true
        }.getOrElse {
            launchApp("My Files", "com.sec.android.app.myfiles") ||
                launchApp("Files", "com.google.android.apps.nbu.files")
        }
    }

    private fun findEditableNode(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        if (node.isEditable && !node.isPassword && node.isVisibleToUser) {
            return node
        }
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val found = findEditableNode(child)
            if (found != null) return found
        }
        return null
    }

    private suspend fun dispatchGestureSuspend(gesture: GestureDescription): Boolean =
        suspendCancellableCoroutine { cont ->
            val dispatched = dispatchGesture(
                gesture,
                object : GestureResultCallback() {
                    override fun onCompleted(gestureDescription: GestureDescription?) {
                        if (cont.isActive) cont.resume(true)
                    }

                    override fun onCancelled(gestureDescription: GestureDescription?) {
                        if (cont.isActive) cont.resume(false)
                    }
                },
                null
            )
            if (!dispatched && cont.isActive) {
                cont.resume(false)
            }
        }

    companion object {
        @Volatile
        var instance: FreefallAccessibilityService? = null
            private set

        @Volatile
        var blockBankingFlag: Boolean = true

        @Volatile
        var maskPasswordsFlag: Boolean = true

        private val emergencyStopped = AtomicBoolean(false)

        private var lastPackageName: String = ""

        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        private val _latestSnapshot = MutableStateFlow<ScreenSnapshot?>(null)
        val latestSnapshot: StateFlow<ScreenSnapshot?> = _latestSnapshot.asStateFlow()

        fun triggerEmergencyStop() {
            emergencyStopped.set(true)
        }

        fun resetEmergencyStop() {
            emergencyStopped.set(false)
        }

        fun isEmergencyStopped(): Boolean = emergencyStopped.get()
    }
}

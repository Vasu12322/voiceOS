package com.voiceos.app.core.accessibility

import android.accessibilityservice.AccessibilityService
import android.os.Build
import android.os.Bundle
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

class VoiceOSAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        _isConnected.value = true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        if (instance === this) {
            instance = null
        }
        _isConnected.value = false
        super.onDestroy()
    }

    fun performBack(): Boolean = performGlobalAction(GLOBAL_ACTION_BACK)

    fun performHome(): Boolean = performGlobalAction(GLOBAL_ACTION_HOME)

    fun performRecents(): Boolean = performGlobalAction(GLOBAL_ACTION_RECENTS)

    fun openNotifications(): Boolean = performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)

    fun takeScreenshotAction(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            performGlobalAction(GLOBAL_ACTION_TAKE_SCREENSHOT)
        } else {
            false
        }
    }

    fun scrollScreen(forward: Boolean): Boolean {
        val root = rootInActiveWindow ?: return false
        val action = if (forward) {
            AccessibilityNodeInfo.ACTION_SCROLL_FORWARD
        } else {
            AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD
        }
        return findAndScroll(root, action)
    }

    fun clickByText(targetLabel: String): Boolean {
        val root = rootInActiveWindow ?: return false
        val needle = targetLabel.trim().lowercase(Locale.ROOT)
        if (needle.isEmpty()) return false
        val match = findNodeByText(root, needle) ?: return false
        return clickNodeOrParent(match)
    }

    fun clickSendButton(): Boolean {
        val root = rootInActiveWindow ?: return false
        val byId = findNodeByViewIdSuffix(root, listOf(":id/send", "send_message_button", "send_button"))
        if (byId != null && clickNodeOrParent(byId)) return true

        val sendLabels = listOf("send", "send sms", "send message")
        for (label in sendLabels) {
            val byLabel = findNodeByText(root, label)
            if (byLabel != null && clickNodeOrParent(byLabel)) return true
        }
        return false
    }

    fun readScreenText(): String {
        val root = rootInActiveWindow ?: return ""
        val collected = LinkedHashSet<String>()
        collectVisibleText(root, collected)
        return collected.take(15).joinToString(". ")
    }

    private fun findAndScroll(node: AccessibilityNodeInfo, scrollAction: Int): Boolean {
        if (node.isScrollable) {
            val performed = node.performAction(scrollAction)
            if (performed) return true
        }
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            if (findAndScroll(child, scrollAction)) return true
        }
        return false
    }

    private fun findNodeByText(node: AccessibilityNodeInfo, needle: String): AccessibilityNodeInfo? {
        if (!node.isPassword) {
            val text = node.text?.toString()?.trim()?.lowercase(Locale.ROOT).orEmpty()
            val desc = node.contentDescription?.toString()?.trim()?.lowercase(Locale.ROOT).orEmpty()
            if (text == needle || desc == needle) {
                return node
            }
            if ((text.isNotEmpty() && text.contains(needle)) ||
                (desc.isNotEmpty() && desc.contains(needle))
            ) {
                return node
            }
        }
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val found = findNodeByText(child, needle)
            if (found != null) return found
        }
        return null
    }

    private fun findNodeByViewIdSuffix(
        node: AccessibilityNodeInfo,
        suffixes: List<String>
    ): AccessibilityNodeInfo? {
        val id = node.viewIdResourceName?.lowercase(Locale.ROOT).orEmpty()
        if (id.isNotEmpty() && suffixes.any { id.endsWith(it) || id.contains(it) }) {
            return node
        }
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val found = findNodeByViewIdSuffix(child, suffixes)
            if (found != null) return found
        }
        return null
    }

    private fun clickNodeOrParent(node: AccessibilityNodeInfo): Boolean {
        var current: AccessibilityNodeInfo? = node
        while (current != null) {
            if (current.isClickable && current.isEnabled) {
                if (current.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                    return true
                }
            }
            current = current.parent
        }
        return false
    }

    private fun collectVisibleText(node: AccessibilityNodeInfo, out: MutableSet<String>) {
        if (node.isPassword || !node.isVisibleToUser) return
        val text = node.text?.toString()?.trim().orEmpty()
        if (text.isNotEmpty()) {
            out.add(text)
        } else {
            val desc = node.contentDescription?.toString()?.trim().orEmpty()
            if (desc.isNotEmpty()) out.add(desc)
        }
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            collectVisibleText(child, out)
            if (out.size >= 20) break
        }
    }

    companion object {
        @Volatile
        var instance: VoiceOSAccessibilityService? = null
            private set

        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()
    }
}

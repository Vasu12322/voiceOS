package com.voiceos.app.core.device

import android.content.Context
import android.content.Intent
import android.provider.Settings
import com.voiceos.app.core.accessibility.VoiceOSAccessibilityService

class ScreenController(private val context: Context) {

    fun goBack(): ExecutionResult = withService { service ->
        if (service.performBack()) {
            ExecutionResult.Success("Navigated back.")
        } else {
            ExecutionResult.Failure("Could not go back.")
        }
    }

    fun goHome(): ExecutionResult = withService { service ->
        if (service.performHome()) {
            ExecutionResult.Success("Went to home screen.")
        } else {
            ExecutionResult.Failure("Could not go to home screen.")
        }
    }

    fun openRecents(): ExecutionResult = withService { service ->
        if (service.performRecents()) {
            ExecutionResult.Success("Opened recent apps.")
        } else {
            ExecutionResult.Failure("Could not open recent apps.")
        }
    }

    fun openNotifications(): ExecutionResult = withService { service ->
        if (service.openNotifications()) {
            ExecutionResult.Success("Opened notifications.")
        } else {
            ExecutionResult.Failure("Could not open notifications.")
        }
    }

    fun scroll(down: Boolean): ExecutionResult = withService { service ->
        if (service.scrollScreen(forward = down)) {
            ExecutionResult.Success(if (down) "Scrolled down." else "Scrolled up.")
        } else {
            ExecutionResult.Failure("No scrollable content found on the current screen.")
        }
    }

    fun tapTarget(label: String): ExecutionResult = withService { service ->
        if (service.clickByText(label)) {
            ExecutionResult.Success("Tapped \"$label\".")
        } else {
            ExecutionResult.Failure("Could not find \"$label\" on the current screen.")
        }
    }

    fun readScreen(): ExecutionResult = withService { service ->
        val text = service.readScreenText()
        if (text.isNotEmpty()) {
            ExecutionResult.Success(text)
        } else {
            ExecutionResult.Success("No readable text found on the current screen.")
        }
    }

    fun takeScreenshot(): ExecutionResult = withService { service ->
        if (service.takeScreenshotAction()) {
            ExecutionResult.Success("Took a screenshot.")
        } else {
            ExecutionResult.Failure("Screenshot requires Android 9+ with Screen Control enabled.")
        }
    }

    fun openAccessibilitySettings() {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    private inline fun withService(block: (VoiceOSAccessibilityService) -> ExecutionResult): ExecutionResult {
        val service = VoiceOSAccessibilityService.instance
            ?: return ExecutionResult.Failure(
                "Screen Control is off. Enable \"VoiceOS Screen Control\" in Settings > Accessibility."
            )
        return block(service)
    }
}

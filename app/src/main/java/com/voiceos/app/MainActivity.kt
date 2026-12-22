package com.voiceos.app

import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.voiceos.app.core.speech.ShakeDetector
import com.voiceos.app.data.ShakeAction
import com.voiceos.app.ui.navigation.VoiceOSAppShell
import com.voiceos.app.ui.theme.VoiceOSTheme

class MainActivity : ComponentActivity() {

    private val viewModel: VoiceOSViewModel by viewModels()
    private lateinit var shakeDetector: ShakeDetector

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        enableEdgeToEdge()

        shakeDetector = ShakeDetector(this) {
            when (viewModel.uiState.value.shakeAction) {
                ShakeAction.LISTEN -> viewModel.startListeningFromExternalTrigger()
                ShakeAction.FLASHLIGHT -> viewModel.toggleFlashlightTile()
                ShakeAction.OFF -> Unit
            }
        }

        handleWidgetIntent(intent)

        setContent {
            VoiceOSTheme {
                VoiceOSAppShell(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleWidgetIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        shakeDetector.start()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
    }

    override fun onPause() {
        super.onPause()
        shakeDetector.stop()
    }

    private fun handleWidgetIntent(intent: Intent?) {
        val isAssist = intent?.action == Intent.ACTION_ASSIST
        val shouldStart = isAssist || intent?.getBooleanExtra(EXTRA_START_LISTENING, false) == true
        if (shouldStart) {
            intent?.removeExtra(EXTRA_START_LISTENING)
            viewModel.startListeningFromExternalTrigger()
        }
    }

    companion object {
        const val EXTRA_START_LISTENING = "extra_start_listening"
    }
}

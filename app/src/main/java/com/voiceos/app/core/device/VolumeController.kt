package com.voiceos.app.core.device

import android.content.Context
import android.media.AudioManager

class VolumeController(private val context: Context) {

    fun increaseVolume(): ExecutionResult = adjust(AudioManager.ADJUST_RAISE, "Volume increased.")

    fun decreaseVolume(): ExecutionResult = adjust(AudioManager.ADJUST_LOWER, "Volume decreased.")

    fun muteMedia(): ExecutionResult = adjust(AudioManager.ADJUST_MUTE, "Media volume muted.")

    fun setVolumePercent(percent: Int): ExecutionResult {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return ExecutionResult.Failure("Audio service is unavailable.")
        if (audioManager.isVolumeFixed) {
            return ExecutionResult.Failure("Device volume is fixed and cannot be changed.")
        }
        return try {
            val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            val target = ((percent.coerceIn(0, 100) / 100.0) * max).toInt()
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, AudioManager.FLAG_SHOW_UI)
            ExecutionResult.Success("Volume set to $percent%.")
        } catch (e: Exception) {
            ExecutionResult.Failure("Could not set volume: ${e.message ?: "Unknown error"}")
        }
    }

    private fun adjust(direction: Int, successMessage: String): ExecutionResult {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return ExecutionResult.Failure("Audio service is unavailable.")

        if (audioManager.isVolumeFixed) {
            return ExecutionResult.Failure("Device volume is fixed and cannot be changed.")
        }

        return try {
            audioManager.adjustStreamVolume(
                AudioManager.STREAM_MUSIC,
                direction,
                AudioManager.FLAG_SHOW_UI
            )
            ExecutionResult.Success(successMessage)
        } catch (e: SecurityException) {
            ExecutionResult.Failure("Volume change blocked by device policy.")
        } catch (e: Exception) {
            ExecutionResult.Failure("Could not adjust volume: ${e.message ?: "Unknown error"}")
        }
    }
}

package com.voiceos.app.core.device

import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import java.util.Calendar
import java.util.Locale

class AlarmController(private val context: Context) {

    fun setAlarm(hour24: Int, minute: Int): ExecutionResult {
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour24)
            putExtra(AlarmClock.EXTRA_MINUTES, minute)
            putExtra(AlarmClock.EXTRA_MESSAGE, "VoiceOS Alarm")
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        return try {
            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
                val formatted = String.format(Locale.US, "%02d:%02d", hour24, minute)
                ExecutionResult.Success("Opening clock to set alarm for $formatted.")
            } else {
                ExecutionResult.Failure("No clock app is available to set an alarm.")
            }
        } catch (e: Exception) {
            ExecutionResult.Failure("Could not open alarm app: ${e.message ?: "Unknown error"}")
        }
    }

    fun setRelativeAlarm(minutesFromNow: Int): ExecutionResult {
        val cal = Calendar.getInstance().apply {
            add(Calendar.MINUTE, minutesFromNow)
        }
        return setAlarm(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
    }

    fun openTimer(seconds: Int?): ExecutionResult {
        val intent = if (seconds != null && seconds > 0) {
            Intent(AlarmClock.ACTION_SET_TIMER).apply {
                putExtra(AlarmClock.EXTRA_LENGTH, seconds)
                putExtra(AlarmClock.EXTRA_MESSAGE, "VoiceOS Timer")
                putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            Intent(AlarmClock.ACTION_SHOW_TIMERS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }

        return try {
            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
                ExecutionResult.Success(
                    if (seconds != null) "Opening timer for $seconds seconds." else "Opening timer app."
                )
            } else {
                ExecutionResult.Failure("No timer app is available on this device.")
            }
        } catch (e: Exception) {
            ExecutionResult.Failure("Could not open timer: ${e.message ?: "Unknown error"}")
        }
    }
}

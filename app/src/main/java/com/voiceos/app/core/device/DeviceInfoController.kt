package com.voiceos.app.core.device

import android.app.NotificationManager
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import android.os.SystemClock
import android.provider.Settings
import android.view.KeyEvent
import com.voiceos.app.core.commands.RingerModeTarget
import java.net.Inet4Address
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

class DeviceInfoController(private val context: Context) {

    fun checkBattery(): ExecutionResult {
        val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
            ?: return ExecutionResult.Failure("Battery service is unavailable.")

        val level = batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        val chargingText = if (batteryManager.isCharging) "and charging" else "and not charging"
        return if (level in 0..100) {
            ExecutionResult.Success("Battery is at $level% $chargingText.")
        } else {
            ExecutionResult.Failure("Could not read battery level.")
        }
    }

    fun checkStorage(): ExecutionResult {
        return try {
            val stat = StatFs(Environment.getDataDirectory().path)
            val availableGb = stat.availableBytes / (1024.0 * 1024.0 * 1024.0)
            val totalGb = stat.totalBytes / (1024.0 * 1024.0 * 1024.0)
            ExecutionResult.Success(
                String.format(
                    Locale.US,
                    "%.1f GB free out of %.1f GB total internal storage.",
                    availableGb,
                    totalGb
                )
            )
        } catch (e: Exception) {
            ExecutionResult.Failure("Could not read storage info: ${e.message ?: "Unknown error"}")
        }
    }

    fun checkWifiStatus(): ExecutionResult {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return ExecutionResult.Failure("Connectivity service is unavailable.")

        val network = cm.activeNetwork
            ?: return ExecutionResult.Success("No active network connection.")
        val caps = cm.getNetworkCapabilities(network)
            ?: return ExecutionResult.Success("Network capabilities unavailable.")

        val isWifi = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
        val isCellular = caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)

        val ipAddress = cm.getLinkProperties(network)?.linkAddresses
            ?.firstOrNull { it.address is Inet4Address && !it.address.isLoopbackAddress }
            ?.address?.hostAddress

        val transportLabel = when {
            isWifi -> "Connected to Wi-Fi"
            isCellular -> "Connected to mobile data"
            else -> "Connected to network"
        }
        return if (ipAddress != null) {
            ExecutionResult.Success("$transportLabel. IP address is $ipAddress.")
        } else {
            ExecutionResult.Success("$transportLabel.")
        }
    }

    fun setRingerMode(target: RingerModeTarget): ExecutionResult {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return ExecutionResult.Failure("Audio service is unavailable.")
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager

        if (target == RingerModeTarget.SILENT &&
            notificationManager != null &&
            !notificationManager.isNotificationPolicyAccessGranted
        ) {
            return try {
                val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                ExecutionResult.Failure("Please grant Do Not Disturb access in Settings to enable Silent mode.")
            } catch (_: Exception) {
                ExecutionResult.Failure("Silent mode requires Do Not Disturb permission in Settings.")
            }
        }

        return try {
            val mode = when (target) {
                RingerModeTarget.SILENT -> AudioManager.RINGER_MODE_SILENT
                RingerModeTarget.VIBRATE -> AudioManager.RINGER_MODE_VIBRATE
                RingerModeTarget.NORMAL -> AudioManager.RINGER_MODE_NORMAL
            }
            audioManager.ringerMode = mode
            val label = when (target) {
                RingerModeTarget.SILENT -> "Phone set to Silent mode."
                RingerModeTarget.VIBRATE -> "Phone set to Vibrate mode."
                RingerModeTarget.NORMAL -> "Phone set to Ring mode."
            }
            ExecutionResult.Success(label)
        } catch (e: SecurityException) {
            ExecutionResult.Failure("Ringer change requires Do Not Disturb permission.")
        } catch (e: Exception) {
            ExecutionResult.Failure("Could not change ringer mode: ${e.message ?: "Unknown error"}")
        }
    }

    fun tellTime(): ExecutionResult {
        val formatted = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
        return ExecutionResult.Success("The current time is $formatted.")
    }

    fun tellDate(): ExecutionResult {
        val formatted = SimpleDateFormat("EEEE, dd MMMM yyyy", Locale.getDefault()).format(Date())
        return ExecutionResult.Success("Today is $formatted.")
    }

    fun sendMediaKey(keyCode: Int, successMessage: String): ExecutionResult {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return ExecutionResult.Failure("Audio service is unavailable.")

        return try {
            val eventTime = SystemClock.uptimeMillis()
            audioManager.dispatchMediaKeyEvent(KeyEvent(eventTime, eventTime, KeyEvent.ACTION_DOWN, keyCode, 0))
            audioManager.dispatchMediaKeyEvent(KeyEvent(eventTime, eventTime, KeyEvent.ACTION_UP, keyCode, 0))
            ExecutionResult.Success(successMessage)
        } catch (e: Exception) {
            ExecutionResult.Failure("Could not control media playback: ${e.message ?: "Unknown error"}")
        }
    }

    fun readClipboard(): ExecutionResult {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            ?: return ExecutionResult.Failure("Clipboard service is unavailable.")
        val clip = cm.primaryClip
        val text = if (clip != null && clip.itemCount > 0) {
            clip.getItemAt(0).coerceToText(context)?.toString()?.trim().orEmpty()
        } else {
            ""
        }
        return if (text.isNotEmpty()) {
            ExecutionResult.Success("Clipboard says: $text")
        } else {
            ExecutionResult.Success("Your clipboard is empty.")
        }
    }

    fun flipCoin(): ExecutionResult {
        val outcome = if (Random.nextBoolean()) "Heads" else "Tails"
        return ExecutionResult.Success("Coin landed on $outcome.")
    }

    fun rollDice(): ExecutionResult {
        val roll = Random.nextInt(1, 7)
        return ExecutionResult.Success("You rolled a $roll.")
    }

    fun randomNumber(min: Int, max: Int): ExecutionResult {
        val value = Random.nextInt(min, max + 1)
        return ExecutionResult.Success("Random number between $min and $max is $value.")
    }

    fun setDoNotDisturb(enabled: Boolean): ExecutionResult {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return ExecutionResult.Failure("Notification service is unavailable.")

        if (!nm.isNotificationPolicyAccessGranted) {
            return try {
                val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                ExecutionResult.Failure("Please grant Do Not Disturb access in Settings first.")
            } catch (_: Exception) {
                ExecutionResult.Failure("Do Not Disturb permission is required in Settings.")
            }
        }

        return try {
            nm.setInterruptionFilter(
                if (enabled) NotificationManager.INTERRUPTION_FILTER_PRIORITY
                else NotificationManager.INTERRUPTION_FILTER_ALL
            )
            ExecutionResult.Success(if (enabled) "Do Not Disturb turned on." else "Do Not Disturb turned off.")
        } catch (e: Exception) {
            ExecutionResult.Failure("Could not update Do Not Disturb: ${e.message ?: "Unknown error"}")
        }
    }
}

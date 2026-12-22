package com.voiceos.app.core.device

import android.app.DownloadManager
import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import android.provider.MediaStore
import android.provider.Settings

class SettingsController(private val context: Context) {

    fun openWifiSettings(): ExecutionResult =
        launchIntent(Intent(Settings.ACTION_WIFI_SETTINGS), "Wi-Fi settings opened.")

    fun openBluetoothSettings(): ExecutionResult =
        launchIntent(Intent(Settings.ACTION_BLUETOOTH_SETTINGS), "Bluetooth settings opened.")

    fun openDisplaySettings(): ExecutionResult =
        launchIntent(Intent(Settings.ACTION_DISPLAY_SETTINGS), "Display settings opened.")

    fun openSoundSettings(): ExecutionResult =
        launchIntent(Intent(Settings.ACTION_SOUND_SETTINGS), "Sound settings opened.")

    fun openAppSettings(): ExecutionResult {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
        }
        return launchIntent(intent, "VoiceOS app settings opened.")
    }

    fun openSystemSettings(): ExecutionResult =
        launchIntent(Intent(Settings.ACTION_SETTINGS), "Phone settings opened.")

    fun openHotspotSettings(): ExecutionResult {
        val intent = Intent(Settings.ACTION_WIRELESS_SETTINGS)
        return launchIntent(intent, "Wireless & hotspot settings opened.")
    }

    fun openBatterySettings(): ExecutionResult =
        launchIntent(Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS), "Battery settings opened.")

    fun openLocationSettings(): ExecutionResult =
        launchIntent(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS), "Location settings opened.")

    fun openStorageSettings(): ExecutionResult =
        launchIntent(Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS), "Storage settings opened.")

    fun addCalendarEvent(title: String): ExecutionResult {
        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, title)
        }
        return launchIntent(intent, "Opening calendar to add \"$title\".")
    }

    fun openCamera(): ExecutionResult =
        launchIntent(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA), "Camera opened.")

    fun takeSelfie(): ExecutionResult {
        val intent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply {
            putExtra("android.intent.extras.CAMERA_FACING", 1)
            putExtra("android.intent.extra.USE_FRONT_CAMERA", true)
        }
        return launchIntent(intent, "Front camera opened for selfie.")
    }

    fun recordVideo(): ExecutionResult =
        launchIntent(Intent(MediaStore.ACTION_VIDEO_CAPTURE), "Video camera opened.")

    fun searchInApp(target: com.voiceos.app.core.commands.InAppSearchTarget, query: String): ExecutionResult {
        val encoded = Uri.encode(query)
        return when (target) {
            com.voiceos.app.core.commands.InAppSearchTarget.YOUTUBE -> {
                val ytUrl = "https://www.youtube.com/results?search_query=$encoded"
                val ytAppIntent = Intent(Intent.ACTION_VIEW, Uri.parse(ytUrl)).apply {
                    setPackage("com.google.android.youtube")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                if (ytAppIntent.resolveActivity(context.packageManager) != null) {
                    launchIntent(ytAppIntent, "Searching YouTube for \"$query\".")
                } else {
                    openUrl(ytUrl, "Searching YouTube for \"$query\".")
                }
            }
            com.voiceos.app.core.commands.InAppSearchTarget.SPOTIFY -> {
                val spotifyIntent = Intent(Intent.ACTION_VIEW, Uri.parse("spotify:search:$encoded")).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                if (spotifyIntent.resolveActivity(context.packageManager) != null) {
                    launchIntent(spotifyIntent, "Searching Spotify for \"$query\".")
                } else {
                    openUrl("https://open.spotify.com/search/$encoded", "Searching Spotify web for \"$query\".")
                }
            }
            com.voiceos.app.core.commands.InAppSearchTarget.AMAZON -> {
                openUrl("https://www.amazon.in/s?k=$encoded", "Searching Amazon for \"$query\".")
            }
            com.voiceos.app.core.commands.InAppSearchTarget.PLAY_STORE -> {
                val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://search?q=$encoded")).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                if (marketIntent.resolveActivity(context.packageManager) != null) {
                    launchIntent(marketIntent, "Searching Play Store for \"$query\".")
                } else {
                    openUrl("https://play.google.com/store/search?q=$encoded", "Searching Play Store for \"$query\".")
                }
            }
        }
    }

    fun navigateTo(destination: String): ExecutionResult {
        val navIntent = Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=${Uri.encode(destination)}")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return if (navIntent.resolveActivity(context.packageManager) != null) {
            launchIntent(navIntent, "Starting navigation to $destination.")
        } else {
            openUrl(
                "https://www.google.com/maps/dir/?api=1&destination=${Uri.encode(destination)}",
                "Opening directions to $destination."
            )
        }
    }

    fun findNearby(place: String): ExecutionResult {
        val geoIntent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=${Uri.encode(place)}")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return if (geoIntent.resolveActivity(context.packageManager) != null) {
            launchIntent(geoIntent, "Searching nearby $place on Maps.")
        } else {
            openUrl(
                "https://www.google.com/maps/search/${Uri.encode(place)}",
                "Searching nearby $place."
            )
        }
    }

    fun openDownloads(): ExecutionResult {
        val downloadsIntent = Intent(DownloadManager.ACTION_VIEW_DOWNLOADS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return if (downloadsIntent.resolveActivity(context.packageManager) != null) {
            launchIntent(downloadsIntent, "Downloads opened.")
        } else {
            val fallback = Intent(Intent.ACTION_GET_CONTENT).apply {
                type = "*/*"
                addCategory(Intent.CATEGORY_OPENABLE)
            }
            launchIntent(fallback, "File browser opened.")
        }
    }

    fun searchWeb(query: String): ExecutionResult {
        val searchIntent = Intent(Intent.ACTION_WEB_SEARCH).apply {
            putExtra(SearchManager.QUERY, query)
        }
        if (searchIntent.resolveActivity(context.packageManager) != null) {
            return launchIntent(searchIntent, "Searching Google for \"$query\".")
        }
        val browserUrl = "https://www.google.com/search?q=${Uri.encode(query)}"
        return openUrl(browserUrl, "Searching Google for \"$query\".")
    }

    fun openUrl(url: String, successMsg: String = "Opening $url"): ExecutionResult {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        return launchIntent(intent, successMsg)
    }

    private fun launchIntent(intent: Intent, successMessage: String): ExecutionResult {
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
                ExecutionResult.Success(successMessage)
            } else {
                ExecutionResult.Failure("No compatible app found for this action.")
            }
        } catch (e: Exception) {
            ExecutionResult.Failure("Unable to complete action: ${e.message ?: "Unknown error"}")
        }
    }
}

package com.voiceos.app.core.device

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import java.util.Locale

class AppLauncher(private val context: Context) {

    private val knownPackages = mapOf(
        "youtube" to ("com.google.android.youtube" to "YouTube"),
        "whatsapp" to ("com.whatsapp" to "WhatsApp"),
        "instagram" to ("com.instagram.android" to "Instagram"),
        "chrome" to ("com.android.chrome" to "Chrome"),
        "google maps" to ("com.google.android.apps.maps" to "Maps"),
        "maps" to ("com.google.android.apps.maps" to "Maps"),
        "calculator" to ("com.google.android.calculator" to "Calculator"),
        "spotify" to ("com.spotify.music" to "Spotify"),
        "gmail" to ("com.google.android.gm" to "Gmail"),
        "play store" to ("com.android.vending" to "Play Store")
    )

    @Volatile
    private var cachedApps: List<Pair<String, String>>? = null // lowerLabel -> packageName

    fun warmUpCache() {
        if (cachedApps == null) {
            refreshCache()
        }
    }

    private fun refreshCache(): List<Pair<String, String>> {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val list = pm.queryIntentActivities(mainIntent, PackageManager.MATCH_ALL).mapNotNull { info ->
            val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
            val label = info.loadLabel(pm).toString().trim()
            if (label.isEmpty()) null else label.lowercase(Locale.ROOT) to pkg
        }
        cachedApps = list
        return list
    }

    fun launchApp(appName: String): ExecutionResult {
        val target = appName.trim().lowercase(Locale.ROOT)
        if (target.isEmpty()) {
            return ExecutionResult.Failure("Please specify which app to open.")
        }

        val pm = context.packageManager

        // 1. Instant O(1) fast-path for common apps (avoids querying all installed APKs)
        knownPackages[target]?.let { (pkg, display) ->
            pm.getLaunchIntentForPackage(pkg)?.let { intent ->
                return startAppIntent(intent, display)
            }
        }

        // 2. Check cached app list (or refresh if missing)
        val apps = cachedApps ?: refreshCache()
        val match = findInList(apps, target) ?: findInList(refreshCache(), target)
            ?: return ExecutionResult.Failure("\"$appName\" is not installed on this device.")

        val launchIntent = pm.getLaunchIntentForPackage(match.second)
            ?: return ExecutionResult.Failure("\"$appName\" cannot be launched.")

        return startAppIntent(launchIntent, appName.replaceFirstChar { it.uppercase() })
    }

    private fun findInList(apps: List<Pair<String, String>>, target: String): Pair<String, String>? {
        return apps.firstOrNull { it.first == target }
            ?: apps.firstOrNull { it.first.contains(target) || target.contains(it.first) }
    }

    private fun startAppIntent(intent: Intent, displayLabel: String): ExecutionResult {
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            context.startActivity(intent)
            ExecutionResult.Success("$displayLabel opened.")
        } catch (e: Exception) {
            ExecutionResult.Failure("Failed to open $displayLabel: ${e.message ?: "Unknown error"}")
        }
    }
}

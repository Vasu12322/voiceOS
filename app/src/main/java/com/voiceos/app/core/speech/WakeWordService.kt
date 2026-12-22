package com.voiceos.app.core.speech

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.voiceos.app.MainActivity
import com.voiceos.app.core.device.FlashlightController
import com.voiceos.app.data.VoiceSettings
import com.voiceos.app.data.VoiceSettingsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer
import org.vosk.android.StorageService
import kotlin.math.abs

class WakeWordService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var listenJob: Job? = null
    private var voskModel: Model? = null
    private var shakeDetector: ShakeDetector? = null
    private var flashlightOn = false
    private var currentWakeWord: String = VoiceSettings.DEFAULT_WAKE_WORD
    @Volatile
    private var isRunning = false
    @Volatile
    private var lastTriggerTimeMs = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopSelfCleanly()
                return START_NOT_STICKY
            }
            ACTION_UPDATE_WAKE_WORD -> {
                currentWakeWord = intent.getStringExtra(EXTRA_WAKE_WORD)?.trim()
                    ?.takeIf { it.isNotEmpty() } ?: currentWakeWord
                updateBackgroundShake(intent.getBooleanExtra(EXTRA_BG_SHAKE, false))
                updateNotification()
                return START_STICKY
            }
            else -> {
                currentWakeWord = intent?.getStringExtra(EXTRA_WAKE_WORD)?.trim()
                    ?.takeIf { it.isNotEmpty() } ?: currentWakeWord
                val bgShake = intent?.getBooleanExtra(EXTRA_BG_SHAKE, false) ?: false

                if (!hasMicPermission()) {
                    WakeWordBus.updateStatus(
                        WakeWordStatus.ERROR,
                        "Microphone permission is required for offline wake-word listening."
                    )
                    stopSelf()
                    return START_NOT_STICKY
                }

                ensureNotificationChannel()
                startForegroundWithNotification()
                updateBackgroundShake(bgShake)

                if (!isRunning) {
                    isRunning = true
                    WakeWordBus.updateStatus(WakeWordStatus.STARTING, "Loading offline Vosk model...")
                    initAndStartOfflineLoop()
                } else {
                    updateNotification()
                }
                return START_STICKY
            }
        }
    }

    private fun updateBackgroundShake(enabled: Boolean) {
        if (enabled && shakeDetector == null) {
            val flashlight = FlashlightController(applicationContext)
            shakeDetector = ShakeDetector(applicationContext, requiredShakes = 3) {
                flashlightOn = !flashlightOn
                flashlight.setFlashlight(flashlightOn)
                if (VoiceSettingsStore(applicationContext).load().soundAndHapticsEnabled) {
                    SoundAndHapticHelper.vibratePulse(applicationContext, 60L)
                }
            }.also { it.start() }
        } else if (!enabled && shakeDetector != null) {
            shakeDetector?.stop()
            shakeDetector = null
        }
    }

    private fun initAndStartOfflineLoop() {
        StorageService.unpack(
            this,
            "model-en-us",
            "model",
            { model ->
                if (!isRunning) {
                    model.close()
                    return@unpack
                }
                voskModel = model
                WakeWordBus.updateStatus(WakeWordStatus.ACTIVE)
                startAudioLoop(model)
            },
            { exception ->
                WakeWordBus.updateStatus(
                    WakeWordStatus.UNAVAILABLE,
                    "Offline model failed to load: ${exception.message ?: "Unknown error"}"
                )
                stopSelfCleanly()
            }
        )
    }

    @SuppressLint("MissingPermission")
    private fun startAudioLoop(model: Model) {
        listenJob?.cancel()
        listenJob = serviceScope.launch {
            val sampleRate = 16000
            val minBuffer = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val audioRecord = AudioRecord(
                MediaRecorder.AudioSource.VOICE_RECOGNITION,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuffer * 2
            )

            if (audioRecord.state != AudioRecord.STATE_INITIALIZED) {
                WakeWordBus.updateStatus(
                    WakeWordStatus.ERROR,
                    "Could not initialize microphone for offline wake word."
                )
                audioRecord.release()
                stopSelfCleanly()
                return@launch
            }

            val recognizer = Recognizer(model, sampleRate.toFloat())
            val buffer = ShortArray(2048)
            var activeHoldFrames = 0

            try {
                audioRecord.startRecording()
                while (isActive && isRunning) {
                    val read = audioRecord.read(buffer, 0, buffer.size)
                    if (read <= 0) continue

                    // Low-power RMS silence gating: skip Vosk inference when room is quiet
                    val peak = maxAmplitude(buffer, read)
                    if (peak > SILENCE_AMPLITUDE_THRESHOLD) {
                        activeHoldFrames = 14 // keep Vosk active ~1.8s after speech
                    } else if (activeHoldFrames > 0) {
                        activeHoldFrames--
                    } else {
                        continue
                    }

                    val isFinal = recognizer.acceptWaveForm(buffer, read)
                    val jsonStr = if (isFinal) recognizer.result else recognizer.partialResult
                    val field = if (isFinal) "text" else "partial"
                    val spoken = parseJsonField(jsonStr, field)

                    if (spoken.isNotEmpty()) {
                        val detection = WakeWordMatcher.match(spoken, currentWakeWord)
                        if (detection != null) {
                            val now = System.currentTimeMillis()
                            if (now - lastTriggerTimeMs > 1800L) {
                                if (detection is WakeWordDetection.WakeOnly || isFinal) {
                                    lastTriggerTimeMs = now
                                    recognizer.reset()
                                    if (VoiceSettingsStore(applicationContext).load().soundAndHapticsEnabled) {
                                        SoundAndHapticHelper.playSciFiChime()
                                        SoundAndHapticHelper.vibratePulse(applicationContext, 50L)
                                    }
                                    wakeAppIfClosed(detection)
                                    WakeWordBus.emitDetection(detection)
                                    if (detection is WakeWordDetection.WakeOnly) {
                                        delay(2500L)
                                    }
                                }
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                if (isRunning) {
                    WakeWordBus.updateStatus(
                        WakeWordStatus.ERROR,
                        "Offline wake-word stopped: ${e.message ?: "Audio error"}"
                    )
                }
            } finally {
                try {
                    audioRecord.stop()
                } catch (_: Exception) {
                }
                audioRecord.release()
                recognizer.close()
            }
        }
    }

    private fun wakeAppIfClosed(detection: WakeWordDetection) {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (detection is WakeWordDetection.WakeOnly) {
                putExtra(MainActivity.EXTRA_START_LISTENING, true)
            }
        }
        startActivity(intent)
    }

    private fun maxAmplitude(buffer: ShortArray, count: Int): Int {
        var max = 0
        for (i in 0 until count step 4) {
            val v = abs(buffer[i].toInt())
            if (v > max) max = v
        }
        return max
    }

    private fun parseJsonField(json: String, field: String): String {
        return try {
            JSONObject(json).optString(field, "").trim()
        } catch (_: Exception) {
            ""
        }
    }

    private fun startForegroundWithNotification() {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun updateNotification() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        manager.notify(NOTIFICATION_ID, buildNotification())
    }

    private fun buildNotification(): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, WakeWordService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Luma Low-Power Wake Word")
            .setContentText("Listening offline for \"$currentWakeWord\"")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setOngoing(true)
            .setContentIntent(openAppIntent)
            .addAction(android.R.drawable.ic_media_pause, "Stop", stopIntent)
            .build()
    }

    private fun ensureNotificationChannel() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "VoiceOS Wake Word",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Persistent notification while VoiceOS is listening offline for your wake word."
        }
        manager.createNotificationChannel(channel)
    }

    private fun stopSelfCleanly() {
        isRunning = false
        listenJob?.cancel()
        listenJob = null
        shakeDetector?.stop()
        shakeDetector = null
        voskModel?.close()
        voskModel = null
        WakeWordBus.updateStatus(WakeWordStatus.OFF)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun hasMicPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

    override fun onDestroy() {
        isRunning = false
        listenJob?.cancel()
        shakeDetector?.stop()
        shakeDetector = null
        voskModel?.close()
        voskModel = null
        serviceScope.cancel()
        if (WakeWordBus.status.value != WakeWordStatus.ERROR &&
            WakeWordBus.status.value != WakeWordStatus.UNAVAILABLE
        ) {
            WakeWordBus.updateStatus(WakeWordStatus.OFF)
        }
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.voiceos.app.action.WAKE_WORD_START"
        const val ACTION_STOP = "com.voiceos.app.action.WAKE_WORD_STOP"
        const val ACTION_UPDATE_WAKE_WORD = "com.voiceos.app.action.WAKE_WORD_UPDATE"
        const val EXTRA_WAKE_WORD = "extra_wake_word"
        const val EXTRA_LANGUAGE_TAG = "extra_language_tag"
        const val EXTRA_BG_SHAKE = "extra_bg_shake"
        private const val SILENCE_AMPLITUDE_THRESHOLD = 420
        private const val CHANNEL_ID = "voiceos_wake_word"
        private const val NOTIFICATION_ID = 1001
    }
}

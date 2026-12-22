package com.voiceos.app.core.device

import android.content.Context
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager

class FlashlightController(private val context: Context) {

    fun setFlashlight(enabled: Boolean): ExecutionResult {
        if (!context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)) {
            return ExecutionResult.Failure("Flashlight hardware is not available on this device.")
        }

        val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            ?: return ExecutionResult.Failure("Camera service is unavailable.")

        return try {
            val cameraId = cameraManager.cameraIdList.firstOrNull { id ->
                val characteristics = cameraManager.getCameraCharacteristics(id)
                characteristics.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return ExecutionResult.Failure("No camera with a flash unit was found.")

            cameraManager.setTorchMode(cameraId, enabled)
            ExecutionResult.Success(
                if (enabled) "Flashlight turned on." else "Flashlight turned off."
            )
        } catch (e: SecurityException) {
            ExecutionResult.Failure("Camera permission is required to control the flashlight on this device.")
        } catch (e: Exception) {
            ExecutionResult.Failure("Could not toggle flashlight: ${e.message ?: "Hardware error"}")
        }
    }
}

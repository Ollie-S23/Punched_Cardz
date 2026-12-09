package com.example.punched_cardz.morse

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import kotlinx.coroutines.delay

/**
 * Blinks the phone's flashlight in Morse. Uses CameraManager.setTorchMode, which switches the
 * flash unit without opening the camera.
 */
object MorseTorch {
    /** Id of a camera that has a flash (back camera preferred), or null if the phone has none. */
    fun cameraId(context: Context): String? = runCatching {
        val manager = context.getSystemService(CameraManager::class.java)
        val withFlash = manager.cameraIdList.filter {
            manager.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        }
        withFlash.firstOrNull {
            manager.getCameraCharacteristics(it).get(CameraCharacteristics.LENS_FACING) ==
                CameraCharacteristics.LENS_FACING_BACK
        } ?: withFlash.firstOrNull()
    }.getOrNull()

    /**
     * Plays [events] (isOn, lengthInDots) with each dot lasting [dotMillis]. Always leaves the torch
     * off afterwards, including when the caller is cancelled. Throws if the torch can't be used
     * (for example when another app is using the camera).
     */
    suspend fun blink(context: Context, events: List<Pair<Boolean, Int>>, dotMillis: Long) {
        val manager = context.getSystemService(CameraManager::class.java)
        val id = cameraId(context) ?: throw IllegalStateException("No flashlight on this device")
        try {
            for ((on, units) in events) {
                manager.setTorchMode(id, on)
                delay(units * dotMillis)
            }
        } finally {
            runCatching { manager.setTorchMode(id, false) }
        }
    }
}

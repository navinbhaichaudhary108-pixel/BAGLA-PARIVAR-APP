package com.example.domain

import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.os.Build
import android.provider.Settings
import android.webkit.JavascriptInterface
import com.example.data.AppLanguage

/**
 * Hardware & Quick-Settings Bridge (`AndroidAgentBridge`) for the AI Agent Super-Assistant.
 *
 * Works both directly from native Jetpack Compose Confirmation Cards and can be attached to any
 * WebView via `webView.addJavascriptInterface(AndroidAgentBridge(context), "AndroidAgentBridge")`.
 */
class AndroidAgentBridge(
    private val context: Context
) {
    private val appContext = context.applicationContext

    @JavascriptInterface
    fun toggleFlashlight(enable: Boolean): String {
        val result = setTorchEnabled(enable)
        return result.second
    }

    fun setTorchEnabled(
        enable: Boolean,
        language: AppLanguage = AppLanguage.GUJARATI
    ): Pair<Boolean, String> {
        val isGu = language == AppLanguage.GUJARATI
        return runCatching {
            val camMgr = appContext.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
                ?: return false to if (isGu) "કેમેરા ફ્લેશલાઇટ સેવા ઉપલબ્ધ નથી." else "Camera flashlight service unavailable."
            val torchCameraId = camMgr.cameraIdList.firstOrNull { id ->
                val chars = camMgr.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val lens = chars.get(CameraCharacteristics.LENS_FACING)
                hasFlash && lens == CameraCharacteristics.LENS_FACING_BACK
            } ?: camMgr.cameraIdList.firstOrNull { id ->
                camMgr.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return false to if (isGu) "આ ફોનમાં ટોર્ચ ફ્લેશ મળી નથી." else "No torch flash found on this device."

            camMgr.setTorchMode(torchCameraId, enable)
            val msg = if (enable) {
                if (isGu) "🔦 ટોર્ચ (ફ્લેશલાઇટ) ચાલુ થઈ ગઈ છે." else "🔦 Flashlight turned ON."
            } else {
                if (isGu) "🔦 ટોર્ચ (ફ્લેશલાઇટ) બંધ થઈ ગઈ છે." else "🔦 Flashlight turned OFF."
            }
            true to msg
        }.getOrElse { err ->
            false to if (isGu) {
                "ટોર્ચ બદલવામાં મુશ્કેલી આવી: ${err.localizedMessage ?: "Permission/Hardware check"}"
            } else {
                "Could not toggle flashlight: ${err.localizedMessage ?: "Check hardware"}"
            }
        }
    }

    @JavascriptInterface
    fun setRingerMode(mode: String): String =
        updateRingerMode(mode).second

    fun updateRingerMode(
        mode: String,
        language: AppLanguage = AppLanguage.GUJARATI
    ): Pair<Boolean, String> {
        val isGu = language == AppLanguage.GUJARATI
        val normalized = mode.trim().uppercase()
        return runCatching {
            val audio = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                ?: return false to if (isGu) "ઓડિયો કંટ્રોલ ઉપલબ્ધ નથી." else "Audio service unavailable."

            when (normalized) {
                "SILENT", "MUTE" -> {
                    audio.ringerMode = AudioManager.RINGER_MODE_SILENT
                    true to if (isGu) "🔕 ફોન સાયલન્ટ મોડ પર મૂકાઈ ગયો છે." else "🔕 Phone set to Silent mode."
                }
                "VIBRATE" -> {
                    audio.ringerMode = AudioManager.RINGER_MODE_VIBRATE
                    true to if (isGu) "📳 ફોન વાઇબ્રેટ મોડ પર મૂકાઈ ગયો છે." else "📳 Phone set to Vibrate mode."
                }
                else -> {
                    audio.ringerMode = AudioManager.RINGER_MODE_NORMAL
                    true to if (isGu) "🔔 ફોન રિંગર (Normal) મોડ પર ચાલુ થઈ ગયો છે." else "🔔 Phone ringer set to Normal mode."
                }
            }
        }.getOrElse {
            openQuickSetting("VOLUME", language)
            false to if (isGu) {
                "સાયલન્ટ મોડ માટે સિસ્ટમ Do Not Disturb પરવાનગી જરૂરી છે — સાઉન્ડ સેટિંગ્સ ખોલ્યા છે."
            } else {
                "Do Not Disturb access is required for Silent mode — opened Sound Settings."
            }
        }
    }

    @JavascriptInterface
    fun adjustVolume(action: String): String =
        updateVolume(action).second

    fun updateVolume(
        action: String,
        language: AppLanguage = AppLanguage.GUJARATI
    ): Pair<Boolean, String> {
        val isGu = language == AppLanguage.GUJARATI
        val upper = action.trim().uppercase()
        return runCatching {
            val audio = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                ?: return false to if (isGu) "ઓડિયો કંટ્રોલ ઉપલબ્ધ નથી." else "Audio service unavailable."
            val stream = AudioManager.STREAM_MUSIC
            val flags = AudioManager.FLAG_SHOW_UI
            when (upper) {
                "UP", "LOUDER", "INCREASE" -> {
                    audio.adjustStreamVolume(stream, AudioManager.ADJUST_RAISE, flags)
                    true to if (isGu) "🔊 વોલ્યુમ વધારવામાં આવ્યું." else "🔊 Volume increased."
                }
                "DOWN", "LOWER", "DECREASE" -> {
                    audio.adjustStreamVolume(stream, AudioManager.ADJUST_LOWER, flags)
                    true to if (isGu) "🔉 વોલ્યુમ ઘટાડવામાં આવ્યું." else "🔉 Volume decreased."
                }
                "MAX", "FULL" -> {
                    val max = audio.getStreamMaxVolume(stream)
                    audio.setStreamVolume(stream, max, flags)
                    true to if (isGu) "🔊 વોલ્યુમ ફૂલ (100%) સેટ થયું." else "🔊 Volume set to maximum."
                }
                "MUTE" -> {
                    audio.adjustStreamVolume(stream, AudioManager.ADJUST_MUTE, flags)
                    true to if (isGu) "🔇 મીડિયા વોલ્યુમ મ્યૂટ થયું." else "🔇 Media volume muted."
                }
                else -> {
                    audio.adjustStreamVolume(stream, AudioManager.ADJUST_UNMUTE, flags)
                    true to if (isGu) "🔊 મીડિયા અવાજ ચાલુ થયો." else "🔊 Media sound unmuted."
                }
            }
        }.getOrElse {
            false to if (isGu) "વોલ્યુમ બદલવામાં ભૂલ આવી." else "Unable to adjust volume."
        }
    }

    @JavascriptInterface
    fun openQuickSetting(target: String): String =
        openQuickSetting(target, AppLanguage.GUJARATI).second

    fun openQuickSetting(
        target: String,
        language: AppLanguage = AppLanguage.GUJARATI
    ): Pair<Boolean, String> {
        val isGu = language == AppLanguage.GUJARATI
        val upper = target.trim().uppercase()
        val intentAction = when (upper) {
            "WIFI", "INTERNET" -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                Settings.Panel.ACTION_WIFI
            } else {
                Settings.ACTION_WIFI_SETTINGS
            }
            "BLUETOOTH" -> Settings.ACTION_BLUETOOTH_SETTINGS
            "BRIGHTNESS", "DISPLAY" -> Settings.ACTION_DISPLAY_SETTINGS
            "LOCATION", "GPS" -> Settings.ACTION_LOCATION_SOURCE_SETTINGS
            "VOLUME", "SOUND" -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                Settings.Panel.ACTION_VOLUME
            } else {
                Settings.ACTION_SOUND_SETTINGS
            }
            "AIRPLANE" -> Settings.ACTION_AIRPLANE_MODE_SETTINGS
            else -> Settings.ACTION_SETTINGS
        }
        val opened = runCatching {
            val intent = Intent(intentAction).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrElse {
            val fallback = when (upper) {
                "WIFI", "INTERNET" -> Settings.ACTION_WIFI_SETTINGS
                "VOLUME", "SOUND" -> Settings.ACTION_SOUND_SETTINGS
                else -> Settings.ACTION_SETTINGS
            }
            runCatching {
                context.startActivity(Intent(fallback).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                true
            }.getOrDefault(false)
        }
        val label = when (upper) {
            "WIFI", "INTERNET" -> if (isGu) "Wi-Fi સેટિંગ્સ" else "Wi-Fi Settings"
            "BLUETOOTH" -> if (isGu) "Bluetooth સેટિંગ્સ" else "Bluetooth Settings"
            "BRIGHTNESS", "DISPLAY" -> if (isGu) "બ્રાઇટનેસ અને ડિસ્પ્લે સેટિંગ્સ" else "Display & Brightness Settings"
            "LOCATION", "GPS" -> if (isGu) "લોકેશન (GPS) સેટિંગ્સ" else "Location Settings"
            "VOLUME", "SOUND" -> if (isGu) "સાઉન્ડ અને વોલ્યુમ પેનલ" else "Sound & Volume Panel"
            else -> if (isGu) "ફોન સેટિંગ્સ" else "Phone Settings"
        }
        return if (opened) {
            true to if (isGu) "⚙️ $label ખોલવામાં આવ્યા છે." else "⚙️ Opened $label."
        } else {
            false to if (isGu) "$label ખોલી શકાયા નથી." else "Unable to open $label."
        }
    }
}

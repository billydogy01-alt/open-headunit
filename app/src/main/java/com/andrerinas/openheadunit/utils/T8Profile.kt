package com.andrerinas.openheadunit.utils

import android.content.Context
import android.os.Build
import com.andrerinas.openheadunit.connection.wifi.WifiLauncherMode
import java.util.Locale

/** One-time defaults for Allwinner T8 car radios: wireless AA, autostart, auto-reconnect, H.264. */
object T8Profile {
    private const val PREFS = "t8_profile"
    private const val KEY_APPLIED = "applied-v1"
    // sun8iw6 = A83T/T8 platform; sun8iw11 = R40/T3 boards sold as "T8"; astar / t8_p = vendor board names.
    private val MARKERS = listOf("sun8iw6", "sun8iw11", "astar", "t8_p")

    fun matches(ids: String): Boolean = ids.lowercase(Locale.ROOT).let { s -> MARKERS.any { it in s } }

    fun isAllwinnerT8(): Boolean =
        matches(listOf(Build.HARDWARE, Build.BOARD, Build.DEVICE, Build.PRODUCT).joinToString(" "))

    fun applyOnce(context: Context) {
        if (!isAllwinnerT8()) return
        val flags = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (flags.getBoolean(KEY_APPLIED, false)) return
        try {
            val s = Settings(context)
            if (s.onboardingVersion > 0) return // user already set things up: never override
            s.connectionModes = setOf(Settings.ConnectionMode.WIFI)
            s.wifiConnectionMode = WifiLauncherMode.NATIVE
            s.autoStartOnBoot = true
            s.autoStartOnScreenOn = true
            s.autoConnectLastSession = true
            s.videoCodec = "H.264"
            Settings.syncAutoStartOnBootToDeviceStorage(context, true)
            Settings.syncAutoStartOnScreenOnToDeviceStorage(context, true)
            Settings.syncAutoStartOnUsbToDeviceStorage(context, false)
            flags.edit().putBoolean(KEY_APPLIED, true).apply()
            AppLog.i("T8Profile: applied (HW=${Build.HARDWARE} BOARD=${Build.BOARD})")
        } catch (e: Exception) {
            AppLog.w("T8Profile: not applied yet: ${e.message}")
        }
    }
}

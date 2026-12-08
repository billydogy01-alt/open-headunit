package com.andrerinas.openheadunit.utils

import android.content.Context
import android.os.Build
import com.andrerinas.openheadunit.connection.wifi.WifiLauncherMode
import java.util.Locale

/** One-time defaults for Allwinner T8 car radios: wireless AA, autostart, auto-reconnect, H.264. */
object T8Profile {
    private const val PREFS = "t8_profile"
    private const val KEY_APPLIED = "applied-v1"
    private const val KEY_BT_FIX = "bt-fix-v1"
    private const val KEY_PAIRED_SEEN = "paired-seen"
    // sun8iw6 = A83T/T8 platform; sun8iw11 = R40/T3 boards sold as "T8"; astar / t8_p = vendor board names.
    private val MARKERS = listOf("sun8iw6", "sun8iw11", "astar", "t8_p")

    fun matches(ids: String): Boolean = ids.lowercase(Locale.ROOT).let { s -> MARKERS.any { it in s } }

    fun isAllwinnerT8(): Boolean =
        matches(listOf(Build.HARDWARE, Build.BOARD, Build.DEVICE, Build.PRODUCT).joinToString(" "))

    // Vendor Bluetooth-module traces seen on TopWay/Allwinner units; tells "radio absent" from "module behind a daemon".
    private val BT_NODES = listOf(
        "/dev/goc_serial", "/dev/rf_serial", "/dev/zj_bt_serial", "/dev/auto_serial", "/dev/socket/zj_bt_socket",
        "/dev/ttyS1", "/dev/ttyS2", "/dev/ttyS3", "/dev/ttyS4", "/system/bin/gocsdk", "/system/bin/gocsdk_zj",
    )
    private val PROPS = listOf(
        "ro.hardware", "ro.board.platform", "ro.product.board", "ro.build.type", "bt.goc.type",
        "persist.bt.goc.type", "ro.bt.chip", "persist.sys.bt.module", "ro.adb.secure", "service.adb.tcp.port",
    )

    /** One log line answering "why does Native AA not reach the phone on this T8": BT radio, BT module, Wi-Fi Direct. */
    fun diagnostics(context: Context): String = try {
        val pm = context.packageManager
        @Suppress("DEPRECATION")
        val bt = android.bluetooth.BluetoothAdapter.getDefaultAdapter()
        val btState = when {
            !pm.hasSystemFeature(android.content.pm.PackageManager.FEATURE_BLUETOOTH) -> "no-feature"
            bt == null -> "no-adapter"
            else -> "state=${bt.state} name=${runCatching { bt.name }.getOrNull()} " +
                "bonded=${runCatching { bt.bondedDevices.size }.getOrElse { "?" }}"
        } + " radios=" + runCatching { BluetoothHelper.listBluetoothServices().joinToString("/") }.getOrElse { "?" } +
            " 5ghz=" + runCatching {
                (context.applicationContext.getSystemService(Context.WIFI_SERVICE) as android.net.wifi.WifiManager).is5GHzBandSupported
            }.getOrElse { "?" }
        describe(
            isT8 = isAllwinnerT8(),
            btState = btState,
            btSecureAddress = runCatching {
                android.provider.Settings.Secure.getString(context.contentResolver, "bluetooth_address")
            }.getOrNull(),
            wifiDirect = pm.hasSystemFeature(android.content.pm.PackageManager.FEATURE_WIFI_DIRECT),
            nodeExists = { java.io.File(it).exists() },
            property = { SystemProperties.get(it, "") ?: "" },
        )
    } catch (e: Exception) {
        "T8Diag: failed ${e.javaClass.simpleName}: ${e.message}"
    }

    internal fun describe(
        isT8: Boolean,
        btState: String,
        btSecureAddress: String?,
        wifiDirect: Boolean,
        nodeExists: (String) -> Boolean,
        property: (String) -> String,
    ): String {
        val nodes = BT_NODES.filter(nodeExists).ifEmpty { listOf("none") }.joinToString(",")
        val props = PROPS.joinToString(" ") { "$it=${property(it).ifEmpty { "-" }}" }
        return "T8Diag: t8=$isT8 bt[$btState addr=${btSecureAddress ?: "-"}] wifiDirect=$wifiDirect " +
            "btNodes=$nodes | $props | hw=${Build.HARDWARE} board=${Build.BOARD} product=${Build.PRODUCT}"
    }

    fun applyOnce(context: Context) {
        if (!isAllwinnerT8()) return
        AppLog.i(diagnostics(context)) // binder + reflection: only T8s pay for it on the main thread
        val flags = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        applyBluetoothFix(context, flags)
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
            // T8 Wi-Fi is usually 2.4 GHz only and API 28 cannot pick the P2P band: 1080p dies there, 480p holds.
            s.resolutionId = Settings.Resolution._800x480.id
            Settings.syncAutoStartOnBootToDeviceStorage(context, true)
            Settings.syncAutoStartOnScreenOnToDeviceStorage(context, true)
            Settings.syncAutoStartOnUsbToDeviceStorage(context, false)
            flags.edit().putBoolean(KEY_APPLIED, true).apply()
            AppLog.i("T8Profile: applied (HW=${Build.HARDWARE} BOARD=${Build.BOARD})")
        } catch (e: Exception) {
            AppLog.w("T8Profile: not applied yet: ${e.message}")
        }
    }

    @Volatile private var pairAskedThisProcess = false

    /**
     * TopWay settings pair the phone with the vendor call module, never with the Android radio Native AA
     * listens on. Called from the main screen once onboarding is done: with no phone bonded to that radio
     * yet, ask Android to switch it on and make it visible for 5 minutes (one "Allow" tap). A radio that is
     * OFF reports no bonds, so once a bond has been seen we never ask again; and at most once per process.
     */
    fun askToPairIfNoPhone(activity: android.app.Activity) {
        if (pairAskedThisProcess || !isAllwinnerT8()) return
        val flags = activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (flags.getBoolean(KEY_PAIRED_SEEN, false)) return
        try {
            @Suppress("DEPRECATION")
            val bt = android.bluetooth.BluetoothAdapter.getDefaultAdapter() ?: return
            if (bt.isEnabled && bt.bondedDevices.isNotEmpty()) {
                flags.edit().putBoolean(KEY_PAIRED_SEEN, true).apply()
                return
            }
            pairAskedThisProcess = true
            activity.startActivity(
                android.content.Intent(android.bluetooth.BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE)
                    .putExtra(android.bluetooth.BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, 300)
            )
            AppLog.i("T8Profile: no phone paired with the Android radio, asked to make it discoverable")
        } catch (e: Exception) {
            AppLog.w("T8Profile: could not ask for discoverable: ${e.message}")
        }
    }

    /**
     * TopWay-style units carry a vendor module for calls and a separate Android data radio that starts OFF
     * (upstream issue #1241: Native AA works once that radio is enabled and the external-BT override is on).
     * Applied even after onboarding: both switches only widen what Native AA may try.
     */
    private fun applyBluetoothFix(context: Context, flags: android.content.SharedPreferences) {
        if (flags.getBoolean(KEY_BT_FIX, false)) return
        try {
            val s = Settings(context)
            s.nativeAaEnableBluetooth = true
            s.nativeAaIgnoreExternalBt = true
            flags.edit().putBoolean(KEY_BT_FIX, true).apply()
            AppLog.i("T8Profile: Bluetooth fix applied (enable Android radio, ignore external module)")
        } catch (e: Exception) {
            AppLog.w("T8Profile: Bluetooth fix not applied yet: ${e.message}")
        }
    }
}

package com.andrerinas.openheadunit.utils

import android.content.Context
import android.os.Build
import com.andrerinas.openheadunit.connection.UnresponsivePeerPolicy
import com.andrerinas.openheadunit.connection.wifi.HeadunitServerNetwork
import com.andrerinas.openheadunit.connection.wifi.WifiLauncherMode
import com.andrerinas.openheadunit.connection.wifi.modes.nativeaa.HotspotBandPreference
import java.util.Locale
import kotlin.concurrent.thread

/** One-time defaults for Allwinner T8 car radios: wireless AA, autostart, auto-reconnect, H.264. */
object T8Profile {
    private const val PREFS = "t8_profile"
    private const val KEY_APPLIED = "applied-v1"
    private const val KEY_BT_FIX = "bt-fix-v1"
    private const val KEY_BT_FIX_V2 = "bt-fix-v2"
    private const val KEY_SERVER_V1 = "server-v1"
    private const val KEY_SURFACE_V1 = "surface-v1"
    private const val KEY_FOCUS_V1 = "focus-v1"
    private const val KEY_UNIT_HOTSPOT_V1 = "unit-hotspot-v1"
    private const val KEY_RADIO_PROVEN = "android-radio-proven"
    private const val KEY_PAIRED_SEEN = "paired-seen"
    private const val KEY_ASKED_BEFORE = "pair-asked-before"
    // sun8iw6 = A83T/T8 platform; sun8iw11 = R40/T3 boards sold as "T8"; astar / t8_p = vendor board names.
    private val MARKERS = listOf("sun8iw6", "sun8iw11", "astar", "t8_p")

    fun matches(ids: String): Boolean = ids.lowercase(Locale.ROOT).let { s -> MARKERS.any { it in s } }

    fun isAllwinnerT8(): Boolean =
        matches(listOf(Build.HARDWARE, Build.BOARD, Build.DEVICE, Build.PRODUCT).joinToString(" "))

    // Vendor Bluetooth-module traces seen on TopWay/Allwinner units; tells "radio absent" from "module behind a daemon".
    private val BT_NODES = listOf(
        "/dev/goc_serial", "/dev/rf_serial", "/dev/zj_bt_serial", "/dev/auto_serial", "/dev/socket/zj_bt_socket",
        "/dev/ttyS1", "/dev/ttyS2", "/dev/ttyS3", "/dev/ttyS4", "/system/bin/gocsdk", "/system/bin/gocsdk_zj",
        // TopWay/goc module (BC6/BC8): its data sockets and firmware, the lead for a vendor route of our own
        "/dev/socket/goc_spp", "/dev/socket/goc_rfcom", "/system/etc/goc", "/system/bin/fscsdkbw123",
    )
    private val VENDOR_SOCKET = Regex("goc|zj_|zlink|rfcom|bluetooth|spp|bt_|_bt")
    private val VENDOR_APP = Regex("^com\\.tw\\.|zlink|zjinnova|tlink|speedplay|carlink|carplay|autokit|gocsdk")
    private val PROPS = listOf(
        "ro.hardware", "ro.board.platform", "ro.product.board", "ro.build.type", "bt.goc.type",
        "persist.bt.goc.type", "ro.bt.chip", "persist.sys.bt.module", "ro.adb.secure", "service.adb.tcp.port",
        // the markers ExternalBtPolicy routes on, and whether adb could run as root (eng build)
        "rw.zlink.bt.type", "rw.zj.bt.type", "sys.fyt.bluetooth_type", "ro.secure", "ro.debuggable",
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
            // rfkill says whether Android drives a Bluetooth radio at all; "wlan" only means its stack is hollow
            traces = "rfkill=" + runCatching {
                java.io.File("/sys/class/rfkill").listFiles()!!
                    .joinToString(",") { java.io.File(it, "type").readText().trim() }
            }.getOrElse { "?" } +
                " sockets=" + runCatching { vendorSockets(java.io.File("/proc/net/unix").readLines()) }.getOrElse { "?" } +
                " apps=" + runCatching { vendorApps(pm.getInstalledPackages(0).map { it.packageName }) }.getOrElse { "?" },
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
        traces: String = "",
    ): String {
        val nodes = BT_NODES.filter(nodeExists).ifEmpty { listOf("none") }.joinToString(",")
        val props = PROPS.joinToString(" ") { "$it=${property(it).ifEmpty { "-" }}" }
        // logs get shared: keep the vendor half of the MAC only
        val addr = btSecureAddress?.split(':')?.take(3)?.joinToString(":", postfix = ":xx:xx:xx") ?: "-"
        return "T8Diag: t8=$isT8 bt[$btState addr=$addr] wifiDirect=$wifiDirect " +
            "btNodes=$nodes | $traces | $props | hw=${Build.HARDWARE} board=${Build.BOARD} product=${Build.PRODUCT}"
    }

    /** Named unix sockets of a vendor Bluetooth daemon; /proc/net/unix is readable up to Android 9. */
    internal fun vendorSockets(procNetUnix: List<String>): String =
        procNetUnix.map { it.substringAfterLast(' ') }.filter { VENDOR_SOCKET.containsMatchIn(it) }
            .distinct().take(20).joinToString(",").ifEmpty { "none" }

    /** Installed apps that drive the vendor module or do wireless projection. */
    internal fun vendorApps(packages: List<String>): String =
        packages.filter { VENDOR_APP.containsMatchIn(it) }.sorted().take(30).joinToString(",").ifEmpty { "none" }

    fun applyOnce(context: Context) {
        if (!isAllwinnerT8()) return
        Thread { AppLog.i(diagnostics(context)) }.start() // binder + file checks: keep them off app start
        T8Remote.start(context)
        val flags = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        applyBluetoothFix(context, flags)
        applyServerProfile(context, flags)
        applyUnitHotspot(context, flags)
        applySurfaceView(context, flags)
        applyStaticFocus(context, flags)
        ensureMediaVolume(context)
        if (flags.getBoolean(KEY_APPLIED, false)) return
        try {
            val s = Settings(context)
            if (s.onboardingVersion > 0) return // user already set things up: never override
            s.connectionModes = setOf(Settings.ConnectionMode.WIFI)
            s.wifiConnectionMode = WifiLauncherMode.AUTO // see applyServerProfile: Native cannot work on a T8
            s.autoStartOnBoot = true
            s.autoStartOnScreenOn = true
            s.autoConnectLastSession = true
            s.videoCodec = "H.264"
            // T8 Wi-Fi is usually 2.4 GHz only and API 28 cannot pick the P2P band: 1080p dies there, 480p holds.
            s.resolutionId = Settings.Resolution._800x480.id
            s.fpsLimit = 30 // default 60; the automatic 30 cap only kicks in after a session that sent no video
            Settings.syncAutoStartOnBootToDeviceStorage(context, true)
            Settings.syncAutoStartOnScreenOnToDeviceStorage(context, true)
            Settings.syncAutoStartOnUsbToDeviceStorage(context, false)
            flags.edit().putBoolean(KEY_APPLIED, true).apply()
            AppLog.i("T8Profile: applied (HW=${Build.HARDWARE} BOARD=${Build.BOARD})")
        } catch (e: Exception) {
            AppLog.w("T8Profile: not applied yet: ${e.message}")
        }
    }

    /**
     * Measured on a real T8 (21 Dec 2026): Android's Bluetooth is a hollow shell (RFCOMM listen fails with -1),
     * so Native AA can never answer the phone, and turning that radio on only made the Wi-Fi drop. Headunit
     * Server over the phone's hotspot needs no Bluetooth: one tap on the phone per trip. Applied once, even
     * after onboarding, because the Native default it replaces cannot work on this hardware.
     */
    internal fun applyServerProfile(context: Context, flags: android.content.SharedPreferences) {
        if (flags.getBoolean(KEY_SERVER_V1, false)) return
        try {
            val s = Settings(context)
            s.wifiConnectionMode = WifiLauncherMode.AUTO
            s.headunitServerNetwork = HeadunitServerNetwork.PHONE_HOTSPOT
            s.headunitServerAutoWifiScan = true
            s.nativeAaEnableBluetooth = false
            flags.edit().putBoolean(KEY_SERVER_V1, true).apply()
            AppLog.i("T8Profile: server profile v1 applied (Headunit Server on the phone's hotspot, no Android Bluetooth)")
        } catch (e: Exception) {
            AppLog.w("T8Profile: server profile not applied yet: ${e.message}")
        }
    }

    /**
     * Measured on a real T8 (21 Dec 2026): the decoder rendered 28-29 fps while TextureView showed 25-26.
     * SurfaceView hands frames straight to the display, without that extra GPU copy. The next session shows the
     * app's own "is the picture right?" bar, whose Switch button goes to another renderer. Applied once.
     */
    internal fun applySurfaceView(context: Context, flags: android.content.SharedPreferences) {
        if (flags.getBoolean(KEY_SURFACE_V1, false)) return
        try {
            val s = Settings(context)
            if (s.onboardingVersion == 0) return // the setup wizard would overwrite it: next start, once it is done
            if (s.viewMode == Settings.ViewMode.TEXTURE) { // the default; GLES was somebody's choice
                s.viewMode = Settings.ViewMode.SURFACE
                s.pendingRendererConfirm = true
                AppLog.i("T8Profile: projection moved from TextureView to SurfaceView")
            }
            flags.edit().putBoolean(KEY_SURFACE_V1, true).apply()
        } catch (e: Exception) {
            AppLog.w("T8Profile: SurfaceView not applied yet: ${e.message}")
        }
    }

    /**
     * Measured on a real T8 (22 Dec 2026): the vendor's com.tw.service answers a transient audio focus loss by muting
     * STREAM_MUSIC, so every start of the music silenced it. It does not mute on a permanent loss, which is what
     * static focus asks for, once per session. Applied once: switching it off in the settings afterwards sticks.
     */
    internal fun applyStaticFocus(context: Context, flags: android.content.SharedPreferences) {
        if (flags.getBoolean(KEY_FOCUS_V1, false)) return
        try {
            Settings(context).staticAudioFocus = true
            flags.edit().putBoolean(KEY_FOCUS_V1, true).apply()
            AppLog.i("T8Profile: static audio focus on, the vendor service mutes the music on a transient one")
        } catch (e: Exception) {
            AppLog.w("T8Profile: static audio focus not applied yet: ${e.message}")
        }
    }

    /**
     * The driver's choice (22 Dec 2026): the radio hosts the network and the phone joins it by itself, locked and in a
     * pocket, with no hotspot to light on the phone. The T8 has no 5 GHz, so that band is not even asked for.
     * Applied once: a later choice in the settings sticks.
     */
    internal fun applyUnitHotspot(context: Context, flags: android.content.SharedPreferences) {
        if (flags.getBoolean(KEY_UNIT_HOTSPOT_V1, false)) return
        try {
            val s = Settings(context)
            s.headunitServerNetwork = HeadunitServerNetwork.UNIT_HOTSPOT
            s.autoEnableHotspot = true
            s.hotspotBand = HotspotBandPreference.FORCE_2_4GHZ.ordinal
            flags.edit().putBoolean(KEY_UNIT_HOTSPOT_V1, true).apply()
            AppLog.i("T8Profile: the radio hosts the WiFi the phone joins")
        } catch (e: Exception) {
            AppLog.w("T8Profile: unit hotspot not applied yet: ${e.message}")
        }
    }

    /**
     * Asks for the access point as the process starts, 3 s before the wireless stack is up (measured): the phone only
     * looks for it every so often, so each second counts at ignition. WifiLauncherAuto checks on it afterwards.
     */
    fun lightUnitHotspotEarly(context: Context) {
        if (!isAllwinnerT8()) return
        // setHotspotEnabled blocks for seconds; the catch keeps a failure here from crashing the app at every boot
        thread(name = "early-hotspot") {
            try {
                val s = Settings(context)
                // The same refusals as the wireless stack's own start, the boot-loop pause included.
                if (Settings.isWirelessPausedByBootLoop(context) || !s.showsWifi() ||
                    s.wifiConnectionMode != WifiLauncherMode.AUTO) return@thread
                if (HeadunitServerNetwork.startsUnitHotspot(
                        s.headunitServerNetwork, s.autoEnableHotspot, sessionUp = false, hotspotUp = HotspotManager.isApUp(context))
                ) HotspotManager.setHotspotEnabled(context, true)
            } catch (e: Exception) {
                AppLog.w("T8Profile: early access point failed: ${e.message}")
            }
        }
    }

    private const val FAST_RESCAN_MS = 3_000L

    /**
     * On a T8 the driver starts the phone's server by hand, often just after a sweep: look again after 3 s, not 10.
     * Only while nothing has gone silent: retrying a wedged server faster strands more sockets on the phone.
     */
    fun rescanDelayMs(silentFailures: Int, t8: Boolean = isAllwinnerT8()): Long =
        if (t8 && silentFailures == 0) FAST_RESCAN_MS else UnresponsivePeerPolicy.rescanDelayMs(silentFailures)

    /**
     * Measured on a real T8 (21 Dec 2026): STREAM_MUSIC sat at 0/15, the car's knob only moves the amplifier,
     * and the vendor sound page has no media slider, so every Android app (projection included) was silent.
     * Raise it to half when it is at 0; the knob keeps setting the loudness. Called at app start and on each
     * projection resume, in case the vendor firmware sets it back to 0.
     * The TW framework's AudioManager reports a music volume AudioService does not have (v8 saw no 0 and did
     * nothing), so the assets/t8vol.dex helper (source tools/t8/T8Vol.java) asks AudioService directly,
     * run by app_process as this app's uid. Off the main thread: a helper VM takes about a second to start.
     */
    private val volumeLock = Any()

    fun ensureMediaVolume(context: Context) {
        if (!isAllwinnerT8()) return
        val app = context.applicationContext
        Thread {
            synchronized(volumeLock) { // start and resume come within a second: one helper at a time, one dex write
                try {
                    val seen = runVolumeHelper(app)
                    val (now, max) = parseMusicVolume(seen) ?: error("unexpected helper output: ${seen.take(300)}")
                    val target = mediaVolumeTarget(now, max)
                    if (target == null) {
                        AppLog.i("T8Profile: media volume $now/$max")
                    } else { // "now 0" again would mean the firmware resets it: next lead is the TW audio path (/dev/tw)
                        val after = parseMusicVolume(runVolumeHelper(app, target.toString()))?.first
                        val line = "T8Profile: media volume was 0, set to $target, now $after"
                        if (after == null || after == 0) AppLog.w(line) else AppLog.i(line)
                    }
                } catch (e: Exception) { // a vendor AudioService or a missing app_process must not crash the app
                    AppLog.w("T8Profile: media volume could not be checked or raised: ${e.message}")
                }
            }
        }.start()
    }

    private fun runVolumeHelper(app: Context, vararg args: String): String {
        val dir = java.io.File(app.cacheDir, "t8vol").apply { mkdirs() }
        val dex = java.io.File(dir, "t8vol.dex")
        app.assets.open("t8vol.dex").use { input -> dex.outputStream().use { input.copyTo(it) } } // always the APK's copy
        // ANDROID_DATA: the helper VM needs a writable data dir; the app's own cache is the only one it has
        return T8Remote.shell("ANDROID_DATA='${dir.path}' CLASSPATH='${dex.path}' /system/bin/app_process / T8Vol " +
            "${app.packageName} ${args.joinToString(" ")}")
    }

    /** "music 0/15" in the helper's output -> 0 to 15; null when it printed something else (an error). */
    internal fun parseMusicVolume(out: String): Pair<Int, Int>? =
        Regex("""^music (\d+)/(\d+)$""", RegexOption.MULTILINE).find(out)?.destructured?.let { (n, m) -> n.toInt() to m.toInt() }

    /** Half of [max] when [current] is 0, else null (never touch a volume someone chose). */
    internal fun mediaVolumeTarget(current: Int, max: Int): Int? =
        if (current > 0 || max <= 0) null else (max + 1) / 2

    @Volatile private var pairAskedThisProcess = false

    /**
     * TopWay settings pair the phone with the vendor call module, never with the Android radio Native AA
     * listens on. Called from the main screen once onboarding is done: with no phone bonded to that radio
     * yet, ask Android to switch it on and make it visible for 5 minutes (one "Allow" tap). A radio that is
     * OFF reports no bonds, so with the radio OFF we only ask if we never asked before; once a bond has been
     * seen we never ask again; and at most once per process.
     */
    fun askToPairIfNoPhone(activity: android.app.Activity) {
        if (!isAllwinnerT8()) return
        // Only Native AA pairs through the Android radio; switching it on elsewhere just drops the Wi-Fi.
        if (Settings(activity).wifiConnectionMode != WifiLauncherMode.NATIVE) return
        val flags = activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        try {
            @Suppress("DEPRECATION")
            val bt = android.bluetooth.BluetoothAdapter.getDefaultAdapter() ?: return
            val enabled = bt.isEnabled
            val bonded = if (enabled) bt.bondedDevices.count { isPhone(it) } else 0
            if (bonded > 0 && markRadioProven(activity.applicationContext, flags)) {
                restartWireless(activity.applicationContext)
            }
            if (!shouldAskToPair(pairAskedThisProcess, flags.getBoolean(KEY_PAIRED_SEEN, false),
                    flags.getBoolean(KEY_ASKED_BEFORE, false), enabled, bonded)) return
            pairAskedThisProcess = true
            flags.edit().putBoolean(KEY_ASKED_BEFORE, true).apply()
            watchForBond(activity.applicationContext, flags)
            activity.startActivity(
                android.content.Intent(android.bluetooth.BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE)
                    .putExtra(android.bluetooth.BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, 300)
            )
            AppLog.i("T8Profile: no phone paired with the Android radio, asked to make it discoverable")
        } catch (e: Exception) {
            AppLog.w("T8Profile: could not ask for discoverable: ${e.message}")
        }
    }

    internal fun shouldAskToPair(
        askedThisProcess: Boolean,
        pairedSeen: Boolean,
        askedBefore: Boolean,
        radioOn: Boolean,
        bondedCount: Int,
    ): Boolean = when {
        askedThisProcess || pairedSeen -> false
        radioOn -> bondedCount == 0
        else -> !askedBefore // OFF radio hides its bonds: a cold start after pairing must not nag
    }

    /**
     * Native AA gives the radio 20 s to come ON at start and does not retry, so a radio switched on later by
     * the discoverable dialog would sit unused. When the phone bonds, remember it and restart wireless.
     */
    private fun watchForBond(app: Context, flags: android.content.SharedPreferences) {
        val receiver = object : android.content.BroadcastReceiver() {
            override fun onReceive(context: Context, intent: android.content.Intent) {
                val state = intent.getIntExtra(android.bluetooth.BluetoothDevice.EXTRA_BOND_STATE, -1)
                if (state != android.bluetooth.BluetoothDevice.BOND_BONDED) return
                @Suppress("DEPRECATION")
                val device = intent.getParcelableExtra<android.bluetooth.BluetoothDevice>(
                    android.bluetooth.BluetoothDevice.EXTRA_DEVICE
                ) ?: return
                // the broadcast is not protected: trust the radio, not the extra; and ignore headsets
                val real = runCatching { device.bondState == android.bluetooth.BluetoothDevice.BOND_BONDED }.getOrDefault(false)
                if (!real || !isPhone(device)) return
                markRadioProven(app, flags)
                runCatching { app.unregisterReceiver(this) }
                AppLog.i("T8Profile: phone bonded with the Android radio, restarting wireless")
                restartWireless(app) // also arms a radio the dialog switched on after the 20 s start window
            }
        }
        androidx.core.content.ContextCompat.registerReceiver(
            app, receiver,
            android.content.IntentFilter(android.bluetooth.BluetoothDevice.ACTION_BOND_STATE_CHANGED),
            androidx.core.content.ContextCompat.RECEIVER_EXPORTED, // system broadcast
        )
    }

    /**
     * Upstream #1242: switch the Android radio on when Native AA starts (it is OFF after the unit sleeps).
     * The external-module override is no longer forced: it pre-empts the measured vendor routes (ZLink daemon,
     * HCT, ZJ socket; #1082) and, on units whose Android radio puts nothing on the air (#1300, an Allwinner T3
     * with this module), it left Native waiting forever instead of showing why. A phone that really pairs with
     * the Android radio proves it transmits (#1241, TopWay TS9); only then is the override turned on.
     * Applied even after onboarding: it only widens what Native AA may try.
     */
    internal fun applyBluetoothFix(context: Context, flags: android.content.SharedPreferences) {
        if (flags.getBoolean(KEY_BT_FIX_V2, false)) return
        try {
            val s = Settings(context)
            s.nativeAaEnableBluetooth = true
            // v1 forced the override on every T8: take it back unless a pairing has proven the radio since.
            if (flags.getBoolean(KEY_BT_FIX, false) && !flags.getBoolean(KEY_RADIO_PROVEN, false)) {
                s.nativeAaIgnoreExternalBt = false
            }
            flags.edit().putBoolean(KEY_BT_FIX_V2, true).apply()
            AppLog.i("T8Profile: Bluetooth fix v2 applied (Android radio on at start, vendor route measured)")
        } catch (e: Exception) {
            AppLog.w("T8Profile: Bluetooth fix not applied yet: ${e.message}")
        }
    }

    /** A device with no class is kept: some phones report none until their first connection. */
    private fun isPhone(device: android.bluetooth.BluetoothDevice): Boolean =
        runCatching { device.bluetoothClass?.majorDeviceClass }.getOrNull()
            .let { it == null || it == android.bluetooth.BluetoothClass.Device.Major.PHONE }

    /** True the first time: the override is switched on and wireless needs a re-arm to pick it up. */
    private fun markRadioProven(app: Context, flags: android.content.SharedPreferences): Boolean {
        if (flags.getBoolean(KEY_RADIO_PROVEN, false)) return false
        return try {
            Settings(app).nativeAaIgnoreExternalBt = true // first, so a failed write is retried next time
            flags.edit().putBoolean(KEY_PAIRED_SEEN, true).putBoolean(KEY_RADIO_PROVEN, true).apply()
            AppLog.i("T8Profile: a phone paired with the Android radio, Native AA will use that radio")
            true
        } catch (e: Exception) {
            AppLog.w("T8Profile: could not record the paired radio: ${e.message}")
            false
        }
    }

    /**
     * Re-arm the way a settings Save does, with a stop first: a running Native launcher keeps the route it was
     * built with. Never during a session; the next arm picks the settings up then. Main thread (receiver, onResume).
     */
    private fun restartWireless(app: Context) {
        try {
            if (com.andrerinas.openheadunit.App.provide(app).commManager.isConnected) return
            val s = Settings(app)
            com.andrerinas.openheadunit.aap.AapService.applyWirelessSettings(app, startWireless = false)
            com.andrerinas.openheadunit.aap.AapService.applyWirelessSettings(
                app, startWireless = s.wifiConnectionMode != WifiLauncherMode.MANUAL && s.showsWifi()
            )
        } catch (e: Exception) {
            AppLog.w("T8Profile: could not restart wireless: ${e.message}")
        }
    }
}

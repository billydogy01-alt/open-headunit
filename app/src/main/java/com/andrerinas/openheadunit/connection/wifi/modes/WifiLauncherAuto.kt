package com.andrerinas.openheadunit.connection.wifi.modes

import android.content.Context
import android.net.wifi.WifiManager
import com.andrerinas.openheadunit.App
import com.andrerinas.openheadunit.connection.ConnectionStage
import com.andrerinas.openheadunit.connection.ConnectionStageTracker
import com.andrerinas.openheadunit.connection.wifi.HeadunitServerNetwork
import com.andrerinas.openheadunit.connection.wifi.WifiLauncher
import com.andrerinas.openheadunit.connection.wifi.WifiLauncherManager
import com.andrerinas.openheadunit.connection.wifi.WifiLauncherMode
import com.andrerinas.openheadunit.connection.wifi.WifiLauncherStopSequence
import com.andrerinas.openheadunit.utils.AppLog
import com.andrerinas.openheadunit.utils.HotspotManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

class WifiLauncherAuto(
    manager: WifiLauncherManager
) : WifiLauncher(manager) {

    private var hotspotKeeper: Job? = null

    override val mode = WifiLauncherMode.AUTO

    override fun hasSameStartConfiguration(launcher: WifiLauncher): Boolean {
        return launcher is WifiLauncherAuto
    }

    override fun hasWifiDirect() = false

    override fun hostsOwnAccessPoint() = false

    override fun hasWirelessServer() = true

    override fun hasLocalDiscovery() = true

    override fun start(noInfoToasts: Boolean) {
        // Auto discovery for standard server mode via NSD/mDNS
        // #startDiscovery(oneShot = false) handled by SharedServices
        ConnectionStageTracker.report(ConnectionStage.SEARCHING)
        hotspotKeeper = service.serviceScope.launch(Dispatchers.IO) { keepUnitHotspotUp() }
    }

    override fun stop(seq: WifiLauncherStopSequence) {
        hotspotKeeper?.cancel()
    }

    /**
     * On this unit's own access point, switches it on and back on: Android never restores one after a reboot, and
     * Android 9 puts out one that no phone has used for a while. Gives up after a few refusals in a row, since each
     * try takes the WiFi down. Stays out of the way while the driver uses this unit's WiFi, which a start would cut.
     */
    private suspend fun keepUnitHotspotUp() {
        var failures = 0
        while (failures < MAX_HOTSPOT_FAILURES) {
            var wait = HOTSPOT_CHECK_MS
            try {
                var up = HotspotManager.isApUp(service)
                if (hotspotWasUp && !up && !isWifiOn()) {
                    delay(WIFI_TAKEOVER_MS) // WiFi switched on by hand only shows once the access point is down
                    up = HotspotManager.isApUp(service)
                }
                val chosen = settings.headunitServerNetwork == HeadunitServerNetwork.UNIT_HOTSPOT && settings.autoEnableHotspot
                val driversWifi = chosen && HeadunitServerNetwork.wifiIsDrivers(
                    isWifiOn(), up, already = wifiIsDrivers, hotspotWasUp = hotspotWasUp,
                )
                if (driversWifi && !wifiIsDrivers) {
                    AppLog.i("WifiLauncherAuto: WiFi was switched on by hand; no access point until it is switched off")
                }
                wifiIsDrivers = driversWifi
                hotspotWasUp = up
                val busy = App.provide(service).commManager.isBusy
                // At boot the last-session attempt fails within a second; a full wait after it cost 10 s, measured.
                if (busy && !up) wait = BUSY_CHECK_MS
                if (up) failures = 0
                val starts = !driversWifi && HeadunitServerNetwork.startsUnitHotspot(
                    settings.headunitServerNetwork, settings.autoEnableHotspot,
                    sessionUp = busy, hotspotUp = up,
                )
                currentCoroutineContext().ensureActive() // the start below blocks for seconds and cannot be cancelled
                if (starts) {
                    AppLog.i("WifiLauncherAuto: this unit's access point is off; switching it on")
                    val started = HotspotManager.setHotspotEnabled(service, true)
                    hotspotWasUp = started // WiFi may be switched on before the next check sees it up
                    // a start left over from the previous launcher refuses this one: not a failure of the radio
                    if (!started && !HotspotManager.isStarting) failures++
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) { // uncaught, it would crash the app at every boot
                failures++
                AppLog.e("WifiLauncherAuto: could not check the access point", e)
            }
            delay(wait)
        }
        AppLog.w("WifiLauncherAuto: the access point failed to start $failures times in a row; leaving it alone")
    }

    private fun isWifiOn(): Boolean {
        val wifi = service.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        return wifi.wifiState in WifiManager.WIFI_STATE_ENABLING..WifiManager.WIFI_STATE_ENABLED
    }

    companion object {
        // Kept for the process, not the launcher: pressing connect makes a new launcher, which must not cut the WiFi.
        @Volatile private var wifiIsDrivers = false
        @Volatile private var hotspotWasUp = false

        private const val HOTSPOT_CHECK_MS = 10_000L
        private const val BUSY_CHECK_MS = 1_000L
        private const val WIFI_TAKEOVER_MS = 2_000L
        private const val MAX_HOTSPOT_FAILURES = 3

        /** For a switch to another mode: those move WiFi and the access point themselves. */
        fun forgetHotspot() {
            wifiIsDrivers = false
            hotspotWasUp = false
        }
    }
}

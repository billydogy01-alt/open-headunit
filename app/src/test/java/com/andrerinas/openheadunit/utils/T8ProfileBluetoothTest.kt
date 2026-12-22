package com.andrerinas.openheadunit.utils

import android.app.Application
import android.content.Context
import com.andrerinas.openheadunit.connection.wifi.HeadunitServerNetwork
import com.andrerinas.openheadunit.connection.wifi.WifiLauncherMode
import com.andrerinas.openheadunit.connection.wifi.modes.nativeaa.HotspotBandPreference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [28])
class T8ProfileBluetoothTest {
    private val ctx: Context get() = RuntimeEnvironment.getApplication()
    private val flags get() = ctx.getSharedPreferences("t8_profile", Context.MODE_PRIVATE)

    @Test
    fun freshInstallTurnsTheRadioOnAndLeavesTheRouteToTheMeasurement() {
        T8Profile.applyBluetoothFix(ctx, flags)
        assertTrue(Settings(ctx).nativeAaEnableBluetooth)
        assertFalse(Settings(ctx).nativeAaIgnoreExternalBt)
    }

    @Test
    fun takesBackTheV1BlanketOverride() {
        flags.edit().putBoolean("bt-fix-v1", true).commit()
        Settings(ctx).nativeAaIgnoreExternalBt = true
        T8Profile.applyBluetoothFix(ctx, flags)
        assertFalse(Settings(ctx).nativeAaIgnoreExternalBt)
    }

    @Test
    fun keepsTheOverrideOnceAPairingProvedTheRadio() {
        flags.edit().putBoolean("bt-fix-v1", true).putBoolean("android-radio-proven", true).commit()
        Settings(ctx).nativeAaIgnoreExternalBt = true
        T8Profile.applyBluetoothFix(ctx, flags)
        assertTrue(Settings(ctx).nativeAaIgnoreExternalBt)
    }

    @Test
    fun serverProfileSwitchesToHeadunitServerOnThePhoneHotspotAfterTheBluetoothFix() {
        T8Profile.applyBluetoothFix(ctx, flags) // same order as applyOnce: the server profile overrides the radio-on fix
        T8Profile.applyServerProfile(ctx, flags)
        val s = Settings(ctx)
        assertEquals(WifiLauncherMode.AUTO, s.wifiConnectionMode)
        assertEquals(HeadunitServerNetwork.PHONE_HOTSPOT, s.headunitServerNetwork)
        assertTrue(s.headunitServerAutoWifiScan)
        assertFalse(s.nativeAaEnableBluetooth)
    }

    @Test
    fun serverProfileRunsOnceSoALaterUserChoiceStays() {
        T8Profile.applyServerProfile(ctx, flags)
        Settings(ctx).wifiConnectionMode = WifiLauncherMode.NATIVE
        T8Profile.applyServerProfile(ctx, flags)
        assertEquals(WifiLauncherMode.NATIVE, Settings(ctx).wifiConnectionMode)
    }

    @Test
    fun staticFocusRunsOnceSoALaterUserChoiceStays() {
        T8Profile.applyStaticFocus(ctx, flags)
        assertTrue(Settings(ctx).staticAudioFocus)
        Settings(ctx).staticAudioFocus = false
        T8Profile.applyStaticFocus(ctx, flags)
        assertFalse(Settings(ctx).staticAudioFocus)
    }

    @Test
    fun unitHotspotRunsOnceSoALaterUserChoiceStays() {
        T8Profile.applyServerProfile(ctx, flags)
        T8Profile.applyUnitHotspot(ctx, flags)
        assertEquals(HeadunitServerNetwork.UNIT_HOTSPOT, Settings(ctx).headunitServerNetwork)
        assertTrue(Settings(ctx).autoEnableHotspot)
        assertEquals(HotspotBandPreference.FORCE_2_4GHZ, HotspotBandPreference.fromSetting(Settings(ctx).hotspotBand))
        Settings(ctx).headunitServerNetwork = HeadunitServerNetwork.PHONE_HOTSPOT
        T8Profile.applyUnitHotspot(ctx, flags)
        assertEquals(HeadunitServerNetwork.PHONE_HOTSPOT, Settings(ctx).headunitServerNetwork)
    }
}

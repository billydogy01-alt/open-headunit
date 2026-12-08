package com.andrerinas.openheadunit.utils

import android.app.Application
import android.content.Context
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
}

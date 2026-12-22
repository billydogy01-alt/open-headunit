package com.andrerinas.openheadunit.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class T8ProfileTest {

    @Test
    fun matchesKnownT8Boards() {
        assertTrue(T8Profile.matches("sun8iw6 exdroid t8 t8"))
        assertTrue(T8Profile.matches("SUN8IW11 r40 x y"))
        assertTrue(T8Profile.matches("astar-ub x y z"))
        assertTrue(T8Profile.matches("a b c t8_p3"))
    }

    @Test
    fun looksForThePhoneFasterOnlyWhileNothingWentSilent() {
        assertEquals(3_000L, T8Profile.rescanDelayMs(0, t8 = true))
        assertEquals(10_000L, T8Profile.rescanDelayMs(1, t8 = true))
        assertEquals(60_000L, T8Profile.rescanDelayMs(3, t8 = true))
        assertEquals(10_000L, T8Profile.rescanDelayMs(0, t8 = false))
    }

    @Test
    fun raisesOnlyAMutedMediaVolume() {
        assertEquals(8, T8Profile.mediaVolumeTarget(0, 15))
        assertEquals(null, T8Profile.mediaVolumeTarget(3, 15))
        assertEquals(null, T8Profile.mediaVolumeTarget(0, 0))
    }

    @Test
    fun readsTheVolumeHelperOutput() {
        assertEquals(0 to 15, T8Profile.parseMusicVolume("music 0/15\n\n[exit 0]\n"))
        assertEquals(null, T8Profile.parseMusicVolume("java.lang.ClassNotFoundException: T8Vol\n[exit 1]\n"))
    }

    @Test
    fun describeListsOnlyPresentNodesAndMarksEmptyProps() {
        val line = T8Profile.describe(
            isT8 = true, btState = "no-adapter", btSecureAddress = null, wifiDirect = true,
            nodeExists = { it == "/dev/goc_serial" }, property = { if (it == "bt.goc.type") "7" else "" },
        )
        assertTrue(line, "btNodes=/dev/goc_serial |" in line)
        assertTrue(line, "bt.goc.type=7" in line && "ro.bt.chip=-" in line)
        assertTrue(line, "bt[no-adapter addr=-]" in line && "wifiDirect=true" in line)
        assertTrue(T8Profile.describe(false, "x", null, false, { false }, { "" }).contains("btNodes=none"))
        assertTrue(T8Profile.describe(true, "x", "22:22:AB:CD:EF:01", false, { false }, { "" }).contains("addr=22:22:AB:xx:xx:xx]"))
    }

    @Test
    fun pairPromptOnlyWhenNoPhoneAndNeverNagsAfterPairing() {
        // radio ON with nothing bonded: ask
        assertTrue(T8Profile.shouldAskToPair(false, false, false, radioOn = true, bondedCount = 0))
        // radio ON with a bond: never
        assertFalse(T8Profile.shouldAskToPair(false, false, false, radioOn = true, bondedCount = 1))
        // first start, radio OFF: ask once (the dialog turns it on)
        assertTrue(T8Profile.shouldAskToPair(false, false, false, radioOn = false, bondedCount = 0))
        // cold start after an earlier request, radio OFF hides bonds: do not nag
        assertFalse(T8Profile.shouldAskToPair(false, false, askedBefore = true, radioOn = false, bondedCount = 0))
        // already asked in this process, or a bond was seen once: never
        assertFalse(T8Profile.shouldAskToPair(true, false, false, radioOn = true, bondedCount = 0))
        assertFalse(T8Profile.shouldAskToPair(false, true, false, radioOn = true, bondedCount = 0))
    }

    @Test
    fun vendorTracesKeepOnlyModuleSocketsAndApps() {
        val unix = listOf(
            "Num       RefCount Protocol Flags    Type St Inode Path",
            "0000000000000000: 00000002 00000000 00010000 0001 01 10 /dev/socket/goc_spp",
            "0000000000000000: 00000002 00000000 00010000 0001 01 11 /dev/socket/netd",
            "0000000000000000: 00000003 00000000 00000000 0001 03 12",
        )
        assertEquals("/dev/socket/goc_spp", T8Profile.vendorSockets(unix))
        assertEquals("none", T8Profile.vendorSockets(emptyList()))
        assertEquals("com.tw.bt,com.zjinnova.zlink", T8Profile.vendorApps(listOf("com.zjinnova.zlink", "com.android.settings", "com.tw.bt")))
        val line = T8Profile.describe(true, "x", null, false, { false }, { "" }, traces = "rfkill=wlan")
        assertTrue(line, "btNodes=none | rfkill=wlan | " in line)
    }

    @Test
    fun ignoresOtherDevices() {
        assertFalse(T8Profile.matches("qcom msm8953 sdm450 phone"))
        assertFalse(T8Profile.matches("sun50iw1 a64 tablet tablet"))
    }
}

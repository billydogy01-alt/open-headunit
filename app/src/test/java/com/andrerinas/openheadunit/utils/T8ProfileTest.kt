package com.andrerinas.openheadunit.utils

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
    fun ignoresOtherDevices() {
        assertFalse(T8Profile.matches("qcom msm8953 sdm450 phone"))
        assertFalse(T8Profile.matches("sun50iw1 a64 tablet tablet"))
    }
}

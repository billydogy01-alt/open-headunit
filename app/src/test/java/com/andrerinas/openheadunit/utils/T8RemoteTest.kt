package com.andrerinas.openheadunit.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class T8RemoteTest {

    @Test
    fun parsesPathAndDecodesTheCommand() {
        val req = T8Remote.parse("GET /sh?code=ab12cd34&cmd=ls%20-l%20%2Fdev%20%7C%20grep%20goc HTTP/1.1")!!
        assertEquals("/sh", req.path)
        assertEquals("ls -l /dev | grep goc", req.params["cmd"])
        assertEquals("ab12cd34", req.params["code"])
        assertEquals("/diag", T8Remote.parse("GET /diag HTTP/1.1")!!.path)
        assertNull(T8Remote.parse("POST /sh HTTP/1.1"))
        assertNull(T8Remote.parse("garbage"))
    }

    @Test
    fun onlyTheExactCodeOpensTheLink() {
        assertTrue(T8Remote.codeMatches("ab12cd34", "ab12cd34"))
        assertFalse(T8Remote.codeMatches("ab12cd3", "ab12cd34"))
        assertFalse(T8Remote.codeMatches(null, "ab12cd34"))
        assertFalse(T8Remote.codeMatches("", "ab12cd34"))
    }

    @Test
    fun codesAreEightReadableCharacters() {
        repeat(50) {
            val code = T8Remote.newCode()
            assertEquals(8, code.length)
            assertTrue(code, code.none { it in "0o1il" })
        }
    }
}

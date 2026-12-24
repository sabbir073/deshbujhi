package com.smartlab.deshbujhi.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FriendCodeTest {
    @Test
    fun `a code is shown in groups that are easy to read aloud`() {
        assertEquals("DB-AYSH-7Q2", FriendCode.display("AYSH7Q2"))
    }

    @Test
    fun `a scanned link gives its code back`() {
        assertEquals("AYSH7Q2", FriendCode.parse(FriendCode.link("AYSH7Q2")))
        assertEquals("AYSH7Q2", FriendCode.parse("https://deshbujhi.mailyap.com/f/AYSH7Q2/?utm=x"))
    }

    @Test
    fun `a typed code is read with or without its decoration`() {
        assertEquals("AYSH7Q2", FriendCode.parse(" db-aysh-7q2 "))
        assertEquals("AYSH7Q2", FriendCode.parse("aysh7q2"))
    }

    @Test
    fun `other text holds no code`() {
        assertNull(FriendCode.parse("https://example.com/"))
        assertNull(FriendCode.parse("AYSH7Q"))
        // 0, 1, I and O are never part of a code.
        assertNull(FriendCode.parse("AYSH7O1"))
    }
}

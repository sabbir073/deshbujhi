package com.smartlab.deshbujhi.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppLinkTest {
    @Test
    fun `the links the app shares are read back`() {
        assertEquals(AppLink.Duel("K7P4Q2"), AppLink.parse(Duel.link("K7P4Q2")))
        assertEquals(AppLink.JoinClass("AB12CD"), AppLink.parse(ClassCode.link("AB12CD")))
        assertEquals(AppLink.Friend("AYSH7Q2"), AppLink.parse(FriendCode.link("AYSH7Q2")))
    }

    @Test
    fun `what a browser adds to a link is ignored`() {
        assertEquals(AppLink.Duel("K7P4Q2"), AppLink.parse("https://DeshBujhi.MailYap.com/d/k7p4q2/?utm_source=x#top"))
    }

    @Test
    fun `other addresses open nothing`() {
        assertNull(AppLink.parse("https://example.com/d/K7P4Q2"))
        assertNull(AppLink.parse("https://deshbujhi.mailyap.com/"))
        assertNull(AppLink.parse("https://deshbujhi.mailyap.com/x/K7P4Q2"))
        assertNull(AppLink.parse("https://deshbujhi.mailyap.com/d/K7P4Q2/more"))
        assertNull(AppLink.parse("https://deshbujhi.mailyap.com/d/<script>"))
        assertNull(AppLink.parse("deshbujhi.mailyap.com/d/K7P4Q2"))
    }

    @Test
    fun `a tapped push opens the screen it names`() {
        assertEquals(AppLink.Daily, AppLink.ofPush("daily"))
        assertEquals(AppLink.Event, AppLink.ofPush("event"))
    }

    @Test
    fun `a push for the home screen or an unknown one opens nothing more`() {
        assertNull(AppLink.ofPush("home"))
        assertNull(AppLink.ofPush("next_round"))
        assertNull(AppLink.ofPush("something_new"))
        assertNull(AppLink.ofPush(null))
    }
}

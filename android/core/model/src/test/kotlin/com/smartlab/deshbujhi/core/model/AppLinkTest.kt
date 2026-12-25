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
    fun `the notice of a round opens that visit of the round`() {
        val round = AppLink.Round(level = 2, round = 1, launchId = "0f8b6a52-3c1d-4e7f-9a2b-5d6c7e8f9a0b")
        assertEquals(round, AppLink.ofPush(round.asPush()))
        assertNull(AppLink.ofPush("round/2/1/"))
        assertNull(AppLink.ofPush("round/two/1/0f8b6a52-3c1d-4e7f-9a2b-5d6c7e8f9a0b"))
    }

    @Test
    fun `a push opens a player, a duel, a class and the friends`() {
        val id = "0f8b6a52-3c1d-4e7f-9a2b-5d6c7e8f9a0b"
        for (link in listOf(AppLink.Friends, AppLink.Inbox, AppLink.Player(id), AppLink.Duel("K7P4Q2"), AppLink.Classroom(id))) {
            assertEquals(link, AppLink.ofPush(AppLink.asPush(link)))
        }
        assertNull(AppLink.asPush(null))
    }

    @Test
    fun `a push with anything but our own ids opens nothing`() {
        assertNull(AppLink.ofPush("player/"))
        assertNull(AppLink.ofPush("player/me"))
        assertNull(AppLink.ofPush("player/0f8b6a52-3c1d-4e7f-9a2b-5d6c7e8f9a0b/more"))
        assertNull(AppLink.ofPush("player/../0f8b6a52-3c1d-4e7f-9a2b-5d6c7e8f9a0b"))
        assertNull(AppLink.ofPush("duel/K7P4Q2X"))
        assertNull(AppLink.ofPush("duel/k7p4q2"))
        assertNull(AppLink.ofPush("duel/K7P4Q2\n"))
        assertNull(AppLink.ofPush("class/AB12CD"))
        assertNull(AppLink.ofPush("friends/all"))
    }

    @Test
    fun `no address says yes to a duel`() {
        assertEquals(false, (AppLink.ofPush("duel/K7P4Q2") as AppLink.Duel).accept)
        assertEquals(false, (AppLink.parse(Duel.link("K7P4Q2") + "?accept_duel=true") as AppLink.Duel).accept)
    }

    @Test
    fun `a push for the home screen or an unknown one opens nothing more`() {
        assertNull(AppLink.ofPush("home"))
        assertNull(AppLink.ofPush("next_round"))
        assertNull(AppLink.ofPush("something_new"))
        assertNull(AppLink.ofPush(null))
    }
}

package com.sandesh.spliteasy.core.invites

import org.junit.Assert.*
import org.junit.Test

class InviteLinksTest {
    private val server = "https://atlas.example.com/"
    private val token = "a".repeat(43)

    @Test
    fun roundTripBothInvitationKinds() {
        for (kind in listOf("friend", "group")) {
            val link = InviteLinks.create(kind, token, server)
            assertEquals(kind to token, InviteLinks.parse(link, server))
        }
    }

    @Test
    fun rejectUntrustedOrMalformedLinks() {
        val invalid =
            listOf(
                "http://atlas.example.com/invite/group/$token",
                "https://evil.example.com/invite/group/$token",
                "https://atlas.example.com.evil.test/invite/group/$token",
                "https://user@atlas.example.com/invite/group/$token",
                "https://atlas.example.com:9443/invite/group/$token",
                "https://atlas.example.com/invite/group/$token?next=https://evil.test",
                "https://atlas.example.com/invite/group/$token#fragment",
                "https://atlas.example.com/invite/group/short",
                "https://atlas.example.com/invite/group/$token/extra",
                "spliteasy://invite/group/$token",
                "https://atlas.example.com/invite/request/$token",
                "https://atlas.example.com/invite/group/" + "%61".repeat(43),
            )
        invalid.forEach { assertNull(it, InviteLinks.parse(it, server)) }
    }

    @Test
    fun honorConfiguredOriginPortAndPath() {
        val nested = "https://atlas.example.com:8443/split/"
        val link = InviteLinks.create("friend", token, nested)
        assertEquals("friend" to token, InviteLinks.parse(link, nested))
        assertNull(InviteLinks.parse(link, server))
        assertEquals(
            "group" to token,
            InviteLinks.parse("https://ATLAS.EXAMPLE.COM:443/invite/group/$token", server),
        )
    }

    @Test
    fun httpServerDoesNotProduceInvitationLinks() {
        assertThrows(IllegalArgumentException::class.java) {
            InviteLinks.create("group", token, "http://localhost:8090/")
        }
    }
}

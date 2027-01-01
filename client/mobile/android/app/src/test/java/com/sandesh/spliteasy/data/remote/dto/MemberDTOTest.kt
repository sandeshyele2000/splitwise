package com.sandesh.spliteasy.data.remote.dto

import io.github.sandeshyele2000.popkit.components.avatar.PopKitAvatarAccessory
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class MemberDTOTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun groupMemberDecodesSavedIdentityWithoutDirectoryLookup() {
        val member =
            json.decodeFromString<MemberDTO>(
                ("""{"groupId":2,"userId":7,"name":"Morgan",""" +
                    """"joinedAt":"2026-01-01T00:00:00Z","avatarVersion":3,""" +
                    """"avatar":{"version":4,"body":"regular",""" +
                    """"expression":"soft_smile","skin":"peach","hair":"sweep",""" +
                    """"hairColor":"brown","outfit":"crew","outfitColor":"blue",""" +
                    """"accessory":"sunglasses","background":"sky"}}""")
            )
        assertEquals(7L, member.userId)
        assertEquals("Morgan", member.name)
        assertEquals(3L, member.avatarVersion)
        assertEquals(PopKitAvatarAccessory.Sunglasses, member.avatar?.toConfig()?.accessory)
    }

    @Test
    fun olderMemberResponsesStillHaveSafeDefaults() {
        val member = json.decodeFromString<MemberDTO>("""{"groupId":2,"userId":7}""")
        assertEquals(7L, member.userId)
        assertNull(member.name)
        assertNull(member.avatar)
    }
}

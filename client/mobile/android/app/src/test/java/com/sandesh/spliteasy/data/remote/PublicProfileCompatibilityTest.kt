package com.sandesh.spliteasy.data.remote

import com.sandesh.spliteasy.data.remote.dto.PublicProfileDTO
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PublicProfileCompatibilityTest {
    @Test
    fun olderProfilesKeepSharedGroupsUnknown() {
        val profile =
            Json.decodeFromString<PublicProfileDTO>(
                """{"id":2,"name":"Alex","createdAt":"2026-01-01T00:00:00Z"}"""
            )
        assertNull(profile.sharedGroups)
    }

    @Test
    fun sharedGroupDetailsDecodeWithoutChangingIdentity() {
        val profile =
            Json.decodeFromString<PublicProfileDTO>(
                """{"id":2,"name":"Alex","createdAt":"2026-01-01T00:00:00Z",
                "sharedGroups":[{"id":5,"name":"Trip","currency":"INR"}],
                "sharedGroupsMore":true}"""
            )
        assertEquals(2L, profile.id)
        assertEquals(listOf(5L), profile.sharedGroups?.map { it.id })
        assertEquals(true, profile.sharedGroupsMore)
    }
}

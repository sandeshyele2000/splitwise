package com.sandesh.spliteasy.feature.social

import androidx.test.platform.app.InstrumentationRegistry
import com.sandesh.spliteasy.data.remote.SessionInterceptor
import com.sandesh.spliteasy.data.remote.api.*
import com.sandesh.spliteasy.data.remote.dto.*
import java.util.UUID
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import org.junit.Assert.*
import org.junit.Assume.assumeNotNull
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class SocialLiveTest {
    @Test
    fun androidClientCompletesFriendAndGroupInvitesAgainstDisposableBackend() = runBlocking {
        val port =
            InstrumentationRegistry.getArguments().getString("socialSmokePort")?.toIntOrNull()
        assumeNotNull(port)
        val base = "http://10.0.2.2:$port/".toHttpUrl()
        var bearer: String? = null
        val client =
            OkHttpClient.Builder()
                .addInterceptor(SessionInterceptor(base, { bearer }) { _, _ -> bearer = null })
                .build()
        val json = Json { ignoreUnknownKeys = true }
        val retrofit =
            Retrofit.Builder()
                .baseUrl(base)
                .client(client)
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build()
        val auth = retrofit.create(AuthApi::class.java)
        val social = retrofit.create(SocialApi::class.java)
        val groups = retrofit.create(GroupsApi::class.java)
        val password = "disposable-social-test-password"
        val suffix = UUID.randomUUID().toString()
        val owner =
            auth.register(RegisterRequest("Invite Owner", "owner-$suffix@example.test", password))
        val friend =
            auth.register(RegisterRequest("Invite Friend", "friend-$suffix@example.test", password))
        val outsider =
            auth.register(RegisterRequest("Invite Guest", "guest-$suffix@example.test", password))
        val ownerSession = auth.login(LoginRequest(owner.email, password)).token
        val friendSession = auth.login(LoginRequest(friend.email, password)).token
        val guestSession = auth.login(LoginRequest(outsider.email, password)).token
        bearer = ownerSession
        val friendInvite = social.createFriendInvite()
        val friendToken = InviteTokenRequest(checkNotNull(friendInvite.token))
        assertNull(social.friendInvite().token)
        bearer = friendSession
        assertEquals("Invite Owner", social.preview(friendToken).name)
        social.accept(friendToken)
        social.accept(friendToken)
        assertTrue(social.preview(friendToken).alreadyMember)
        assertEquals(listOf(owner.id), social.friends().map { it.id })
        bearer = ownerSession
        val group = groups.createGroup(CreateGroupRequest("Invite Test", "USD", listOf(friend.id)))
        val groupInvite = InviteTokenRequest(checkNotNull(social.createGroupInvite(group.id).token))
        bearer = friendSession
        assertTrue(social.preview(groupInvite).alreadyMember)
        assertEquals(owner.name, social.profile(owner.id).name)
        bearer = guestSession
        assertThrows(HttpException::class.java) { runBlocking { social.profile(owner.id) } }
            .also { assertEquals(403, it.code()) }
        assertEquals(2L, social.preview(groupInvite).memberCount)
        social.accept(groupInvite)
        assertEquals(group.id, groups.getGroup(group.id).id)
        assertTrue(social.friends().isEmpty()) // Group membership does not create friendship.
        assertEquals(owner.name, social.profile(owner.id).name)
        bearer = ownerSession
        val second = groups.createGroup(CreateGroupRequest("Second Group", "USD"))
        social.addFriends(second.id, AddFriendsRequest(listOf(friend.id)))
        social.revokeGroupInvite(group.id)
        bearer = guestSession
        assertThrows(HttpException::class.java) { runBlocking { social.accept(groupInvite) } }
            .also { assertEquals(410, it.code()) }
        assertEquals(group.id, groups.getGroup(group.id).id)
        bearer = friendSession
        assertEquals(second.id, groups.getGroup(second.id).id)
    }
}

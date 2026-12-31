package com.sandesh.spliteasy.data.repository

import com.sandesh.spliteasy.core.invites.InviteLinks
import com.sandesh.spliteasy.data.remote.api.SocialApi
import com.sandesh.spliteasy.data.remote.dto.AddFriendsRequest
import com.sandesh.spliteasy.data.remote.dto.InvitationDTO
import com.sandesh.spliteasy.data.remote.dto.InviteTokenRequest
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException

class SocialRepository
@Inject
constructor(private val api: SocialApi, private val auth: AuthRepository) {
    suspend fun friends(offset: Int = 0) = api.friends(offset = offset)

    suspend fun profile(id: Long) = api.profile(id)

    suspend fun removeFriend(id: Long) {
        val session = auth.session.value ?: throw CancellationException("Session changed")
        api.removeFriend(id, "Bearer ${session.token}")
    }

    suspend fun addFriend(id: Long) = api.addFriend(id)

    suspend fun addFriends(group: Long, ids: List<Long>) =
        api.addFriends(group, AddFriendsRequest(ids))

    suspend fun invitation(group: Long?): InvitationDTO? =
        try {
            if (group == null) api.friendInvite() else api.groupInvite(group)
        } catch (error: HttpException) {
            if (error.code() == 404) null else throw error
        }

    fun savedLink(group: Long?) = auth.session.value?.savedInvites?.get(scope(group))

    suspend fun issue(group: Long?): Pair<InvitationDTO, String> {
        check(InviteLinks.configured())
        val user = checkNotNull(auth.session.value).user.id
        val invite = if (group == null) api.createFriendInvite() else api.createGroupInvite(group)
        val link = InviteLinks.create(invite.kind, checkNotNull(invite.token))
        // Cache only on the same account; never carry a late response across logout.
        auth.saveInvite(user, scope(group), link)
        return invite to link
    }

    suspend fun revoke(group: Long?) {
        val user = checkNotNull(auth.session.value).user.id
        if (group == null) api.revokeFriendInvite() else api.revokeGroupInvite(group)
        auth.saveInvite(user, scope(group), null)
    }

    suspend fun preview(token: String) = api.preview(InviteTokenRequest(token))

    suspend fun accept(token: String) = api.accept(InviteTokenRequest(token))

    private fun scope(group: Long?) = group?.let { "group:$it" } ?: "friend"
}

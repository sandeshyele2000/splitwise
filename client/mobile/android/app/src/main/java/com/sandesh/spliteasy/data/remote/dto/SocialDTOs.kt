package com.sandesh.spliteasy.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class PublicProfileDTO(
    val id: Long,
    val name: String,
    val createdAt: String,
    val isFriend: Boolean = false,
    val avatar: AvatarDTO? = null,
    val sharedGroups: List<SharedGroupDTO>? = null,
    val sharedGroupsMore: Boolean = false,
)

@Serializable
data class InvitationDTO(
    val kind: String,
    val expiresAt: String,
    val groupId: Long? = null,
    val token: String? = null,
)

@Serializable
data class InvitePreviewDTO(
    val kind: String,
    val name: String,
    val groupId: Long? = null,
    val currency: String = "",
    val memberCount: Long = 0,
    val expiresAt: String = "",
    val alreadyMember: Boolean = false,
    val ownInvite: Boolean = false,
)

@Serializable data class InviteTokenRequest(val token: String)

@Serializable data class AddFriendsRequest(val userIds: List<Long>)

@Serializable data class SharedGroupDTO(val id: Long, val name: String, val currency: String)

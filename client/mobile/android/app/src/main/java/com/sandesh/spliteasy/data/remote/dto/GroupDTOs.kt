package com.sandesh.spliteasy.data.remote.dto

import kotlinx.serialization.Serializable


@Serializable
data class GroupDTO(
    val id: Long,
    val ownerId: Long,
    val name: String,
    val currency: String,
    val createdAt: String,
    val members: List<MemberDTO> = emptyList(),
    val memberCount: Int? = null,
    val owed: String? = null,
    val receivable: String? = null,
)


@Serializable
data class CreateGroupRequest(
    val name: String,
    val currency: String,
    val friendIds: List<Long> = emptyList(),
)

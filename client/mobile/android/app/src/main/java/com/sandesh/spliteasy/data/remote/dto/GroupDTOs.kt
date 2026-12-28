package com.sandesh.spliteasy.data.remote.dto

import kotlinx.serialization.Serializable


@Serializable
data class GroupDTO(
    val id: Long,
    val ownerId: Long,
    val name: String,
    val currency: String,
    val createdAt: String
)


@Serializable
data class CreateGroupRequest(
    val name: String,
    val currency: String,
    val friendIds: List<Long> = emptyList(),
)
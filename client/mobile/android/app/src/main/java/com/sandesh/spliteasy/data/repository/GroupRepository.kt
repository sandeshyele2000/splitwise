package com.sandesh.spliteasy.data.repository

import com.sandesh.spliteasy.data.remote.api.GroupsApi
import com.sandesh.spliteasy.data.remote.dto.CreateGroupRequest
import com.sandesh.spliteasy.data.remote.dto.GroupDTO
import javax.inject.Inject

class GroupsRepository @Inject constructor(private val groupsApi: GroupsApi) {
    suspend fun getGroup(id: Long): GroupDTO = groupsApi.getGroup(id)

    suspend fun friends(offset: Int) = groupsApi.friends(offset = offset)

    suspend fun createGroups(
        name: String,
        currency: String,
        friendIds: List<Long> = emptyList(),
    ): GroupDTO =
        groupsApi.createGroup(
            CreateGroupRequest(name = name.trim(), currency = currency, friendIds = friendIds)
        )

    suspend fun getGroups(limit: Int, offset: Int): List<GroupDTO> =
        groupsApi.getGroups(limit = limit, offset = offset)
}

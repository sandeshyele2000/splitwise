package com.sandesh.spliteasy.data.repository

import com.sandesh.spliteasy.data.local.OfflineLedger
import com.sandesh.spliteasy.data.remote.api.GroupsApi
import com.sandesh.spliteasy.data.remote.dto.CreateGroupRequest
import com.sandesh.spliteasy.data.remote.dto.GroupDTO
import javax.inject.Inject

class GroupsRepository
@Inject
constructor(
    private val groupsApi: GroupsApi,
    private val offline: OfflineLedger? = null,
) {

    private suspend inline fun <reified T> cached(key: String, fetch: suspend () -> T): T =
        if (offline != null) offline.read(key, fetch) else fetch()

    suspend fun getGroup(id: Long): GroupDTO = cached("group/$id") { groupsApi.getGroup(id) }

    suspend fun friends(offset: Int) = groupsApi.friends(offset = offset)

    suspend fun createGroups(
        name: String,
        currency: String,
        friendIds: List<Long> = emptyList(),
    ): GroupDTO =
        groupsApi.createGroup(
            CreateGroupRequest(name = name.trim(), currency = currency, friendIds = friendIds)
        )

    /** Reload every visible page so automatic updates never collapse pagination. */
    suspend fun getLoadedGroups(count: Int): List<GroupDTO> {
        val rows = mutableListOf<GroupDTO>()
        do {
            val page = getGroups(GROUP_PAGE_SIZE, rows.size)
            rows += page
            if (page.size < GROUP_PAGE_SIZE) break
        } while (rows.size < count)
        return rows
    }

    suspend fun getGroups(limit: Int, offset: Int): List<GroupDTO> =
        cached("groups/$limit/$offset") { groupsApi.getGroups(limit = limit, offset = offset) }

    companion object {
        const val GROUP_PAGE_SIZE = 20
    }
}

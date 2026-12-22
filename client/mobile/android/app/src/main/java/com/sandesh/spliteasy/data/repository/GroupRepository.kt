package com.sandesh.spliteasy.data.repository

import com.sandesh.spliteasy.data.remote.api.GroupsApi
import com.sandesh.spliteasy.data.remote.dto.CreateGroupRequest
import com.sandesh.spliteasy.data.remote.dto.GroupDTO
import retrofit2.HttpException
import javax.inject.Inject

class GroupsRepository @Inject constructor(
    private val groupsApi: GroupsApi,
    private val authRepository: AuthRepository,
) {

    suspend fun createGroups(name: String, currency: String): GroupDTO {
        return try {
            groupsApi.createGroup(
                CreateGroupRequest(
                    name = name.trim(),
                    currency = currency,
                ),
            )
        } catch (error: HttpException) {
            if (error.code() == 401) {
                authRepository.clearSession()
            }

            throw error
        }
    }

    suspend fun getGroups(
        limit: Int,
        offset: Int,
    ): List<GroupDTO> {

        return try {
            groupsApi.getGroups(
                limit = limit,
                offset = offset,
            )
        } catch (error: HttpException) {
            if (error.code() == 401) {
                authRepository.clearSession()
            }

            throw error
        }
    }


}
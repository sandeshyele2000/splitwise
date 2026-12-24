package com.sandesh.spliteasy.data.remote.api

import com.sandesh.spliteasy.data.remote.dto.CreateGroupRequest
import com.sandesh.spliteasy.data.remote.dto.GroupDTO
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query
import retrofit2.http.Path

interface GroupsApi {
    @GET("api/groups/{id}")
    suspend fun getGroup(@Path("id") id: Long): GroupDTO


    @POST("api/groups")
    suspend fun createGroup(@Body request: CreateGroupRequest): GroupDTO

    @GET("api/groups")
    suspend fun getGroups(
        @Query("limit") limit: Int,
        @Query("offset") offset: Int,
    ): List<GroupDTO>



}

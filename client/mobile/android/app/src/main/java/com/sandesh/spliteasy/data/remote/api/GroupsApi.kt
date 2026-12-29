package com.sandesh.spliteasy.data.remote.api

import com.sandesh.spliteasy.data.remote.dto.CreateGroupRequest
import com.sandesh.spliteasy.data.remote.dto.GroupDTO
import com.sandesh.spliteasy.data.remote.dto.PublicProfileDTO
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface GroupsApi {
    @GET("api/friends")
    suspend fun friends(
        @Query("limit") limit: Int = 100,
        @Query("offset") offset: Int = 0,
    ): List<PublicProfileDTO>

    @GET("api/groups/{id}") suspend fun getGroup(@Path("id") id: Long): GroupDTO

    @POST("api/groups") suspend fun createGroup(@Body request: CreateGroupRequest): GroupDTO

    @GET("api/groups")
    suspend fun getGroups(
        @Query("limit") limit: Int,
        @Query("offset") offset: Int,
    ): List<GroupDTO>
}

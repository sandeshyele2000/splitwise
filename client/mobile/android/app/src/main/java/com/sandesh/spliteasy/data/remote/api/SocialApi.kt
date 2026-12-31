package com.sandesh.spliteasy.data.remote.api

import com.sandesh.spliteasy.data.remote.dto.AddFriendsRequest
import com.sandesh.spliteasy.data.remote.dto.InvitationDTO
import com.sandesh.spliteasy.data.remote.dto.InvitePreviewDTO
import com.sandesh.spliteasy.data.remote.dto.InviteTokenRequest
import com.sandesh.spliteasy.data.remote.dto.PublicProfileDTO
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface SocialApi {
    @DELETE("api/friends/{id}")
    suspend fun removeFriend(@Path("id") id: Long, @Header("Authorization") bearer: String)

    @POST("api/friends/{id}") suspend fun addFriend(@Path("id") id: Long)

    @GET("api/friends")
    suspend fun friends(
        @Query("limit") limit: Int = 100,
        @Query("offset") offset: Int = 0,
    ): List<PublicProfileDTO>

    @GET("api/profiles/{id}") suspend fun profile(@Path("id") id: Long): PublicProfileDTO

    @GET("api/me/friend-invite") suspend fun friendInvite(): InvitationDTO

    @POST("api/me/friend-invite") suspend fun createFriendInvite(): InvitationDTO

    @DELETE("api/me/friend-invite") suspend fun revokeFriendInvite()

    @GET("api/groups/{id}/invite") suspend fun groupInvite(@Path("id") id: Long): InvitationDTO

    @POST("api/groups/{id}/invite")
    suspend fun createGroupInvite(@Path("id") id: Long): InvitationDTO

    @DELETE("api/groups/{id}/invite") suspend fun revokeGroupInvite(@Path("id") id: Long)

    @POST("api/groups/{id}/friends")
    suspend fun addFriends(@Path("id") id: Long, @Body request: AddFriendsRequest)

    @POST("api/invites/preview")
    suspend fun preview(@Body request: InviteTokenRequest): InvitePreviewDTO

    @POST("api/invites/accept")
    suspend fun accept(@Body request: InviteTokenRequest): InvitePreviewDTO
}

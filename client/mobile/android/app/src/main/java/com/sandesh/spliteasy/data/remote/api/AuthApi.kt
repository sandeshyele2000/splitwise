package com.sandesh.spliteasy.data.remote.api

import com.sandesh.spliteasy.data.remote.dto.LoginRequest
import com.sandesh.spliteasy.data.remote.dto.LoginResponse
import com.sandesh.spliteasy.data.remote.dto.RegisterRequest
import com.sandesh.spliteasy.data.remote.dto.SaveAvatarRequest
import com.sandesh.spliteasy.data.remote.dto.UserDTO
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT

interface AuthApi {
    @POST("api/auth/register") suspend fun register(@Body request: RegisterRequest): UserDTO

    @POST("api/auth/login") suspend fun login(@Body request: LoginRequest): LoginResponse

    @PUT("api/me/avatar")
    suspend fun saveAvatar(
        @Header("Authorization") authorization: String,
        @Body request: SaveAvatarRequest,
    ): UserDTO

    @GET("api/me") suspend fun me(@Header("Authorization") authorization: String): UserDTO

    @POST("api/auth/logout") suspend fun logout(@Header("Authorization") authorization: String)
}

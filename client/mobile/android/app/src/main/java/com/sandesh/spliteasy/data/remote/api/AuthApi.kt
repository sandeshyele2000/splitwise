package com.sandesh.spliteasy.data.remote.api

import com.sandesh.spliteasy.data.remote.dto.LoginRequest
import com.sandesh.spliteasy.data.remote.dto.LoginResponse
import com.sandesh.spliteasy.data.remote.dto.UserDTO
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST

interface AuthApi {

    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequest): LoginResponse

    @POST("api/auth/logout")
    suspend fun logout(@Header("Authorization") authorization: String)

}

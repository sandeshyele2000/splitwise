package com.sandesh.spliteasy.data.remote.api

import com.sandesh.spliteasy.data.remote.dto.FirstUseDTO
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PUT
import retrofit2.http.Path

interface FirstUseApi {
    @GET("api/me/first-use")
    suspend fun progress(@Header("Authorization") bearer: String): FirstUseDTO

    @PUT("api/me/first-use/{guide}")
    suspend fun complete(@Header("Authorization") bearer: String, @Path("guide") guide: String)
}

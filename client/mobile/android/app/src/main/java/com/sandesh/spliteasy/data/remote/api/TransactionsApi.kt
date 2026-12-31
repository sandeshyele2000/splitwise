package com.sandesh.spliteasy.data.remote.api

import com.sandesh.spliteasy.data.remote.dto.PersonalAnalyticsDTO
import com.sandesh.spliteasy.data.remote.dto.TransactionPageDTO
import retrofit2.http.GET
import retrofit2.http.Query

interface TransactionsApi {
    @GET("api/me/analytics")
    suspend fun analytics(
        @Query("from") from: String,
        @Query("to") to: String,
    ): PersonalAnalyticsDTO

    @GET("api/transactions")
    suspend fun getTransactions(
        @Query("limit") limit: Int,
        @Query("cursor") cursor: String?,
        @Query("type") type: String?,
        @Query("from") from: String? = null,
        @Query("to") to: String? = null,
    ): TransactionPageDTO
}

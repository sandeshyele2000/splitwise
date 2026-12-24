package com.sandesh.spliteasy.data.remote.api

import com.sandesh.spliteasy.data.remote.dto.TransactionPageDTO
import retrofit2.http.GET
import retrofit2.http.Query

interface TransactionsApi {
    @GET("api/transactions")
    suspend fun getTransactions(
        @Query("limit") limit: Int,
        @Query("cursor") cursor: String?,
        @Query("type") type: String?,
    ): TransactionPageDTO
}

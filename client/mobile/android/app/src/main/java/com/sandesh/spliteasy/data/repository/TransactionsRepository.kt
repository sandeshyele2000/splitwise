package com.sandesh.spliteasy.data.repository

import com.sandesh.spliteasy.data.remote.api.TransactionsApi
import com.sandesh.spliteasy.data.remote.dto.TransactionPageDTO
import javax.inject.Inject

class TransactionsRepository @Inject constructor(private val api: TransactionsApi) {
    suspend fun getTransactions(limit: Int, cursor: String?, type: String?): TransactionPageDTO =
        api.getTransactions(limit, cursor, type)
}

package com.sandesh.spliteasy.data.repository

import com.sandesh.spliteasy.data.local.OfflineLedger
import com.sandesh.spliteasy.data.remote.api.TransactionsApi
import com.sandesh.spliteasy.data.remote.dto.PersonalAnalyticsDTO
import com.sandesh.spliteasy.data.remote.dto.TransactionPageDTO
import javax.inject.Inject

class TransactionsRepository
@Inject
constructor(private val api: TransactionsApi, private val offline: OfflineLedger? = null) {
    suspend fun analytics(from: String, to: String): PersonalAnalyticsDTO =
        if (offline == null) api.analytics(from, to)
        else offline.read("personal-analytics/$from/$to") { api.analytics(from, to) }

    suspend fun getTransactions(
        limit: Int,
        cursor: String?,
        type: String?,
        from: String? = null,
        to: String? = null,
    ): TransactionPageDTO {
        val key = "activity/$limit/$cursor/$type/$from/$to"
        return if (offline == null) api.getTransactions(limit, cursor, type, from, to)
        else offline.read(key) { api.getTransactions(limit, cursor, type, from, to) }
    }
}

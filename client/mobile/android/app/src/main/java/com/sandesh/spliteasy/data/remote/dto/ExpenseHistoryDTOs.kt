package com.sandesh.spliteasy.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class SettlementCheckpointDTO(
    val id: Long,
    val expenseCount: Long,
    val settledAt: String,
)

@Serializable
data class ExpenseHistoryPageDTO(
    val expenses: List<ExpenseDTO>,
    val checkpoint: SettlementCheckpointDTO? = null,
    val nextOffset: Int? = null,
)

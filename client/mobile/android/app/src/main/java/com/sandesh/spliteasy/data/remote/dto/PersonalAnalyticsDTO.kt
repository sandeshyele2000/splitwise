package com.sandesh.spliteasy.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class PersonalAnalyticsDTO(
    val userId: Long,
    val from: String,
    val to: String,
    val currencies: List<CurrencyAnalyticsDTO> = emptyList(),
)

@Serializable
data class CurrencyAnalyticsDTO(
    val currency: String,
    val totalSpent: String,
    val periodSpent: String,
    val spendingByCategory: List<CategorySpendingDTO> = emptyList(),
    val spendingByDay: List<DailySpendingDTO> = emptyList(),
    val categorySpendingByDay: List<CategoryDayDTO> = emptyList(),
)

@Serializable data class DailySpendingDTO(val day: String, val amount: String)

@Serializable
data class CategoryDayDTO(
    val day: String,
    val category: String,
    val categoryDetail: String = "",
    val amount: String,
)

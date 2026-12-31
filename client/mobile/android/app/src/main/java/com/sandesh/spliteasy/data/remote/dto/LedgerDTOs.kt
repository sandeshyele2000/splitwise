@file:OptIn(ExperimentalSerializationApi::class)

package com.sandesh.spliteasy.data.remote.dto

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

@Serializable
data class MemberDTO(
    val userId: Long,
    val name: String? = null,
    val avatar: AvatarDTO? = null,
    val avatarVersion: Long = 0,
)

@Serializable data class MemberRequest(val userId: Long)

@Serializable data class RenameGroupRequest(val name: String)

@Serializable
data class ExpenseParticipant(
    val userId: Long,
    val amount: Long? = null,
    val basisPoints: Long? = null,
)

@Serializable
data class ExpenseRequest(
    val description: String,
    val amount: Long,
    val paidBy: Long,
    val splitType: String,
    val participants: List<ExpenseParticipant>,
    val expenseDate: String,
    val category: String = "other",
    @EncodeDefault val notes: String = "",
    @EncodeDefault val photos: List<String> = emptyList(),
    @EncodeDefault val categoryDetail: String = "",
)

@Serializable data class ExpenseShareDTO(val userId: Long, val amount: Long)

@Serializable
data class ExpenseDTO(
    val id: Long,
    val description: String,
    val amount: Long,
    val paidBy: Long,
    val createdBy: Long,
    val splitType: String,
    val expenseDate: String,
    val version: Long,
    val shares: List<ExpenseShareDTO>,
    val category: String = "other",
    val notes: String = "",
    val photos: List<String> = emptyList(),
    val categoryDetail: String = "",
)

@Serializable data class BalanceDTO(val userId: Long, val net: Long)

@Serializable data class PaymentDTO(val fromUserId: Long, val toUserId: Long, val amount: Long)

@Serializable
data class BalancesDTO(val balances: List<BalanceDTO>, val suggestedPayments: List<PaymentDTO>)

@Serializable
data class SettlementDTO(
    val id: Long,
    val fromUserId: Long,
    val toUserId: Long,
    val amount: Long,
    val createdBy: Long,
)

@Serializable data class CategorySpendingDTO(val category: String, val amount: String)

@Serializable
data class PersonalSpendingDTO(
    val totalSpent: String,
    val spendingByCategory: List<CategorySpendingDTO> = emptyList(),
)

@Serializable
data class LedgerAnalyticsDTO(
    val from: String,
    val to: String,
    val totalSpent: String,
    val expenseCount: Long,
    val personalSpending: PersonalSpendingDTO,
    val spendingByCategory: List<CategorySpendingDTO>,
)

@Serializable
data class BudgetRequest(val category: String, val from: String, val to: String, val amount: Long)

@Serializable
data class BudgetDTO(
    val id: Long,
    val category: String,
    val from: String,
    val to: String,
    val amount: String,
    val spent: String,
    val remaining: String,
    val version: Long,
)

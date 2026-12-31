package com.sandesh.spliteasy.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class TransactionType {
    @SerialName("expense") Expense,
    @SerialName("settlement") Settlement,
}

@Serializable
data class TransactionPersonDTO(val id: Long, val name: String, val avatar: AvatarDTO? = null)

@Serializable
data class TransactionDTO(
    val id: Long,
    val type: TransactionType,
    val groupId: Long,
    val groupName: String,
    val currency: String,
    val amount: Long,
    val payer: TransactionPersonDTO,
    val createdAt: String,
    val description: String? = null,
    val yourShare: Long? = null,
    val payee: TransactionPersonDTO? = null,
    val actor: TransactionPersonDTO? = null,
) {
    val key: String
        get() = "${type.name}:$id"
}

@Serializable
data class TransactionPageDTO(
    val userId: Long,
    val items: List<TransactionDTO>,
    val nextCursor: String?,
)

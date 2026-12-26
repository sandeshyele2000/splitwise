package com.sandesh.spliteasy.data.repository

import com.sandesh.spliteasy.data.remote.api.LedgerApi
import com.sandesh.spliteasy.data.remote.dto.*
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import retrofit2.HttpException
import javax.inject.Inject

class LedgerRepository @Inject constructor(private val api: LedgerApi) {
    suspend fun members(group: Long): List<LedgerMember> = coroutineScope {
        api.members(group, limit = 100).chunked(8).flatMap { batch ->
            batch.map { member -> async { memberDetails(member.userId) } }.awaitAll()
        }
    }

    private suspend fun memberDetails(id: Long): LedgerMember {
        val name = try {
            api.user(id).name
        } catch (error: HttpException) {
            if (error.code() != 403 && error.code() != 404) throw error
            null
        }
        return LedgerMember(id, name)
    }

    suspend fun progression() = api.progression()
    suspend fun users(offset: Int) = api.users(offset)
    suspend fun lookup(id: Long) = api.user(id)
    suspend fun addMember(group: Long, user: Long) = api.addMember(group, MemberRequest(user))
    suspend fun removeMember(group: Long, user: Long) = api.removeMember(group, user)
    suspend fun rename(group: Long, name: String) = api.rename(group, RenameGroupRequest(name))
    suspend fun deleteGroup(group: Long) = api.deleteGroup(group)
    suspend fun expenses(group: Long, offset: Int) = api.expenses(group, offset)
    suspend fun expense(group: Long, id: Long) = api.expense(group, id)
    suspend fun createExpense(group: Long, key: String, request: ExpenseRequest) = api.createExpense(group, key, request)
    suspend fun updateExpense(group: Long, id: Long, version: Long, request: ExpenseRequest) = api.updateExpense(group, id, version, request)
    suspend fun deleteExpense(group: Long, id: Long, version: Long) = api.deleteExpense(group, id, version)
    suspend fun balances(group: Long) = api.balances(group)
    suspend fun settlements(group: Long, offset: Int) = api.settlements(group, offset)
    suspend fun settle(group: Long, payment: PaymentDTO) = api.settle(group, payment)
    suspend fun undoSettlement(group: Long, id: Long) = api.undoSettlement(group, id)
    suspend fun analytics(group: Long, from: String, to: String) = api.analytics(group, from, to)
    suspend fun budgets(group: Long, offset: Int) = api.budgets(group, offset)
    suspend fun saveBudget(group: Long, budget: BudgetDTO?, request: BudgetRequest) =
        if (budget == null) api.createBudget(group, request)
        else api.updateBudget(group, budget.id, budget.version, request)
    suspend fun deleteBudget(group: Long, budget: BudgetDTO) = api.deleteBudget(group, budget.id, budget.version)

}

data class LedgerMember(val id: Long, val name: String?)

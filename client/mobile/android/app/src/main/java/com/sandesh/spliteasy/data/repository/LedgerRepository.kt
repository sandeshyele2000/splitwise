package com.sandesh.spliteasy.data.repository

import android.content.Context
import android.net.Uri
import com.sandesh.spliteasy.data.local.OfflineLedger
import com.sandesh.spliteasy.data.local.PendingExpense
import com.sandesh.spliteasy.data.remote.api.LedgerApi
import com.sandesh.spliteasy.data.remote.dto.*
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.HttpException

class LedgerRepository
@Inject
constructor(
    private val api: LedgerApi,
    private val offline: OfflineLedger? = null,
    @param:ApplicationContext private val context: Context? = null,
) {

    private suspend inline fun <reified T> cached(key: String, fetch: suspend () -> T): T =
        if (offline != null) offline.read(key, fetch) else fetch()

    suspend fun uploadPhoto(group: Long, id: String, uri: Uri) =
        withContext(Dispatchers.IO) {
            val resolver = checkNotNull(context).contentResolver
            val bytes =
                checkNotNull(resolver.openInputStream(uri)).use { input ->
                    val output = ByteArrayOutputStream()
                    val buffer = ByteArray(8192)
                    while (output.size() <= 5 * 1024 * 1024) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        output.write(buffer, 0, count)
                    }
                    output.toByteArray()
                }
            require(bytes.size <= 5 * 1024 * 1024)
            api.uploadPhoto(
                group,
                id,
                bytes.toRequestBody("application/octet-stream".toMediaType()),
            )
        }

    suspend fun photo(group: Long, id: String): ByteArray =
        withContext(Dispatchers.IO) {
            api.photo(group, id).use { it.bytes() }
        }

    suspend fun expenseHistory(
        group: Long,
        offset: Int = 0,
        settled: Boolean = false,
        checkpointId: Long? = null,
    ): ExpenseHistoryPageDTO =
        cached("history/$group/$settled/$checkpointId/$offset") {
            val page =
                try {
                    api.expenseHistory(
                        group,
                        offset,
                        if (settled) "settled" else "current",
                        checkpointId,
                    )
                } catch (error: HttpException) {
                    if (error.code() != 404 || settled) throw error
                    null
                }
            if (page != null) return@cached page
            // Older servers keep the ordinary expense list, without claiming coverage.
            check(!settled)
            val expenses = api.expenses(group, offset)
            ExpenseHistoryPageDTO(
                expenses = expenses,
                nextOffset = if (expenses.size == 20) offset + expenses.size else null,
            )
        }

    suspend fun members(group: Long): List<LedgerMember> =
        cached("members/$group") { api.members(group, limit = 100) }
            .map {
                LedgerMember(it.userId, it.name, it.avatar)
            }

    suspend fun removeMember(group: Long, user: Long) = api.removeMember(group, user)

    suspend fun rename(group: Long, name: String) = api.rename(group, RenameGroupRequest(name))

    suspend fun deleteGroup(group: Long) = api.deleteGroup(group)

    suspend fun expenses(group: Long, offset: Int) = api.expenses(group, offset)

    suspend fun expense(group: Long, id: Long) =
        cached("expense/$group/$id") { api.expense(group, id) }

    suspend fun createExpense(group: Long, key: String, request: ExpenseRequest) =
        api.createExpense(group, key, request)

    suspend fun removePending(owner: Long, key: String) {
        offline?.dao?.requestRemoval(owner, key)
    }

    suspend fun dismissRejected(owner: Long, key: String) {
        offline?.dao?.dismissRejected(owner, key)
    }

    fun savedBalances(owner: Long, group: Long) =
        offline?.savedReads?.map { (owner to "balances/$group") in it } ?: flowOf(false)

    fun pending(owner: Long, group: Long) =
        if (offline != null) offline.dao.observe(owner, group) else flowOf(emptyList())

    suspend fun submitCreate(group: Long, key: String, request: ExpenseRequest) {
        if (offline == null) {
            createExpense(group, key, request)
            return
        }
        val session = checkNotNull(offline.auth.session.value)
        val change =
            PendingExpense(
                key,
                session.user.id,
                group,
                null,
                0,
                request.description,
                offline.json.encodeToString(request),
            )
        submit(change, session.token) { api.createExpense(group, key, request, it) }
    }

    suspend fun submitDelete(group: Long, expense: ExpenseDTO) {
        if (offline == null) {
            deleteExpense(group, expense.id, expense.version)
            return
        }
        val session = checkNotNull(offline.auth.session.value)
        val key = "delete/${session.user.id}/$group/${expense.id}/${expense.version}"
        val change =
            PendingExpense(
                key,
                session.user.id,
                group,
                expense.id,
                expense.version,
                expense.description,
                null,
            )
        submit(change, session.token) { api.deleteExpense(group, expense.id, expense.version, it) }
    }

    private suspend fun submit(
        change: PendingExpense,
        token: String,
        send: suspend (String) -> Unit,
    ) {
        val offline = checkNotNull(offline)
        try {
            send("Bearer $token")
        } catch (error: IOException) {
            currentCoroutineContext().ensureActive()
            if (offline.auth.session.value?.token != token) throw error
            offline.dao.enqueue(change)
            offline.schedule()
        }
    }

    suspend fun updateExpense(group: Long, id: Long, version: Long, request: ExpenseRequest) =
        api.updateExpense(group, id, version, request)

    suspend fun deleteExpense(group: Long, id: Long, version: Long) =
        api.deleteExpense(group, id, version)

    suspend fun balances(group: Long) = cached("balances/$group") { api.balances(group) }

    suspend fun settlements(group: Long, offset: Int) =
        cached("settlements/$group/$offset") { api.settlements(group, offset) }

    suspend fun settle(group: Long, payment: PaymentDTO) = api.settle(group, payment)

    suspend fun analytics(group: Long, from: String, to: String) = api.analytics(group, from, to)

    suspend fun budgets(group: Long, offset: Int) = api.budgets(group, offset)

    suspend fun saveBudget(group: Long, budget: BudgetDTO?, request: BudgetRequest) =
        if (budget == null) api.createBudget(group, request)
        else api.updateBudget(group, budget.id, budget.version, request)

    suspend fun deleteBudget(group: Long, budget: BudgetDTO) =
        api.deleteBudget(group, budget.id, budget.version)
}

data class LedgerMember(val id: Long, val name: String?, val avatar: AvatarDTO? = null)

package com.sandesh.spliteasy.data.local

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ListenableWorker
import androidx.work.WorkerParameters
import com.sandesh.spliteasy.data.remote.api.LedgerApi
import com.sandesh.spliteasy.data.remote.dto.ExpenseRequest
import com.sandesh.spliteasy.data.remote.dto.LoginResponse
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.io.IOException
import java.time.Instant
import kotlinx.serialization.json.Json
import retrofit2.HttpException

@EntryPoint
@InstallIn(SingletonComponent::class)
interface ExpenseSyncDependencies {
    fun offline(): OfflineLedger

    fun api(): LedgerApi

    fun sessions(): SessionStore
}

class ExpenseSyncWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val deps =
            EntryPointAccessors.fromApplication(
                applicationContext,
                ExpenseSyncDependencies::class.java,
            )
        return replay(deps.offline().dao, deps.offline().json, deps.api()) {
            deps.sessions().read()
        }
    }
}

internal suspend fun replay(
    dao: OfflineDao,
    json: Json,
    api: LedgerApi,
    currentSession: suspend () -> LoginResponse?,
): ListenableWorker.Result {
    while (true) {
        val session = currentSession() ?: return ListenableWorker.Result.success()
        if (!Instant.parse(session.expiresAt).isAfter(Instant.now()))
            return ListenableWorker.Result.success()
        val owner = session.user.id
        val item = dao.next(owner) ?: return ListenableWorker.Result.success()
        val bearer = "Bearer ${session.token}"
        try {
            if (item.expenseId == null) {
                val request = json.decodeFromString<ExpenseRequest>(checkNotNull(item.payload))
                val created = api.createExpense(item.groupId, item.key, request, bearer)
                dao.finishCreate(item, created.id, created.version)
                continue
            } else {
                api.deleteExpense(item.groupId, item.expenseId, item.version, bearer)
            }
        } catch (_: IOException) {
            return ListenableWorker.Result.retry()
        } catch (error: HttpException) {
            when {
                error.code() == 401 -> return ListenableWorker.Result.success()
                error.code() in listOf(408, 429) || error.code() >= 500 ->
                    return ListenableWorker.Result.retry()
                error.code() == 404 && item.expenseId != null -> Unit
                else -> {
                    dao.reject(owner, item.key)
                    continue
                }
            }
        }
        dao.remove(owner, item.key)
    }
}

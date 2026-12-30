package com.sandesh.spliteasy.data.local

import android.content.Context
import androidx.room.Room
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.sandesh.spliteasy.data.repository.AuthRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.json.Json
import retrofit2.HttpException

@Singleton
class OfflineLedger
@Inject
constructor(
    @param:ApplicationContext private val context: Context,
    val auth: AuthRepository,
    val json: Json,
) : AutoCloseable {
    val savedReads = MutableStateFlow(emptySet<Pair<Long, String>>())

    private val database =
        Room.databaseBuilder(
                context,
                OfflineDatabase::class.java,
                context.noBackupFilesDir.resolve("ledger.db").absolutePath,
            )
            .build()

    val dao = database.dao()

    override fun close() = database.close()

    suspend inline fun <reified T> read(key: String, fetch: suspend () -> T): T {
        val session = auth.session.value ?: return fetch()
        val owner = session.user.id
        val result =
            try {
                fetch()
            } catch (error: HttpException) {
                if (error.code() in listOf(403, 404)) dao.forget(owner, key)
                throw error
            } catch (error: IOException) {
                currentCoroutineContext().ensureActive()
                if (auth.session.value?.token != session.token) throw error
                val snapshot = dao.snapshot(owner, key) ?: throw error
                savedReads.update { it + (owner to key) }
                return json.decodeFromString(snapshot)
            }
        if (auth.session.value?.token == session.token) {
            dao.save(Snapshot(owner, key, json.encodeToString(result)))
            savedReads.update { it - (owner to key) }
        }
        return result
    }

    suspend fun resumePending(owner: Long) {
        if (dao.next(owner) != null) schedule()
    }

    fun schedule() {
        val request =
            OneTimeWorkRequestBuilder<ExpenseSyncWorker>()
                .setConstraints(
                    Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
                )
                .build()
        WorkManager.getInstance(context)
            .enqueueUniqueWork(
                "expense-sync",
                ExistingWorkPolicy.APPEND_OR_REPLACE,
                request,
            )
    }
}

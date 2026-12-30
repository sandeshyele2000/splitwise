package com.sandesh.spliteasy.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Entity(primaryKeys = ["owner", "key"])
data class Snapshot(val owner: Long, val key: String, val json: String)

@Entity
data class PendingExpense(
    @PrimaryKey val key: String,
    val owner: Long,
    val groupId: Long,
    val expenseId: Long?,
    val version: Long,
    val description: String,
    val payload: String?,
    val rejected: Boolean = false,
    val removalRequested: Boolean = false,
)

@Dao
interface OfflineDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun save(snapshot: Snapshot)

    @Query("SELECT json FROM Snapshot WHERE owner = :owner AND `key` = :key")
    suspend fun snapshot(owner: Long, key: String): String?

    @Query("DELETE FROM Snapshot WHERE owner = :owner AND `key` = :key")
    suspend fun forget(owner: Long, key: String)

    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun enqueue(change: PendingExpense)

    @Query(
        "SELECT * FROM PendingExpense WHERE owner = :owner AND groupId = :groupId ORDER BY rowid"
    )
    fun observe(owner: Long, groupId: Long): Flow<List<PendingExpense>>

    @Query(
        "SELECT * FROM PendingExpense WHERE owner = :owner AND rejected = 0 ORDER BY rowid LIMIT 1"
    )
    suspend fun next(owner: Long): PendingExpense?

    @Query(
        "UPDATE PendingExpense SET removalRequested = 1 " +
            "WHERE owner = :owner AND `key` = :key AND expenseId IS NULL AND rejected = 0"
    )
    suspend fun requestRemoval(owner: Long, key: String)

    @Query("SELECT removalRequested FROM PendingExpense WHERE owner = :owner AND `key` = :key")
    suspend fun removalRequested(owner: Long, key: String): Boolean?

    // A timed-out create may already exist on the server. Resolve its original key before deleting.
    @Transaction
    suspend fun finishCreate(item: PendingExpense, serverId: Long, serverVersion: Long) {
        if (removalRequested(item.owner, item.key) == true) {
            enqueue(
                item.copy(
                    key = "undo/${item.key}",
                    expenseId = serverId,
                    version = serverVersion,
                    payload = null,
                    removalRequested = false,
                )
            )
        }
        remove(item.owner, item.key)
    }

    @Query("DELETE FROM PendingExpense WHERE owner = :owner AND `key` = :key")
    suspend fun remove(owner: Long, key: String)

    @Query("DELETE FROM PendingExpense WHERE owner = :owner AND `key` = :key AND rejected = 1")
    suspend fun dismissRejected(owner: Long, key: String)

    @Query("UPDATE PendingExpense SET rejected = 1 WHERE owner = :owner AND `key` = :key")
    suspend fun reject(owner: Long, key: String)
}

@Database(entities = [Snapshot::class, PendingExpense::class], version = 1, exportSchema = false)
abstract class OfflineDatabase : RoomDatabase() {
    abstract fun dao(): OfflineDao
}

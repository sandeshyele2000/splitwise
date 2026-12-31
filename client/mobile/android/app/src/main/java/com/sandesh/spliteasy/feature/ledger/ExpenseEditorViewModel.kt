package com.sandesh.spliteasy.feature.ledger

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sandesh.spliteasy.data.remote.dto.ExpenseDTO
import com.sandesh.spliteasy.data.remote.dto.ExpenseRequest
import com.sandesh.spliteasy.data.remote.dto.GroupDTO
import com.sandesh.spliteasy.data.repository.GroupsRepository
import com.sandesh.spliteasy.data.repository.LedgerMember
import com.sandesh.spliteasy.data.repository.LedgerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import retrofit2.HttpException

data class ExpenseEditorState(
    val groups: List<GroupDTO> = emptyList(),
    val group: GroupDTO? = null,
    val members: List<LedgerMember> = emptyList(),
    val original: ExpenseDTO? = null,
    val moreGroups: Boolean = false,
    val busy: Boolean = false,
    val refreshing: Boolean = false,
    val failed: Boolean = false,
    val conflict: Boolean = false,
    val pendingCreate: Boolean = false,
    val done: Boolean = false,
)

@HiltViewModel
class ExpenseEditorViewModel
@Inject
constructor(
    private val groups: GroupsRepository,
    private val ledger: LedgerRepository,
    private val saved: SavedStateHandle,
    private val json: Json,
) : ViewModel() {
    private val _state =
        MutableStateFlow(
            ExpenseEditorState(
                pendingCreate = saved.get<String>(PendingRequest) != null,
                done = saved.get<Boolean>(Done) == true,
            )
        )
    val state = _state.asStateFlow()
    private var expenseId: Long? = null

    private var loadRequested = false

    fun ensureLoaded(groupId: Long?, expenseId: Long?) {
        if (!loadRequested) load(groupId, expenseId)
    }

    fun load(groupId: Long?, expenseId: Long?, refreshing: Boolean = false) {
        if (_state.value.busy || _state.value.done) return
        loadRequested = true
        this.expenseId = expenseId
        val selected = saved.get<Long>(SelectedGroup) ?: groupId
        if (selected == null) loadGroups(reset = true, refreshing = refreshing)
        else selectGroup(selected, refreshing)
    }

    fun loadGroups(reset: Boolean = false, refreshing: Boolean = false) =
        request(refreshing) {
            val previous = if (reset) emptyList() else _state.value.groups
            val page = groups.getGroups(GroupPageSize, previous.size)
            _state.update {
                it.copy(groups = previous + page, moreGroups = page.size == GroupPageSize)
            }
        }

    fun selectGroup(id: Long, refreshing: Boolean = false) =
        request(refreshing) {
            val group = groups.getGroup(id)
            val members = ledger.members(id)
            val original = expenseId?.let { ledger.expense(id, it) }
            saved[SelectedGroup] = id
            _state.update { it.copy(group = group, members = members, original = original) }
        }

    suspend fun photo(id: String): ByteArray = ledger.photo(checkNotNull(_state.value.group).id, id)

    fun uploadPhoto(uri: Uri, onUploaded: (String) -> Unit) = request {
        val group = checkNotNull(_state.value.group)
        val id = UUID.randomUUID().toString()
        ledger.uploadPhoto(group.id, id, uri)
        onUploaded(id)
    }

    fun save(payload: ExpenseRequest?) = request {
        val group = checkNotNull(_state.value.group)
        val original = _state.value.original
        if (original != null) {
            ledger.updateExpense(group.id, original.id, original.version, checkNotNull(payload))
        } else {
            val key = saved.get<String>(RequestKey) ?: UUID.randomUUID().toString()
            val encoded =
                saved.get<String>(PendingRequest) ?: json.encodeToString(checkNotNull(payload))
            saved[RequestKey] = key
            saved[PendingRequest] = encoded
            _state.update { it.copy(pendingCreate = true) }
            try {
                ledger.submitCreate(group.id, key, json.decodeFromString<ExpenseRequest>(encoded))
            } catch (error: HttpException) {
                if (error.code() in listOf(400, 401, 403, 404, 422)) clearPending()
                throw error
            }
        }
        saved[Done] = true
        clearPending()
        _state.update { it.copy(done = true) }
    }

    private fun clearPending() {
        saved.remove<String>(RequestKey)
        saved.remove<String>(PendingRequest)
        _state.update { it.copy(pendingCreate = false) }
    }

    private fun request(refreshing: Boolean = false, action: suspend () -> Unit) {
        if (_state.value.busy || _state.value.done) return
        _state.update {
            it.copy(busy = true, refreshing = refreshing, failed = false, conflict = false)
        }
        viewModelScope.launch {
            try {
                action()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _state.update {
                    it.copy(failed = true, conflict = (error as? HttpException)?.code() == 409)
                }
            } finally {
                _state.update { it.copy(busy = false, refreshing = false) }
            }
        }
    }

    private companion object {
        const val SelectedGroup = "editor_group"
        const val PendingRequest = "editor_payload"
        const val RequestKey = "editor_idempotency"
        const val Done = "editor_done"
        const val GroupPageSize = GroupsRepository.GROUP_PAGE_SIZE
    }
}

package com.sandesh.spliteasy.feature.groups

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sandesh.spliteasy.data.remote.dto.GroupDTO
import com.sandesh.spliteasy.data.remote.dto.PublicProfileDTO
import com.sandesh.spliteasy.data.repository.GroupsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

private const val MAX_GROUP_NAME_LENGTH = 100

enum class GroupCurrency {
    INR,
    USD,
    EUR,
    GBP,
    CAD,
    AUD,
    JPY,
}

data class CreateGroupUiState(
    val friends: List<PublicProfileDTO> = emptyList(),
    val selectedFriends: Set<Long> = emptySet(),
    val friendsLoading: Boolean = false,
    val friendsFailed: Boolean = false,
    val moreFriends: Boolean = false,
    val name: String = "",
    val currency: GroupCurrency = GroupCurrency.INR,
    val submitted: Boolean = false,
    val isSaving: Boolean = false,
    val hasError: Boolean = false,
    val createdGroup: GroupDTO? = null,
    val createRequested: Boolean = false,
) {
    val nameError: Boolean
        get() {
            val trimmed = name.trim()
            val length = trimmed.codePointCount(0, trimmed.length)
            return submitted && (length == 0 || length > MAX_GROUP_NAME_LENGTH)
        }
}

@HiltViewModel
class CreateGroupViewModel
@Inject
constructor(
    private val groupsRepository: GroupsRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val _uiState =
        MutableStateFlow(
            CreateGroupUiState(
                selectedFriends =
                    savedStateHandle.get<LongArray>("selected_friends")?.toSet() ?: emptySet(),
                name = savedStateHandle[NAME] ?: "",
                currency =
                    GroupCurrency.entries.firstOrNull {
                        it.name == savedStateHandle.get<String>(CURRENCY)
                    } ?: GroupCurrency.INR,
                createdGroup =
                    savedStateHandle.get<String>(CREATED_GROUP)?.let {
                        Json.decodeFromString<GroupDTO>(it)
                    },
                createRequested = savedStateHandle[REQUESTED] ?: false,
            )
        )
    val uiState = _uiState.asStateFlow()

    private var requestedFriendsRevision: Int? = null
    private var desiredFriendsRevision = 0

    fun ensureFriendsLoaded(revision: Int = 0) {
        desiredFriendsRevision = revision
        if (requestedFriendsRevision != revision && !_uiState.value.friendsLoading) loadFriends()
    }

    fun loadFriends(more: Boolean = false) {
        if (_uiState.value.friendsLoading || (more && !_uiState.value.moreFriends)) return
        if (!more) requestedFriendsRevision = desiredFriendsRevision
        _uiState.update { it.copy(friendsLoading = true, friendsFailed = false) }
        viewModelScope.launch {
            try {
                val previous = if (more) _uiState.value.friends else emptyList()
                val page = groupsRepository.friends(previous.size)
                _uiState.update {
                    it.copy(friends = previous + page, moreFriends = page.size == 100)
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _uiState.update { it.copy(friendsFailed = true) }
            } finally {
                if (isActive) {
                    _uiState.update { it.copy(friendsLoading = false) }
                    if (requestedFriendsRevision != desiredFriendsRevision)
                        ensureFriendsLoaded(desiredFriendsRevision)
                }
            }
        }
    }

    fun toggleFriend(id: Long) {
        if (_uiState.value.isSaving) return
        val selected = _uiState.value.selectedFriends.toMutableSet()
        if (id in selected) selected.remove(id) else if (selected.size < 99) selected.add(id)
        savedStateHandle["selected_friends"] = selected.toLongArray()
        _uiState.update { it.copy(selectedFriends = selected) }
    }

    fun onNameChange(name: String) {
        if (_uiState.value.isSaving || _uiState.value.createdGroup != null) return
        savedStateHandle[NAME] = name
        _uiState.update { it.copy(name = name, hasError = false) }
    }

    fun onCurrencyChange(currency: GroupCurrency) {
        if (_uiState.value.isSaving || _uiState.value.createdGroup != null) return
        savedStateHandle[CURRENCY] = currency.name
        _uiState.update { it.copy(currency = currency, hasError = false) }
    }

    fun createGroup() {
        val current = _uiState.value
        if (current.isSaving || current.createdGroup != null) return
        _uiState.update { it.copy(submitted = true, hasError = false) }
        val input = _uiState.value
        if (input.nameError) return
        savedStateHandle[REQUESTED] = true
        _uiState.update { it.copy(isSaving = true, createRequested = true) }

        viewModelScope.launch {
            try {
                val group =
                    groupsRepository.createGroups(
                        input.name,
                        input.currency.name,
                        input.selectedFriends.toList(),
                    )
                // Restore a confirmed response without sending another POST after recreation.
                savedStateHandle[CREATED_GROUP] = Json.encodeToString(group)
                _uiState.update { it.copy(createdGroup = group) }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _uiState.update { it.copy(hasError = true) }
            } finally {
                _uiState.update { it.copy(isSaving = false) }
            }
        }
    }

    private companion object {
        const val NAME = "group_name"
        const val CURRENCY = "group_currency"
        const val CREATED_GROUP = "created_group"
        const val REQUESTED = "create_requested"
    }
}

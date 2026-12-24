package com.sandesh.spliteasy.feature.groups

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sandesh.spliteasy.data.remote.dto.GroupDTO
import com.sandesh.spliteasy.data.repository.GroupsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import javax.inject.Inject

private const val MAX_GROUP_NAME_LENGTH = 100

enum class GroupCurrency {
    INR, USD, EUR, GBP, CAD, AUD, JPY
}

data class CreateGroupUiState(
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
class CreateGroupViewModel @Inject constructor(
    private val groupsRepository: GroupsRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        CreateGroupUiState(
            name = savedStateHandle[NAME] ?: "",
            currency = GroupCurrency.entries.firstOrNull {
                it.name == savedStateHandle.get<String>(CURRENCY)
            } ?: GroupCurrency.INR,
            createdGroup = savedStateHandle.get<String>(CREATED_GROUP)?.let {
                Json.decodeFromString<GroupDTO>(it)
            },
            createRequested = savedStateHandle[REQUESTED] ?: false,
        ),
    )
    val uiState = _uiState.asStateFlow()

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
                val group = groupsRepository.createGroups(input.name, input.currency.name)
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

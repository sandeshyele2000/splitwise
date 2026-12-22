package com.sandesh.spliteasy.feature.groups

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sandesh.spliteasy.data.repository.GroupsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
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
    val createdGroupId: Long? = null,
) {
    val nameError: Boolean
        get() {
            val trimmed = name.trim()
            val length = trimmed.codePointCount(0, trimmed.length)

            return submitted &&
                    (length == 0 || length > MAX_GROUP_NAME_LENGTH)
        }
}

@HiltViewModel
class CreateGroupViewModel @Inject constructor(
    private val groupsRepository: GroupsRepository
): ViewModel() {
    private val _uiState = MutableStateFlow(CreateGroupUiState())
    val uiState = _uiState.asStateFlow()

    fun onNameChange(name: String) {
        _uiState.update {
            it.copy(name = name, hasError = false)
        }
    }

    fun onCurrencyChange(currency: GroupCurrency) {
        _uiState.update {
            it.copy(currency = currency, hasError = false)
        }
    }


    fun createGroup() {

        val current = _uiState.value

        if (current.isSaving || current.createdGroupId != null) return

        _uiState.update {
            it.copy(submitted = true, hasError = false)
        }

        val input = _uiState.value
        if (input.nameError) return

        _uiState.update {
            it.copy(isSaving = true)
        }


        viewModelScope.launch {
            try {
                val group = groupsRepository.createGroups(
                    name = input.name,
                    currency = input.currency.name
                )

                _uiState.update {
                    it.copy(createdGroupId = group.id)
                }

            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(hasError = true)
                }
            } finally {
                _uiState.update {
                    it.copy(isSaving = false)
                }
            }
        }
    }

}

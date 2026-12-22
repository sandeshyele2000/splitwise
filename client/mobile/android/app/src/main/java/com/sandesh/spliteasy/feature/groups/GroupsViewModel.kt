package com.sandesh.spliteasy.feature.groups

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
import javax.inject.Inject


data class GroupsUiState(
    val groups: List<GroupDTO> = emptyList(),
    val isLoading: Boolean = false,
    val hasError: Boolean = false,
)

@HiltViewModel
class GroupsViewModel @Inject constructor(
    private val groupsRepository: GroupsRepository,
): ViewModel() {

    private val _uiState = MutableStateFlow(GroupsUiState())

    val uiState = _uiState.asStateFlow()

    init {
        loadGroups()
    }

    fun loadGroups() {
        if(_uiState.value.isLoading) return

        _uiState.update {
            it.copy(
                isLoading = true,
                hasError = false,
            )
        }

        viewModelScope.launch {

            try {
                val groups = groupsRepository.getGroups(PAGE_SIZE, FIRST_PAGE_OFFSET)

                _uiState.update {
                    it.copy(groups = groups)
                }

            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(hasError = true)
                }
            } finally {
                _uiState.update {
                    it.copy(isLoading = false)
                }
            }

        }

    }

    private companion object {
        const val PAGE_SIZE = 20
        const val FIRST_PAGE_OFFSET = 0
    }

}
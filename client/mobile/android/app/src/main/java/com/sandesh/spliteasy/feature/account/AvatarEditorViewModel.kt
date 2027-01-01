package com.sandesh.spliteasy.feature.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sandesh.spliteasy.data.remote.dto.AvatarDTO
import com.sandesh.spliteasy.data.remote.dto.SaveAvatarRequest
import com.sandesh.spliteasy.data.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.sandeshyele2000.popkit.components.avatar.PopKitAvatarConfig
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException

data class AvatarEditorState(
    val saving: Boolean = false,
    val saved: Boolean = false,
    val failed: Boolean = false,
    val conflict: Boolean = false,
)

@HiltViewModel
class AvatarEditorViewModel @Inject constructor(private val repository: AuthRepository) :
    ViewModel() {
    private val _uiState = MutableStateFlow(AvatarEditorState())
    val uiState = _uiState.asStateFlow()

    fun save(config: PopKitAvatarConfig, version: Long) {
        if (_uiState.value.saving || _uiState.value.saved || _uiState.value.conflict) return
        val token = repository.session.value?.token ?: return
        _uiState.value = AvatarEditorState(saving = true)
        viewModelScope.launch {
            try {
                repository.saveAvatar(SaveAvatarRequest(AvatarDTO.fromConfig(config), version))
                if (repository.session.value?.token == token)
                    _uiState.value = AvatarEditorState(saved = true)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                if (repository.session.value?.token == token) {
                    val conflict = error is HttpException && error.code() == 409
                    _uiState.value = AvatarEditorState(failed = !conflict, conflict = conflict)
                    // Keep the draft visible. Reopening starts from the newly fetched server
                    // profile.
                    if (conflict) {
                        try {
                            repository.getProfile()
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (_: Exception) {
                            /* Account refresh remains available. */
                        }
                    }
                }
            } finally {
                _uiState.update { it.copy(saving = false) }
            }
        }
    }
}

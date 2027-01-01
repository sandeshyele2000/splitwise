package com.sandesh.spliteasy.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sandesh.spliteasy.data.remote.dto.RegisterRequest
import com.sandesh.spliteasy.data.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class RegisterState(
    val busy: Boolean = false,
    val failed: Boolean = false,
    val email: String? = null,
)

@HiltViewModel
class RegisterViewModel @Inject constructor(private val repository: AuthRepository) : ViewModel() {
    private val _state = MutableStateFlow(RegisterState())
    val state = _state.asStateFlow()

    fun clearError() {
        if (_state.value.failed) _state.value = _state.value.copy(failed = false)
    }

    fun register(request: RegisterRequest) {
        if (_state.value.busy || _state.value.email != null) return
        _state.value = RegisterState(busy = true)
        viewModelScope.launch {
            try {
                _state.value = RegisterState(email = repository.register(request).email)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _state.value = RegisterState(failed = true)
            }
        }
    }
}

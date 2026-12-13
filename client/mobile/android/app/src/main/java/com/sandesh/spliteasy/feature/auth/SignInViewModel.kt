package com.sandesh.spliteasy.feature.auth

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sandesh.spliteasy.data.remote.dto.LoginResponse
import com.sandesh.spliteasy.data.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import jakarta.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch


data class SignInUIState(
    val email: String = "",
    val password: String = "",
    val submitted: Boolean = false,
    val isLoading: Boolean = false,
    val hasError: Boolean = false,
    val signedInName: String? = null
) {
    val emailError: Boolean
        get() = submitted && !Patterns.EMAIL_ADDRESS
            .matcher(email.trim())
            .matches()

    val passwordError: Boolean
        get() = submitted && password.isBlank()
}



@HiltViewModel
class SignInViewModel @Inject constructor(
    private val authRepository: AuthRepository
): ViewModel() {

    private val _uiState = MutableStateFlow(SignInUIState())
    val uiState = _uiState.asStateFlow()


    fun onEmailChange(email: String) {
        _uiState.update {
            it.copy(email = email)
        }
    }

    fun onPasswordChange(password: String) {
        _uiState.update {
            it.copy(password = password)
        }
    }

    fun validate(): Boolean {
        _uiState.update { it.copy(submitted = true) }

        val state = _uiState.value
        return !state.emailError && !state.passwordError
    }

    fun signIn() {
        val current = _uiState.value

        if(current.isLoading || current.signedInName != null) return

        if(!validate()) return

        val input = _uiState.value

        _uiState.update { it.copy(isLoading = true, hasError = false) }

        viewModelScope.launch {
            try {
                val response = authRepository.login(input.email, input.password)

                _uiState.update {
                    it.copy(
                        signedInName = response.user.name,
                        password = "",
                        submitted = false,
                    )
                }

            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(hasError = true)
                }
            } finally {
                _uiState.update {
                    it.copy(
                        isLoading = false
                    )
                }
            }

        }



    }


}

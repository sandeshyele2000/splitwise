package com.sandesh.spliteasy.feature.auth

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sandesh.spliteasy.data.local.OfflineLedger
import com.sandesh.spliteasy.data.remote.dto.UserDTO
import com.sandesh.spliteasy.data.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import jakarta.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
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
    val user: UserDTO? = null,
    val isRefreshingProfile: Boolean = false,
    val isLoadingProfile: Boolean = false,
    val profileRefreshFailed: Boolean = false,
    val restoreFailed: Boolean = false,
    val isRestoring: Boolean = false,
    val logoutFailed: Boolean = false,
) {
    val signedInName: String?
        get() = user?.name

    val emailError: Boolean
        get() = submitted && !Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()

    val passwordError: Boolean
        get() = submitted && password.isBlank()
}

@HiltViewModel
class SignInViewModel
@Inject
constructor(
    private val authRepository: AuthRepository,
    private val offline: OfflineLedger? = null,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SignInUIState())
    val uiState = _uiState.asStateFlow()
    val sessionExpired = authRepository.sessionExpired

    private var requestedProfile = false
    private var profileRequest: Job? = null

    init {
        observeSession()
        restoreSession()
    }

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

        if (current.isRestoring || current.isLoading || current.signedInName != null) return

        if (!validate()) return

        val input = _uiState.value

        _uiState.update { it.copy(isLoading = true, hasError = false) }

        viewModelScope.launch {
            try {
                val response = authRepository.login(input.email, input.password)
                // Login already returned the current complete profile.
                requestedProfile = true

                _uiState.update {
                    it.copy(
                        user = response.user,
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
                    it.copy(isLoading = false)
                }
            }
        }
    }

    private fun observeSession() {
        viewModelScope.launch {
            authRepository.session.collect { session ->
                if (session != null) offline?.resumePending(session.user.id)
                _uiState.update { current ->
                    if (session == null && current.signedInName != null) {
                        requestedProfile = false
                        profileRequest?.cancel()
                        SignInUIState()
                    } else {
                        current.copy(user = session?.user)
                    }
                }
            }
        }
    }

    fun restoreSession() {
        val current = _uiState.value

        if (current.isRestoring || current.isLoading) return
        if (current.signedInName != null) return

        _uiState.update { it.copy(isRestoring = true, restoreFailed = false) }

        viewModelScope.launch {
            try {

                val restored = authRepository.restoreSession()
                _uiState.update {
                    it.copy(user = restored?.user)
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(restoreFailed = true)
                }
            } finally {
                _uiState.update {
                    it.copy(isRestoring = false)
                }
            }
        }
    }

    fun loadProfile() {
        if (!requestedProfile) requestProfile(refreshing = false)
    }

    fun refreshProfile() = requestProfile(refreshing = true)

    private fun requestProfile(refreshing: Boolean) {
        val state = _uiState.value
        if (state.user == null || state.isLoading || state.isLoadingProfile) return
        val token = authRepository.session.value?.token ?: return
        requestedProfile = true
        _uiState.update {
            it.copy(
                isLoadingProfile = true,
                isRefreshingProfile = refreshing,
                profileRefreshFailed = false,
            )
        }

        profileRequest = viewModelScope.launch {
            try {
                val profile = authRepository.getProfile()
                if (authRepository.session.value?.token == token) {
                    _uiState.update { current ->
                        if ((current.user?.avatarVersion ?: -1) > profile.avatarVersion) current
                        else current.copy(user = profile)
                    }
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                if (authRepository.session.value?.token == token)
                    _uiState.update { it.copy(profileRefreshFailed = true) }
            } finally {
                if (authRepository.session.value?.token == token) {
                    _uiState.update {
                        it.copy(isLoadingProfile = false, isRefreshingProfile = false)
                    }
                }
            }
        }
    }

    fun logout() {
        if (_uiState.value.isLoading) return
        val token = authRepository.session.value?.token ?: return

        profileRequest?.cancel()
        _uiState.update {
            it.copy(
                isLoading = true,
                logoutFailed = false,
                isRefreshingProfile = false,
                isLoadingProfile = false,
            )
        }

        viewModelScope.launch {
            try {
                authRepository.logout()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                if (authRepository.session.value?.token == token) {
                    _uiState.update { it.copy(logoutFailed = true) }
                }
            } finally {
                if (authRepository.session.value?.token == token) {
                    _uiState.update { it.copy(isLoading = false) }
                }
            }
        }
    }
}

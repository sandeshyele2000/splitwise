package com.sandesh.spliteasy.data.repository

import com.sandesh.spliteasy.data.local.SessionStore
import com.sandesh.spliteasy.data.remote.api.AuthApi
import com.sandesh.spliteasy.data.remote.dto.RegisterRequest
import com.sandesh.spliteasy.data.remote.dto.LoginRequest
import com.sandesh.spliteasy.data.remote.dto.LoginResponse
import com.sandesh.spliteasy.data.remote.dto.UserDTO
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.time.Instant
import java.time.format.DateTimeParseException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepository @Inject constructor(
    private val authApi: AuthApi,
    private val sessionStore: SessionStore,
) {
    private val sessionChanges = Mutex()
    private val _session = MutableStateFlow<LoginResponse?>(null)
    val session = _session.asStateFlow()
    private val expired = Channel<Unit>(Channel.CONFLATED)
    val sessionExpired = expired.receiveAsFlow()

    suspend fun register(request: RegisterRequest): UserDTO = authApi.register(request)

    suspend fun login(email: String, password: String): LoginResponse {
        val response = authApi.login(LoginRequest(email.trim(), password))
        sessionChanges.withLock {
            currentCoroutineContext().ensureActive()
            withContext(NonCancellable) {
                sessionStore.save(response)
                _session.value = response
            }
        }
        return response
    }

    suspend fun restoreSession(): LoginResponse? = sessionChanges.withLock {
        val saved = sessionStore.read()
        val restored = saved?.takeIf { hasTimeRemaining(it.expiresAt) }
        if (saved != null && restored == null) sessionStore.clear()
        _session.value = restored
        restored
    }

    suspend fun getProfile(): UserDTO {
        val current = checkNotNull(session.value)
        return authApi.me("Bearer ${current.token}")
    }

    suspend fun logout() {
        val current = session.value ?: return
        try {
            authApi.logout("Bearer ${current.token}")
        } catch (error: HttpException) {
            if (error.code() != 401) throw error
        }
        invalidateSession(current.token, notify = false)
    }

    internal suspend fun invalidateSession(token: String, notify: Boolean) {
        withContext(NonCancellable) {
            sessionChanges.withLock {
                if (_session.value?.token == token) {
                    try {
                        sessionStore.clear()
                    } finally {
                        _session.value = null
                        if (notify) expired.trySend(Unit)
                    }
                }
            }
        }
    }

    private fun hasTimeRemaining(expiresAt: String): Boolean = try {
        Instant.parse(expiresAt).isAfter(Instant.now())
    } catch (_: DateTimeParseException) {
        false
    }
}

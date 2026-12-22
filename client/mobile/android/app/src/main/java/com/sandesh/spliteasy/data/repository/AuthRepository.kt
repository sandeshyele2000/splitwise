package com.sandesh.spliteasy.data.repository

import com.sandesh.spliteasy.data.local.SessionStore
import com.sandesh.spliteasy.data.remote.api.AuthApi
import com.sandesh.spliteasy.data.remote.dto.LoginRequest
import com.sandesh.spliteasy.data.remote.dto.LoginResponse
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import retrofit2.HttpException
import java.time.Instant
import java.time.format.DateTimeParseException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepository @Inject constructor(
    private val authApi: AuthApi,
    private val sessionStore: SessionStore
) {
    private val _session = MutableStateFlow<LoginResponse?>(null)
    val session = _session.asStateFlow()
    suspend fun login(
        email: String,
        password: String
    ): LoginResponse {
        val response =  authApi.login(LoginRequest(
            email = email.trim(),
            password = password,
        ))

        sessionStore.save(response)
        _session.value  = response

        return response
    }


    suspend fun restoreSession(): LoginResponse? {
        val saved = sessionStore.read()

        _session.value = null

        if (saved == null) return null

        val isExpired = try {
            !Instant.parse(saved.expiresAt).isAfter(Instant.now())
        } catch (_: DateTimeParseException) {
            true
        }


        if (isExpired) {
            sessionStore.clear()
            return null
        }

        _session.value = saved

        return saved
    }

    suspend fun logout() {
        val current = session.value

        if(current != null) {
            try {
                authApi.logout(authorization = "Bearer ${current.token}")
            } catch (error: HttpException) {
                if(error.code() != 401) throw error
            }
        }

        clearSession()
    }

    suspend fun clearSession() {
        sessionStore.clear()
        _session.value = null
    }

}

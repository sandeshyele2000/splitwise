package com.sandesh.spliteasy.data.repository

import com.sandesh.spliteasy.data.local.SessionStore
import com.sandesh.spliteasy.data.remote.api.AuthApi
import com.sandesh.spliteasy.data.remote.dto.LoginRequest
import com.sandesh.spliteasy.data.remote.dto.LoginResponse
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepository @Inject constructor(
    private val authApi: AuthApi,
    private val sessionStore: SessionStore
) {

    var session: LoginResponse? = null
        private set
    suspend fun login(
        email: String,
        password: String
    ): LoginResponse {
        val response =  authApi.login(LoginRequest(
            email = email.trim(),
            password = password,
        ))

        sessionStore.save(response)
        session = response

        session = response

        return response
    }

}

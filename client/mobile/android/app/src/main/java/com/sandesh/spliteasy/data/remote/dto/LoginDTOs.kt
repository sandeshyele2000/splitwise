package com.sandesh.spliteasy.data.remote.dto

import kotlinx.serialization.Serializable


@Serializable
data class LoginRequest(
    val email: String,
    val password: String
)

@Serializable
data class LoginResponse(
    val token: String,
    val expiresAt: String,
    val user: UserDTO
)
@Serializable
data class UserDTO(
    val id: Long,
    val name: String,
    val email: String,
    val createdAt: String
)


@Serializable
data class RegisterRequest(val name: String, val email: String, val password: String)

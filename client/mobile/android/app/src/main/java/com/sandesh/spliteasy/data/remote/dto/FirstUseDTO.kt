package com.sandesh.spliteasy.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable data class FirstUseDTO(val completed: List<String> = emptyList())

package com.sandesh.spliteasy.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable data class AchievementDTO(val id: String, val xp: Int, val unlocked: Boolean)

@Serializable
data class ProgressionDTO(
    val xp: Int,
    val level: Int,
    val nextLevelXp: Int?,
    val achievements: List<AchievementDTO>,
)

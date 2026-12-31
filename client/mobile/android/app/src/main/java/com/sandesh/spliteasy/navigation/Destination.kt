package com.sandesh.spliteasy.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable data object Welcome : NavKey

@Serializable data object Signin : NavKey

@Serializable data object Groups : NavKey

@Serializable data object Account : NavKey

@Serializable data object CreateGroup : NavKey

@Serializable data object History : NavKey

@Serializable data object Home : NavKey

@Serializable data class GroupDetails(val groupId: Long) : NavKey

@Serializable
data class ExpenseEditor(val groupId: Long? = null, val expenseId: Long? = null) : NavKey

@Serializable data object Register : NavKey

@Serializable data object AvatarEditor : NavKey

@Serializable data object Friends : NavKey

@Serializable data class FriendPicker(val groupId: Long) : NavKey

@Serializable data class MemberProfile(val userId: Long) : NavKey

@Serializable data object Analytics : NavKey

@Serializable data object AddFriend : NavKey

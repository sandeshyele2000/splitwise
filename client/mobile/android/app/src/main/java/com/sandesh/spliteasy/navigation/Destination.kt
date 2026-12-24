package com.sandesh.spliteasy.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
data object Welcome: NavKey


@Serializable
data object Signin: NavKey


@Serializable
data object Groups: NavKey

@Serializable
data object Account : NavKey

@Serializable
data object CreateGroup : NavKey

@Serializable
data object History : NavKey

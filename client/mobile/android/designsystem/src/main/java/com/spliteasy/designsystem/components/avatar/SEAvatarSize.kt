package com.spliteasy.designsystem.components.avatar

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import com.spliteasy.designsystem.R
import com.spliteasy.designsystem.theme.SETheme

enum class SEAvatarSize(@param:StringRes val label: Int) {
    Small(R.string.se_avatar_size_small),
    Medium(R.string.se_avatar_size_medium),
    Large(R.string.se_avatar_size_large),
}

internal val SEAvatarSize.dimension: Dp
    @Composable
    get() =
        when (this) {
            SEAvatarSize.Small -> SETheme.dimensions.avatarGroup
            SEAvatarSize.Medium -> SETheme.dimensions.memberAvatar
            SEAvatarSize.Large -> SETheme.dimensions.avatarLarge
        }

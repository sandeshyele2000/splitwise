package com.sandesh.spliteasy.feature.ledger

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.sandesh.spliteasy.R
import com.sandesh.spliteasy.data.repository.LedgerMember
import com.spliteasy.designsystem.components.*
import com.spliteasy.designsystem.theme.SETheme

internal val LocalViewerId = staticCompositionLocalOf<Long?> { null }

@Composable
internal fun userLabel(id: Long, name: String?): String =
    if (id == LocalViewerId.current) stringResource(R.string.group_you)
    else name ?: stringResource(R.string.ledger_member_id, id)

internal val LocalMemberProfile = staticCompositionLocalOf<((Long) -> Unit)?> { null }

@Composable
internal fun MemberAvatar(member: LedgerMember?) {
    SEAvatar(
        member?.avatar?.toConfig() ?: SEAvatarConfig(),
        Modifier.size(SETheme.dimensions.memberAvatar),
        null,
        shape = SETheme.shapes.small,
        framing = SEAvatarFraming.Head,
        showBackground = false,
    )
}

@Composable
internal fun MemberIdentity(
    id: Long,
    members: List<LedgerMember>,
    supportingText: String? = null,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit = {},
) {
    val open = LocalMemberProfile.current
    val clickable = if (open == null) modifier else modifier.clickable { open(id) }
    SEAvatarLabel(
        memberLabel(id, members),
        members.firstOrNull { it.id == id }?.avatar?.toConfig() ?: SEAvatarConfig(),
        clickable,
        supportingText,
        trailing,
    )
}

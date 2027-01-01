package com.sandesh.spliteasy.feature.ledger

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import com.sandesh.spliteasy.R
import com.sandesh.spliteasy.data.repository.LedgerMember
import io.github.sandeshyele2000.popkit.components.*
import io.github.sandeshyele2000.popkit.components.avatar.PopKitAvatar
import io.github.sandeshyele2000.popkit.components.avatar.PopKitAvatarConfig
import io.github.sandeshyele2000.popkit.components.avatar.PopKitAvatarFraming
import io.github.sandeshyele2000.popkit.components.avatar.PopKitAvatarLabel
import io.github.sandeshyele2000.popkit.theme.PopKitTheme

internal val LocalViewerId = staticCompositionLocalOf<Long?> { null }

@Composable
internal fun userLabel(id: Long, name: String?): String =
    if (id == LocalViewerId.current) stringResource(R.string.group_you)
    else name ?: stringResource(R.string.ledger_member_id, id)

internal val LocalMemberProfile = staticCompositionLocalOf<((Long) -> Unit)?> { null }

@Composable
internal fun MemberAvatar(member: LedgerMember?, size: Dp = PopKitTheme.dimensions.memberAvatar) {
    PopKitAvatar(
        member?.avatar?.toConfig() ?: PopKitAvatarConfig(),
        Modifier.size(size),
        null,
        shape = CircleShape,
        framing = PopKitAvatarFraming.Full,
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
    PopKitAvatarLabel(
        memberLabel(id, members),
        members.firstOrNull { it.id == id }?.avatar?.toConfig() ?: PopKitAvatarConfig(),
        clickable,
        supportingText,
        trailing = trailing,
    )
}

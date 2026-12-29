package com.sandesh.spliteasy.feature.ledger

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.sandesh.spliteasy.R
import com.sandesh.spliteasy.data.repository.LedgerMember
import com.spliteasy.designsystem.R as DSR
import com.spliteasy.designsystem.components.*
import com.spliteasy.designsystem.theme.SETheme

@Composable
internal fun GroupMembers(
    state: GroupLedgerState,
    owner: Boolean,
    model: GroupLedgerViewModel,
    group: Long,
) {
    var removing by rememberSaveable { mutableStateOf<Long?>(null) }
    val members =
        state.members.sortedWith(
            compareByDescending<LedgerMember> { it.id == state.group?.ownerId }
                .thenBy { it.name.orEmpty() }
                .thenBy { it.id }
        )
    members.forEach { member ->
        SECard(Modifier.fillMaxWidth()) {
            MemberIdentity(
                member.id,
                state.members,
                supportingText =
                    stringResource(
                        if (member.id == state.group?.ownerId) R.string.group_role_owner
                        else R.string.group_role_member
                    ),
                trailing = {
                    if (owner && member.id != state.group?.ownerId) {
                        SEIconButton(
                            painterResource(DSR.drawable.se_ic_close),
                            stringResource(
                                R.string.group_remove_person,
                                memberLabel(member.id, state.members),
                            ),
                            { removing = member.id },
                            enabled = !state.busy,
                            elevated = false,
                            outlined = false,
                            size = SETheme.dimensions.iconButtonSmall,
                            iconSize = SETheme.dimensions.iconSmall,
                        )
                    }
                },
            )
        }
    }
    removing?.let { id ->
        LedgerDestructiveConfirm(
            R.string.ledger_remove_member,
            memberLabel(id, state.members),
            onCancel = { removing = null },
            onConfirm = {
                removing = null
                model.removeMember(group, id)
            },
        )
    }
}

package com.sandesh.spliteasy.feature.ledger

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.sandesh.spliteasy.R
import com.sandesh.spliteasy.data.repository.LedgerMember
import io.github.sandeshyele2000.popkit.R as DSR
import io.github.sandeshyele2000.popkit.components.*
import io.github.sandeshyele2000.popkit.theme.PopKitTheme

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
        PopKitCard(Modifier.fillMaxWidth()) {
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
                        PopKitIconButton(
                            painterResource(DSR.drawable.popkit_ic_close),
                            stringResource(
                                R.string.group_remove_person,
                                memberLabel(member.id, state.members),
                            ),
                            { removing = member.id },
                            enabled = !state.busy,
                            elevated = false,
                            outlined = false,
                            size = PopKitTheme.dimensions.iconButtonSmall,
                            iconSize = PopKitTheme.dimensions.iconSmall,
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

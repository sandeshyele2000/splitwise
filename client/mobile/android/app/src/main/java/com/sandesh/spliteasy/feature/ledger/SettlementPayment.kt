package com.sandesh.spliteasy.feature.ledger

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.sandesh.spliteasy.R
import com.sandesh.spliteasy.core.money.formatMoney
import com.sandesh.spliteasy.data.remote.dto.PaymentDTO
import com.sandesh.spliteasy.data.repository.LedgerMember
import com.spliteasy.designsystem.components.SEIcon
import com.spliteasy.designsystem.components.SEText
import com.spliteasy.designsystem.theme.SETheme

@Composable
internal fun SettlementPayment(payment: PaymentDTO, currency: String, members: List<LedgerMember>) {
    Column(
        Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(SETheme.spacing.extraSmall),
    ) {
        Row(Modifier.fillMaxWidth()) {
            SEText(
                memberLabel(payment.fromUserId, members),
                modifier = Modifier.weight(1f),
                style = SETheme.typography.titleSmall,
                textAlign = TextAlign.Start,
            )
            SEText(
                memberLabel(payment.toUserId, members),
                modifier = Modifier.weight(1f),
                style = SETheme.typography.titleSmall,
                textAlign = TextAlign.End,
            )
        }
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(SETheme.spacing.small),
        ) {
            SettlementMemberAvatar(payment.fromUserId, members)
            Column(
                Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(SETheme.spacing.extraSmall),
            ) {
                SEText(
                    formatMoney(payment.amount, currency, LocalConfiguration.current.locales[0]),
                    style = SETheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                )
                Box(
                    Modifier.height(
                        maxOf(SETheme.dimensions.touchTarget, SETheme.dimensions.memberAvatar)
                    ),
                    contentAlignment = Alignment.Center,
                ) {
                    SEIcon(
                        painterResource(R.drawable.ic_arrow_right),
                        contentDescription = null,
                        tint = SETheme.colors.onSurfaceVariant,
                    )
                }
            }
            SettlementMemberAvatar(payment.toUserId, members)
        }
    }
}

@Composable
private fun SettlementMemberAvatar(id: Long, members: List<LedgerMember>) {
    val openProfile = LocalMemberProfile.current
    val name = memberLabel(id, members)
    val interaction =
        if (openProfile == null) Modifier
        else
            Modifier.clickable(role = Role.Button) { openProfile(id) }
                .semantics { contentDescription = name }
    Box(
        Modifier.defaultMinSize(
                minWidth = SETheme.dimensions.touchTarget,
                minHeight = SETheme.dimensions.touchTarget,
            )
            .then(interaction),
        contentAlignment = Alignment.Center,
    ) {
        MemberAvatar(members.firstOrNull { it.id == id })
    }
}

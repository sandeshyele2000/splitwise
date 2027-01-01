package com.sandesh.spliteasy.feature.ledger

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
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
import io.github.sandeshyele2000.popkit.components.PopKitIcon
import io.github.sandeshyele2000.popkit.components.PopKitText
import io.github.sandeshyele2000.popkit.theme.PopKitTheme

@Composable
internal fun SettlementPayment(payment: PaymentDTO, currency: String, members: List<LedgerMember>) {
    Column(
        Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(PopKitTheme.spacing.extraSmall),
    ) {
        Row(Modifier.fillMaxWidth()) {
            PopKitText(
                memberLabel(payment.fromUserId, members),
                modifier = Modifier.weight(1f),
                style = PopKitTheme.typography.titleSmall,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.weight(1f))
            PopKitText(
                memberLabel(payment.toUserId, members),
                modifier = Modifier.weight(1f),
                style = PopKitTheme.typography.titleSmall,
                textAlign = TextAlign.Center,
            )
        }
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
        ) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                SettlementMemberAvatar(payment.fromUserId, members)
            }
            Column(
                Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(PopKitTheme.spacing.extraSmall),
            ) {
                PopKitText(
                    formatMoney(payment.amount, currency, LocalConfiguration.current.locales[0]),
                    style = PopKitTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                )
                Box(
                    Modifier.height(
                        maxOf(
                            PopKitTheme.dimensions.touchTarget,
                            PopKitTheme.dimensions.settlementAvatar,
                        )
                    ),
                    contentAlignment = Alignment.Center,
                ) {
                    PopKitIcon(
                        painterResource(R.drawable.ic_settlement_arrow),
                        contentDescription = null,
                        modifier = Modifier.width(PopKitTheme.dimensions.settlementArrowWidth),
                        tint = PopKitTheme.colors.onSurfaceVariant,
                    )
                }
            }
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                SettlementMemberAvatar(payment.toUserId, members)
            }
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
                minWidth = PopKitTheme.dimensions.touchTarget,
                minHeight = PopKitTheme.dimensions.touchTarget,
            )
            .then(interaction),
        contentAlignment = Alignment.Center,
    ) {
        MemberAvatar(
            members.firstOrNull { it.id == id },
            size = PopKitTheme.dimensions.settlementAvatar,
        )
    }
}

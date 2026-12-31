package com.sandesh.spliteasy.feature.guidance

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.sandesh.spliteasy.R
import com.spliteasy.designsystem.components.SEButton
import com.spliteasy.designsystem.components.SEButtonStyle
import com.spliteasy.designsystem.components.SEFTUJ
import com.spliteasy.designsystem.components.SEText
import com.spliteasy.designsystem.theme.SETheme

enum class FirstUseGuide(val id: String) {
    Home("home-v1"),
    Groups("groups-v1"),
    Ledger("ledger-v1"),
}

private data class Instruction(@param:StringRes val title: Int, @param:StringRes val body: Int)

@Composable
internal fun FirstUseTip(
    guide: FirstUseGuide,
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val pages =
        when (guide) {
            FirstUseGuide.Home ->
                listOf(
                    Instruction(R.string.guide_home_title, R.string.guide_home_body),
                    Instruction(R.string.guide_analytics_title, R.string.guide_analytics_body),
                )
            FirstUseGuide.Groups ->
                listOf(
                    Instruction(R.string.guide_groups_title, R.string.guide_groups_body),
                    Instruction(R.string.guide_join_title, R.string.guide_join_body),
                )
            FirstUseGuide.Ledger ->
                listOf(
                    Instruction(R.string.guide_expenses_title, R.string.guide_expenses_body),
                    Instruction(R.string.guide_balances_title, R.string.guide_balances_body),
                    Instruction(R.string.guide_members_title, R.string.guide_members_body),
                )
        }
    SEFTUJ(
        visible = visible,
        instructions = pages,
        onDismissRequest = onDismiss,
        onFinish = onDismiss,
        modifier = modifier,
        instructionContent = { page ->
            Column(verticalArrangement = Arrangement.spacedBy(SETheme.spacing.small)) {
                SEText(
                    stringResource(page.title),
                    modifier = Modifier.semantics { heading() },
                    style = SETheme.typography.titleMedium,
                )
                SEText(stringResource(page.body))
                SEButton(
                    stringResource(R.string.guide_skip),
                    onDismiss,
                    style = SEButtonStyle.Text,
                )
            }
        },
        content = content,
    )
}

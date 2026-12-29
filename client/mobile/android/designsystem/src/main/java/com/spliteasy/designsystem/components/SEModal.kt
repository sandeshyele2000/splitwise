package com.spliteasy.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.spliteasy.designsystem.R
import com.spliteasy.designsystem.rememberSEHapticFeedback
import com.spliteasy.designsystem.theme.SEDimensions
import com.spliteasy.designsystem.theme.SESpacing
import com.spliteasy.designsystem.theme.SETheme

/** Centered popup with native focus/Back/scrim behavior and caller-owned actions. */
@Composable
fun SEModal(
    title: String,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    dismissOnBackPress: Boolean = true,
    dismissOnClickOutside: Boolean = true,
    showCloseButton: Boolean = true,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val feedback = rememberSEHapticFeedback()
    Dialog(
        onDismissRequest = {
            feedback.performHapticFeedback(HapticFeedbackType.GestureEnd)
            onDismissRequest()
        },
        properties =
            DialogProperties(
                dismissOnBackPress = dismissOnBackPress,
                dismissOnClickOutside = dismissOnClickOutside,
            ),
    ) {
        Column(
            modifier =
                modifier
                    .fillMaxWidth()
                    .semantics { paneTitle = title }
                    .background(SETheme.colors.surfaceContainerLowest, SETheme.shapes.large)
                    .border(
                        SEDimensions.border,
                        SETheme.colors.outlineVariant,
                        SETheme.shapes.large,
                    )
                    .padding(SESpacing.extraLarge),
            verticalArrangement = Arrangement.spacedBy(SESpacing.large),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(SESpacing.medium),
            ) {
                SEText(
                    title,
                    modifier = Modifier.weight(1f),
                    style = SETheme.typography.headlineSmall,
                )
                if (showCloseButton)
                    SEIconButton(
                        painter = painterResource(R.drawable.se_ic_close),
                        contentDescription = stringResource(R.string.se_close),
                        onClick = onDismissRequest,
                        elevated = false,
                        outlined = false,
                        size = 36.dp,
                        iconSize = 20.dp,
                    )
            }
            Column(
                modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(SESpacing.itemGap),
                content = content,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(SESpacing.small, Alignment.End),
                content = actions,
            )
        }
    }
}

package com.spliteasy.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.spliteasy.designsystem.R
import com.spliteasy.designsystem.rememberSEHapticFeedback
import com.spliteasy.designsystem.theme.SEDimensions
import com.spliteasy.designsystem.theme.SESpacing
import com.spliteasy.designsystem.theme.SETheme
import kotlinx.coroutines.launch

/** [content] receives the same animated dismiss action as the close button. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SEBottomSheet(
    title: String,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.(dismiss: () -> Unit) -> Unit,
) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val currentOnDismiss by rememberUpdatedState(onDismissRequest)
    val feedback = rememberSEHapticFeedback()
    var dismissing by remember { mutableStateOf(false) }
    val dismiss: () -> Unit = {
        if (!dismissing) {
            dismissing = true
            scope.launch {
                try {
                    state.hide()
                    if (!state.isVisible) currentOnDismiss()
                } finally {
                    dismissing = false
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            feedback.performHapticFeedback(HapticFeedbackType.GestureEnd)
            currentOnDismiss()
        },
        sheetState = state,
        modifier = modifier.semantics { paneTitle = title },
        shape = RectangleShape,
        containerColor = SETheme.colors.surfaceContainerLowest,
        contentColor = SETheme.colors.onSurface,
        dragHandle = {
            Box(
                modifier =
                    Modifier.padding(vertical = SESpacing.medium)
                        .size(SEDimensions.sheetHandleWidth, SEDimensions.sheetHandleHeight)
                        .background(SETheme.colors.outlineVariant, SETheme.shapes.extraLarge)
            )
        },
    ) {
        Column(
            modifier =
                Modifier.fillMaxWidth()
                    .padding(horizontal = SESpacing.extraLarge)
                    .padding(bottom = SESpacing.extraLarge),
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
                SEIconButton(
                    painter = painterResource(R.drawable.se_ic_close),
                    contentDescription = stringResource(R.string.se_close),
                    onClick = dismiss,
                    enabled = !dismissing,
                    elevated = false,
                    outlined = false,
                    size = 36.dp,
                    iconSize = 20.dp,
                )
            }
            content(dismiss)
        }
    }
}

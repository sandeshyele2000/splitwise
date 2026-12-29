package com.spliteasy.designsystem.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.spliteasy.designsystem.R
import com.spliteasy.designsystem.theme.SEDimensions
import com.spliteasy.designsystem.theme.SESpacing
import com.spliteasy.designsystem.theme.SETheme

enum class SESnackbarTone {
    Neutral,
    Success,
    Error,
}

enum class SESnackbarDuration {
    Short,
    Long,
    Indefinite,
}

class SESnackbarState {
    internal val hostState = SnackbarHostState()

    /** Suspends until the message is dismissed. Returns true if the action was activated. */
    suspend fun show(
        message: String,
        tone: SESnackbarTone = SESnackbarTone.Neutral,
        actionLabel: String? = null,
        duration: SESnackbarDuration =
            if (actionLabel == null) SESnackbarDuration.Short else SESnackbarDuration.Long,
        dismissible: Boolean = duration == SESnackbarDuration.Indefinite,
    ): Boolean {
        val visuals =
            SEMessage(
                message = message,
                tone = tone,
                actionLabel = actionLabel,
                duration =
                    when (duration) {
                        SESnackbarDuration.Short -> SnackbarDuration.Short
                        SESnackbarDuration.Long -> SnackbarDuration.Long
                        SESnackbarDuration.Indefinite -> SnackbarDuration.Indefinite
                    },
                withDismissAction = dismissible,
            )
        return hostState.showSnackbar(visuals) == SnackbarResult.ActionPerformed
    }
}

private data class SEMessage(
    override val message: String,
    val tone: SESnackbarTone,
    override val actionLabel: String?,
    override val duration: SnackbarDuration,
    override val withDismissAction: Boolean,
) : SnackbarVisuals

@Composable fun rememberSESnackbarState(): SESnackbarState = remember { SESnackbarState() }

@Composable
fun SESnackbarHost(state: SESnackbarState, modifier: Modifier = Modifier) {
    SnackbarHost(state.hostState, modifier) { data ->
        SESnackbar(
            message = data.visuals.message,
            modifier = Modifier.padding(SESpacing.screenPadding),
            tone = (data.visuals as SEMessage).tone,
            actionLabel = data.visuals.actionLabel,
            onAction = data::performAction,
            onDismiss = if (data.visuals.withDismissAction) data::dismiss else null,
        )
    }
}

@Composable
fun SESnackbar(
    message: String,
    modifier: Modifier = Modifier,
    tone: SESnackbarTone = SESnackbarTone.Neutral,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null,
    shape: Shape = SETheme.shapes.medium,
) {
    val (fill, foreground, outline) =
        when (tone) {
            SESnackbarTone.Neutral ->
                Triple(
                    SETheme.colors.surfaceContainerLowest,
                    SETheme.colors.onSurface,
                    SETheme.colors.outlineVariant,
                )
            SESnackbarTone.Success ->
                Triple(
                    SETheme.feedback.successContainer,
                    SETheme.feedback.onSuccessContainer,
                    SETheme.feedback.success,
                )
            SESnackbarTone.Error ->
                Triple(
                    SETheme.colors.errorContainer,
                    SETheme.colors.onErrorContainer,
                    SETheme.colors.error,
                )
        }
    Snackbar(
        modifier = modifier.border(SEDimensions.border, outline, shape),
        shape = shape,
        containerColor = fill,
        contentColor = foreground,
        actionOnNewLine = actionLabel != null,
        action =
            if (actionLabel != null && onAction != null) {
                { SEButton(actionLabel, onAction, style = SEButtonStyle.Text) }
            } else null,
        dismissAction =
            onDismiss?.let { dismiss ->
                {
                    SEIconButton(
                        painterResource(R.drawable.se_ic_close),
                        stringResource(R.string.se_close),
                        dismiss,
                        elevated = false,
                    )
                }
            },
    ) {
        SEText(message, color = foreground, style = SETheme.typography.bodyMedium)
    }
}

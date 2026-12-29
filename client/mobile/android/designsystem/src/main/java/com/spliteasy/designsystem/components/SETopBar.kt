package com.spliteasy.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.dp
import com.spliteasy.designsystem.R
import com.spliteasy.designsystem.theme.SEDimensions
import com.spliteasy.designsystem.theme.SESpacing
import com.spliteasy.designsystem.theme.SETheme
import kotlin.math.max

/** Slots accept any content. Left/right are mirrored in RTL; center stays truly centered. */
@Composable
fun SETopBar(
    modifier: Modifier = Modifier,
    left: @Composable () -> Unit = {},
    right: @Composable () -> Unit = {},
    center: @Composable () -> Unit,
) {
    val gap = SESpacing.medium
    val minimumCenter = SEDimensions.touchTarget
    val minimumHeight =
        (SEDimensions.topBarHeight - SESpacing.small * 2).coerceAtLeast(SEDimensions.touchTarget)
    Column(
        modifier
            .fillMaxWidth()
            .background(SETheme.colors.surfaceContainerLowest)
            .statusBarsPadding()
    ) {
        Layout(
            modifier =
                Modifier.fillMaxWidth()
                    .padding(horizontal = SESpacing.screenPadding, vertical = SESpacing.small),
            content = {
                Box { left() }
                Box(contentAlignment = Alignment.Center) { center() }
                Box { right() }
            },
        ) { measurables, constraints ->
            val width = constraints.maxWidth
            val gapPx = gap.roundToPx()
            val sideLimit = ((width - minimumCenter.roundToPx() - gapPx * 2) / 2).coerceAtLeast(0)
            val sideConstraints =
                constraints.copy(minWidth = 0, minHeight = 0, maxWidth = sideLimit)
            val start = measurables[0].measure(sideConstraints)
            val end = measurables[2].measure(sideConstraints)
            val sideWidth = max(start.width, end.width)
            val centerWidth = (width - 2 * (sideWidth + gapPx)).coerceAtLeast(0)
            val middle =
                measurables[1].measure(
                    constraints.copy(minWidth = centerWidth, minHeight = 0, maxWidth = centerWidth)
                )
            val height =
                constraints.constrainHeight(
                    maxOf(minimumHeight.roundToPx(), middle.height, start.height, end.height)
                )
            layout(width, height) {
                start.placeRelative(0, (height - start.height) / 2)
                middle.placeRelative((width - middle.width) / 2, (height - middle.height) / 2)
                end.placeRelative(width - end.width, (height - end.height) / 2)
            }
        }
        SEDivider()
    }
}

/** Convenience overload for existing title/back/actions call sites. */
@Composable
fun SETopBar(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    SETopBar(
        modifier = modifier,
        left = {
            if (onBack != null)
                SEIconButton(
                    painter = painterResource(R.drawable.se_ic_back),
                    contentDescription = stringResource(R.string.se_back),
                    onClick = onBack,
                    elevated = false,
                    outlined = false,
                    size = 36.dp,
                    iconSize = 20.dp,
                )
        },
        center = {
            SEText(
                title,
                textAlign = TextAlign.Center,
                style = SETheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        },
        right = { Row(content = actions) },
    )
}

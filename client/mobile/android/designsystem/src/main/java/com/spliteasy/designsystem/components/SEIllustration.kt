package com.spliteasy.designsystem.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import com.spliteasy.designsystem.theme.SETheme

/** Untinted artwork. Use a null description when adjacent text explains the state. */
@Composable
fun SEIllustration(
    painter: Painter,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = SETheme.dimensions.illustration,
    animateEntrance: Boolean = false,
) {
    var visible by remember(animateEntrance) { mutableStateOf(!animateEntrance) }
    LaunchedEffect(animateEntrance) { visible = true }
    val progress by
        animateFloatAsState(
            targetValue = if (visible) 1f else 0f,
            animationSpec = tween(SETheme.motion.navigationSlideMillis),
            label = "illustration entrance",
        )
    Image(
        painter = painter,
        contentDescription = contentDescription,
        modifier = modifier.size(size).graphicsLayer { alpha = progress },
        contentScale = ContentScale.Fit,
    )
}

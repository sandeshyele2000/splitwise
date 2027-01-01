package com.sandesh.spliteasy.feature.groups

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.clearAndSetSemantics
import io.github.sandeshyele2000.popkit.components.PopKitText
import io.github.sandeshyele2000.popkit.theme.PopKitTheme

/** Shared cover treatment for cards and details; group media can replace this slot later. */
@Composable
internal fun GroupArtwork(name: String, modifier: Modifier = Modifier) {
    val locale = LocalConfiguration.current.locales[0]
    val initials =
        name
            .trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { String(Character.toChars(it.codePointAt(0))) }
            .uppercase(locale)
    Box(
        modifier
            .background(PopKitTheme.colors.secondaryContainer, PopKitTheme.shapes.medium)
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        PopKitText(
            initials,
            style = PopKitTheme.typography.headlineSmall,
            color = PopKitTheme.colors.onSecondaryContainer,
        )
    }
}

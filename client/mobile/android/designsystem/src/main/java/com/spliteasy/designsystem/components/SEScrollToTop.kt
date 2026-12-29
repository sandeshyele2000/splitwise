package com.spliteasy.designsystem.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch

/** Returns an action after the content has scrolled beyond its first viewport. */
@Composable
fun rememberSEScrollToTopAction(state: ScrollState): (() -> Unit)? {
    val scope = rememberCoroutineScope()
    val visible by
        remember(state) {
            derivedStateOf { state.viewportSize > 0 && state.value > state.viewportSize }
        }
    val action: () -> Unit =
        remember(state, scope) {
            {
                scope.launch { state.animateScrollTo(0) }
                Unit
            }
        }
    return action.takeIf { visible }
}

/** Returns an action once the first list item has scrolled out of view. */
@Composable
fun rememberSEScrollToTopAction(state: LazyListState): (() -> Unit)? {
    val scope = rememberCoroutineScope()
    val visible by remember(state) { derivedStateOf { state.firstVisibleItemIndex > 0 } }
    val action: () -> Unit =
        remember(state, scope) {
            {
                scope.launch { state.animateScrollToItem(0) }
                Unit
            }
        }
    return action.takeIf { visible }
}

/** Grid counterpart, keeping the same floating-control behavior as lists. */
@Composable
fun rememberSEScrollToTopAction(state: LazyGridState): (() -> Unit)? {
    val scope = rememberCoroutineScope()
    val visible by remember(state) { derivedStateOf { state.firstVisibleItemIndex > 0 } }
    val action: () -> Unit =
        remember(state, scope) {
            {
                scope.launch { state.animateScrollToItem(0) }
                Unit
            }
        }
    return action.takeIf { visible }
}

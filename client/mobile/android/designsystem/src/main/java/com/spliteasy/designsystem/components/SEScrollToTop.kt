package com.spliteasy.designsystem.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import kotlinx.coroutines.launch

/** Returns an action whenever there is content above the current viewport. */
@Composable
fun rememberSEScrollToTopAction(state: ScrollState): (() -> Unit)? {
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val visible by
        remember(state) {
            derivedStateOf { state.canScrollBackward }
        }
    val action: () -> Unit =
        remember(state, scope, focus, keyboard) {
            {
                focus.clearFocus(force = true)
                keyboard?.hide()
                scope.launch { state.animateScrollTo(0) }
                Unit
            }
        }
    return action.takeIf { visible }
}

/** Includes scrolling within the first item, even when that item fills the viewport. */
@Composable
fun rememberSEScrollToTopAction(state: LazyListState): (() -> Unit)? {
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val visible by remember(state) { derivedStateOf { state.canScrollBackward } }
    val action: () -> Unit =
        remember(state, scope, focus, keyboard) {
            {
                focus.clearFocus(force = true)
                keyboard?.hide()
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
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val visible by remember(state) { derivedStateOf { state.canScrollBackward } }
    val action: () -> Unit =
        remember(state, scope, focus, keyboard) {
            {
                focus.clearFocus(force = true)
                keyboard?.hide()
                scope.launch { state.animateScrollToItem(0) }
                Unit
            }
        }
    return action.takeIf { visible }
}

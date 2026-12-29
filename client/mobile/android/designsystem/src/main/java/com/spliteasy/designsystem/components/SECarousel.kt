package com.spliteasy.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.spliteasy.designsystem.R
import com.spliteasy.designsystem.theme.SESpacing
import com.spliteasy.designsystem.theme.SETheme
import kotlinx.coroutines.launch

/** A swipeable sequence with explicit navigation for keyboard and accessibility users. */
@Composable
fun <T> SECarousel(
    items: List<T>,
    modifier: Modifier = Modifier,
    showPageCount: Boolean = true,
    swipeEnabled: Boolean = true,
    onFinish: (() -> Unit)? = null,
    itemContent: @Composable (T) -> Unit,
) {
    if (items.isEmpty()) return
    val pager = rememberPagerState { items.size }
    val page = pager.currentPage.coerceIn(items.indices)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(SESpacing.small)) {
        HorizontalPager(
            state = pager,
            modifier = Modifier.weight(1f, fill = false).fillMaxWidth(),
            userScrollEnabled = swipeEnabled,
            verticalAlignment = Alignment.Top,
        ) { index ->
            items.getOrNull(index)?.let { itemContent(it) }
        }
        if (showPageCount && items.size > 1) {
            CarouselIndicators(page, items.size)
        }
        if (items.size > 1 || onFinish != null) {
            CarouselActions(pager, page, items.lastIndex, onFinish)
        }
    }
}

@Composable
private fun CarouselIndicators(page: Int, pageCount: Int) {
    val description = stringResource(R.string.se_carousel_count, page + 1, pageCount)
    val visibleCount = minOf(pageCount, MaxVisibleIndicators)
    val first = (page - visibleCount / 2).coerceIn(0, pageCount - visibleCount)
    Row(
        Modifier.fillMaxWidth().semantics {
            stateDescription = description
            liveRegion = LiveRegionMode.Polite
        },
        horizontalArrangement = Arrangement.spacedBy(SESpacing.small, Alignment.CenterHorizontally),
    ) {
        repeat(visibleCount) { index ->
            val active = first + index == page
            Spacer(
                Modifier.size(
                        width = if (active) SESpacing.extraLarge else SESpacing.small,
                        height = SESpacing.small,
                    )
                    .background(
                        if (active) SETheme.colors.primary else SETheme.colors.outlineVariant,
                        CircleShape,
                    )
            )
        }
    }
}

private const val MaxVisibleIndicators = 7

@Composable
private fun CarouselActions(pager: PagerState, page: Int, lastPage: Int, onFinish: (() -> Unit)?) {
    val scope = rememberCoroutineScope()
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(SESpacing.small, Alignment.End),
    ) {
        if (lastPage > 0) {
            SEButton(
                text = stringResource(R.string.se_carousel_previous),
                onClick = { scope.launch { pager.animateScrollToPage(page - 1) } },
                modifier = Modifier.weight(1f),
                enabled = page > 0 && !pager.isScrollInProgress,
                style = SEButtonStyle.Secondary,
                elevated = false,
            )
        }
        val canAdvance = page < lastPage
        if (canAdvance || onFinish != null) {
            SEButton(
                text =
                    stringResource(
                        if (canAdvance) R.string.se_carousel_next else R.string.se_carousel_done
                    ),
                onClick = {
                    if (canAdvance) scope.launch { pager.animateScrollToPage(page + 1) }
                    else onFinish?.invoke()
                },
                modifier = Modifier.weight(1f),
                enabled = !pager.isScrollInProgress,
                elevated = false,
            )
        }
    }
}

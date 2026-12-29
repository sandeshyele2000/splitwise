package com.sandesh.spliteasy.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.sandesh.spliteasy.R
import com.spliteasy.designsystem.components.SECard
import com.spliteasy.designsystem.components.SEText
import com.spliteasy.designsystem.theme.SESpacing
import com.spliteasy.designsystem.theme.SETheme

@Composable
internal fun HomeProgression(state: HomeUiState) {
    Column(verticalArrangement = Arrangement.spacedBy(SESpacing.small)) {
        SEText(
            stringResource(R.string.home_progression_title),
            style = SETheme.typography.titleLarge,
        )
        if (state.progressionFailed)
            SEText(
                stringResource(R.string.home_progression_failed),
                color = SETheme.colors.onSurfaceVariant,
            )
        state.progression?.let { progress ->
            SECard(Modifier.fillMaxWidth()) {
                SEText(
                    stringResource(R.string.home_level_xp, progress.level, progress.xp),
                    style = SETheme.typography.titleMedium,
                )
                SEText(
                    progress.nextLevelXp?.let { stringResource(R.string.home_next_level, it) }
                        ?: stringResource(R.string.home_phase_complete)
                )
                progress.achievements.forEach { achievement ->
                    val title =
                        stringResource(
                            if (achievement.id == "first_expense") R.string.home_first_expense
                            else R.string.home_first_settlement
                        )
                    SEText(
                        stringResource(
                            if (achievement.unlocked) R.string.home_achievement_unlocked
                            else R.string.home_achievement_locked,
                            title,
                            achievement.xp,
                        )
                    )
                }
            }
        }
    }
}

package com.sandesh.spliteasy.feature.ledger

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.spliteasy.designsystem.components.SEIcon
import com.spliteasy.designsystem.components.seCategoryIcon

@Composable
internal fun CategoryIcon(category: LedgerCategory) {
    SEIcon(seCategoryIcon(category.icon), null, tint = Color.Unspecified)
}

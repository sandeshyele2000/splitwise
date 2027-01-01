package com.sandesh.spliteasy.feature.ledger

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import io.github.sandeshyele2000.popkit.components.PopKitIcon
import io.github.sandeshyele2000.popkit.components.popKitCategoryIcon

@Composable
internal fun CategoryIcon(category: LedgerCategory) {
    PopKitIcon(popKitCategoryIcon(category.icon), null, tint = Color.Unspecified)
}

package com.sandesh.spliteasy.feature.ledger

import com.sandesh.spliteasy.R
import io.github.sandeshyele2000.popkit.components.PopKitCategoryIcon

internal enum class LedgerCategory(
    val value: String,
    val label: Int,
    val icon: PopKitCategoryIcon,
) {
    All("all", R.string.ledger_cat_all, PopKitCategoryIcon.All),
    Food("food", R.string.ledger_cat_food, PopKitCategoryIcon.Food),
    Transport("transport", R.string.ledger_cat_transport, PopKitCategoryIcon.Transport),
    Accommodation(
        "accommodation",
        R.string.ledger_cat_accommodation,
        PopKitCategoryIcon.Accommodation,
    ),
    Groceries("groceries", R.string.ledger_cat_groceries, PopKitCategoryIcon.Groceries),
    Utilities("utilities", R.string.ledger_cat_utilities, PopKitCategoryIcon.Utilities),
    Entertainment(
        "entertainment",
        R.string.ledger_cat_entertainment,
        PopKitCategoryIcon.Entertainment,
    ),
    Shopping("shopping", R.string.ledger_cat_shopping, PopKitCategoryIcon.Shopping),
    Other("other", R.string.ledger_cat_other, PopKitCategoryIcon.Other),
}

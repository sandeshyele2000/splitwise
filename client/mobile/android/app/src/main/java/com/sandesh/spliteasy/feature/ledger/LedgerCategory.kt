package com.sandesh.spliteasy.feature.ledger

import com.sandesh.spliteasy.R
import com.spliteasy.designsystem.components.SECategoryIcon

internal enum class LedgerCategory(val value: String, val label: Int, val icon: SECategoryIcon) {
    All("all", R.string.ledger_cat_all, SECategoryIcon.All),
    Food("food", R.string.ledger_cat_food, SECategoryIcon.Food),
    Transport("transport", R.string.ledger_cat_transport, SECategoryIcon.Transport),
    Accommodation("accommodation", R.string.ledger_cat_accommodation, SECategoryIcon.Accommodation),
    Groceries("groceries", R.string.ledger_cat_groceries, SECategoryIcon.Groceries),
    Utilities("utilities", R.string.ledger_cat_utilities, SECategoryIcon.Utilities),
    Entertainment("entertainment", R.string.ledger_cat_entertainment, SECategoryIcon.Entertainment),
    Shopping("shopping", R.string.ledger_cat_shopping, SECategoryIcon.Shopping),
    Other("other", R.string.ledger_cat_other, SECategoryIcon.Other),
}

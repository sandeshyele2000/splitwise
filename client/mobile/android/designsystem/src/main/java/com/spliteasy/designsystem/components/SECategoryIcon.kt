package com.spliteasy.designsystem.components

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.painter.Painter
import com.spliteasy.designsystem.R

enum class SECategoryIcon(@param:DrawableRes internal val drawable: Int) {
    All(R.drawable.se_category_all),
    Food(R.drawable.se_category_food),
    Transport(R.drawable.se_category_transport),
    Accommodation(R.drawable.se_category_accommodation),
    Groceries(R.drawable.se_category_groceries),
    Utilities(R.drawable.se_category_utilities),
    Entertainment(R.drawable.se_category_entertainment),
    Shopping(R.drawable.se_category_shopping),
    Other(R.drawable.se_category_other),
}

@Composable fun seCategoryIcon(icon: SECategoryIcon): Painter = seIllustratedIcon(icon.drawable)

package com.spliteasy.designsystem.components

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.vectorResource
import com.spliteasy.designsystem.R
import com.spliteasy.designsystem.theme.SENavigationColors
import com.spliteasy.designsystem.theme.SETheme

enum class SENavigationIcon(@param:DrawableRes internal val drawable: Int) {
    Home(R.drawable.se_nav_home),
    Groups(R.drawable.se_nav_groups),
    Activity(R.drawable.se_nav_activity),
    Account(R.drawable.se_nav_account),
}

/** Original SVG artwork exported as vector resources, with a configurable, theme-stable palette. */
@Composable fun seNavigationIcon(icon: SENavigationIcon): Painter = seIllustratedIcon(icon.drawable)

@Composable
internal fun seIllustratedIcon(@DrawableRes drawable: Int): Painter {
    val artwork = ImageVector.vectorResource(drawable)
    val colors = SETheme.navigationColors
    val vector = remember(artwork, colors) { artwork.withPalette(colors) }
    return rememberVectorPainter(vector)
}

private fun ImageVector.withPalette(colors: SENavigationColors): ImageVector {
    val original = SENavigationColors()
    if (colors == original) return this
    fun recolor(brush: Brush?): Brush? {
        if (brush !is SolidColor) return brush
        return SolidColor(
            when (brush.value) {
                original.blue -> colors.blue
                original.yellow -> colors.yellow
                original.ink -> colors.ink
                original.paper -> colors.paper
                else -> brush.value
            }
        )
    }
    fun ImageVector.Builder.append(group: VectorGroup) {
        addGroup(
            name = group.name,
            rotate = group.rotation,
            pivotX = group.pivotX,
            pivotY = group.pivotY,
            scaleX = group.scaleX,
            scaleY = group.scaleY,
            translationX = group.translationX,
            translationY = group.translationY,
            clipPathData = group.clipPathData,
        )
        for (node in group) {
            when (node) {
                is VectorGroup -> append(node)
                is VectorPath ->
                    addPath(
                        pathData = node.pathData,
                        pathFillType = node.pathFillType,
                        name = node.name,
                        fill = recolor(node.fill),
                        fillAlpha = node.fillAlpha,
                        stroke = recolor(node.stroke),
                        strokeAlpha = node.strokeAlpha,
                        strokeLineWidth = node.strokeLineWidth,
                        strokeLineCap = node.strokeLineCap,
                        strokeLineJoin = node.strokeLineJoin,
                        strokeLineMiter = node.strokeLineMiter,
                        trimPathStart = node.trimPathStart,
                        trimPathEnd = node.trimPathEnd,
                        trimPathOffset = node.trimPathOffset,
                    )
            }
        }
        clearGroup()
    }
    return ImageVector.Builder(
            name = name,
            defaultWidth = defaultWidth,
            defaultHeight = defaultHeight,
            viewportWidth = viewportWidth,
            viewportHeight = viewportHeight,
            autoMirror = autoMirror,
        )
        .apply { append(root) }
        .build()
}

package com.spliteasy.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.spliteasy.designsystem.components.*

/** Identity artwork keeps its colors across themes; editor surfaces use the active UI theme. */
@Immutable
data class SEAvatarColors(
    val ink: Color = Color(0xFF414141),
    val white: Color = Color(0xFFFFFEF8),
    val blush: Color = Color(0xFFE98D8B),
    val tongue: Color = Color(0xFFEF8B99),
    val blushBlend: Float = 0.45f,
    val shadowBlend: Float = 0.18f,
    val expressionBlend: Float = 0.38f,
    val outfitDetailBlend: Float = 0.48f,
    val lightFeatureThreshold: Float = 0.18f,
    val skin: Map<SEAvatarSkin, Color> = mapOf(
        SEAvatarSkin.Porcelain to Color(0xFFFFF0DA),
        SEAvatarSkin.Peach to Color(0xFFF5C6A5),
        SEAvatarSkin.Golden to Color(0xFFDDA273),
        SEAvatarSkin.Tan to Color(0xFFBC8059),
        SEAvatarSkin.Brown to Color(0xFF88553E),
        SEAvatarSkin.Deep to Color(0xFF55382F),
    ),
    val hair: Map<SEAvatarHairColor, Color> = mapOf(
        SEAvatarHairColor.Ink to Color(0xFF414141),
        SEAvatarHairColor.Brown to Color(0xFF704435),
        SEAvatarHairColor.Chestnut to Color(0xFFA55239),
        SEAvatarHairColor.Gold to Color(0xFFE4B448),
        SEAvatarHairColor.Silver to Color(0xFFC5CAD0),
        SEAvatarHairColor.Coral to Color(0xFFDF7567),
    ),
    val outfit: Map<SEAvatarOutfitColor, Color> = mapOf(
        SEAvatarOutfitColor.Blue to Color(0xFF2586DF),
        SEAvatarOutfitColor.Green to Color(0xFF56A649),
        SEAvatarOutfitColor.Pink to Color(0xFFDA6D97),
        SEAvatarOutfitColor.Yellow to Color(0xFFECC04C),
        SEAvatarOutfitColor.Violet to Color(0xFF956CCE),
        SEAvatarOutfitColor.Slate to Color(0xFF465666),
    ),
    val background: Map<SEAvatarBackground, Color> = mapOf(
        SEAvatarBackground.Sky to Color(0xFFB9E4F5),
        SEAvatarBackground.Mint to Color(0xFFCDF6E3),
        SEAvatarBackground.Rose to Color(0xFFF4C9E1),
        SEAvatarBackground.Sand to Color(0xFFFFF1A7),
        SEAvatarBackground.Lilac to Color(0xFFEADAFB),
        SEAvatarBackground.Cloud to Color(0xFFE9EDF0),
    ),
 ) {
    init {
        require(shadowBlend in 0f..1f && blushBlend in 0f..1f && expressionBlend in 0f..1f && outfitDetailBlend in 0f..1f && lightFeatureThreshold in 0f..1f)
        require(skin.keys.containsAll(SEAvatarSkin.entries)) { "Provide every skin color" }
        require(hair.keys.containsAll(SEAvatarHairColor.entries)) { "Provide every hair color" }
        require(outfit.keys.containsAll(SEAvatarOutfitColor.entries)) { "Provide every outfit color" }
        require(background.keys.containsAll(SEAvatarBackground.entries)) { "Provide every background color" }
    }
}

internal val LocalAvatarColors = staticCompositionLocalOf { SEAvatarColors() }

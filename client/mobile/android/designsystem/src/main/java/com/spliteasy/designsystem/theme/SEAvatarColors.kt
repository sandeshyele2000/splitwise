package com.spliteasy.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.spliteasy.designsystem.components.avatar.SEAvatarBackground
import com.spliteasy.designsystem.components.avatar.SEAvatarEyeColor
import com.spliteasy.designsystem.components.avatar.SEAvatarHairColor
import com.spliteasy.designsystem.components.avatar.SEAvatarOutfitColor
import com.spliteasy.designsystem.components.avatar.SEAvatarSkin

/** Identity artwork keeps its colors across themes; editor surfaces use the active UI theme. */
@Immutable
data class SEAvatarColors(
    val ink: Color = Color(0xFF413E3E),
    val white: Color = Color(0xFFFDF8F6),
    val tongue: Color = Color(0xFFEF8B99),
    val skin: Map<SEAvatarSkin, Color> =
        mapOf(
            SEAvatarSkin.Porcelain to Color(0xFFFFE0D3),
            SEAvatarSkin.Peach to Color(0xFFF8AD97),
            SEAvatarSkin.Golden to Color(0xFFDE8E73),
            SEAvatarSkin.Tan to Color(0xFFB97656),
            SEAvatarSkin.Brown to Color(0xFF95543C),
            SEAvatarSkin.Deep to Color(0xFF70443E),
        ),
    val nose: Map<SEAvatarSkin, Color> =
        mapOf(
            SEAvatarSkin.Porcelain to Color(0xFFE8AE98),
            SEAvatarSkin.Peach to Color(0xFFD9795B),
            SEAvatarSkin.Golden to Color(0xFFB85F45),
            SEAvatarSkin.Tan to Color(0xFF8F4B34),
            SEAvatarSkin.Brown to Color(0xFF69331F),
            SEAvatarSkin.Deep to Color(0xFF47231D),
        ),
    val mouthOpen: Map<SEAvatarSkin, Color> =
        mapOf(
            SEAvatarSkin.Porcelain to Color(0xFFAE604A),
            SEAvatarSkin.Peach to Color(0xFFA74F38),
            SEAvatarSkin.Golden to Color(0xFF91432F),
            SEAvatarSkin.Tan to Color(0xFF6B3426),
            SEAvatarSkin.Brown to Color(0xFF50281E),
            SEAvatarSkin.Deep to Color(0xFF351A17),
        ),
    val mouth: Map<SEAvatarSkin, Color> =
        mapOf(
            SEAvatarSkin.Porcelain to Color(0xFFAE604A),
            SEAvatarSkin.Peach to Color(0xFFCB6448),
            SEAvatarSkin.Golden to Color(0xFF91432F),
            SEAvatarSkin.Tan to Color(0xFF6B3426),
            SEAvatarSkin.Brown to Color(0xFF50281E),
            SEAvatarSkin.Deep to Color(0xFF351A17),
        ),
    val sunglassesLens: Color = Color(0xFF263E54),
    val sunglassesReflection: Color = Color(0xFF769BAE),
    val tears: Color = Color(0xFF35B7E9),
    val sparkle: Color = Color(0xFFFFCE51),
    val hair: Map<SEAvatarHairColor, Color> =
        mapOf(
            SEAvatarHairColor.Ink to Color(0xFF413E3E),
            SEAvatarHairColor.Brown to Color(0xFF7F392B),
            SEAvatarHairColor.Chestnut to Color(0xFFA55239),
            SEAvatarHairColor.Gold to Color(0xFFE4B448),
            SEAvatarHairColor.Silver to Color(0xFFC5CAD0),
            SEAvatarHairColor.Coral to Color(0xFFDF7567),
        ),
    val outfit: Map<SEAvatarOutfitColor, Color> =
        mapOf(
            SEAvatarOutfitColor.Blue to Color(0xFF41A4C6),
            SEAvatarOutfitColor.Green to Color(0xFF56A649),
            SEAvatarOutfitColor.Pink to Color(0xFFDA6D97),
            SEAvatarOutfitColor.Yellow to Color(0xFFECC04C),
            SEAvatarOutfitColor.Violet to Color(0xFF956CCE),
            SEAvatarOutfitColor.Slate to Color(0xFF465666),
        ),
    val outfitDetail: Map<SEAvatarOutfitColor, Color> =
        mapOf(
            SEAvatarOutfitColor.Blue to Color(0xFF2381A5),
            SEAvatarOutfitColor.Green to Color(0xFF397B31),
            SEAvatarOutfitColor.Pink to Color(0xFFB14773),
            SEAvatarOutfitColor.Yellow to Color(0xFFC69525),
            SEAvatarOutfitColor.Violet to Color(0xFF7046A6),
            SEAvatarOutfitColor.Slate to Color(0xFF2D3F50),
        ),
    val outfitSeam: Map<SEAvatarOutfitColor, Color> =
        mapOf(
            SEAvatarOutfitColor.Blue to Color(0xFF227495),
            SEAvatarOutfitColor.Green to Color(0xFF2D6427),
            SEAvatarOutfitColor.Pink to Color(0xFF96395F),
            SEAvatarOutfitColor.Yellow to Color(0xFFA57A1E),
            SEAvatarOutfitColor.Violet to Color(0xFF593686),
            SEAvatarOutfitColor.Slate to Color(0xFF233240),
        ),
    val eyes: Map<SEAvatarEyeColor, Color> =
        mapOf(
            SEAvatarEyeColor.Ink to Color(0xFF413E3E),
            SEAvatarEyeColor.Brown to Color(0xFF9F4707),
            SEAvatarEyeColor.Amber to Color(0xFF927600),
            SEAvatarEyeColor.Green to Color(0xFF4E8C00),
            SEAvatarEyeColor.Teal to Color(0xFF00888F),
            SEAvatarEyeColor.Blue to Color(0xFF0085BE),
        ),
    val background: Map<SEAvatarBackground, Color> =
        mapOf(
            SEAvatarBackground.Sky to Color(0xFFDDF0FB),
            SEAvatarBackground.Mint to Color(0xFFCDF6E3),
            SEAvatarBackground.Rose to Color(0xFFF4C9E1),
            SEAvatarBackground.Sand to Color(0xFFFBF4E5),
            SEAvatarBackground.Lilac to Color(0xFFEADAFB),
            SEAvatarBackground.Cloud to Color(0xFFE9EDF0),
        ),
) {
    init {
        require(skin.keys.containsAll(SEAvatarSkin.entries)) { "Provide every skin color" }
        require(nose.keys.containsAll(SEAvatarSkin.entries))
        require(mouthOpen.keys.containsAll(SEAvatarSkin.entries))
        require(outfitDetail.keys.containsAll(SEAvatarOutfitColor.entries))
        require(outfitSeam.keys.containsAll(SEAvatarOutfitColor.entries))
        require(mouth.keys.containsAll(SEAvatarSkin.entries))
        require(hair.keys.containsAll(SEAvatarHairColor.entries)) { "Provide every hair color" }
        require(outfit.keys.containsAll(SEAvatarOutfitColor.entries)) {
            "Provide every outfit color"
        }
        require(eyes.keys.containsAll(SEAvatarEyeColor.entries))
        require(background.keys.containsAll(SEAvatarBackground.entries)) {
            "Provide every background color"
        }
    }
}

internal val LocalAvatarColors = staticCompositionLocalOf { SEAvatarColors() }

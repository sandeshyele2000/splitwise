package com.sandesh.spliteasy.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import io.github.sandeshyele2000.popkit.components.avatar.PopKitAvatarBackground
import io.github.sandeshyele2000.popkit.components.avatar.PopKitAvatarEyeColor
import io.github.sandeshyele2000.popkit.components.avatar.PopKitAvatarHairColor
import io.github.sandeshyele2000.popkit.components.avatar.PopKitAvatarOutfitColor
import io.github.sandeshyele2000.popkit.components.avatar.PopKitAvatarSkin
import io.github.sandeshyele2000.popkit.theme.PopKitAvatarColors
import io.github.sandeshyele2000.popkit.theme.PopKitFeedbackColors
import io.github.sandeshyele2000.popkit.theme.PopKitNavigationColors
import io.github.sandeshyele2000.popkit.theme.PopKitPalette

val SplitEasyBaseLightColors =
    lightColorScheme(
        primary = Color(0xFF3C7800),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFF58CC02),
        onPrimaryContainer = Color(0xFF173800),
        inversePrimary = Color(0xFF89E219),
        secondary = Color(0xFF006D9B),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFDDF4FF),
        onSecondaryContainer = Color(0xFF00334C),
        tertiary = Color(0xFF785900),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFFFC800),
        onTertiaryContainer = Color(0xFF493600),
        background = Color(0xFFF7F7F7),
        onBackground = Color(0xFF4B4B4B),
        surface = Color(0xFFF7F7F7),
        onSurface = Color(0xFF4B4B4B),
        surfaceVariant = Color(0xFFEEEEEE),
        onSurfaceVariant = Color(0xFF626262),
        surfaceTint = Color(0xFF58CC02),
        surfaceDim = Color(0xFFDEDEDE),
        surfaceBright = Color(0xFFFFFFFF),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFFAFAFA),
        surfaceContainer = Color(0xFFF0F0F0),
        surfaceContainerHigh = Color(0xFFEAEAEA),
        surfaceContainerHighest = Color(0xFFE5E5E5),
        inverseSurface = Color(0xFF30383D),
        inverseOnSurface = Color(0xFFF7F7F7),
        outline = Color(0xFF777777),
        outlineVariant = Color(0xFFD7D7D7),
        error = Color(0xFFB32323),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFFFDFDF),
        onErrorContainer = Color(0xFF681616),
        scrim = Color(0xFF000000),
    )

val SplitEasyBaseDarkColors =
    darkColorScheme(
        primary = Color(0xFF58CC02),
        onPrimary = Color(0xFF173800),
        primaryContainer = Color(0xFF284A19),
        onPrimaryContainer = Color(0xFFD7FFB8),
        inversePrimary = Color(0xFF3C7800),
        secondary = Color(0xFF1CB0F6),
        onSecondary = Color(0xFF002D42),
        secondaryContainer = Color(0xFF153E52),
        onSecondaryContainer = Color(0xFFDDF4FF),
        tertiary = Color(0xFFFFC800),
        onTertiary = Color(0xFF493600),
        tertiaryContainer = Color(0xFF4D401C),
        onTertiaryContainer = Color(0xFFFFF5CC),
        background = Color(0xFF131F24),
        onBackground = Color(0xFFF1F3F4),
        surface = Color(0xFF131F24),
        onSurface = Color(0xFFF1F3F4),
        surfaceVariant = Color(0xFF37464F),
        onSurfaceVariant = Color(0xFFB9C4CA),
        surfaceTint = Color(0xFF58CC02),
        surfaceDim = Color(0xFF131F24),
        surfaceBright = Color(0xFF3B4B55),
        surfaceContainerLowest = Color(0xFF0D171C),
        surfaceContainerLow = Color(0xFF19282F),
        surfaceContainer = Color(0xFF20323C),
        surfaceContainerHigh = Color(0xFF293D48),
        surfaceContainerHighest = Color(0xFF324B58),
        inverseSurface = Color(0xFFF0F0F0),
        inverseOnSurface = Color(0xFF30383D),
        outline = Color(0xFF899BA5),
        outlineVariant = Color(0xFF405763),
        error = Color(0xFFFF4B4B),
        onError = Color(0xFF430000),
        errorContainer = Color(0xFF582929),
        onErrorContainer = Color(0xFFFFDFDF),
        scrim = Color(0xFF000000),
    )

val LightFeedback =
    PopKitFeedbackColors(
        success = Color(0xFF3C7800),
        successContainer = Color(0xFFD7FFB8),
        onSuccessContainer = Color(0xFF173800),
        warning = Color(0xFF785900),
        warningContainer = Color(0xFFFFF5CC),
        onWarningContainer = Color(0xFF493600),
    )
val DarkFeedback =
    PopKitFeedbackColors(
        success = Color(0xFF89E219),
        successContainer = Color(0xFF284A19),
        onSuccessContainer = Color(0xFFD7FFB8),
        warning = Color(0xFFFFC800),
        warningContainer = Color(0xFF4D401C),
        onWarningContainer = Color(0xFFFFF5CC),
    )

val SplitEasyBaseAvatarColors =
    PopKitAvatarColors(
        ink = Color(0xFF413E3E),
        white = Color(0xFFFDF8F6),
        tongue = Color(0xFFEF8B99),
        skin =
            mapOf(
                PopKitAvatarSkin.Porcelain to Color(0xFFFFE0D3),
                PopKitAvatarSkin.Peach to Color(0xFFF8AD97),
                PopKitAvatarSkin.Golden to Color(0xFFDE8E73),
                PopKitAvatarSkin.Tan to Color(0xFFB97656),
                PopKitAvatarSkin.Brown to Color(0xFF95543C),
                PopKitAvatarSkin.Deep to Color(0xFF70443E),
            ),
        nose =
            mapOf(
                PopKitAvatarSkin.Porcelain to Color(0xFFE8AE98),
                PopKitAvatarSkin.Peach to Color(0xFFD9795B),
                PopKitAvatarSkin.Golden to Color(0xFFB85F45),
                PopKitAvatarSkin.Tan to Color(0xFF8F4B34),
                PopKitAvatarSkin.Brown to Color(0xFF69331F),
                PopKitAvatarSkin.Deep to Color(0xFF47231D),
            ),
        mouthOpen =
            mapOf(
                PopKitAvatarSkin.Porcelain to Color(0xFFAE604A),
                PopKitAvatarSkin.Peach to Color(0xFFA74F38),
                PopKitAvatarSkin.Golden to Color(0xFF91432F),
                PopKitAvatarSkin.Tan to Color(0xFF6B3426),
                PopKitAvatarSkin.Brown to Color(0xFF50281E),
                PopKitAvatarSkin.Deep to Color(0xFF351A17),
            ),
        mouth =
            mapOf(
                PopKitAvatarSkin.Porcelain to Color(0xFFAE604A),
                PopKitAvatarSkin.Peach to Color(0xFFCB6448),
                PopKitAvatarSkin.Golden to Color(0xFF91432F),
                PopKitAvatarSkin.Tan to Color(0xFF6B3426),
                PopKitAvatarSkin.Brown to Color(0xFF50281E),
                PopKitAvatarSkin.Deep to Color(0xFF351A17),
            ),
        sunglassesLens = Color(0xFF263E54),
        sunglassesReflection = Color(0xFF769BAE),
        tears = Color(0xFF35B7E9),
        sparkle = Color(0xFFFFCE51),
        hair =
            mapOf(
                PopKitAvatarHairColor.Ink to Color(0xFF413E3E),
                PopKitAvatarHairColor.Brown to Color(0xFF7F392B),
                PopKitAvatarHairColor.Chestnut to Color(0xFFA55239),
                PopKitAvatarHairColor.Gold to Color(0xFFE4B448),
                PopKitAvatarHairColor.Silver to Color(0xFFC5CAD0),
                PopKitAvatarHairColor.Coral to Color(0xFFDF7567),
            ),
        outfit =
            mapOf(
                PopKitAvatarOutfitColor.Blue to Color(0xFF41A4C6),
                PopKitAvatarOutfitColor.Green to Color(0xFF56A649),
                PopKitAvatarOutfitColor.Pink to Color(0xFFDA6D97),
                PopKitAvatarOutfitColor.Yellow to Color(0xFFECC04C),
                PopKitAvatarOutfitColor.Violet to Color(0xFF956CCE),
                PopKitAvatarOutfitColor.Slate to Color(0xFF465666),
            ),
        outfitDetail =
            mapOf(
                PopKitAvatarOutfitColor.Blue to Color(0xFF2381A5),
                PopKitAvatarOutfitColor.Green to Color(0xFF397B31),
                PopKitAvatarOutfitColor.Pink to Color(0xFFB14773),
                PopKitAvatarOutfitColor.Yellow to Color(0xFFC69525),
                PopKitAvatarOutfitColor.Violet to Color(0xFF7046A6),
                PopKitAvatarOutfitColor.Slate to Color(0xFF2D3F50),
            ),
        outfitSeam =
            mapOf(
                PopKitAvatarOutfitColor.Blue to Color(0xFF227495),
                PopKitAvatarOutfitColor.Green to Color(0xFF2D6427),
                PopKitAvatarOutfitColor.Pink to Color(0xFF96395F),
                PopKitAvatarOutfitColor.Yellow to Color(0xFFA57A1E),
                PopKitAvatarOutfitColor.Violet to Color(0xFF593686),
                PopKitAvatarOutfitColor.Slate to Color(0xFF233240),
            ),
        eyes =
            mapOf(
                PopKitAvatarEyeColor.Ink to Color(0xFF413E3E),
                PopKitAvatarEyeColor.Brown to Color(0xFF9F4707),
                PopKitAvatarEyeColor.Amber to Color(0xFF927600),
                PopKitAvatarEyeColor.Green to Color(0xFF4E8C00),
                PopKitAvatarEyeColor.Teal to Color(0xFF00888F),
                PopKitAvatarEyeColor.Blue to Color(0xFF0085BE),
            ),
        background =
            mapOf(
                PopKitAvatarBackground.Sky to Color(0xFFDDF0FB),
                PopKitAvatarBackground.Mint to Color(0xFFCDF6E3),
                PopKitAvatarBackground.Rose to Color(0xFFF4C9E1),
                PopKitAvatarBackground.Sand to Color(0xFFFBF4E5),
                PopKitAvatarBackground.Lilac to Color(0xFFEADAFB),
                PopKitAvatarBackground.Cloud to Color(0xFFE9EDF0),
            ),
    )

val SplitEasyBaseNavigationColors =
    PopKitNavigationColors(
        blue = Color(0xFF1CB0F6),
        yellow = Color(0xFFFFC800),
        ink = Color(0xFF173544),
        paper = Color.White,
    )

val SplitEasyBaseChartColors =
    listOf(
        Color(0xFF1CB0F6),
        Color(0xFFA560E8),
        Color(0xFF58CC02),
        Color(0xFFFF9600),
        Color(0xFFFF70B7),
        Color(0xFF2AD4DF),
    )

fun splitEasyBasePalette(dark: Boolean): PopKitPalette =
    PopKitPalette(
        colors = if (dark) SplitEasyBaseDarkColors else SplitEasyBaseLightColors,
        feedback = if (dark) DarkFeedback else LightFeedback,
        navigation = SplitEasyBaseNavigationColors,
        chart = SplitEasyBaseChartColors,
        avatar = SplitEasyBaseAvatarColors,
    )

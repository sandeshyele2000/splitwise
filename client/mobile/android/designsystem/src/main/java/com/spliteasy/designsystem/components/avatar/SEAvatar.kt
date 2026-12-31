package com.spliteasy.designsystem.components.avatar

import android.graphics.Color as AndroidColor
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.spliteasy.designsystem.R
import com.spliteasy.designsystem.theme.SEAvatarColors
import com.spliteasy.designsystem.theme.SETheme

internal object SEAvatarArtwork {
    const val AspectRatio = 200f / 182f
    const val HeadOffset = .17f
}

/** Full preserves the whole artwork; Head crops and zooms into a square portrait. */
enum class SEAvatarFraming {
    Full,
    Head,
}

/** Bundled original vector layers. Pass null description when the avatar is decorative. */
@Composable
fun SEAvatar(
    config: SEAvatarConfig,
    modifier: Modifier = Modifier,
    contentDescription: String? = stringResource(R.string.se_avatar_preview),
    shape: Shape = CircleShape,
    framing: SEAvatarFraming = SEAvatarFraming.Full,
    showBackground: Boolean = true,
    size: SEAvatarSize? = null,
) {
    val zoom = if (framing == SEAvatarFraming.Head) SETheme.appearance.avatarHeadZoom else 1f
    val colors = SETheme.avatarColors
    val skin = colors.skin.getValue(config.skin)
    val hair = resolveAvatarHairColor(config, colors)
    val outfit = colors.outfit.getValue(config.outfitColor)
    val eyeColor = colors.eyes.getValue(config.eyeColor)
    Box(
        modifier
            .then(if (size == null) Modifier else Modifier.size(size.dimension))
            .aspectRatio(
                if (shape == CircleShape || framing == SEAvatarFraming.Head) 1f
                else SEAvatarArtwork.AspectRatio
            )
            .clip(shape)
            .then(
                if (showBackground)
                    Modifier.background(colors.background.getValue(config.background))
                else Modifier
            )
            .semantics(mergeDescendants = true) {
                contentDescription?.let { this.contentDescription = it }
            }
    ) {
        Box(
            Modifier.fillMaxSize().graphicsLayer {
                scaleX = zoom
                scaleY = zoom
                translationY =
                    if (framing == SEAvatarFraming.Head)
                        this.size.height * SEAvatarArtwork.HeadOffset
                    else 0f
            }
        ) {
            when (config.hair) {
                SEAvatarHair.Long -> AvatarLayer(R.drawable.se_avatar_hair_long_back, hair)
                SEAvatarHair.Bun -> AvatarLayer(R.drawable.se_avatar_hair_bun_back, hair)
                SEAvatarHair.Bob -> AvatarLayer(R.drawable.se_avatar_hair_bob_back, hair)
                SEAvatarHair.Braids -> AvatarLayer(R.drawable.se_avatar_hair_braids_back, hair)
                SEAvatarHair.Ponytail -> AvatarLayer(R.drawable.se_avatar_hair_ponytail_back, hair)
                SEAvatarHair.Afro -> AvatarLayer(R.drawable.se_avatar_hair_afro_back, hair)
                SEAvatarHair.Locs -> AvatarLayer(R.drawable.se_avatar_hair_locs_back, hair)
                SEAvatarHair.Wavy -> AvatarLayer(R.drawable.se_avatar_hair_wavy_back, hair)
                else -> Unit
            }
            AvatarLayer(R.drawable.se_avatar_neck, outfit)
            val bodyWidth =
                when (config.body) {
                    SEAvatarBody.Slim -> SETheme.appearance.avatarSlimBodyWidth
                    SEAvatarBody.Regular -> 1f
                    SEAvatarBody.Broad -> SETheme.appearance.avatarBroadBodyWidth
                }
            Box(Modifier.fillMaxSize().graphicsLayer { scaleX = bodyWidth }) {
                AvatarLayer(
                    when (config.outfit) {
                        SEAvatarOutfit.Crew -> R.drawable.se_avatar_outfit_crew
                        SEAvatarOutfit.Hoodie -> R.drawable.se_avatar_outfit_hoodie
                        SEAvatarOutfit.Collar -> R.drawable.se_avatar_outfit_collar
                        SEAvatarOutfit.Kurta -> R.drawable.se_avatar_outfit_kurta
                        SEAvatarOutfit.Sari -> R.drawable.se_avatar_outfit_sari
                        SEAvatarOutfit.Sherwani -> R.drawable.se_avatar_outfit_sherwani
                        SEAvatarOutfit.Kimono -> R.drawable.se_avatar_outfit_kimono
                        SEAvatarOutfit.Hanbok -> R.drawable.se_avatar_outfit_hanbok
                        SEAvatarOutfit.Agbada -> R.drawable.se_avatar_outfit_agbada
                        SEAvatarOutfit.Blazer -> R.drawable.se_avatar_outfit_blazer
                        SEAvatarOutfit.DenimJacket -> R.drawable.se_avatar_outfit_denim_jacket
                        SEAvatarOutfit.Athleisure -> R.drawable.se_avatar_outfit_athleisure
                    },
                    outfit,
                )
                AvatarLayer(
                    when (config.outfit) {
                        SEAvatarOutfit.Crew -> R.drawable.se_avatar_outfit_crew_detail
                        SEAvatarOutfit.Hoodie -> R.drawable.se_avatar_outfit_hoodie_detail
                        SEAvatarOutfit.Collar -> R.drawable.se_avatar_outfit_collar_detail
                        SEAvatarOutfit.Kurta -> R.drawable.se_avatar_outfit_kurta_detail
                        SEAvatarOutfit.Sari -> R.drawable.se_avatar_outfit_sari_detail
                        SEAvatarOutfit.Sherwani -> R.drawable.se_avatar_outfit_sherwani_detail
                        SEAvatarOutfit.Kimono -> R.drawable.se_avatar_outfit_kimono_detail
                        SEAvatarOutfit.Hanbok -> R.drawable.se_avatar_outfit_hanbok_detail
                        SEAvatarOutfit.Agbada -> R.drawable.se_avatar_outfit_agbada_detail
                        SEAvatarOutfit.Blazer -> R.drawable.se_avatar_outfit_blazer_detail
                        SEAvatarOutfit.DenimJacket ->
                            R.drawable.se_avatar_outfit_denim_jacket_detail
                        SEAvatarOutfit.Athleisure -> R.drawable.se_avatar_outfit_athleisure_detail
                    },
                    colors.outfitDetail.getValue(config.outfitColor),
                )
                AvatarLayer(
                    R.drawable.se_avatar_outfit_waist_loops,
                    colors.outfitSeam.getValue(config.outfitColor),
                )
            }
            AvatarLayer(R.drawable.se_avatar_ears, skin)
            AvatarLayer(
                if (config.hair == SEAvatarHair.Sweep) R.drawable.se_avatar_face_sweep
                else R.drawable.se_avatar_face_round,
                skin,
            )
            AvatarExpression(config, eyeColor, colors.nose.getValue(config.skin))
            when (config.hair) {
                SEAvatarHair.None -> Unit
                SEAvatarHair.Crop -> AvatarLayer(R.drawable.se_avatar_hair_crop_front, hair)
                SEAvatarHair.Sweep -> AvatarLayer(R.drawable.se_avatar_hair_sweep_front, hair)
                SEAvatarHair.Curls -> AvatarLayer(R.drawable.se_avatar_hair_curls_front, hair)
                SEAvatarHair.Long -> AvatarLayer(R.drawable.se_avatar_hair_long_front, hair)
                SEAvatarHair.Bun -> AvatarLayer(R.drawable.se_avatar_hair_bun_front, hair)
                SEAvatarHair.Pixie -> AvatarLayer(R.drawable.se_avatar_hair_pixie_front, hair)
                SEAvatarHair.Bob -> AvatarLayer(R.drawable.se_avatar_hair_bob_front, hair)
                SEAvatarHair.Braids -> AvatarLayer(R.drawable.se_avatar_hair_braids_front, hair)
                SEAvatarHair.Ponytail -> AvatarLayer(R.drawable.se_avatar_hair_ponytail_front, hair)
                SEAvatarHair.Afro -> AvatarLayer(R.drawable.se_avatar_hair_afro_front, hair)
                SEAvatarHair.Locs -> AvatarLayer(R.drawable.se_avatar_hair_locs_front, hair)
                SEAvatarHair.Mohawk -> AvatarLayer(R.drawable.se_avatar_hair_mohawk_front, hair)
                SEAvatarHair.Wavy -> AvatarLayer(R.drawable.se_avatar_hair_wavy_front, hair)
            }
            when (config.accessory) {
                SEAvatarAccessory.None -> Unit
                SEAvatarAccessory.RoundGlasses ->
                    AvatarLayer(R.drawable.se_avatar_accessory_round_glasses, colors.ink)
                SEAvatarAccessory.SquareGlasses ->
                    AvatarLayer(R.drawable.se_avatar_accessory_square_glasses, colors.ink)
                SEAvatarAccessory.Sunglasses -> {
                    AvatarLayer(
                        R.drawable.se_avatar_accessory_sunglasses_lenses,
                        colors.sunglassesLens,
                    )
                    AvatarLayer(R.drawable.se_avatar_accessory_sunglasses_frame, colors.ink)
                    AvatarLayer(
                        R.drawable.se_avatar_accessory_sunglasses_reflection,
                        colors.sunglassesReflection,
                    )
                }
                SEAvatarAccessory.Hoops ->
                    AvatarLayer(R.drawable.se_avatar_accessory_hoops, colors.ink)
            }
        }
    }
}

@Composable
private fun AvatarExpression(config: SEAvatarConfig, iris: Color, nose: Color) {
    val colors = SETheme.avatarColors
    val art =
        when (config.expression) {
            SEAvatarExpression.Neutral ->
                ExpressionArt(
                    mouth = R.drawable.se_avatar_expression_neutral_mouth,
                    white = R.drawable.se_avatar_expression_neutral_white,
                    iris = R.drawable.se_avatar_expression_neutral_iris,
                )
            SEAvatarExpression.SoftSmile ->
                ExpressionArt(
                    mouth = R.drawable.se_avatar_expression_soft_smile_mouth,
                    white = R.drawable.se_avatar_expression_soft_smile_white,
                    iris = R.drawable.se_avatar_expression_soft_smile_iris,
                )
            SEAvatarExpression.Unimpressed ->
                ExpressionArt(
                    mouth = R.drawable.se_avatar_expression_unimpressed_mouth,
                    white = R.drawable.se_avatar_expression_unimpressed_white,
                    iris = R.drawable.se_avatar_expression_unimpressed_iris,
                )
            SEAvatarExpression.SideEye ->
                ExpressionArt(
                    mouth = R.drawable.se_avatar_expression_side_eye_mouth,
                    white = R.drawable.se_avatar_expression_side_eye_white,
                    iris = R.drawable.se_avatar_expression_side_eye_iris,
                )
            SEAvatarExpression.Curious ->
                ExpressionArt(
                    mouth = R.drawable.se_avatar_expression_curious_mouth,
                    white = R.drawable.se_avatar_expression_curious_white,
                    iris = R.drawable.se_avatar_expression_curious_iris,
                )
            SEAvatarExpression.Surprised ->
                ExpressionArt(
                    mouth = R.drawable.se_avatar_expression_surprised_mouth,
                    white = R.drawable.se_avatar_expression_surprised_white,
                    iris = R.drawable.se_avatar_expression_surprised_iris,
                )
            SEAvatarExpression.Wink ->
                ExpressionArt(
                    mouth = R.drawable.se_avatar_expression_wink_mouth,
                    white = R.drawable.se_avatar_expression_wink_white,
                    iris = R.drawable.se_avatar_expression_wink_iris,
                    marks = R.drawable.se_avatar_expression_wink_marks,
                )
            SEAvatarExpression.Laugh ->
                ExpressionArt(
                    mouth = R.drawable.se_avatar_expression_laugh_mouth,
                    white = R.drawable.se_avatar_expression_laugh_white,
                    marks = R.drawable.se_avatar_expression_laugh_marks,
                )
            SEAvatarExpression.Worried ->
                ExpressionArt(
                    mouth = R.drawable.se_avatar_expression_worried_mouth,
                    white = R.drawable.se_avatar_expression_worried_white,
                    iris = R.drawable.se_avatar_expression_worried_iris,
                )
            SEAvatarExpression.Starstruck ->
                ExpressionArt(
                    mouth = R.drawable.se_avatar_expression_starstruck_mouth,
                    white = R.drawable.se_avatar_expression_starstruck_white,
                    iris = R.drawable.se_avatar_expression_starstruck_iris,
                    sparkle = R.drawable.se_avatar_expression_starstruck_sparkle,
                )
            SEAvatarExpression.HappyTears ->
                ExpressionArt(
                    mouth = R.drawable.se_avatar_expression_happy_tears_mouth,
                    white = R.drawable.se_avatar_expression_happy_tears_white,
                    marks = R.drawable.se_avatar_expression_happy_tears_marks,
                    tears = R.drawable.se_avatar_expression_happy_tears_tears,
                )
            SEAvatarExpression.HeartEyes ->
                ExpressionArt(
                    mouth = R.drawable.se_avatar_expression_heart_eyes_mouth,
                    white = R.drawable.se_avatar_expression_heart_eyes_white,
                    iris = R.drawable.se_avatar_expression_heart_eyes_iris,
                    sparkle = R.drawable.se_avatar_expression_heart_eyes_sparkle,
                )
        }
    if (config.accessory != SEAvatarAccessory.Sunglasses) {
        art.white?.let { AvatarLayer(it, colors.white) }
        art.iris?.let { AvatarLayer(it, iris) }
        art.marks?.let { AvatarLayer(it, colors.ink) }
    }
    AvatarLayer(R.drawable.se_avatar_nose, nose)
    AvatarLayer(
        art.mouth,
        if (
            config.expression in
                setOf(
                    SEAvatarExpression.Laugh,
                    SEAvatarExpression.Starstruck,
                    SEAvatarExpression.HappyTears,
                    SEAvatarExpression.HeartEyes,
                    SEAvatarExpression.Surprised,
                )
        )
            colors.mouthOpen.getValue(config.skin)
        else colors.mouth.getValue(config.skin),
    )
    art.tears?.let { AvatarLayer(it, colors.tears) }
    if (config.accessory != SEAvatarAccessory.Sunglasses) {
        art.sparkle?.let {
            AvatarLayer(
                it,
                if (config.expression == SEAvatarExpression.HeartEyes) colors.tongue
                else colors.sparkle,
            )
        }
    }
}

private data class ExpressionArt(
    @DrawableRes val mouth: Int,
    @DrawableRes val white: Int? = null,
    @DrawableRes val iris: Int? = null,
    @DrawableRes val marks: Int? = null,
    @DrawableRes val tears: Int? = null,
    @DrawableRes val sparkle: Int? = null,
)

@Composable
private fun AvatarLayer(@DrawableRes resource: Int, color: Color) {
    Image(
        painterResource(resource),
        contentDescription = null,
        modifier = Modifier.fillMaxSize(),
        contentScale = ContentScale.Fit,
        colorFilter = ColorFilter.tint(color),
    )
}

internal fun resolveAvatarHairColor(config: SEAvatarConfig, colors: SEAvatarColors): Color =
    config.hairColorHex?.let { Color(AndroidColor.parseColor(it)) }
        ?: colors.hair.getValue(config.hairColor)

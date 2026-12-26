package com.spliteasy.designsystem.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.spliteasy.designsystem.R
import com.spliteasy.designsystem.theme.SETheme

/** Bundled original vector layers. Pass null description when the avatar is decorative. */
@Composable
fun SEAvatar(
    config: SEAvatarConfig,
    modifier: Modifier = Modifier,
    contentDescription: String? = stringResource(R.string.se_avatar_preview),
    shape: Shape = RoundedCornerShape(percent = SETheme.appearance.avatarCornerPercent),
) {
    val colors = SETheme.avatarColors
    val skin = colors.skin.getValue(config.skin)
    val hair = resolveAvatarHairColor(config, colors)
    val outfit = colors.outfit.getValue(config.outfitColor)
    val featureTarget = if (skin.luminance() < colors.lightFeatureThreshold) colors.white else colors.ink
    Box(modifier.aspectRatio(1f).clip(shape)
        .background(colors.background.getValue(config.background))
        .semantics(mergeDescendants = true) { contentDescription?.let { this.contentDescription = it } }) {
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
        AvatarLayer(R.drawable.se_avatar_neck, skin)
        AvatarLayer(when (config.outfit) {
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
        }, outfit)
        AvatarLayer(when (config.outfit) {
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
            SEAvatarOutfit.DenimJacket -> R.drawable.se_avatar_outfit_denim_jacket_detail
            SEAvatarOutfit.Athleisure -> R.drawable.se_avatar_outfit_athleisure_detail
        }, lerp(outfit, colors.white, colors.outfitDetailBlend))
        AvatarLayer(R.drawable.se_avatar_ears, skin)
        AvatarLayer(when (config.face) {
            SEAvatarFace.Round -> R.drawable.se_avatar_face_round
            SEAvatarFace.Oval -> R.drawable.se_avatar_face_oval
            SEAvatarFace.Angular -> R.drawable.se_avatar_face_angular
            SEAvatarFace.Square -> R.drawable.se_avatar_face_square
            SEAvatarFace.Heart -> R.drawable.se_avatar_face_heart
            SEAvatarFace.Wide -> R.drawable.se_avatar_face_wide
        }, skin)
        AvatarLayer(when (config.nose) {
            SEAvatarNose.Button -> R.drawable.se_avatar_nose
            SEAvatarNose.Round -> R.drawable.se_avatar_nose_round
            SEAvatarNose.Wide -> R.drawable.se_avatar_nose_wide
            SEAvatarNose.Pointed -> R.drawable.se_avatar_nose_pointed
            SEAvatarNose.Bridge -> R.drawable.se_avatar_nose_bridge
            SEAvatarNose.Small -> R.drawable.se_avatar_nose_small
        }, lerp(skin, featureTarget, colors.shadowBlend))
        AvatarLayer(when (config.eyes) {
            SEAvatarEyes.Focused -> R.drawable.se_avatar_brows_focused
            SEAvatarEyes.Sleepy -> R.drawable.se_avatar_brows_sleepy
            else -> R.drawable.se_avatar_brows
        }, hair)
        when (config.eyes) {
            SEAvatarEyes.Bright -> {
                AvatarLayer(R.drawable.se_avatar_eyes_bright_white, colors.white)
                AvatarLayer(R.drawable.se_avatar_eyes_bright_ink, colors.ink)
            }
            SEAvatarEyes.Almond -> {
                AvatarLayer(R.drawable.se_avatar_eyes_almond_white, colors.white)
                AvatarLayer(R.drawable.se_avatar_eyes_almond_ink, colors.ink)
            }
            SEAvatarEyes.Happy -> AvatarLayer(R.drawable.se_avatar_eyes_happy_ink, colors.ink)
            SEAvatarEyes.Wide -> {
                AvatarLayer(R.drawable.se_avatar_eyes_wide_white, colors.white)
                AvatarLayer(R.drawable.se_avatar_eyes_wide_ink, colors.ink)
            }
            SEAvatarEyes.Wink -> {
                AvatarLayer(R.drawable.se_avatar_eyes_wink_white, colors.white)
                AvatarLayer(R.drawable.se_avatar_eyes_wink_ink, colors.ink)
            }
            SEAvatarEyes.Sleepy -> {
                AvatarLayer(R.drawable.se_avatar_eyes_sleepy_white, colors.white)
                AvatarLayer(R.drawable.se_avatar_eyes_sleepy_ink, colors.ink)
            }
            SEAvatarEyes.Focused -> {
                AvatarLayer(R.drawable.se_avatar_eyes_focused_white, colors.white)
                AvatarLayer(R.drawable.se_avatar_eyes_focused_ink, colors.ink)
            }
            SEAvatarEyes.Sparkle -> {
                AvatarLayer(R.drawable.se_avatar_eyes_sparkle_white, colors.white)
                AvatarLayer(R.drawable.se_avatar_eyes_sparkle_ink, colors.ink)
            }
        }
        when (config.mouth) {
            SEAvatarMouth.Smile -> {
                AvatarLayer(R.drawable.se_avatar_mouth_smile, lerp(skin, featureTarget, colors.expressionBlend))
            }
            SEAvatarMouth.Grin -> {
                AvatarLayer(R.drawable.se_avatar_mouth_grin, colors.ink)
                AvatarLayer(R.drawable.se_avatar_mouth_grin_teeth, colors.white)
                AvatarLayer(R.drawable.se_avatar_mouth_grin_tongue, colors.tongue)
            }
            SEAvatarMouth.Soft -> {
                AvatarLayer(R.drawable.se_avatar_mouth_soft, lerp(skin, featureTarget, colors.expressionBlend))
            }
        }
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
            SEAvatarAccessory.RoundGlasses -> AvatarLayer(R.drawable.se_avatar_accessory_round_glasses, colors.ink)
            SEAvatarAccessory.SquareGlasses -> AvatarLayer(R.drawable.se_avatar_accessory_square_glasses, colors.ink)
            SEAvatarAccessory.Hoops -> AvatarLayer(R.drawable.se_avatar_accessory_hoops, colors.ink)
        }
    }
}

@Composable
private fun AvatarLayer(@DrawableRes resource: Int, color: Color) {
    Image(painterResource(resource), contentDescription = null,
        modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit,
        colorFilter = ColorFilter.tint(color))
}

internal fun resolveAvatarHairColor(config: SEAvatarConfig, colors: com.spliteasy.designsystem.theme.SEAvatarColors): Color =
    config.hairColorHex?.let { Color(android.graphics.Color.parseColor(it)) }
        ?: colors.hair.getValue(config.hairColor)

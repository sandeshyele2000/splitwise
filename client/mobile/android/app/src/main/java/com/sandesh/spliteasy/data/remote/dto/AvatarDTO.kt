package com.sandesh.spliteasy.data.remote.dto

import com.spliteasy.designsystem.components.SEAvatarConfig
import kotlinx.serialization.Serializable

@Serializable
data class AvatarDTO(
    val version: Int = 1,
    val face: String, val skin: String, val hair: String, val hairColor: String,
    val eyes: String, val mouth: String, val outfit: String, val outfitColor: String,
    val accessory: String, val background: String,
    val nose: String = "button",
    val hairColorHex: String? = null,
) {
    private fun ids() = listOf(face, skin, hair, hairColor, eyes, mouth, outfit, outfitColor, accessory, background, nose, hairColorHex.orEmpty())
    fun toConfig() = SEAvatarConfig.fromIds(ids())
    val supported: Boolean get() = version in 1..2 && toConfig().toIds() == ids()

    companion object {
        fun fromConfig(config: SEAvatarConfig) = with(config) {
            AvatarDTO(version = 2, face = face.id, skin = skin.id, hair = hair.id, hairColor = hairColor.id,
                eyes = eyes.id, mouth = mouth.id, outfit = outfit.id, outfitColor = outfitColor.id,
                accessory = accessory.id, background = background.id, nose = nose.id, hairColorHex = hairColorHex)
        }
    }
}

@Serializable
data class SaveAvatarRequest(val avatar: AvatarDTO, val version: Long)

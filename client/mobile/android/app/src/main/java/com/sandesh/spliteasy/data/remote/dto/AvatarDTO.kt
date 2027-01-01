package com.sandesh.spliteasy.data.remote.dto

import io.github.sandeshyele2000.popkit.components.avatar.PopKitAvatarConfig
import io.github.sandeshyele2000.popkit.components.avatar.PopKitAvatarExpression
import kotlinx.serialization.Serializable

@Serializable
data class AvatarDTO(
    val version: Int = 1,
    val face: String = "",
    val skin: String,
    val hair: String,
    val hairColor: String,
    val eyes: String = "",
    val mouth: String = "",
    val outfit: String,
    val outfitColor: String,
    val accessory: String,
    val background: String,
    val nose: String = "",
    val hairColorHex: String? = null,
    val body: String = "",
    val eyeColor: String = "",
    val expression: String = "",
) {
    private fun expressionId(): String =
        if (version < 4) PopKitAvatarExpression.fromLegacy(eyes, mouth)?.id.orEmpty()
        else expression

    private fun ids() =
        listOf(
            if (version < 3) "" else face,
            skin,
            hair,
            hairColor,
            "",
            "",
            outfit,
            outfitColor,
            accessory,
            background,
            "",
            hairColorHex.orEmpty(),
            if (version < 3 && body.isEmpty()) "regular" else body,
            eyeColor.ifEmpty { "ink" },
            expressionId(),
        )

    fun toConfig() = PopKitAvatarConfig.fromIds(ids())

    val supported: Boolean
        get() =
            version in 1..4 &&
                (version == 4 || accessory != "sunglasses") &&
                (version >= 3 ||
                    (face in setOf("round", "oval", "angular", "square", "heart", "wide") &&
                        body.isEmpty())) &&
                (version == 4 && eyes.isEmpty() && mouth.isEmpty() && nose.isEmpty() ||
                    version < 4 &&
                        expression.isEmpty() &&
                        expressionId().isNotEmpty() &&
                        (nose in setOf("button", "round", "wide", "pointed", "bridge", "small") ||
                            version == 1 && nose.isEmpty())) &&
                toConfig().toIds() == ids()

    companion object {
        fun fromConfig(config: PopKitAvatarConfig) =
            with(config) {
                AvatarDTO(
                    version = 4,
                    expression = expression.id,
                    body = body.id,
                    eyeColor = eyeColor.id,
                    skin = skin.id,
                    hair = hair.id,
                    hairColor = hairColor.id,
                    outfit = outfit.id,
                    outfitColor = outfitColor.id,
                    accessory = accessory.id,
                    background = background.id,
                    hairColorHex = hairColorHex,
                )
            }
    }
}

@Serializable data class SaveAvatarRequest(val avatar: AvatarDTO, val version: Long)

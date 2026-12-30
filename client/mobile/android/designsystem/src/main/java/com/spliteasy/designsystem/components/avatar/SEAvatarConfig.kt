package com.spliteasy.designsystem.components.avatar

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.saveable.listSaver
import com.spliteasy.designsystem.R

/** Stable IDs form the persistence contract. Resource IDs never leave the renderer. */
interface SEAvatarChoice {
    val id: String
    @get:StringRes val label: Int
}

enum class SEAvatarBody(override val id: String, @get:StringRes override val label: Int) :
    SEAvatarChoice {
    Slim("slim", R.string.se_avatar_body_slim),
    Regular("regular", R.string.se_avatar_body_regular),
    Broad("broad", R.string.se_avatar_body_broad),
}

enum class SEAvatarSkin(override val id: String, @get:StringRes override val label: Int) :
    SEAvatarChoice {
    Porcelain("porcelain", R.string.se_avatar_skin_porcelain),
    Peach("peach", R.string.se_avatar_skin_peach),
    Golden("golden", R.string.se_avatar_skin_golden),
    Tan("tan", R.string.se_avatar_skin_tan),
    Brown("brown", R.string.se_avatar_skin_brown),
    Deep("deep", R.string.se_avatar_skin_deep),
}

enum class SEAvatarHair(override val id: String, @get:StringRes override val label: Int) :
    SEAvatarChoice {
    None("none", R.string.se_avatar_hair_none),
    Crop("crop", R.string.se_avatar_hair_crop),
    Sweep("sweep", R.string.se_avatar_hair_sweep),
    Curls("curls", R.string.se_avatar_hair_curls),
    Long("long", R.string.se_avatar_hair_long),
    Bun("bun", R.string.se_avatar_hair_bun),
    Pixie("pixie", R.string.se_avatar_hair_pixie),
    Bob("bob", R.string.se_avatar_hair_bob),
    Braids("braids", R.string.se_avatar_hair_braids),
    Ponytail("ponytail", R.string.se_avatar_hair_ponytail),
    Afro("afro", R.string.se_avatar_hair_afro),
    Locs("locs", R.string.se_avatar_hair_locs),
    Mohawk("mohawk", R.string.se_avatar_hair_mohawk),
    Wavy("wavy", R.string.se_avatar_hair_wavy),
}

enum class SEAvatarHairColor(override val id: String, @get:StringRes override val label: Int) :
    SEAvatarChoice {
    Ink("ink", R.string.se_avatar_haircolor_ink),
    Brown("brown", R.string.se_avatar_haircolor_brown),
    Chestnut("chestnut", R.string.se_avatar_haircolor_chestnut),
    Gold("gold", R.string.se_avatar_haircolor_gold),
    Silver("silver", R.string.se_avatar_haircolor_silver),
    Coral("coral", R.string.se_avatar_haircolor_coral),
}

enum class SEAvatarOutfit(override val id: String, @get:StringRes override val label: Int) :
    SEAvatarChoice {
    Crew("crew", R.string.se_avatar_outfit_crew),
    Hoodie("hoodie", R.string.se_avatar_outfit_hoodie),
    Collar("collar", R.string.se_avatar_outfit_collar),
    Kurta("kurta", R.string.se_avatar_outfit_kurta),
    Sari("sari", R.string.se_avatar_outfit_sari),
    Sherwani("sherwani", R.string.se_avatar_outfit_sherwani),
    Kimono("kimono", R.string.se_avatar_outfit_kimono),
    Hanbok("hanbok", R.string.se_avatar_outfit_hanbok),
    Agbada("agbada", R.string.se_avatar_outfit_agbada),
    Blazer("blazer", R.string.se_avatar_outfit_blazer),
    DenimJacket("denim_jacket", R.string.se_avatar_outfit_denim_jacket),
    Athleisure("athleisure", R.string.se_avatar_outfit_athleisure);

    companion object {
        // Retain legacy IDs for saved profiles, but retire them from new selections.
        val selectableEntries = entries.filterNot { it == Sari || it == Sherwani }
    }
}

enum class SEAvatarOutfitColor(override val id: String, @get:StringRes override val label: Int) :
    SEAvatarChoice {
    Blue("blue", R.string.se_avatar_outfitcolor_blue),
    Green("green", R.string.se_avatar_outfitcolor_green),
    Pink("pink", R.string.se_avatar_outfitcolor_pink),
    Yellow("yellow", R.string.se_avatar_outfitcolor_yellow),
    Violet("violet", R.string.se_avatar_outfitcolor_violet),
    Slate("slate", R.string.se_avatar_outfitcolor_slate),
}

enum class SEAvatarAccessory(override val id: String, @get:StringRes override val label: Int) :
    SEAvatarChoice {
    None("none", R.string.se_avatar_accessory_none),
    RoundGlasses("round_glasses", R.string.se_avatar_accessory_round_glasses),
    SquareGlasses("square_glasses", R.string.se_avatar_accessory_square_glasses),
    Hoops("hoops", R.string.se_avatar_accessory_hoops),
    Sunglasses("sunglasses", R.string.se_avatar_accessory_sunglasses),
}

enum class SEAvatarBackground(override val id: String, @get:StringRes override val label: Int) :
    SEAvatarChoice {
    Sky("sky", R.string.se_avatar_background_sky),
    Mint("mint", R.string.se_avatar_background_mint),
    Rose("rose", R.string.se_avatar_background_rose),
    Sand("sand", R.string.se_avatar_background_sand),
    Lilac("lilac", R.string.se_avatar_background_lilac),
    Cloud("cloud", R.string.se_avatar_background_cloud),
}

enum class SEAvatarEyeColor(override val id: String, @get:StringRes override val label: Int) :
    SEAvatarChoice {
    Ink("ink", R.string.se_avatar_eye_color_ink),
    Brown("brown", R.string.se_avatar_eye_color_brown),
    Amber("amber", R.string.se_avatar_eye_color_amber),
    Green("green", R.string.se_avatar_eye_color_green),
    Teal("teal", R.string.se_avatar_eye_color_teal),
    Blue("blue", R.string.se_avatar_eye_color_blue),
}

enum class SEAvatarExpression(override val id: String, @get:StringRes override val label: Int) :
    SEAvatarChoice {
    Neutral("neutral", R.string.se_avatar_expression_neutral),
    SoftSmile("soft_smile", R.string.se_avatar_expression_soft_smile),
    Unimpressed("unimpressed", R.string.se_avatar_expression_unimpressed),
    SideEye("side_eye", R.string.se_avatar_expression_side_eye),
    Curious("curious", R.string.se_avatar_expression_curious),
    Surprised("surprised", R.string.se_avatar_expression_surprised),
    Wink("wink", R.string.se_avatar_expression_wink),
    Laugh("laugh", R.string.se_avatar_expression_laugh),
    Worried("worried", R.string.se_avatar_expression_worried),
    Starstruck("starstruck", R.string.se_avatar_expression_starstruck),
    HappyTears("happy_tears", R.string.se_avatar_expression_happy_tears),
    HeartEyes("heart_eyes", R.string.se_avatar_expression_heart_eyes);

    companion object {
        /** Old per-feature configurations are mapped once to the closest complete expression. */
        fun fromLegacy(eyes: String?, mouth: String?): SEAvatarExpression? {
            if (mouth !in setOf("smile", "grin", "soft", "neutral", "pout", "laugh", "ooh"))
                return null
            return when (eyes) {
                "almond",
                "sleepy" -> Unimpressed
                "happy" -> Laugh
                "wide",
                "surprised" -> Surprised
                "wink" -> Wink
                "focused" -> Worried
                "sparkle" -> Starstruck
                "curious" -> Curious
                "side_glance" -> SideEye
                "gentle" -> SoftSmile
                "bright",
                "round" ->
                    when (mouth) {
                        "neutral" -> Neutral
                        "pout" -> Worried
                        "laugh" -> Laugh
                        "ooh" -> Surprised
                        else -> SoftSmile
                    }
                else -> null
            }
        }
    }
}

@Immutable
data class SEAvatarConfig(
    val skin: SEAvatarSkin = SEAvatarSkin.Peach,
    val hair: SEAvatarHair = SEAvatarHair.Sweep,
    val hairColor: SEAvatarHairColor = SEAvatarHairColor.Brown,
    val outfit: SEAvatarOutfit = SEAvatarOutfit.Crew,
    val outfitColor: SEAvatarOutfitColor = SEAvatarOutfitColor.Blue,
    val accessory: SEAvatarAccessory = SEAvatarAccessory.None,
    val background: SEAvatarBackground = SEAvatarBackground.Sky,
    val hairColorHex: String? = null,
    val body: SEAvatarBody = SEAvatarBody.Regular,
    val eyeColor: SEAvatarEyeColor = SEAvatarEyeColor.Ink,
    val expression: SEAvatarExpression = SEAvatarExpression.SoftSmile,
) {
    init {
        require(hairColorHex == null || isHairColorHex(hairColorHex))
    }

    fun toIds(): List<String> =
        listOf(
            "",
            skin.id,
            hair.id,
            hairColor.id,
            "",
            "",
            outfit.id,
            outfitColor.id,
            accessory.id,
            background.id,
            "",
            hairColorHex.orEmpty(),
            body.id,
            eyeColor.id,
            expression.id,
        )

    companion object {
        fun isHairColorHex(value: String): Boolean = value.matches(Regex("#[0-9a-fA-F]{6}"))

        val Saver =
            listSaver<SEAvatarConfig, String>(save = { it.toIds() }, restore = { fromIds(it) })

        /** Unknown IDs fall back per field, so old clients can still display newer profiles. */
        fun fromIds(ids: List<String>): SEAvatarConfig =
            SEAvatarConfig(
                skin =
                    SEAvatarSkin.entries.firstOrNull { it.id == ids.getOrNull(1) }
                        ?: SEAvatarSkin.Peach,
                hair =
                    SEAvatarHair.entries.firstOrNull { it.id == ids.getOrNull(2) }
                        ?: SEAvatarHair.Sweep,
                hairColor =
                    SEAvatarHairColor.entries.firstOrNull { it.id == ids.getOrNull(3) }
                        ?: SEAvatarHairColor.Brown,
                outfit =
                    SEAvatarOutfit.entries.firstOrNull { it.id == ids.getOrNull(6) }
                        ?: SEAvatarOutfit.Crew,
                outfitColor =
                    SEAvatarOutfitColor.entries.firstOrNull { it.id == ids.getOrNull(7) }
                        ?: SEAvatarOutfitColor.Blue,
                accessory =
                    SEAvatarAccessory.entries.firstOrNull { it.id == ids.getOrNull(8) }
                        ?: SEAvatarAccessory.None,
                background =
                    SEAvatarBackground.entries.firstOrNull { it.id == ids.getOrNull(9) }
                        ?: SEAvatarBackground.Sky,
                hairColorHex = ids.getOrNull(11)?.takeIf { isHairColorHex(it) },
                body =
                    SEAvatarBody.entries.firstOrNull { it.id == ids.getOrNull(12) }
                        ?: SEAvatarBody.Regular,
                eyeColor =
                    SEAvatarEyeColor.entries.firstOrNull { it.id == ids.getOrNull(13) }
                        ?: SEAvatarEyeColor.Ink,
                expression =
                    SEAvatarExpression.entries.firstOrNull { it.id == ids.getOrNull(14) }
                        ?: SEAvatarExpression.fromLegacy(ids.getOrNull(4), ids.getOrNull(5))
                        ?: SEAvatarExpression.SoftSmile,
            )
    }
}

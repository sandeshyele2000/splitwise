package com.spliteasy.designsystem.components

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.saveable.listSaver
import com.spliteasy.designsystem.R

/** Stable IDs form the persistence contract. Resource IDs never leave the renderer. */
interface SEAvatarChoice { val id: String; @get:StringRes val label: Int }

enum class SEAvatarFace(override val id: String, @get:StringRes override val label: Int) : SEAvatarChoice {
    Round("round", R.string.se_avatar_face_round),
    Oval("oval", R.string.se_avatar_face_oval),
    Angular("angular", R.string.se_avatar_face_angular),
    Square("square", R.string.se_avatar_face_square),
    Heart("heart", R.string.se_avatar_face_heart),
    Wide("wide", R.string.se_avatar_face_wide),
}

enum class SEAvatarSkin(override val id: String, @get:StringRes override val label: Int) : SEAvatarChoice {
    Porcelain("porcelain", R.string.se_avatar_skin_porcelain),
    Peach("peach", R.string.se_avatar_skin_peach),
    Golden("golden", R.string.se_avatar_skin_golden),
    Tan("tan", R.string.se_avatar_skin_tan),
    Brown("brown", R.string.se_avatar_skin_brown),
    Deep("deep", R.string.se_avatar_skin_deep),
}

enum class SEAvatarHair(override val id: String, @get:StringRes override val label: Int) : SEAvatarChoice {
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

enum class SEAvatarHairColor(override val id: String, @get:StringRes override val label: Int) : SEAvatarChoice {
    Ink("ink", R.string.se_avatar_haircolor_ink),
    Brown("brown", R.string.se_avatar_haircolor_brown),
    Chestnut("chestnut", R.string.se_avatar_haircolor_chestnut),
    Gold("gold", R.string.se_avatar_haircolor_gold),
    Silver("silver", R.string.se_avatar_haircolor_silver),
    Coral("coral", R.string.se_avatar_haircolor_coral),
}

enum class SEAvatarEyes(override val id: String, @get:StringRes override val label: Int) : SEAvatarChoice {
    Bright("bright", R.string.se_avatar_eyes_bright),
    Almond("almond", R.string.se_avatar_eyes_almond),
    Happy("happy", R.string.se_avatar_eyes_happy),
    Wide("wide", R.string.se_avatar_eyes_wide),
    Wink("wink", R.string.se_avatar_eyes_wink),
    Sleepy("sleepy", R.string.se_avatar_eyes_sleepy),
    Focused("focused", R.string.se_avatar_eyes_focused),
    Sparkle("sparkle", R.string.se_avatar_eyes_sparkle),
}

enum class SEAvatarMouth(override val id: String, @get:StringRes override val label: Int) : SEAvatarChoice {
    Smile("smile", R.string.se_avatar_mouth_smile),
    Grin("grin", R.string.se_avatar_mouth_grin),
    Soft("soft", R.string.se_avatar_mouth_soft),
}

enum class SEAvatarOutfit(override val id: String, @get:StringRes override val label: Int) : SEAvatarChoice {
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
    Athleisure("athleisure", R.string.se_avatar_outfit_athleisure),
}

enum class SEAvatarOutfitColor(override val id: String, @get:StringRes override val label: Int) : SEAvatarChoice {
    Blue("blue", R.string.se_avatar_outfitcolor_blue),
    Green("green", R.string.se_avatar_outfitcolor_green),
    Pink("pink", R.string.se_avatar_outfitcolor_pink),
    Yellow("yellow", R.string.se_avatar_outfitcolor_yellow),
    Violet("violet", R.string.se_avatar_outfitcolor_violet),
    Slate("slate", R.string.se_avatar_outfitcolor_slate),
}

enum class SEAvatarAccessory(override val id: String, @get:StringRes override val label: Int) : SEAvatarChoice {
    None("none", R.string.se_avatar_accessory_none),
    RoundGlasses("round_glasses", R.string.se_avatar_accessory_round_glasses),
    SquareGlasses("square_glasses", R.string.se_avatar_accessory_square_glasses),
    Hoops("hoops", R.string.se_avatar_accessory_hoops),
}

enum class SEAvatarBackground(override val id: String, @get:StringRes override val label: Int) : SEAvatarChoice {
    Sky("sky", R.string.se_avatar_background_sky),
    Mint("mint", R.string.se_avatar_background_mint),
    Rose("rose", R.string.se_avatar_background_rose),
    Sand("sand", R.string.se_avatar_background_sand),
    Lilac("lilac", R.string.se_avatar_background_lilac),
    Cloud("cloud", R.string.se_avatar_background_cloud),
}

enum class SEAvatarNose(override val id: String, @get:StringRes override val label: Int) : SEAvatarChoice {
    Button("button", R.string.se_avatar_nose_button),
    Round("round", R.string.se_avatar_nose_round),
    Wide("wide", R.string.se_avatar_nose_wide),
    Pointed("pointed", R.string.se_avatar_nose_pointed),
    Bridge("bridge", R.string.se_avatar_nose_bridge),
    Small("small", R.string.se_avatar_nose_small),
}

@Immutable
data class SEAvatarConfig(
    val face: SEAvatarFace = SEAvatarFace.Round,
    val skin: SEAvatarSkin = SEAvatarSkin.Golden,
    val hair: SEAvatarHair = SEAvatarHair.Sweep,
    val hairColor: SEAvatarHairColor = SEAvatarHairColor.Ink,
    val eyes: SEAvatarEyes = SEAvatarEyes.Bright,
    val mouth: SEAvatarMouth = SEAvatarMouth.Grin,
    val outfit: SEAvatarOutfit = SEAvatarOutfit.Hoodie,
    val outfitColor: SEAvatarOutfitColor = SEAvatarOutfitColor.Blue,
    val accessory: SEAvatarAccessory = SEAvatarAccessory.None,
    val background: SEAvatarBackground = SEAvatarBackground.Sky,
    val nose: SEAvatarNose = SEAvatarNose.Button,
    val hairColorHex: String? = null,
) {
    init { require(hairColorHex == null || isHairColorHex(hairColorHex)) }

    fun toIds(): List<String> = listOf(face.id, skin.id, hair.id, hairColor.id, eyes.id, mouth.id, outfit.id, outfitColor.id, accessory.id, background.id, nose.id, hairColorHex.orEmpty())

    companion object {
        fun isHairColorHex(value: String): Boolean = value.matches(Regex("#[0-9a-fA-F]{6}"))

        val Saver = listSaver<SEAvatarConfig, String>(save = { it.toIds() }, restore = { fromIds(it) })

        /** Unknown IDs fall back per field, so old clients can still display newer profiles. */
        fun fromIds(ids: List<String>): SEAvatarConfig = SEAvatarConfig(
            face = SEAvatarFace.entries.firstOrNull { it.id == ids.getOrNull(0) } ?: SEAvatarFace.Round,
            skin = SEAvatarSkin.entries.firstOrNull { it.id == ids.getOrNull(1) } ?: SEAvatarSkin.Golden,
            hair = SEAvatarHair.entries.firstOrNull { it.id == ids.getOrNull(2) } ?: SEAvatarHair.Sweep,
            hairColor = SEAvatarHairColor.entries.firstOrNull { it.id == ids.getOrNull(3) } ?: SEAvatarHairColor.Ink,
            eyes = SEAvatarEyes.entries.firstOrNull { it.id == ids.getOrNull(4) } ?: SEAvatarEyes.Bright,
            mouth = SEAvatarMouth.entries.firstOrNull { it.id == ids.getOrNull(5) } ?: SEAvatarMouth.Grin,
            outfit = SEAvatarOutfit.entries.firstOrNull { it.id == ids.getOrNull(6) } ?: SEAvatarOutfit.Hoodie,
            outfitColor = SEAvatarOutfitColor.entries.firstOrNull { it.id == ids.getOrNull(7) } ?: SEAvatarOutfitColor.Blue,
            accessory = SEAvatarAccessory.entries.firstOrNull { it.id == ids.getOrNull(8) } ?: SEAvatarAccessory.None,
            background = SEAvatarBackground.entries.firstOrNull { it.id == ids.getOrNull(9) } ?: SEAvatarBackground.Sky,
            nose = SEAvatarNose.entries.firstOrNull { it.id == ids.getOrNull(10) } ?: SEAvatarNose.Button,
            hairColorHex = ids.getOrNull(11)?.takeIf { isHairColorHex(it) },
        )
    }
}

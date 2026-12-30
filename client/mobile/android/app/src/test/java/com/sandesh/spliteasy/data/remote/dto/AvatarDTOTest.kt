package com.sandesh.spliteasy.data.remote.dto

import com.spliteasy.designsystem.components.avatar.SEAvatarAccessory
import com.spliteasy.designsystem.components.avatar.SEAvatarBody
import com.spliteasy.designsystem.components.avatar.SEAvatarConfig
import com.spliteasy.designsystem.components.avatar.SEAvatarExpression
import com.spliteasy.designsystem.components.avatar.SEAvatarEyeColor
import com.spliteasy.designsystem.components.avatar.SEAvatarHair
import com.spliteasy.designsystem.components.avatar.SEAvatarOutfit
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class AvatarDTOTest {
    @Test
    fun savedConfigurationRoundTripsAndUsesStableIds() {
        for (hair in SEAvatarHair.entries) {
            val config = SEAvatarConfig(hair = hair)
            val dto = AvatarDTO.fromConfig(config)
            assertEquals(hair.id, dto.hair)
            assertEquals(
                config,
                Json.decodeFromString<AvatarDTO>(Json.encodeToString(dto)).toConfig(),
            )
            assertTrue(dto.supported)
        }
    }

    @Test
    fun olderSessionsStillDecodeAndFutureChoicesAreDisplayOnly() {
        val user =
            Json.decodeFromString<UserDTO>(
                ("""{"id":1,"name":"Example","email":"example@example.test",""" +
                    """"createdAt":"2026-01-01T00:00:00Z"}""")
            )
        assertNull(user.avatar)
        assertEquals(0L, user.avatarVersion)
        val future = AvatarDTO.fromConfig(SEAvatarConfig()).copy(hair = "future_style")
        assertFalse(future.supported)
        assertEquals(SEAvatarConfig().hair, future.toConfig().hair)
        assertFalse(future.copy(version = 2).supported)
    }

    @Test
    fun expandedChoicesAndCustomColorsRoundTrip() {
        val base = SEAvatarConfig(hairColorHex = "#7B3FC4", expression = SEAvatarExpression.Wink)
        val configs =
            SEAvatarBody.entries.map { base.copy(body = it) } +
                SEAvatarExpression.entries.map { base.copy(expression = it) } +
                SEAvatarOutfit.entries.map { base.copy(outfit = it) } +
                SEAvatarEyeColor.entries.map { base.copy(eyeColor = it) } +
                SEAvatarAccessory.entries.map { base.copy(accessory = it) }
        configs.forEach { config ->
            val dto = AvatarDTO.fromConfig(config)
            assertEquals(4, dto.version)
            assertTrue(dto.supported)
            assertEquals(
                config,
                Json.decodeFromString<AvatarDTO>(Json.encodeToString(dto)).toConfig(),
            )
        }
        assertFalse(AvatarDTO.fromConfig(base).copy(hairColorHex = "#xyz").supported)
        assertFalse(AvatarDTO.fromConfig(base).copy(nose = "unknown").supported)
        assertFalse(AvatarDTO.fromConfig(base).copy(eyeColor = "unknown").supported)
        assertFalse(AvatarDTO.fromConfig(base).copy(version = 5).supported)
    }

    @Test
    fun legacyAvatarDefaultsNoseAndKeepsPaletteColor() {
        val legacy =
            Json.decodeFromString<AvatarDTO>(
                ("""{"version":1,"face":"round","skin":"tan","hair":"crop",""" +
                    """"hairColor":"coral","eyes":"bright","mouth":"smile",""" +
                    """"outfit":"crew","outfitColor":"blue","accessory":"none",""" +
                    """"background":"sky"}""")
            )
        assertTrue(legacy.supported)
        assertEquals(SEAvatarExpression.SoftSmile, legacy.toConfig().expression)
        assertNull(legacy.toConfig().hairColorHex)
        assertEquals("coral", legacy.toConfig().hairColor.id)
        val default = SEAvatarConfig()
        assertEquals(default, SEAvatarConfig.fromIds(default.toIds().take(10)))
    }

    @Test
    fun legacyFacialChoicesMapWithoutLosingOtherSelections() {
        val legacy =
            AvatarDTO(
                version = 3,
                body = "broad",
                skin = "deep",
                hair = "braids",
                hairColor = "brown",
                hairColorHex = "#7B3FC4",
                eyes = "sparkle",
                mouth = "laugh",
                nose = "wide",
                eyeColor = "teal",
                outfit = "sari",
                outfitColor = "violet",
                accessory = "hoops",
                background = "sand",
            )
        assertTrue(legacy.supported)
        val config = legacy.toConfig()
        assertEquals(SEAvatarExpression.Starstruck, config.expression)
        assertEquals(SEAvatarBody.Broad, config.body)
        assertEquals("#7B3FC4", config.hairColorHex)
        assertEquals(SEAvatarOutfit.Sari, config.outfit)
        val modern = AvatarDTO.fromConfig(config)
        assertEquals(4, modern.version)
        assertEquals("starstruck", modern.expression)
        assertFalse(legacy.copy(accessory = "sunglasses").supported)
        assertTrue(modern.eyes.isEmpty() && modern.mouth.isEmpty() && modern.nose.isEmpty())
        assertTrue(modern.supported)
        assertFalse(modern.copy(expression = "future").supported)
        assertFalse(modern.copy(eyes = "round").supported)
        assertEquals(config, SEAvatarConfig.fromIds(config.toIds()))
        val oldDraft =
            listOf(
                "round",
                "deep",
                "braids",
                "brown",
                "wink",
                "grin",
                "sari",
                "violet",
                "hoops",
                "sand",
                "wide",
                "#7B3FC4",
                "broad",
                "teal",
            )
        assertEquals(
            config.copy(expression = SEAvatarExpression.Wink),
            SEAvatarConfig.fromIds(oldDraft),
        )
    }
}

package com.sandesh.spliteasy.data.remote.dto

import com.spliteasy.designsystem.components.SEAvatarConfig
import com.spliteasy.designsystem.components.SEAvatarNose
import com.spliteasy.designsystem.components.SEAvatarEyes
import com.spliteasy.designsystem.components.SEAvatarOutfit
import com.spliteasy.designsystem.components.SEAvatarFace
import com.spliteasy.designsystem.components.SEAvatarHair
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class AvatarDTOTest {
    @Test fun savedConfigurationRoundTripsAndUsesStableIds() {
        for (hair in SEAvatarHair.entries) {
            val config = SEAvatarConfig(hair = hair)
            val dto = AvatarDTO.fromConfig(config)
            assertEquals(hair.id, dto.hair)
            assertEquals(config, Json.decodeFromString<AvatarDTO>(Json.encodeToString(dto)).toConfig())
            assertTrue(dto.supported)
        }
    }

    @Test fun olderSessionsStillDecodeAndFutureChoicesAreDisplayOnly() {
        val user = Json.decodeFromString<UserDTO>("""{"id":1,"name":"Example","email":"example@example.test","createdAt":"2026-01-01T00:00:00Z"}""")
        assertNull(user.avatar)
        assertEquals(0L, user.avatarVersion)
        val future = AvatarDTO.fromConfig(SEAvatarConfig()).copy(hair = "future_style")
        assertFalse(future.supported)
        assertEquals(SEAvatarConfig().hair, future.toConfig().hair)
        assertFalse(future.copy(version = 2).supported)
    }
    @Test fun expandedChoicesAndCustomColorsRoundTrip() {
        val base = SEAvatarConfig(hairColorHex = "#7B3FC4", nose = SEAvatarNose.Wide)
        val configs = SEAvatarFace.entries.map { base.copy(face = it) } +
            SEAvatarEyes.entries.map { base.copy(eyes = it) } +
            SEAvatarNose.entries.map { base.copy(nose = it) } +
            SEAvatarOutfit.entries.map { base.copy(outfit = it) }
        configs.forEach { config ->
            val dto = AvatarDTO.fromConfig(config)
            assertEquals(2, dto.version)
            assertTrue(dto.supported)
            assertEquals(config, Json.decodeFromString<AvatarDTO>(Json.encodeToString(dto)).toConfig())
        }
        assertFalse(AvatarDTO.fromConfig(base).copy(hairColorHex = "#xyz").supported)
        assertFalse(AvatarDTO.fromConfig(base).copy(nose = "unknown").supported)
        assertFalse(AvatarDTO.fromConfig(base).copy(version = 3).supported)
    }

    @Test fun legacyAvatarDefaultsNoseAndKeepsPaletteColor() {
        val legacy = Json.decodeFromString<AvatarDTO>("""{"version":1,"face":"round","skin":"tan","hair":"crop","hairColor":"coral","eyes":"bright","mouth":"smile","outfit":"crew","outfitColor":"blue","accessory":"none","background":"sky"}""")
        assertTrue(legacy.supported)
        assertEquals(SEAvatarNose.Button, legacy.toConfig().nose)
        assertNull(legacy.toConfig().hairColorHex)
        assertEquals("coral", legacy.toConfig().hairColor.id)
        val default = SEAvatarConfig()
        assertEquals(default, SEAvatarConfig.fromIds(default.toIds().take(10)))
    }

}

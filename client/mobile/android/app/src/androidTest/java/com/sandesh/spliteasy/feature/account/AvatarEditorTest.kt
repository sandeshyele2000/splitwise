package com.sandesh.spliteasy.feature.account

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.sandesh.spliteasy.data.remote.dto.AvatarDTO
import com.sandesh.spliteasy.data.remote.dto.UserDTO
import com.spliteasy.designsystem.components.avatar.SEAvatarBody
import com.spliteasy.designsystem.components.avatar.SEAvatarConfig
import com.spliteasy.designsystem.components.avatar.SEAvatarExpression
import com.spliteasy.designsystem.components.avatar.SEAvatarEyeColor
import com.spliteasy.designsystem.components.avatar.SEAvatarOutfit
import com.spliteasy.designsystem.components.avatar.SEAvatarSkin
import com.spliteasy.designsystem.theme.SETheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class AvatarEditorTest {
    @get:Rule val compose = createComposeRule()
    private val user =
        UserDTO(1, "Example", "example@example.test", "2026-01-01T00:00:00Z", avatarVersion = 4)

    @Test
    fun closeDiscardsAndDoneUsesDraftAndInitialRevision() {
        var saved: SEAvatarConfig? = null
        var revision: Long? = null
        var backs = 0
        compose.setContent {
            SETheme(darkTheme = false) {
                AvatarEditorScreen(
                    user.copy(
                        avatar =
                            AvatarDTO.fromConfig(
                                SEAvatarConfig(
                                    body = SEAvatarBody.Broad,
                                    expression = SEAvatarExpression.Curious,
                                    eyeColor = SEAvatarEyeColor.Blue,
                                    hairColorHex = "#2A4C77",
                                    outfit = SEAvatarOutfit.Hanbok,
                                )
                            )
                    ),
                    AvatarEditorState(),
                    { config, version ->
                        saved = config
                        revision = version
                    },
                    { backs++ },
                )
            }
        }
        saveAvatarScreenshot(compose, "avatar-editor-reference.png")
        compose.onNodeWithContentDescription("Expression").performClick()
        compose.onNodeWithContentDescription("Blue").assertIsSelected()
        saveAvatarScreenshot(compose, "avatar-eyes-reference.png")
        compose.onNodeWithContentDescription("Body").performClick()
        compose.onNodeWithText("SAVE AVATAR").assertDoesNotExist()
        compose.onNodeWithText("Cancel").assertDoesNotExist()
        compose.onNodeWithContentDescription("Tan").performClick()
        compose.onNodeWithContentDescription("Close avatar editor").performClick()
        compose.runOnIdle {
            assertNull(saved)
            assertEquals(1, backs)
        }
        compose.onNodeWithText("DONE").performClick()
        compose.runOnIdle {
            assertEquals(SEAvatarSkin.Tan, saved?.skin)
            assertEquals(4L, revision)
            assertEquals(1, backs)
            assertEquals(SEAvatarExpression.Curious, saved?.expression)
            assertEquals(SEAvatarBody.Broad, saved?.body)
            assertEquals(SEAvatarEyeColor.Blue, saved?.eyeColor)
            assertEquals("#2A4C77", saved?.hairColorHex)
            assertEquals(SEAvatarOutfit.Hanbok, saved?.outfit)
        }
    }

    @Test
    fun failurePreservesDraftAndDoneWaitsForConfirmedSuccess() {
        var state by mutableStateOf(AvatarEditorState())
        var backs = 0
        compose.setContent {
            SETheme {
                AvatarEditorScreen(
                    user,
                    state,
                    { _, _ -> state = AvatarEditorState(saving = true) },
                    { backs++ },
                )
            }
        }
        compose.onNodeWithContentDescription("Tan").performClick()
        compose.onNodeWithText("DONE").performClick()
        compose.onNodeWithContentDescription("Close avatar editor").assertIsNotEnabled()
        compose.runOnIdle {
            assertEquals(0, backs)
            state = AvatarEditorState(failed = true)
        }
        compose.onNodeWithContentDescription("Tan").assertExists()
        compose.onNodeWithText("DONE").performClick()
        compose.runOnIdle { state = AvatarEditorState(saved = true) }
        compose.waitUntil { backs == 1 }
    }
}

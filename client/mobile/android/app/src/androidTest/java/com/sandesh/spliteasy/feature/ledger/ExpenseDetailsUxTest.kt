package com.sandesh.spliteasy.feature.ledger

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.unit.Density
import androidx.test.platform.app.InstrumentationRegistry
import com.sandesh.spliteasy.data.remote.dto.*
import com.sandesh.spliteasy.data.repository.LedgerMember
import com.sandesh.spliteasy.ui.theme.SplitEasyTheme
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ExpenseDetailsUxTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun longSplitScrollsWithActionsAccessibleAtLargeText() {
        show(viewer = 1, fontScale = 2f)
        compose.onNodeWithText("Expense details").assertIsDisplayed()
        compose.onNodeWithText("Edit expense", ignoreCase = true).assertIsDisplayed()
        compose.onNodeWithText("Delete expense", ignoreCase = true).assertIsDisplayed()
        compose
            .onNode(
                hasScrollToNodeAction() and
                    SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)
            )
            .performScrollToNode(hasText("Member 18"))
        compose.onNodeWithText("Member 18").assertIsDisplayed()
        compose.onNodeWithText("Edit expense", ignoreCase = true).assertIsDisplayed().performClick()
        compose.runOnIdle { assertTrue(edited) }
    }

    @Test
    fun ordinaryMemberCanReadSplitWithoutManagementActions() {
        show(viewer = 2)
        compose.onNodeWithText("Paid by").assertIsDisplayed()
        compose.onNodeWithText("Edit expense", ignoreCase = true).assertDoesNotExist()
        compose.onNodeWithText("Delete expense", ignoreCase = true).assertDoesNotExist()
        compose
            .onNode(
                hasScrollToNodeAction() and
                    SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)
            )
            .performScrollToNode(hasText("Member 18"))
        compose.onNodeWithText("Member 18").assertIsDisplayed()
    }

    @Test
    fun notesAndPhotoActionsAreVisible() {
        show(viewer = 2, media = true)
        compose
            .onNode(
                hasScrollToNodeAction() and
                    SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)
            )
            .performScrollToNode(hasText("Dinner receipt notes"))
        compose.onNodeWithText("Dinner receipt notes").assertIsDisplayed()
        compose
            .onNode(
                hasScrollToNodeAction() and
                    SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)
            )
            .performScrollToNode(hasText("View photo 1", ignoreCase = true))
        compose.onNodeWithText("View photo 1", ignoreCase = true).assertIsDisplayed()
        compose.waitUntil(5000) {
            compose
                .onAllNodesWithContentDescription("Expense photo")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        compose.onNodeWithContentDescription("Expense photo").assertIsDisplayed()
    }

    private var edited = false

    private fun show(viewer: Long, fontScale: Float = 1f, media: Boolean = false) {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                SplitEasyTheme {
                    Box {
                        ExpenseDetailsSheet(
                            expense =
                                ExpenseDTO(
                                    1,
                                    "Shared weekend groceries",
                                    18000,
                                    1,
                                    1,
                                    "equal",
                                    "2026-12-28",
                                    1,
                                    (1L..18L).map { ExpenseShareDTO(it, 1000) },
                                    "groceries",
                                    notes = if (media) "Dinner receipt notes" else "",
                                    photos = if (media) listOf("photo-test") else emptyList(),
                                ),
                            group = GroupDTO(2, 1, "Weekend", "USD", "2026-12-01T00:00:00Z"),
                            members = (1L..18L).map { LedgerMember(it, "Member $it") },
                            viewer = viewer,
                            onDismiss = {},
                            onEdit = { edited = true },
                            onPhoto = {},
                            loadPhoto = { fixturePhoto() },
                            onDelete = {},
                        )
                    }
                }
            }
        }
    }
}

internal fun saveGroupScreenshot(name: String) {
    val instrumentation = InstrumentationRegistry.getInstrumentation()
    val directory =
        InstrumentationRegistry.getArguments().getString("additionalTestOutputDir") ?: return
    val image = instrumentation.uiAutomation.takeScreenshot()
    val file = File(directory, name)
    file.parentFile?.mkdirs()
    file.outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
    image.recycle()
}

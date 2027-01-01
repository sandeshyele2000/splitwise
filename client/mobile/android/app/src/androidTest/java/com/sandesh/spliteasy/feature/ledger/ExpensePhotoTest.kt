package com.sandesh.spliteasy.feature.ledger

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.net.Uri
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityOptionsCompat
import com.sandesh.spliteasy.data.remote.dto.ExpenseDTO
import com.sandesh.spliteasy.data.remote.dto.ExpenseShareDTO
import com.sandesh.spliteasy.data.remote.dto.GroupDTO
import com.sandesh.spliteasy.data.repository.LedgerMember
import com.sandesh.spliteasy.ui.theme.SplitEasyTheme
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.concurrent.atomic.AtomicInteger
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

internal fun fixturePhoto(): ByteArray {
    val bitmap = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888)
    bitmap.eraseColor(AndroidColor.BLUE)
    return try {
        ByteArrayOutputStream().use { output ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
            output.toByteArray()
        }
    } finally {
        bitmap.recycle()
    }
}

class ExpensePhotoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun otherCategoryDetailRestoresAndOnlyShowsForOther() {
        compose.setContent {
            SplitEasyTheme {
                ExpenseEditorScreen(
                    state =
                        ExpenseEditorState(
                            group = GroupDTO(2, 1, "Trip", "USD", "2026-01-01T00:00:00Z"),
                            members = listOf(LedgerMember(1, "Owner")),
                            original =
                                ExpenseDTO(
                                    1,
                                    "Example",
                                    100,
                                    1,
                                    1,
                                    "equal",
                                    "2026-12-01",
                                    1,
                                    listOf(ExpenseShareDTO(1, 100)),
                                    category = "OtHeR",
                                    categoryDetail = "medical care",
                                ),
                        ),
                    editing = true,
                    viewerId = 1,
                    onBack = {},
                    onGroup = {},
                    onLoadMore = {},
                    onReload = {},
                    onSave = {},
                )
            }
        }
        compose
            .onNodeWithContentDescription("Other category detail (optional)")
            .performScrollTo()
            .assertTextContains("medical care")
        compose.onNodeWithContentDescription("Category").performScrollTo().performClick()
        compose.onNodeWithText("Food").performClick()
        compose
            .onNodeWithContentDescription("Other category detail (optional)")
            .assertDoesNotExist()
        compose.onNodeWithContentDescription("Category").performScrollTo().performClick()
        compose.onNodeWithText("Other").performScrollTo().performClick()
        compose
            .onNodeWithContentDescription("Other category detail (optional)")
            .performScrollTo()
            .assertTextContains("medical care")
    }

    @Test
    fun galleryScrollsHorizontallyAndTrashRemovesTheSelectedPhoto() {
        val bytes = fixturePhoto()
        var removed: String? = null
        var opened = 0
        compose.setContent {
            SplitEasyTheme {
                ExpensePhotoGallery(
                    listOf("first", "second", "third"),
                    loadPhoto = { bytes },
                    onOpen = { opened++ },
                    onRemove = { removed = it },
                )
            }
        }
        compose.onNodeWithContentDescription("Expense photos").performScrollToIndex(2)
        compose.onNodeWithText("View photo 3").assertIsDisplayed()
        compose.onNodeWithContentDescription("Remove photo 3").performClick()
        assertEquals("third", removed)
        assertEquals(0, opened)
    }

    @Test
    fun notesCountCharactersAndEditorHasNoScrollToTopAction() {
        compose.setContent {
            SplitEasyTheme {
                ExpenseEditorScreen(
                    state =
                        ExpenseEditorState(
                            group = GroupDTO(2, 1, "Trip", "USD", "2026-01-01T00:00:00Z"),
                            members = listOf(LedgerMember(1, "Owner")),
                        ),
                    editing = false,
                    viewerId = 1,
                    onBack = {},
                    onGroup = {},
                    onLoadMore = {},
                    onReload = {},
                    onSave = {},
                )
            }
        }
        compose.onNodeWithText("0/5000 chars").assertExists()
        compose
            .onNodeWithContentDescription("Notes")
            .performScrollTo()
            .performClick()
            .performTextInput("Hello\n😀")
        compose.onNodeWithText("7/5000 chars").assertExists()
        compose.onNodeWithText("Split method").performScrollTo()
        compose.onNodeWithContentDescription("Scroll to top").assertDoesNotExist()
        compose.onNodeWithText("Review expense", ignoreCase = true).assertIsDisplayed()
    }

    @Test
    fun uploadedPhotoAppearsInTheFormAndOpensTheViewer() {
        val bytes = fixturePhoto()
        val registry =
            object : ActivityResultRegistry() {
                override fun <I, O> onLaunch(
                    requestCode: Int,
                    contract: ActivityResultContract<I, O>,
                    input: I,
                    options: ActivityOptionsCompat?,
                ) {
                    dispatchResult(requestCode, Uri.parse("content://example.test/receipt"))
                }
            }
        val owner =
            object : ActivityResultRegistryOwner {
                override val activityResultRegistry = registry
            }
        compose.setContent {
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides owner) {
                SplitEasyTheme {
                    ExpenseEditorScreen(
                        state =
                            ExpenseEditorState(
                                group = GroupDTO(2, 1, "Trip", "USD", "2026-01-01T00:00:00Z"),
                                members = listOf(LedgerMember(1, "Owner")),
                            ),
                        editing = false,
                        viewerId = 1,
                        onBack = {},
                        onGroup = {},
                        onLoadMore = {},
                        onReload = {},
                        onSave = {},
                        onPhoto = { _, uploaded -> uploaded("uploaded-photo") },
                        loadPhoto = { id ->
                            assertEquals("uploaded-photo", id)
                            bytes
                        },
                    )
                }
            }
        }
        compose.onNodeWithText("Add photo", ignoreCase = true).performScrollTo().performClick()
        compose.onNodeWithText("View photo 1").performScrollTo().assertIsDisplayed()
        compose.waitUntil(5000) {
            compose
                .onAllNodesWithContentDescription("Expense photo")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        compose.onNodeWithText("View photo 1").performClick()
        compose.onNodeWithText("Close", ignoreCase = true).assertIsDisplayed().performClick()
        val remove = compose.onNodeWithContentDescription("Remove photo 1")
        val form =
            compose.onNode(
                SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)
            )
        val target = remove.getUnclippedBoundsInRoot()
        val viewport = form.getUnclippedBoundsInRoot()
        val distance =
            with(compose.density) {
                (target.bottom - viewport.bottom + (target.bottom - target.top))
                    .coerceAtLeast(0.dp)
                    .toPx()
            }
        form.performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, distance) }
        remove.assertIsDisplayed().performClick()
        compose.onNodeWithText("View photo 1").assertDoesNotExist()
    }

    @Test
    fun failedPreviewCanBeRetriedWithoutReuploading() {
        val bytes = fixturePhoto()
        val attempts = AtomicInteger()
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                SplitEasyTheme(darkTheme = true) {
                    ExpensePhotoPreview(
                        "saved-photo",
                        "View photo 1",
                        {
                            if (attempts.incrementAndGet() == 1) throw IOException("Offline")
                            bytes
                        },
                        {},
                    )
                }
            }
        }
        compose.onNodeWithText("Retry", ignoreCase = true).performClick()
        compose.waitUntil(5000) {
            compose
                .onAllNodesWithContentDescription("Expense photo")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        compose.onNodeWithContentDescription("Expense photo").assertIsDisplayed()
        assertEquals(2, attempts.get())
    }
}

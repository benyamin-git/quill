package com.benyamin.quill.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.benyamin.quill.ui.main.BalanceUi
import com.benyamin.quill.ui.main.CodeUi
import com.benyamin.quill.ui.main.MainScreen
import com.benyamin.quill.ui.main.MainUiState
import com.benyamin.quill.ui.main.MessageUi
import com.benyamin.quill.ui.theme.QuillTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val now = 1_800_000_000_000L

    private fun messages(count: Int) = (1..count).map {
        MessageUi(
            id = it.toLong(),
            name = "Person $it",
            initial = "P",
            body = "Body number $it",
            occurredAt = now - it * 60_000L,
        )
    }

    private fun state(
        messageCount: Int = 8,
        shown: Int = 8,
        code: CodeUi? = CodeUi("0162622", "Bank Melli", "اسنپ", 2_360_000, now - 120_000),
        withBalance: Boolean = true,
    ) = MainUiState(
        balances = if (withBalance) {
            listOf(BalanceUi("bank-melli", "Bank Melli", 15_260_000, now - 120_000))
        } else {
            emptyList()
        },
        messages = messages(shown),
        messageCount = messageCount,
        code = code,
        loading = false,
    )

    private fun content(state: MainUiState, onCopyCode: (String) -> Unit = {}) {
        compose.setContent {
            QuillTheme {
                MainScreen(
                    state = state,
                    now = now,
                    onSettings = {},
                    onHistory = {},
                    onCopyCode = onCopyCode,
                )
            }
        }
    }

    @Test
    fun collapsedMainShowsBalanceCodeAndThreeMessages() {
        var settings = false
        compose.setContent {
            QuillTheme {
                MainScreen(
                    state = state(messageCount = 12),
                    now = now,
                    onSettings = { settings = true },
                    onHistory = {},
                    onCopyCode = {},
                )
            }
        }

        compose.onNodeWithText("1,526 T").assertIsDisplayed()
        compose.onNodeWithText("0162622").assertIsDisplayed()
        compose.onNodeWithText("Body number 1").assertIsDisplayed()
        compose.onNodeWithText("Body number 2").assertIsDisplayed()
        compose.onNodeWithText("Body number 3").assertIsDisplayed()
        compose.onNodeWithText("Body number 4").assertDoesNotExist()
        compose.onNodeWithText("12").assertIsDisplayed()
        compose.onNodeWithContentDescription("Settings").performClick()
        assertTrue(settings)
    }

    @Test
    fun expandsAllMessagesAndCollapsesBackToThree() {
        content(state(messageCount = 8))

        compose.onNodeWithText("Body number 4").assertDoesNotExist()
        compose.onNodeWithContentDescription("Show more messages").performClick()
        compose.onNodeWithText("Body number 8").assertExists()
        compose.onNodeWithContentDescription("Show fewer messages")
            .performScrollTo()
            .performClick()
        compose.onNodeWithText("Body number 4").assertDoesNotExist()
    }

    @Test
    fun collapsesAfterOneExpansionWithoutReachingTheEnd() {
        content(state(messageCount = 20, shown = 20))

        compose.onNodeWithContentDescription("Show more messages").performClick()
        compose.onNodeWithText("Body number 8").assertExists()
        compose.onNodeWithContentDescription("Show fewer messages")
            .performScrollTo()
            .performClick()
        compose.onNodeWithText("Body number 4").assertDoesNotExist()
    }

    @Test
    fun privacyLineIsNotShown() {
        content(state(messageCount = 3, shown = 3))

        compose.onNodeWithText("Only banks and saved contacts.").assertDoesNotExist()
    }

    @Test
    fun codeCardShowsAnUnknownSenderSource() {
        content(
            state(
                messageCount = 3,
                shown = 3,
                code = CodeUi("998877", "+15550008888", null, null, now - 60_000),
            ),
        )

        compose.onNodeWithText("998877").assertIsDisplayed()
        compose.onNodeWithText("+15550008888").assertIsDisplayed()
        compose.onNodeWithText("Tap to copy").assertIsDisplayed()
    }

    @Test
    fun tappingTheCodeCardCopiesTheCode() {
        var copied: String? = null
        content(state(messageCount = 3, shown = 3), onCopyCode = { copied = it })

        compose.onNodeWithContentDescription("Copy code 0162622").performClick()
        assertEquals("0162622", copied)
    }

    @Test
    fun emptyStateShowsPlaceholdersAndHidesChevron() {
        content(state(messageCount = 0, shown = 0, code = null, withBalance = false))

        compose.onNodeWithText("No balance message yet").assertIsDisplayed()
        compose.onNodeWithText("No messages yet").assertIsDisplayed()
        compose.onNodeWithText("No code yet").assertIsDisplayed()
        compose.onNodeWithContentDescription("Show more messages").assertDoesNotExist()
    }
}

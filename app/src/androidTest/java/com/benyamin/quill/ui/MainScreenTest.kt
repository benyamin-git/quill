package com.benyamin.quill.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.compose.ui.unit.dp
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
            body = "Body number $it with enough words to wrap onto a second line.",
            occurredAt = now - it * 60_000L,
        )
    }

    private fun state(
        messageCount: Int = 8,
        shown: Int = 8,
        code: CodeUi? = CodeUi("0162622", "Bank Melli", "اسنپ", 2_360_000, now - 120_000),
        balances: List<BalanceUi>? = null,
        withBalance: Boolean = true,
    ) = MainUiState(
        balances = balances ?: if (withBalance) {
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
    fun homeShowsBalanceCodeAndCappedMessagesWithoutChevrons() {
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
        compose.onNodeWithText("Body number 1", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Body number 2", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Body number 3", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Body number 4", substring = true).assertIsNotDisplayed()
        compose.onNodeWithTag("home-message-cap").assertExists()
        compose.onNodeWithContentDescription("Show more messages").assertDoesNotExist()
        compose.onNodeWithContentDescription("Show fewer messages").assertDoesNotExist()
        compose.onNodeWithText("12").assertIsDisplayed()
        compose.onNodeWithContentDescription("Settings").performClick()
        assertTrue(settings)
    }

    @Test
    fun singleBankRendersFullWidth() {
        content(state(messageCount = 3, shown = 3))

        val rootWidth = compose.onRoot().fetchSemanticsNode().size.width
        val expectedWidth = rootWidth - compose.density.run { 32.dp.roundToPx() }
        val bankWidth = compose.onNodeWithTag("home-bank-single")
            .fetchSemanticsNode()
            .size
            .width

        assertEquals(expectedWidth, bankWidth)
    }

    @Test
    fun twoBanksRenderInAStrip() {
        content(
            state(
                messageCount = 3,
                shown = 3,
                balances = listOf(
                    BalanceUi("bank-melli", "Bank Melli", 15_260_000, now - 120_000),
                    BalanceUi("bank-saderat", "Bank Saderat", 8_400_000, now - 60_000),
                ),
            ),
        )

        compose.onNodeWithText("Bank Melli").assertIsDisplayed()
        compose.onNodeWithText("Bank Saderat").assertExists()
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
        compose.onNodeWithContentDescription("Show fewer messages").assertDoesNotExist()
    }
}

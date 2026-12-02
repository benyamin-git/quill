package com.benyamin.quill.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.benyamin.quill.ui.main.BalanceUi
import com.benyamin.quill.ui.main.CodeUi
import com.benyamin.quill.ui.main.MainScreen
import com.benyamin.quill.ui.main.MainUiState
import com.benyamin.quill.ui.main.MessageUi
import com.benyamin.quill.ui.theme.QuillTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainScreenTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun collapsedMainShowsBalanceCodeAndThreeMessages() {
        var settings = false
        val now = 1_800_000_000_000
        val state = MainUiState(
            balances = listOf(
                BalanceUi("bank-melli", "Bank Melli", 15_260_000, now - 120_000),
            ),
            messages = (1..8).map {
                MessageUi(
                    id = it.toLong(),
                    name = "Person $it",
                    initial = "P",
                    body = "Body number $it",
                    occurredAt = now - it * 60_000L,
                )
            },
            messageCount = 12,
            code = CodeUi("0162622", "اسنپ", 2_360_000, now - 120_000),
            loading = false,
        )

        compose.setContent {
            QuillTheme {
                MainScreen(
                    state = state,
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
}

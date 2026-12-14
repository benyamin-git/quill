package com.benyamin.quill.ui.settings

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.benyamin.quill.BuildConfig
import com.benyamin.quill.data.model.Sender
import com.benyamin.quill.data.model.SenderSource
import com.benyamin.quill.permissions.PermissionStatus
import com.benyamin.quill.ui.theme.QuillTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val senders = listOf(
        Sender(1, "BankMelli", "Bank Melli", "bank-melli", "Bank Melli", SenderSource.DISCOVERED),
        Sender(2, "9830", "Bank Melli", "bank-melli", "Bank Melli", SenderSource.DISCOVERED),
    )

    private fun content(
        senders: List<Sender> = this.senders,
        status: PermissionStatus = PermissionStatus(true, true, true, true, true),
        onAddSender: suspend (String, String) -> Boolean = { _, _ -> true },
        onBack: () -> Unit = {},
        onOpenGuide: () -> Unit = {},
        onClearHistory: () -> Unit = {},
        onDefaultSms: () -> Unit = {},
        onToggleCodes: (Boolean) -> Unit = {},
        onToggleMessages: (Boolean) -> Unit = {},
        onRemoveSender: (Long) -> Unit = {},
    ) {
        compose.setContent {
            QuillTheme {
                SettingsScreen(
                    senders = senders,
                    status = status,
                    codeNotifications = true,
                    balanceNotifications = true,
                    messageNotifications = true,
                    balanceCount = 200,
                    messageCount = 100,
                    onBack = onBack,
                    onAddSender = onAddSender,
                    onRemoveSender = onRemoveSender,
                    onToggleCodes = onToggleCodes,
                    onToggleBalance = {},
                    onToggleMessages = onToggleMessages,
                    onOpenGuide = onOpenGuide,
                    onClearHistory = onClearHistory,
                    onDefaultSms = onDefaultSms,
                )
            }
        }
    }

    @Test
    fun rendersSectionsAndFooterAndInvokesNavigation() {
        var backed = false
        var guide = false
        var cleared = false
        content(
            onBack = { backed = true },
            onOpenGuide = { guide = true },
            onClearHistory = { cleared = true },
        )

        compose.onNodeWithText("BANK SENDERS").assertIsDisplayed()
        compose.onNodeWithText("BankMelli").assertIsDisplayed()
        compose.onNodeWithText("9830").assertIsDisplayed()
        compose.onNodeWithText("All five granted").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("200 balances · 100 messages stored")
            .performScrollTo()
            .assertIsDisplayed()
        compose.onNodeWithText("Quill ${BuildConfig.VERSION_NAME}").assertIsDisplayed()
        compose.onNodeWithText("No internet permission · Nothing leaves this phone")
            .assertIsDisplayed()

        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithContentDescription("Permission guide").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Clear history").performScrollTo().performClick()
        assertTrue(backed)
        assertTrue(guide)
        assertTrue(cleared)
    }

    @Test
    fun defaultSmsRowReflectsTheRoleAndRequestsItWhenMissing() {
        var opened = 0
        content(
            status = PermissionStatus(false, true, true, true, true),
            onDefaultSms = { opened++ },
        )

        compose.onNodeWithText("Default SMS app").assertIsDisplayed()
        compose.onNodeWithText("Tap to set Quill as default").assertIsDisplayed()
        compose.onNodeWithText("Active").assertDoesNotExist()
        compose.onNodeWithContentDescription("Default SMS app").performClick()
        assertEquals(1, opened)
    }

    @Test
    fun heldRoleShowsActive() {
        content(status = PermissionStatus(true, true, true, true, true))

        compose.onNodeWithText("Quill is the default").assertIsDisplayed()
        compose.onNodeWithText("Active").assertIsDisplayed()
    }

    @Test
    fun togglesAndRemovalCallBack() {
        var codes: Boolean? = null
        var messages: Boolean? = null
        var removed: Long? = null
        content(
            onToggleCodes = { codes = it },
            onToggleMessages = { messages = it },
            onRemoveSender = { removed = it },
        )

        compose.onNodeWithContentDescription("Code notifications").assertIsOn()
        compose.onNodeWithContentDescription("Code notifications").performClick()
        compose.onNodeWithContentDescription("Message notifications").assertIsOn()
        compose.onNodeWithContentDescription("Message notifications").performClick()
        compose.onNodeWithContentDescription("Remove Bank Melli 9830").performClick()
        assertEquals(false, codes)
        assertEquals(false, messages)
        assertEquals(2L, removed)
    }

    @Test
    fun addSenderValidatesRequiredFieldsAndDuplicates() {
        var added: Pair<String, String>? = null
        content(onAddSender = { label, address ->
            added = label to address
            true
        })

        compose.onNodeWithText("Add sender").performClick()
        compose.onNodeWithText("Add").assertIsNotEnabled()

        compose.onNodeWithTag("bank-name").performTextInput("Bank Melli")
        compose.onNodeWithTag("sender-id").performTextInput("9830")
        compose.onNodeWithText("Add").performClick()
        compose.onNodeWithText("Sender already added").assertIsDisplayed()
        assertEquals(null, added)

        compose.onNodeWithTag("sender-id").performTextClearance()
        compose.onNodeWithTag("sender-id").performTextInput("9840")
        compose.onNodeWithText("Add").performClick()
        compose.waitUntil(5_000) { added != null }
        assertEquals("Bank Melli" to "9840", added)
    }

    @Test
    fun rejectedRepositoryInsertKeepsTheDialogOpen() {
        var attempts = 0
        content(onAddSender = { _, _ ->
            attempts++
            false
        })

        compose.onNodeWithText("Add sender").performClick()
        compose.onNodeWithTag("bank-name").performTextInput("Bank Saderat")
        compose.onNodeWithTag("sender-id").performTextInput("9831")
        compose.onNodeWithText("Add").performClick()
        compose.waitUntil(5_000) { attempts == 1 }
        compose.onNodeWithText("Sender already added").assertIsDisplayed()
        compose.onNodeWithTag("sender-id").assertIsDisplayed()
    }
}

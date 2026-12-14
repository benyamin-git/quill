package com.benyamin.quill.ui.settings

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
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
        onOpenGuide: () -> Unit = {},
        onToggleCodes: (Boolean) -> Unit = {},
        onToggleMessages: (Boolean) -> Unit = {},
        onToggleUnknown: (Boolean) -> Unit = {},
        onRemoveSender: (Long) -> Unit = {},
        messageNotifications: Boolean = true,
        notifyUnknown: Boolean = false,
    ) {
        compose.setContent {
            QuillTheme {
                SettingsScreen(
                    senders = senders,
                    status = status,
                    codeNotifications = true,
                    balanceNotifications = true,
                    messageNotifications = messageNotifications,
                    notifyUnknown = notifyUnknown,
                    onAddSender = onAddSender,
                    onRemoveSender = onRemoveSender,
                    onToggleCodes = onToggleCodes,
                    onToggleBalance = {},
                    onToggleMessages = onToggleMessages,
                    onToggleUnknown = onToggleUnknown,
                    onOpenGuide = onOpenGuide,
                )
            }
        }
    }

    @Test
    fun rendersSectionsWithoutMessagingAndFooterScrollsAtEnd() {
        var guide = false
        content(onOpenGuide = { guide = true })

        compose.onNodeWithText("MESSAGING").assertDoesNotExist()
        compose.onNodeWithText("Default SMS app").assertDoesNotExist()
        compose.onNodeWithText("Unknown senders").assertDoesNotExist()
        compose.onNodeWithText("Blocked senders").assertDoesNotExist()
        compose.onNodeWithText("BANK SENDERS").assertIsDisplayed()
        compose.onNodeWithText("BankMelli").assertIsDisplayed()
        compose.onNodeWithText("9830").assertIsDisplayed()
        compose.onNodeWithText("NOTIFICATIONS").performScrollTo().assertIsDisplayed()
        listOf(
            "Codes",
            "Balance",
            "Message notifications",
            "Notify unknown senders",
        ).forEach { label ->
            compose.onNodeWithText(label).performScrollTo().assertIsDisplayed()
        }
        compose.onNodeWithText("APP").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("All five granted").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Clear history").assertDoesNotExist()
        compose.onNodeWithText(
            "Quill ${BuildConfig.VERSION_NAME} · GPL-3.0 · No internet permission",
        ).performScrollTo().assertIsDisplayed()

        compose.onNodeWithContentDescription("Permission guide").performScrollTo().performClick()
        assertTrue(guide)
    }

    @Test
    fun unknownSwitchIsOffAndToggles() {
        var unknown: Boolean? = null
        content(onToggleUnknown = { unknown = it })

        compose.onNodeWithContentDescription("Unknown sender notifications")
            .performScrollTo()
            .assertIsOff()
            .performClick()

        assertEquals(true, unknown)
    }

    @Test
    fun togglesAndRemovalCallBack() {
        var codes: Boolean? = null
        var messages: Boolean? = null
        var unknown: Boolean? = null
        var removed: Long? = null
        content(
            onToggleCodes = { codes = it },
            onToggleMessages = { messages = it },
            onToggleUnknown = { unknown = it },
            onRemoveSender = { removed = it },
        )

        compose.onNodeWithContentDescription("Code notifications")
            .performScrollTo()
            .assertIsOn()
            .performClick()
        compose.onNodeWithContentDescription("Message notifications")
            .performScrollTo()
            .assertIsOn()
            .performClick()
        compose.onNodeWithContentDescription("Unknown sender notifications")
            .performScrollTo()
            .performClick()
        compose.onNodeWithContentDescription("Remove Bank Melli 9830")
            .performScrollTo()
            .performClick()
        assertEquals(false, codes)
        assertEquals(false, messages)
        assertEquals(true, unknown)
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

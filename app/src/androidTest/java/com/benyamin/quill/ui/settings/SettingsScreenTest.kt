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
import com.benyamin.quill.data.messaging.ThreadFilter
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
        onOpenFilter: (ThreadFilter) -> Unit = {},
        onDefaultSms: () -> Unit = {},
        onToggleCodes: (Boolean) -> Unit = {},
        onToggleMessages: (Boolean) -> Unit = {},
        onToggleUnknown: (Boolean) -> Unit = {},
        onRemoveSender: (Long) -> Unit = {},
        messageNotifications: Boolean = true,
        notifyUnknown: Boolean = false,
        unknownCount: Int = 4,
        blockedCount: Int = 2,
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
                    unknownCount = unknownCount,
                    blockedCount = blockedCount,
                    onAddSender = onAddSender,
                    onRemoveSender = onRemoveSender,
                    onToggleCodes = onToggleCodes,
                    onToggleBalance = {},
                    onToggleMessages = onToggleMessages,
                    onToggleUnknown = onToggleUnknown,
                    onOpenGuide = onOpenGuide,
                    onOpenFilter = onOpenFilter,
                    onDefaultSms = onDefaultSms,
                )
            }
        }
    }

    @Test
    fun rendersSectionsAndFooterAndInvokesNavigation() {
        var guide = false
        var filter: ThreadFilter? = null
        content(
            onOpenGuide = { guide = true },
            onOpenFilter = { filter = it },
        )

        compose.onNodeWithText("MESSAGING").assertIsDisplayed()
        compose.onNodeWithText("Default SMS app").assertIsDisplayed()
        compose.onNodeWithText("Message notifications").assertIsDisplayed()
        compose.onNodeWithText("Notify unknown senders").assertIsDisplayed()
        compose.onNodeWithText("4 conversations").assertIsDisplayed()
        compose.onNodeWithText("2 conversations").assertIsDisplayed()
        compose.onNodeWithText("BANK SENDERS").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("BankMelli").assertIsDisplayed()
        compose.onNodeWithText("9830").assertIsDisplayed()
        compose.onNodeWithText("All five granted").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Clear history").assertDoesNotExist()
        compose.onNodeWithText(
            "Quill ${BuildConfig.VERSION_NAME} · GPL-3.0 · No internet permission",
        ).performScrollTo().assertIsDisplayed()

        compose.onNodeWithContentDescription("Unknown senders").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Blocked senders").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Permission guide").performScrollTo().performClick()
        assertEquals(ThreadFilter.BLOCKED, filter)
        assertTrue(guide)
    }

    @Test
    fun unknownSwitchIsOffAndToggles() {
        var unknown: Boolean? = null
        content(onToggleUnknown = { unknown = it })

        compose.onNodeWithContentDescription("Unknown sender notifications")
            .assertIsOff()
            .performClick()

        assertEquals(true, unknown)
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
        var unknown: Boolean? = null
        var removed: Long? = null
        content(
            onToggleCodes = { codes = it },
            onToggleMessages = { messages = it },
            onToggleUnknown = { unknown = it },
            onRemoveSender = { removed = it },
        )

        compose.onNodeWithContentDescription("Code notifications").assertIsOn()
        compose.onNodeWithContentDescription("Code notifications").performClick()
        compose.onNodeWithContentDescription("Message notifications").assertIsOn()
        compose.onNodeWithContentDescription("Message notifications").performClick()
        compose.onNodeWithContentDescription("Unknown sender notifications").performClick()
        compose.onNodeWithContentDescription("Remove Bank Melli 9830").performClick()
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

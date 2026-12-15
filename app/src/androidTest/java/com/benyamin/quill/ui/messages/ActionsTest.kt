package com.benyamin.quill.ui.messages

import android.provider.Telephony
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.benyamin.quill.data.messaging.MessageRow
import com.benyamin.quill.data.messaging.ThreadKind
import com.benyamin.quill.data.messaging.ThreadSummary
import com.benyamin.quill.ui.messages.components.DELETE_CONFIRM_TAG
import com.benyamin.quill.ui.messages.components.DeleteDialog
import com.benyamin.quill.ui.messages.components.MESSAGE_ACTION_COPY
import com.benyamin.quill.ui.messages.components.MESSAGE_ACTION_DELETE
import com.benyamin.quill.ui.messages.components.MESSAGE_ACTION_FORWARD
import com.benyamin.quill.ui.messages.components.MessageActionsSheet
import com.benyamin.quill.ui.messages.components.THREAD_ACTION_ADD_CONTACT
import com.benyamin.quill.ui.messages.components.THREAD_ACTION_BLOCK
import com.benyamin.quill.ui.messages.components.THREAD_ACTION_CALL
import com.benyamin.quill.ui.messages.components.THREAD_ACTION_DELETE
import com.benyamin.quill.ui.messages.components.THREAD_ACTION_UNBLOCK
import com.benyamin.quill.ui.messages.components.ThreadActionsSheet
import com.benyamin.quill.ui.messages.components.ThreadRow
import com.benyamin.quill.ui.messages.components.blockThreadTag
import com.benyamin.quill.ui.messages.components.bubbleTag
import com.benyamin.quill.ui.messages.components.deleteThreadTag
import com.benyamin.quill.ui.messages.components.unblockThreadTag
import com.benyamin.quill.ui.theme.QuillTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ActionsTest {
    @get:Rule
    val compose = createComposeRule()

    private val now = System.currentTimeMillis()

    private fun thread(
        id: Long,
        name: String?,
        address: String,
        kind: ThreadKind = ThreadKind.CONTACT,
        blocked: Boolean = false,
    ) = ThreadSummary(
        threadId = id,
        address = address,
        displayName = name,
        snippet = "A message",
        date = now,
        unread = false,
        blocked = blocked,
        kind = kind,
    )

    private fun message(id: Long, body: String = "See you at seven.") = MessageRow(
        id = id,
        threadId = 42L,
        address = "+15550001111",
        body = body,
        date = now,
        type = Telephony.Sms.MESSAGE_TYPE_INBOX,
        read = true,
        status = 0,
    )

    private fun state(
        messages: List<MessageRow> = listOf(message(1)),
        blocked: Boolean = false,
        isContact: Boolean = true,
        address: String = "+15550001111",
    ) = ConversationUiState(
        threadId = 42L,
        address = address,
        title = if (isContact) "Sara Nolan" else address,
        messages = messages,
        page = 1,
        canLoadEarlier = false,
        draft = "",
        readOnly = false,
        blocked = blocked,
        isContact = isContact,
        loading = false,
    )

    @Test
    fun unknownRowsOfferBlockAndDelete() {
        var blocked = false
        var deleted = false
        val row = thread(7, null, "+989123456789", kind = ThreadKind.UNKNOWN)
        compose.setContent {
            QuillTheme {
                ThreadRow(
                    thread = row,
                    now = now,
                    onClick = {},
                    onBlock = { blocked = true },
                    onDelete = { deleted = true },
                    onUnblock = {},
                )
            }
        }

        compose.onNodeWithTag(blockThreadTag(7)).performClick()
        compose.onNodeWithTag(deleteThreadTag(7)).performClick()

        assertTrue(blocked)
        assertTrue(deleted)
    }

    @Test
    fun blockedRowsOfferUnblock() {
        var unblocked = false
        val row = thread(
            8,
            null,
            "+989120001111",
            kind = ThreadKind.UNKNOWN,
            blocked = true,
        )
        compose.setContent {
            QuillTheme {
                ThreadRow(
                    thread = row,
                    now = now,
                    onClick = {},
                    onUnblock = { unblocked = true },
                )
            }
        }

        compose.onNodeWithTag(blockThreadTag(8)).assertDoesNotExist()
        compose.onNodeWithTag(unblockThreadTag(8)).performClick()

        assertTrue(unblocked)
    }

    @Test
    fun longPressBubbleOpensMessageActions() {
        compose.setContent {
            QuillTheme {
                ConversationScreen(
                    state = state(),
                    now = now,
                    onBack = {},
                    onCall = {},
                    onDraft = {},
                    onSend = {},
                    onRetry = {},
                    onLoadEarlier = {},
                    onSelectSub = {},
                    onCopyCode = {},
                )
            }
        }

        compose.onNodeWithTag(bubbleTag(1)).performTouchInput { longClick() }

        compose.onNodeWithTag(MESSAGE_ACTION_COPY).assertIsDisplayed()
        compose.onNodeWithTag(MESSAGE_ACTION_FORWARD).assertIsDisplayed()
        compose.onNodeWithTag(MESSAGE_ACTION_DELETE).assertIsDisplayed()
    }

    @Test
    fun messageActionsReturnCopyForwardAndDelete() {
        var copied = false
        var forwarded = false
        var deleted = false
        compose.setContent {
            QuillTheme {
                MessageActionsSheet(
                    body = "See you at seven.",
                    onCopy = { copied = true },
                    onForward = { forwarded = true },
                    onDelete = { deleted = true },
                    onDismiss = {},
                )
            }
        }

        compose.onNodeWithTag(MESSAGE_ACTION_COPY).performClick()
        compose.onNodeWithTag(MESSAGE_ACTION_FORWARD).performClick()
        compose.onNodeWithTag(MESSAGE_ACTION_DELETE).performClick()

        assertTrue(copied)
        assertTrue(forwarded)
        assertTrue(deleted)
    }

    @Test
    fun conversationOverflowOffersCallBlockAndDelete() {
        compose.setContent {
            QuillTheme {
                ConversationScreen(
                    state = state(),
                    now = now,
                    onBack = {},
                    onCall = {},
                    onDraft = {},
                    onSend = {},
                    onRetry = {},
                    onLoadEarlier = {},
                    onSelectSub = {},
                    onCopyCode = {},
                )
            }
        }

        compose.onNodeWithContentDescription("Conversation options").performClick()

        compose.onNodeWithTag(THREAD_ACTION_CALL).assertIsDisplayed()
        compose.onNodeWithTag(THREAD_ACTION_BLOCK).assertIsDisplayed()
        compose.onNodeWithTag(THREAD_ACTION_DELETE).assertIsDisplayed()
    }

    @Test
    fun unknownConversationOffersAddToContacts() {
        var added = ""
        compose.setContent {
            QuillTheme {
                ConversationScreen(
                    state = state(isContact = false),
                    now = now,
                    onBack = {},
                    onCall = {},
                    onAddContact = { added = it },
                    onDraft = {},
                    onSend = {},
                    onRetry = {},
                    onLoadEarlier = {},
                    onSelectSub = {},
                    onCopyCode = {},
                )
            }
        }

        compose.onNodeWithContentDescription("Conversation options").performClick()
        compose.onNodeWithTag(THREAD_ACTION_ADD_CONTACT).performClick()

        assertEquals("+15550001111", added)
    }

    @Test
    fun shortNumberConversationOffersAddToContacts() {
        var added = ""
        compose.setContent {
            QuillTheme {
                ConversationScreen(
                    state = state(isContact = false, address = "3000 1234"),
                    now = now,
                    onBack = {},
                    onCall = {},
                    onAddContact = { added = it },
                    onDraft = {},
                    onSend = {},
                    onRetry = {},
                    onLoadEarlier = {},
                    onSelectSub = {},
                    onCopyCode = {},
                )
            }
        }

        compose.onNodeWithContentDescription("Conversation options").performClick()
        compose.onNodeWithTag(THREAD_ACTION_ADD_CONTACT).assertIsDisplayed().performClick()

        assertEquals("3000 1234", added)
    }

    @Test
    fun contactConversationHidesAddToContacts() {
        compose.setContent {
            QuillTheme {
                ConversationScreen(
                    state = state(isContact = true),
                    now = now,
                    onBack = {},
                    onCall = {},
                    onDraft = {},
                    onSend = {},
                    onRetry = {},
                    onLoadEarlier = {},
                    onSelectSub = {},
                    onCopyCode = {},
                )
            }
        }

        compose.onNodeWithContentDescription("Conversation options").performClick()

        compose.onNodeWithTag(THREAD_ACTION_ADD_CONTACT).assertDoesNotExist()
    }

    @Test
    fun blockedConversationOffersUnblockAndNoCall() {
        var unblocked = false
        compose.setContent {
            QuillTheme {
                ConversationScreen(
                    state = state(blocked = true),
                    now = now,
                    onBack = {},
                    onCall = {},
                    onDraft = {},
                    onSend = {},
                    onRetry = {},
                    onLoadEarlier = {},
                    onSelectSub = {},
                    onCopyCode = {},
                    onUnblock = { unblocked = true },
                )
            }
        }

        compose.onNodeWithContentDescription("Conversation options").performClick()
        compose.onNodeWithTag(THREAD_ACTION_CALL).assertDoesNotExist()
        compose.onNodeWithTag(THREAD_ACTION_BLOCK).assertDoesNotExist()
        compose.onNodeWithTag(THREAD_ACTION_UNBLOCK).performClick()

        assertTrue(unblocked)
    }

    @Test
    fun threadSheetHidesCallWhenBlocked() {
        var called = false
        compose.setContent {
            QuillTheme {
                ThreadActionsSheet(
                    title = "Sara Nolan",
                    blocked = true,
                    addToContacts = false,
                    onCall = { called = true },
                    onAddContact = {},
                    onBlock = {},
                    onUnblock = {},
                    onDelete = {},
                    onDismiss = {},
                )
            }
        }

        compose.onNodeWithTag(THREAD_ACTION_CALL).assertDoesNotExist()
        assertFalse(called)
    }

    @Test
    fun deleteDialogConfirmsInLoss() {
        var confirmed = false
        compose.setContent {
            QuillTheme {
                DeleteDialog(
                    onConfirm = { confirmed = true },
                    onDismiss = {},
                )
            }
        }

        compose.onNodeWithText("Delete conversation?").assertIsDisplayed()
        compose.onNodeWithText(
            "This removes every message in this conversation from this phone. " +
                "Blocked senders stay blocked.",
        ).assertIsDisplayed()
        compose.onNodeWithTag(DELETE_CONFIRM_TAG).performClick()

        assertTrue(confirmed)
    }

    @Test
    fun deleteDialogPluralizesWithTheCount() {
        var confirmed = false
        compose.setContent {
            QuillTheme {
                DeleteDialog(
                    count = 3,
                    onConfirm = { confirmed = true },
                    onDismiss = {},
                )
            }
        }

        compose.onNodeWithText("Delete 3 conversations?").assertIsDisplayed()
        compose.onNodeWithText(
            "This removes every message in these conversations from this phone. " +
                "Blocked senders stay blocked.",
        ).assertIsDisplayed()
        compose.onNodeWithTag(DELETE_CONFIRM_TAG).performClick()

        assertTrue(confirmed)
    }

    @Test
    fun selectedRowsHideInlineActions() {
        val unknown = thread(7, null, "+989123456789", kind = ThreadKind.UNKNOWN)
        val blocked = thread(
            8,
            null,
            "+989120001111",
            kind = ThreadKind.UNKNOWN,
            blocked = true,
        )
        compose.setContent {
            QuillTheme {
                androidx.compose.foundation.layout.Column {
                    ThreadRow(
                        thread = unknown,
                        now = now,
                        onClick = {},
                        onBlock = {},
                        onDelete = {},
                        selecting = true,
                        selected = true,
                    )
                    ThreadRow(
                        thread = blocked,
                        now = now,
                        onClick = {},
                        onUnblock = {},
                        selecting = true,
                        selected = false,
                    )
                }
            }
        }

        compose.onNodeWithTag(blockThreadTag(7)).assertDoesNotExist()
        compose.onNodeWithTag(deleteThreadTag(7)).assertDoesNotExist()
        compose.onNodeWithTag(unblockThreadTag(8)).assertDoesNotExist()
    }

    @Test
    fun messagesDeleteAsksBeforeCallingBack() {
        var deleted = 0L
        compose.setContent {
            QuillTheme {
                MessagesScreen(
                    state = MessagesUiState(
                        filter = com.benyamin.quill.data.messaging.ThreadFilter.UNKNOWN,
                        threads = listOf(
                            thread(9, null, "+989120009999", kind = ThreadKind.UNKNOWN),
                        ),
                        counts = mapOf(
                            com.benyamin.quill.data.messaging.ThreadFilter.UNKNOWN to 1,
                        ),
                        loading = false,
                    ),
                    readOnly = false,
                    onFilter = {},
                    onSearch = {},
                    onQuery = {},
                    onCloseSearch = {},
                    onEvent = {},
                    onDelete = { deleted = it.threadId },
                    now = now,
                )
            }
        }

        compose.onNodeWithTag(deleteThreadTag(9)).performClick()
        compose.onNodeWithText("Delete conversation?").assertIsDisplayed()
        compose.onNodeWithTag(DELETE_CONFIRM_TAG).performClick()

        assertEquals(9L, deleted)
    }
}

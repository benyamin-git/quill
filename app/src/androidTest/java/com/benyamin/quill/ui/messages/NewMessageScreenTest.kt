package com.benyamin.quill.ui.messages

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.benyamin.quill.data.contacts.ContactSuggestion
import com.benyamin.quill.ui.theme.QuillTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NewMessageScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val sara = ContactSuggestion("Sara Nolan", "+1 555 000 1111")
    private val dad = ContactSuggestion("Dad", "+1 555 000 2222")

    private fun state(
        to: String = "",
        selected: ContactSuggestion? = null,
        body: String = "",
        suggestions: List<ContactSuggestion> = listOf(sara, dad),
        contactsAvailable: Boolean = true,
        readOnly: Boolean = false,
        error: String? = null,
    ) = NewMessageUiState(
        to = to,
        selected = selected,
        body = body,
        suggestions = suggestions,
        contactsAvailable = contactsAvailable,
        readOnly = readOnly,
        sending = false,
        error = error,
        loading = false,
    )

    private fun content(
        initial: NewMessageUiState,
        onSend: () -> Unit = {},
        onRequestRole: () -> Unit = {},
    ): MutableState<NewMessageUiState> {
        val holder = mutableStateOf(initial)
        compose.setContent {
            val ui by holder
            QuillTheme {
                NewMessageScreen(
                    state = ui,
                    onBack = {},
                    onTo = { holder.value = holder.value.copy(to = it, selected = null) },
                    onPick = { suggestion ->
                        holder.value = holder.value.copy(
                            to = suggestion.number,
                            selected = suggestion,
                        )
                    },
                    onClearRecipient = {
                        holder.value = holder.value.copy(to = "", selected = null)
                    },
                    onBody = { holder.value = holder.value.copy(body = it) },
                    onSend = onSend,
                    onRequestRole = onRequestRole,
                )
            }
        }
        return holder
    }

    @Test
    fun suggestionsFillTheRecipientAndClear() {
        content(state())

        compose.onNodeWithText("Sara Nolan").assertIsDisplayed()
        compose.onNodeWithTag(suggestionTag(sara.number)).performClick()

        compose.onNodeWithTag(NEW_MESSAGE_RECIPIENT_TAG).assertIsDisplayed()
        compose.onNodeWithTag(NEW_MESSAGE_TO_TAG).assertDoesNotExist()
        compose.onNodeWithTag(NEW_MESSAGE_CLEAR_TAG).performClick()

        compose.onNodeWithTag(NEW_MESSAGE_TO_TAG).assertIsDisplayed()
    }

    @Test
    fun typingFiltersSuggestionsByNameAndNumber() {
        content(state())

        compose.onNodeWithTag(NEW_MESSAGE_TO_TAG).performTextInput("dad")
        compose.onNodeWithTag(suggestionTag(dad.number)).assertIsDisplayed()
        compose.onNodeWithTag(suggestionTag(sara.number)).assertDoesNotExist()

        compose.onNodeWithTag(NEW_MESSAGE_TO_TAG).performTextInput("zzz")
        compose.onNodeWithText("No matching contacts. Quill will send to the number you typed.")
            .assertIsDisplayed()
    }

    @Test
    fun typedNumberAndBodySend() {
        var sent = false
        content(state(), onSend = { sent = true })

        compose.onNodeWithTag(NEW_MESSAGE_TO_TAG).performTextInput("09121112233")
        compose.onNodeWithTag(NEW_MESSAGE_BODY_TAG).performTextInput("Hello there")
        compose.onNodeWithTag(NEW_MESSAGE_SEND_TAG).performClick()

        assertTrue(sent)
    }

    @Test
    fun sendNeedsBothRecipientAndBody() {
        var sent = false
        content(state(), onSend = { sent = true })

        compose.onNodeWithTag(NEW_MESSAGE_SEND_TAG).performClick()
        compose.onNodeWithTag(NEW_MESSAGE_BODY_TAG).performTextInput("Hello there")
        compose.onNodeWithTag(NEW_MESSAGE_SEND_TAG).performClick()

        assertEquals(false, sent)
    }

    @Test
    fun contactsPermissionHintShowsWithoutContacts() {
        content(state(suggestions = emptyList(), contactsAvailable = false))

        compose.onNodeWithTag(NEW_MESSAGE_CONTACTS_TAG).assertIsDisplayed()
        compose.onNodeWithText("Contact suggestions need contacts access")
            .assertIsDisplayed()
        compose.onNodeWithTag(NEW_MESSAGE_TO_TAG).assertIsDisplayed()
    }

    @Test
    fun forwardPrefillsTheBody() {
        content(state(body = "Forwarded from the thread."))

        compose.onNodeWithTag(NEW_MESSAGE_BODY_TAG).assertIsDisplayed()
        compose.onNodeWithText("Forwarded from the thread.").assertIsDisplayed()
    }

    @Test
    fun readOnlySendAsksForTheRole() {
        var requested = false
        var sent = false
        content(
            state(to = "09121112233", body = "Hello", readOnly = true),
            onSend = { sent = true },
            onRequestRole = { requested = true },
        )

        compose.onNodeWithTag(NEW_MESSAGE_SEND_TAG).performClick()

        assertTrue(requested)
        assertEquals(false, sent)
    }

    @Test
    fun errorStaysVisible() {
        content(state(to = "09121112233", body = "Hello", error = "This sender is blocked."))

        compose.onNodeWithText("This sender is blocked.").assertIsDisplayed()
    }

    @Test
    fun backLeavesTheScreen() {
        var back = false
        val holder = mutableStateOf(state())
        compose.setContent {
            val ui by holder
            QuillTheme {
                NewMessageScreen(
                    state = ui,
                    onBack = { back = true },
                    onTo = {},
                    onPick = {},
                    onClearRecipient = {},
                    onBody = {},
                    onSend = {},
                    onRequestRole = {},
                )
            }
        }

        compose.onNodeWithContentDescription("Back").performClick()

        assertTrue(back)
    }
}

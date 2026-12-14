package com.benyamin.quill.ui.messages

import android.provider.Telephony
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.benyamin.quill.data.messaging.MessageRow
import com.benyamin.quill.ui.messages.components.COMPOSER_COUNTER_TAG
import com.benyamin.quill.ui.messages.components.COMPOSER_FIELD_TAG
import com.benyamin.quill.ui.messages.components.COMPOSER_SEND_TAG
import com.benyamin.quill.ui.messages.components.COMPOSER_SIM_TAG
import com.benyamin.quill.ui.messages.components.bubbleTag
import com.benyamin.quill.ui.messages.components.simOptionTag
import com.benyamin.quill.ui.theme.QuillTheme
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ConversationScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val now = System.currentTimeMillis()

    private fun at(daysAgo: Long, hour: Int = 12): Long {
        val zone = ZoneId.systemDefault()
        return LocalDate.now(zone)
            .minusDays(daysAgo)
            .atTime(hour, 0)
            .atZone(zone)
            .toInstant()
            .toEpochMilli()
    }

    private fun message(
        id: Long,
        body: String,
        type: Int = Telephony.Sms.MESSAGE_TYPE_INBOX,
        date: Long = now - id * 60_000,
    ) = MessageRow(
        id = id,
        threadId = THREAD_ID,
        address = ADDRESS,
        body = body,
        date = date,
        type = type,
        read = true,
        status = 0,
    )

    private fun state(
        messages: List<MessageRow> = emptyList(),
        draft: String = "",
        readOnly: Boolean = false,
        blocked: Boolean = false,
        subs: List<SimChoice> = emptyList(),
        selectedSubId: Int? = null,
        canLoadEarlier: Boolean = false,
    ) = ConversationUiState(
        threadId = THREAD_ID,
        address = ADDRESS,
        title = "Sara Nolan",
        messages = messages,
        page = 1,
        canLoadEarlier = canLoadEarlier,
        draft = draft,
        readOnly = readOnly,
        blocked = blocked,
        subs = subs,
        selectedSubId = selectedSubId,
        loading = false,
    )

    private fun content(
        initial: ConversationUiState,
        onCopyCode: (String) -> Unit = {},
        onRetry: (MessageRow) -> Unit = {},
        onSend: () -> Unit = {},
        onSelectSub: (Int) -> Unit = {},
        onLoadEarlier: () -> Unit = {},
    ): MutableState<ConversationUiState> {
        val holder = mutableStateOf(initial)
        compose.setContent {
            val ui by holder
            QuillTheme {
                ConversationScreen(
                    state = ui,
                    now = now,
                    onBack = {},
                    onCall = {},
                    onMore = {},
                    onDraft = { holder.value = holder.value.copy(draft = it) },
                    onSend = onSend,
                    onRetry = onRetry,
                    onLoadEarlier = onLoadEarlier,
                    onSelectSub = onSelectSub,
                    onCopyCode = onCopyCode,
                )
            }
        }
        return holder
    }

    @Test
    fun incomingOutgoingAndOtpBubblesRender() {
        val copied = mutableListOf<String>()
        content(
            state(
                messages = listOf(
                    message(1, "Dinner at 7?", date = at(1, hour = 20)),
                    message(
                        2,
                        "Works for me.",
                        type = Telephony.Sms.MESSAGE_TYPE_OUTBOX,
                        date = at(1, hour = 20),
                    ),
                    message(
                        3,
                        "Are we still on for 7? We can meet by the window and walk over " +
                            "together if the rain stops before then.",
                    ),
                    message(
                        4,
                        "Your Digikala verification code 482913. " +
                            "Do not share this code with anyone.",
                    ),
                ),
            ),
            onCopyCode = { copied += it },
        )

        compose.onNodeWithText("Dinner at 7?").assertIsDisplayed()
        compose.onNodeWithText("Works for me.").assertIsDisplayed()
        compose.onNodeWithText(
            "Are we still on for 7? We can meet by the window and walk over " +
                "together if the rain stops before then.",
        ).assertIsDisplayed()
        compose.onNodeWithText("482913").assertIsDisplayed()
        compose.onNodeWithText("Copy code").performClick()

        assertEquals(listOf("482913"), copied)
    }

    @Test
    fun dayHeadersGroupMessages() {
        content(
            state(
                messages = listOf(
                    message(1, "Old news.", date = at(1)),
                    message(2, "New news.", date = at(0)),
                ),
            ),
        )

        compose.onNodeWithText("YESTERDAY").assertIsDisplayed()
        compose.onNodeWithText("TODAY").assertIsDisplayed()
    }

    @Test
    fun failedBubbleRetries() {
        var retried: MessageRow? = null
        content(
            state(
                messages = listOf(
                    message(
                        7,
                        "On my way.",
                        type = Telephony.Sms.MESSAGE_TYPE_FAILED,
                    ),
                ),
            ),
            onRetry = { retried = it },
        )

        compose.onNodeWithText("Not sent · Tap to retry", substring = true)
            .assertIsDisplayed()
        compose.onNodeWithTag(bubbleTag(7)).performClick()

        assertEquals(7, retried?.id)
    }

    @Test
    fun counterAppearsOnlyPastOnePart() {
        val holder = content(state(messages = listOf(message(1, "Hello"))))
        val field = compose.onNodeWithTag(COMPOSER_FIELD_TAG)

        field.performTextInput("a".repeat(160))
        compose.onNodeWithTag(COMPOSER_COUNTER_TAG).assertDoesNotExist()

        compose.runOnIdle { holder.value = holder.value.copy(draft = "a".repeat(161)) }
        compose.onNodeWithTag(COMPOSER_COUNTER_TAG)
            .assertIsDisplayed()
            .assertTextContains("161/153", substring = true)

        compose.runOnIdle { holder.value = holder.value.copy(draft = "پ".repeat(70)) }
        compose.onNodeWithTag(COMPOSER_COUNTER_TAG).assertDoesNotExist()

        compose.runOnIdle { holder.value = holder.value.copy(draft = "پ".repeat(71)) }
        compose.onNodeWithTag(COMPOSER_COUNTER_TAG)
            .assertIsDisplayed()
            .assertTextContains("71/67", substring = true)
    }

    @Test
    fun simChipIsHiddenWithOneSub() {
        content(
            state(
                messages = listOf(message(1, "Hi")),
                subs = listOf(SimChoice(1, "Personal")),
                selectedSubId = 1,
            ),
        )

        compose.onNodeWithTag(COMPOSER_SIM_TAG).assertDoesNotExist()
    }

    @Test
    fun simChipOpensThePickerWithSeveralSubs() {
        var selected: Int? = null
        content(
            state(
                messages = listOf(message(1, "Hi")),
                subs = listOf(SimChoice(1, "Personal"), SimChoice(2, "Work")),
                selectedSubId = 1,
            ),
            onSelectSub = { selected = it },
        )

        compose.onNodeWithTag(COMPOSER_SIM_TAG).assertIsDisplayed().performClick()
        compose.onNodeWithText("SEND FROM").assertIsDisplayed()
        compose.onNodeWithTag(simOptionTag(2)).performClick()

        assertEquals(2, selected)
    }

    @Test
    fun blockedThreadHidesCallAndDisablesSending() {
        var sent = false
        content(
            state(
                messages = listOf(message(1, "Hi")),
                draft = "Hello?",
                blocked = true,
            ),
            onSend = { sent = true },
        )

        compose.onNodeWithContentDescription("Call Sara Nolan").assertDoesNotExist()
        compose.onNodeWithText(
            "You blocked this sender. Unblock them to send messages.",
        ).assertIsDisplayed()
        compose.onNodeWithTag(COMPOSER_SEND_TAG).assertIsNotEnabled().performClick()

        assertEquals(false, sent)
    }

    @Test
    fun readOnlyThreadKeepsTheDraftButCannotSend() {
        var sent = false
        content(
            state(
                messages = listOf(message(1, "Hi")),
                draft = "Hello?",
                readOnly = true,
            ),
            onSend = { sent = true },
        )

        compose.onNodeWithText("Quill is not your default messaging app.")
            .assertIsDisplayed()
        compose.onNodeWithTag(COMPOSER_SEND_TAG).assertIsNotEnabled().performClick()

        assertEquals(false, sent)
    }

    @Test
    fun earlierMessagesLoadFromTheTop() {
        var loaded = false
        content(
            state(
                messages = listOf(message(1, "Hi")),
                canLoadEarlier = true,
            ),
            onLoadEarlier = { loaded = true },
        )

        compose.onNodeWithTag(LOAD_EARLIER_TAG).performClick()

        assertEquals(true, loaded)
    }

    @Test
    fun emptyThreadInvitesTheFirstMessage() {
        content(state(messages = emptyList()))

        compose.onNodeWithTag(CONVERSATION_EMPTY_TAG).assertIsDisplayed()
        compose.onNodeWithText("No messages yet").assertIsDisplayed()
    }

    private companion object {
        const val THREAD_ID = 42L
        const val ADDRESS = "+15550001111"
    }
}

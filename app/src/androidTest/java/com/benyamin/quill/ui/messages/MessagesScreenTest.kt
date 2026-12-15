package com.benyamin.quill.ui.messages

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.benyamin.quill.data.messaging.ThreadFilter
import com.benyamin.quill.data.messaging.ThreadKind
import com.benyamin.quill.data.messaging.ThreadSummary
import com.benyamin.quill.ui.components.MESSAGES_UNREAD_DOT
import com.benyamin.quill.ui.components.QuillBottomBar
import com.benyamin.quill.ui.components.QuillTab
import com.benyamin.quill.ui.messages.components.DELETE_CONFIRM_TAG
import com.benyamin.quill.ui.messages.components.chipTag
import com.benyamin.quill.ui.messages.components.threadTag
import com.benyamin.quill.ui.messages.components.unreadDotTag
import com.benyamin.quill.ui.theme.QuillTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MessagesScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val now = 1_800_000_000_000L

    private val allThreads = listOf(
        thread(
            id = 1,
            name = "Sara Nolan",
            address = "+15550001111",
            snippet = "Perfect. I'll bring the charger.",
            unread = true,
        ),
        thread(
            id = 2,
            name = "Dad",
            address = "+15550002222",
            snippet = "Call me when you're free.",
        ),
        thread(
            id = 3,
            name = "مریم احمدی",
            address = "+989121112233",
            snippet = "فردا ساعت ۶ می‌بینمت.",
        ),
        thread(
            id = 4,
            name = "Snapp",
            address = "SNAPP",
            snippet = "Your trip is complete. 236 T",
            kind = ThreadKind.SERVICE,
            unread = true,
        ),
        thread(
            id = 5,
            name = "Digikala",
            address = "DIGIKALA",
            snippet = "Your order #48213 has shipped.",
            kind = ThreadKind.SERVICE,
        ),
        thread(
            id = 6,
            name = null,
            address = "+989123456789",
            snippet = "Congratulations! You have won a prize.",
            kind = ThreadKind.UNKNOWN,
            unread = true,
        ),
        thread(
            id = 7,
            name = null,
            address = "+989120001111",
            snippet = "Win a free trip today.",
            kind = ThreadKind.UNKNOWN,
            blocked = true,
        ),
    )

    private val counts = mapOf(
        ThreadFilter.ALL to allThreads.count { !it.blocked },
        ThreadFilter.CONTACTS to allThreads.count {
            !it.blocked && it.kind != ThreadKind.UNKNOWN
        },
        ThreadFilter.UNKNOWN to allThreads.count {
            !it.blocked && it.kind == ThreadKind.UNKNOWN
        },
        ThreadFilter.BLOCKED to allThreads.count { it.blocked },
    )

    private fun thread(
        id: Long,
        name: String?,
        address: String,
        snippet: String,
        kind: ThreadKind = ThreadKind.CONTACT,
        unread: Boolean = false,
        blocked: Boolean = false,
    ) = ThreadSummary(
        threadId = id,
        address = address,
        displayName = name,
        snippet = snippet,
        date = now - id * 60_000,
        unread = unread,
        blocked = blocked,
        kind = kind,
    )

    private fun visible(filter: ThreadFilter, query: String): List<ThreadSummary> {
        val needle = query.trim()
        return allThreads
            .filter { thread ->
                when (filter) {
                    ThreadFilter.ALL -> !thread.blocked
                    ThreadFilter.CONTACTS -> !thread.blocked && thread.kind != ThreadKind.UNKNOWN
                    ThreadFilter.UNKNOWN -> !thread.blocked && thread.kind == ThreadKind.UNKNOWN
                    ThreadFilter.BLOCKED -> thread.blocked
                }
            }
            .filter { thread ->
                needle.isEmpty() ||
                    thread.snippet.contains(needle, ignoreCase = true) ||
                    thread.displayName?.contains(needle, ignoreCase = true) == true ||
                    thread.address.contains(needle, ignoreCase = true)
            }
    }

    private fun state(
        filter: ThreadFilter = ThreadFilter.ALL,
        query: String = "",
        searching: Boolean = false,
        threads: List<ThreadSummary> = visible(filter, query),
        selecting: Boolean = false,
        selected: Set<Long> = emptySet(),
    ) = MessagesUiState(
        filter = filter,
        query = query,
        threads = threads,
        counts = counts,
        searching = searching,
        loading = false,
        selecting = selecting,
        selected = selected,
    )

    private fun content(
        initial: MessagesUiState = state(),
        readOnly: Boolean = false,
        onEvent: (MessagesEvent) -> Unit = {},
        onMarkAllRead: () -> Unit = {},
        onEnterSelection: (Long?) -> Unit = {},
        onToggleSelection: (Long) -> Unit = {},
        onSelectAll: () -> Unit = {},
        onExitSelection: () -> Unit = {},
        onMarkSelectedRead: () -> Unit = {},
        onMarkSelectedUnread: () -> Unit = {},
        onBlockSelected: () -> Unit = {},
        onDeleteSelected: () -> Unit = {},
    ) {
        compose.setContent {
            var ui by remember { mutableStateOf(initial) }
            QuillTheme {
                MessagesScreen(
                    state = ui,
                    readOnly = readOnly,
                    onFilter = { filter ->
                        ui = ui.copy(
                            filter = filter,
                            threads = visible(filter, ui.query),
                        )
                    },
                    onSearch = { ui = ui.copy(searching = true) },
                    onQuery = { query ->
                        ui = ui.copy(
                            query = query,
                            threads = visible(ui.filter, query),
                        )
                    },
                    onCloseSearch = {
                        ui = ui.copy(
                            searching = false,
                            query = "",
                            threads = visible(ui.filter, ""),
                        )
                    },
                    onMarkAllRead = onMarkAllRead,
                    onEnterSelection = { id ->
                        ui = ui.copy(
                            selecting = true,
                            selected = if (id == null) emptySet() else setOf(id),
                        )
                        onEnterSelection(id)
                    },
                    onToggleSelection = { id ->
                        ui = ui.copy(
                            selected = if (id in ui.selected) {
                                ui.selected - id
                            } else {
                                ui.selected + id
                            },
                        )
                        onToggleSelection(id)
                    },
                    onSelectAll = {
                        val visibleIds = ui.threads.map { it.threadId }.toSet()
                        val allSelected = visibleIds.isNotEmpty() &&
                            ui.selected.containsAll(visibleIds)
                        ui = ui.copy(selected = if (allSelected) emptySet() else visibleIds)
                        onSelectAll()
                    },
                    onExitSelection = {
                        ui = ui.copy(selecting = false, selected = emptySet())
                        onExitSelection()
                    },
                    onMarkSelectedRead = onMarkSelectedRead,
                    onMarkSelectedUnread = onMarkSelectedUnread,
                    onBlockSelected = onBlockSelected,
                    onDeleteSelected = {
                        ui = ui.copy(selecting = false, selected = emptySet())
                        onDeleteSelected()
                    },
                    onEvent = { event ->
                        if (event == MessagesEvent.ClearSearch) {
                            ui = ui.copy(
                                searching = false,
                                query = "",
                                threads = visible(ui.filter, ""),
                            )
                        }
                        onEvent(event)
                    },
                    now = now,
                )
            }
        }
    }

    private fun emptyState() = state(threads = emptyList())

    @Test
    fun chipsShowCountsAndSwitchTheList() {
        content()

        compose.onNodeWithTag(chipTag(ThreadFilter.ALL)).assertTextContains("6")
        compose.onNodeWithTag(chipTag(ThreadFilter.CONTACTS)).assertTextContains("5")
        compose.onNodeWithTag(chipTag(ThreadFilter.UNKNOWN)).assertTextContains("1")
        compose.onNodeWithTag(chipTag(ThreadFilter.BLOCKED)).assertTextContains("1")
        compose.onNodeWithTag(threadTag(1)).assertExists()

        compose.onNodeWithTag(chipTag(ThreadFilter.UNKNOWN)).performClick()

        compose.onNodeWithText(
            "Messages from senders who are not in your contacts.",
        ).assertIsDisplayed()
        compose.onNodeWithTag(threadTag(1)).assertDoesNotExist()
        compose.onNodeWithTag(threadTag(6)).assertExists()
        compose.onNodeWithTag(threadTag(7)).assertDoesNotExist()
    }

    @Test
    fun threadRowsCarryUnreadAndMutedStateAndOpen() {
        val events = mutableListOf<MessagesEvent>()
        content(onEvent = { events += it })

        compose.onNodeWithTag(unreadDotTag(1), useUnmergedTree = true).assertExists()
        compose.onNodeWithTag(unreadDotTag(2), useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag(threadTag(1)).performClick()
        assertEquals(MessagesEvent.OpenThread(1), events.last())

        compose.onNodeWithTag(chipTag(ThreadFilter.BLOCKED)).performClick()

        compose.onNodeWithText(
            "Blocked senders never notify and stay out of All.",
        ).assertIsDisplayed()
        compose.onNodeWithContentDescription("Muted").assertExists()
        compose.onNodeWithTag(threadTag(7)).assertExists()
    }

    @Test
    fun emptyStateStartsAMessage() {
        val events = mutableListOf<MessagesEvent>()
        content(initial = emptyState(), onEvent = { events += it })

        compose.onNodeWithText("No messages").assertIsDisplayed()
        compose.onNodeWithText(
            "Messages you send and receive will appear here.",
        ).assertIsDisplayed()
        compose.onNodeWithText("Start a message").performClick()

        assertTrue(events.contains(MessagesEvent.NewMessage))
    }

    @Test
    fun readOnlyModeAsksForTheRoleInsteadOfComposing() {
        val events = mutableListOf<MessagesEvent>()
        content(initial = emptyState(), readOnly = true, onEvent = { events += it })

        compose.onNodeWithContentDescription("New message").performClick()

        assertEquals(listOf(MessagesEvent.RequestRole), events)
    }

    @Test
    fun noMatchEchoesTheQueryAndClears() {
        val events = mutableListOf<MessagesEvent>()
        val noMatch = state(
            query = "digikala",
            searching = true,
            threads = emptyList(),
        )
        content(initial = noMatch, onEvent = { events += it })

        compose.onNodeWithText("No results").assertIsDisplayed()
        compose.onNodeWithText(
            "Nothing matches «digikala». Try a name, number, or a word from the message.",
        ).assertIsDisplayed()
        compose.onNodeWithText("Clear search").performClick()

        assertTrue(events.contains(MessagesEvent.ClearSearch))
        compose.onNodeWithTag(chipTag(ThreadFilter.ALL)).assertExists()
    }

    @Test
    fun searchExpandsDebouncesAndFiltersInPlace() {
        content()

        compose.onNodeWithContentDescription("Search messages").performClick()
        compose.onNodeWithTag(SEARCH_FIELD_TAG).assertExists()
        compose.onNodeWithTag(chipTag(ThreadFilter.ALL)).assertDoesNotExist()

        compose.onNodeWithTag(SEARCH_FIELD_TAG).performTextInput("snapp")
        compose.onNodeWithTag(threadTag(4)).assertExists()
        compose.onNodeWithTag(threadTag(1)).assertDoesNotExist()

        compose.onNodeWithContentDescription("Close search").performClick()
        compose.onNodeWithTag(chipTag(ThreadFilter.ALL)).assertExists()
        compose.onNodeWithTag(threadTag(1)).assertExists()
    }

    @Test
    fun bottomBarDotOnlyShowsForUnreadInactiveMessages() {
        var current by mutableStateOf(QuillTab.HOME)
        var unread by mutableStateOf(true)
        compose.setContent {
            QuillTheme {
                QuillBottomBar(
                    current = current,
                    unread = unread,
                    onSelect = {},
                )
            }
        }

        compose.onNodeWithTag(MESSAGES_UNREAD_DOT, useUnmergedTree = true).assertExists()

        compose.runOnIdle { unread = false }
        compose.onNodeWithTag(MESSAGES_UNREAD_DOT, useUnmergedTree = true)
            .assertDoesNotExist()

        compose.runOnIdle {
            unread = true
            current = QuillTab.MESSAGES
        }
        compose.onNodeWithTag(MESSAGES_UNREAD_DOT, useUnmergedTree = true)
            .assertDoesNotExist()
    }

    @Test
    fun moreMenuOffersMarkAllReadAndSelectConversations() {
        var marked = 0
        var entered: Long? = 99L
        content(
            onMarkAllRead = { marked++ },
            onEnterSelection = { entered = it },
        )

        compose.onNodeWithContentDescription("More options").performClick()
        compose.onNodeWithText("Mark all as read").assertIsDisplayed()
        compose.onNodeWithText("Select conversations").assertIsDisplayed()
        compose.onNodeWithText("Mark all as read").performClick()
        assertEquals(1, marked)

        compose.onNodeWithContentDescription("More options").performClick()
        compose.onNodeWithText("Select conversations").performClick()
        assertEquals(null, entered)
        compose.onNodeWithText("0 selected").assertIsDisplayed()
        compose.onNodeWithText("Messages").assertDoesNotExist()
    }

    @Test
    fun longPressEntersSelectionWithThatRow() {
        var entered: Long? = null
        content(onEnterSelection = { entered = it })

        compose.onNodeWithTag(threadTag(2)).performTouchInput { longClick() }

        assertEquals(2L, entered)
        compose.onNodeWithText("1 selected").assertIsDisplayed()
        compose.onNodeWithTag(chipTag(ThreadFilter.ALL)).assertDoesNotExist()
        compose.onNodeWithContentDescription("New message").assertDoesNotExist()
        compose.onNodeWithContentDescription("Close selection").assertIsDisplayed()
        compose.onNodeWithContentDescription("Select all").assertIsDisplayed()
        compose.onNodeWithContentDescription("Mark read").assertIsDisplayed()
        compose.onNodeWithContentDescription("Mark unread").assertIsDisplayed()
        compose.onNodeWithContentDescription("Delete").assertIsDisplayed()
        compose.onNodeWithContentDescription("Block").assertDoesNotExist()
    }

    @Test
    fun emptySelectionDisablesActionsAndSelectAllToggles() {
        content(initial = state(selecting = true))

        compose.onNodeWithText("0 selected").assertIsDisplayed()
        compose.onNodeWithContentDescription("Close selection").assertIsDisplayed()
        compose.onNodeWithContentDescription("Mark read").assertIsNotEnabled()
        compose.onNodeWithContentDescription("Mark unread").assertIsNotEnabled()
        compose.onNodeWithContentDescription("Delete").assertIsNotEnabled()
        compose.onNodeWithContentDescription("Block").assertDoesNotExist()
        compose.onNodeWithContentDescription("Select all").performClick()

        compose.onNodeWithText("6 selected").assertIsDisplayed()
        compose.onNodeWithContentDescription("Deselect all").assertIsDisplayed().performClick()

        compose.onNodeWithText("0 selected").assertIsDisplayed()
        compose.onNodeWithContentDescription("Select all").assertIsDisplayed()
    }

    @Test
    fun blockShowsWhenEverySelectedThreadIsUnknownAndUnblocked() {
        content(
            initial = state(
                filter = ThreadFilter.UNKNOWN,
                selecting = true,
                selected = setOf(6),
            ),
        )

        compose.onNodeWithContentDescription("Block").assertIsDisplayed()
    }

    @Test
    fun blockHidesForMixedKnownAndUnknownSelection() {
        content(initial = state(selecting = true, selected = setOf(1, 6)))

        compose.onNodeWithContentDescription("Block").assertDoesNotExist()
    }

    @Test
    fun selectionRowClicksToggleInsteadOfOpening() {
        val events = mutableListOf<MessagesEvent>()
        val toggles = mutableListOf<Long>()
        content(
            initial = state(selecting = true, selected = setOf(1)),
            onEvent = { events += it },
            onToggleSelection = { toggles += it },
        )

        compose.onNodeWithTag(threadTag(2)).performClick()
        compose.onNodeWithText("2 selected").assertIsDisplayed()
        compose.onNodeWithTag(threadTag(1)).performClick()
        compose.onNodeWithText("1 selected").assertIsDisplayed()

        assertEquals(listOf(2L, 1L), toggles)
        assertTrue(events.isEmpty())
    }

    @Test
    fun closingSelectionRestoresTheSearchQuery() {
        var exited = 0
        val results = visible(ThreadFilter.ALL, "snapp")
        content(
            initial = state(
                query = "snapp",
                searching = true,
                threads = results,
                selecting = true,
                selected = setOf(4),
            ),
            onExitSelection = { exited++ },
        )

        compose.onNodeWithContentDescription("Close selection").performClick()

        assertEquals(1, exited)
        compose.onNodeWithTag(SEARCH_FIELD_TAG).assertExists().assertTextContains("snapp")
        compose.onNodeWithTag(threadTag(4)).assertExists()
    }

    @Test
    fun multiDeleteDialogUsesTheSelectedCountAndConfirms() {
        var deleted = 0
        content(
            initial = state(selecting = true, selected = setOf(1, 2)),
            onDeleteSelected = { deleted++ },
        )

        compose.onNodeWithContentDescription("Delete").performClick()
        compose.onNodeWithText("Delete 2 conversations?").assertIsDisplayed()
        compose.onNodeWithText(
            "This removes every message in these conversations from this phone. " +
                "Blocked senders stay blocked.",
        ).assertIsDisplayed()
        compose.onNodeWithTag(DELETE_CONFIRM_TAG).performClick()

        assertEquals(1, deleted)
    }
}

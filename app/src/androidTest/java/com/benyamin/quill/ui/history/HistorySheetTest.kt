package com.benyamin.quill.ui.history

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.benyamin.quill.data.model.BalanceEvent
import com.benyamin.quill.data.model.BalanceKind
import com.benyamin.quill.ui.format.groupByDay
import com.benyamin.quill.ui.theme.QuillTheme
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HistorySheetTest {
    @get:Rule
    val compose = createComposeRule()

    private val zone = ZoneId.of("Asia/Tehran")
    private val now = ZonedDateTime.of(2026, 12, 2, 20, 30, 0, 0, zone)
        .toInstant().toEpochMilli()

    private fun event(id: Long, at: Long, delta: Long, merchant: String?): BalanceEvent =
        BalanceEvent(
            id = id,
            bankId = "bank-melli",
            bankLabel = "Bank Melli",
            kind = BalanceKind.PURCHASE,
            deltaRial = delta,
            balanceRial = 15_260_000,
            merchant = merchant,
            account = null,
            occurredAt = at,
        )

    @Test
    fun groupsRenderAndTheListScrollsIndependently() {
        val events = (0 until 15).map { i ->
            event(i.toLong() + 1, now - i * 600_000L, -10_000, "Merchant $i")
        } + listOf(
            event(100, now - 25 * 3_600_000L, 50_000, "Refund"),
            event(101, now - 26 * 3_600_000L, 30_000, "Salary"),
        )
        val groups = groupByDay(events, now, zone)

        compose.setContent {
            QuillTheme {
                val hazeState = rememberHazeState()
                Box(Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxSize().hazeSource(hazeState))
                    HistorySheet(
                        bankLabel = "Bank Melli",
                        balanceRial = 15_260_000,
                        groups = groups,
                        hazeState = hazeState,
                        onDismiss = {},
                    )
                }
            }
        }

        compose.onNodeWithText("Balance history").assertIsDisplayed()
        compose.onNodeWithText("Bank Melli · 1,526 T").assertIsDisplayed()
        compose.onNodeWithText("TODAY").assertIsDisplayed()
        compose.onNodeWithText("−15 T").assertIsDisplayed()
        compose.onNodeWithText("Merchant 14").assertDoesNotExist()

        compose.onNodeWithTag("history-list").performScrollToNode(hasText("Merchant 14"))
        compose.onNodeWithText("Merchant 14").assertIsDisplayed()
        compose.onNodeWithTag("history-list").performScrollToNode(hasText("YESTERDAY"))
        compose.onNodeWithText("YESTERDAY").assertIsDisplayed()
        compose.onNodeWithText("+8 T").assertIsDisplayed()
    }

    @Test
    fun closeButtonDismissesTheOverlay() {
        var dismissed = 0
        compose.setContent {
            QuillTheme {
                val hazeState = rememberHazeState()
                Box(Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxSize().hazeSource(hazeState))
                    HistorySheet(
                        bankLabel = "Bank Melli",
                        balanceRial = 15_260_000,
                        groups = emptyList(),
                        hazeState = hazeState,
                        onDismiss = { dismissed++ },
                    )
                }
            }
        }

        compose.onNodeWithContentDescription("Close").performClick()

        assertEquals(1, dismissed)
    }
}

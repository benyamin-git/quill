package com.benyamin.quill.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.layout.onSizeChanged
import com.benyamin.quill.R
import com.benyamin.quill.ui.components.BalanceCard
import com.benyamin.quill.ui.components.BrandMark
import com.benyamin.quill.ui.components.CodeCard
import com.benyamin.quill.ui.components.MessageCard
import com.benyamin.quill.ui.components.QuietField
import com.benyamin.quill.ui.components.SectionHead
import com.benyamin.quill.ui.theme.QuillColors
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

@Composable
fun MainScreen(
    state: MainUiState,
    now: Long,
    onSettings: () -> Unit,
    onHistory: (String) -> Unit,
    onCopyCode: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val hazeState = rememberHazeState()
    Box(
        modifier
            .fillMaxSize()
            .background(QuillColors.Background),
    ) {
        QuietField(
            Modifier
                .fillMaxSize()
                .hazeSource(hazeState),
        )
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            Header(onSettings)
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                Spacer(Modifier.height(6.dp))
                if (state.balances.isEmpty()) {
                    Column(Modifier.padding(horizontal = 16.dp)) {
                        BalanceCard(
                            balance = null,
                            now = now,
                            hazeState = hazeState,
                            onHistory = {},
                        )
                    }
                } else if (state.balances.size == 1) {
                    Column(Modifier.padding(horizontal = 16.dp)) {
                        BalanceCard(
                            balance = state.balances[0],
                            now = now,
                            hazeState = hazeState,
                            onHistory = { onHistory(state.balances[0].bankId) },
                            modifier = Modifier.testTag("home-bank-single"),
                        )
                    }
                } else {
                    val listState = rememberLazyListState()
                    val cardWidth =
                        (LocalConfiguration.current.screenWidthDp.dp - 32.dp) * 0.84f
                    LazyRow(
                        state = listState,
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        flingBehavior = rememberSnapFlingBehavior(lazyListState = listState),
                    ) {
                        items(state.balances, key = { it.bankId }) { balance ->
                            BalanceCard(
                                balance = balance,
                                now = now,
                                hazeState = hazeState,
                                onHistory = { onHistory(balance.bankId) },
                                modifier = Modifier.width(cardWidth),
                            )
                        }
                    }
                }
                SectionHead(
                    "MESSAGES",
                    state.messageCount,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                if (state.messages.isEmpty()) {
                    Text(
                        "No messages yet",
                        fontSize = 14.sp,
                        color = QuillColors.Text2,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                    )
                } else {
                    MessageCap(state.messages, now)
                }
                Spacer(Modifier.height(16.dp))
            }
            Column(
                Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp),
            ) {
                CodeCard(
                    code = state.code,
                    now = now,
                    hazeState = hazeState,
                    onCopyCode = onCopyCode,
                )
            }
        }
    }
}

@Composable
private fun ColumnScope.MessageCap(messages: List<MessageUi>, now: Long) {
    var viewportHeight by remember { mutableIntStateOf(0) }
    var contentHeight by remember { mutableIntStateOf(0) }
    val overflowing = contentHeight > viewportHeight
    Box(
        Modifier
            .weight(1f, fill = false)
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .onSizeChanged { viewportHeight = it.height }
            .heightIn(max = 286.dp)
            .clipToBounds()
            .testTag("home-message-cap")
            .then(
                if (overflowing) {
                    Modifier
                        .graphicsLayer {
                            compositingStrategy = CompositingStrategy.Offscreen
                        }
                        .drawWithContent {
                            drawContent()
                            val fade = 32.dp.toPx().coerceAtMost(size.height)
                            if (fade > 0f) {
                                drawRect(
                                    brush = Brush.verticalGradient(
                                        colors = listOf(Color.Black, Color.Transparent),
                                        startY = size.height - fade,
                                        endY = size.height,
                                    ),
                                    blendMode = BlendMode.DstIn,
                                )
                            }
                        }
                } else {
                    Modifier
                },
            ),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .wrapContentHeight(align = Alignment.Top, unbounded = true)
                .onSizeChanged { contentHeight = it.height },
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            messages.forEach { message ->
                MessageCard(message, now)
            }
        }
    }
}

@Composable
private fun Header(onSettings: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(48.dp)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BrandMark()
        Box(
            Modifier
                .size(48.dp)
                .clickable(role = Role.Button, onClick = onSettings)
                .semantics { contentDescription = "Settings" },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_gear),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = QuillColors.Text2,
            )
        }
    }
}

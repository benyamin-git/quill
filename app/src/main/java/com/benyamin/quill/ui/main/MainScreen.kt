package com.benyamin.quill.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.benyamin.quill.R
import com.benyamin.quill.ui.components.BalanceCard
import com.benyamin.quill.ui.components.CodeCard
import com.benyamin.quill.ui.components.MessageCard
import com.benyamin.quill.ui.components.SectionHead
import com.benyamin.quill.ui.theme.QuillColors

@Composable
fun MainScreen(
    state: MainUiState,
    now: Long,
    onSettings: () -> Unit,
    onHistory: (String) -> Unit,
    onCopyCode: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scroll = rememberScrollState()
    Column(
        modifier
            .fillMaxSize()
            .background(QuillColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Header(onSettings)
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scroll),
        ) {
            Column(Modifier.padding(horizontal = 16.dp)) {
                Spacer(Modifier.height(6.dp))
                if (state.balances.isEmpty()) {
                    BalanceCard(balance = null, now = now, onHistory = {})
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.balances.forEach { balance ->
                            BalanceCard(
                                balance = balance,
                                now = now,
                                onHistory = { onHistory(balance.bankId) },
                            )
                        }
                    }
                }
                SectionHead("MESSAGES", state.messageCount)
                if (state.messages.isEmpty()) {
                    Text(
                        "No messages yet",
                        fontSize = 14.sp,
                        color = QuillColors.Text2,
                        modifier = Modifier.padding(vertical = 16.dp),
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.messages.take(3).forEach { message ->
                            MessageCard(message, now)
                        }
                    }
                    if (state.messageCount > 3) {
                        Spacer(Modifier.height(4.dp))
                        Box(
                            Modifier
                                .align(Alignment.CenterHorizontally)
                                .size(48.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_chevron_down),
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = QuillColors.Text2,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
        Column(Modifier.padding(horizontal = 16.dp)) {
            Text(
                "Only banks and saved contacts.",
                modifier = Modifier.fillMaxWidth(),
                fontSize = 12.sp,
                color = QuillColors.Text2,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            CodeCard(state.code, now, onCopyCode)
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
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(24.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(QuillColors.Primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_ku),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = QuillColors.OnPrimary,
                )
            }
            Spacer(Modifier.size(8.dp))
            Text(
                "Quill",
                fontSize = 20.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.4).sp,
                color = QuillColors.Text,
            )
        }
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

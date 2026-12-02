package com.benyamin.quill.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.benyamin.quill.R
import com.benyamin.quill.ui.format.formatT
import com.benyamin.quill.ui.format.updatedLabel
import com.benyamin.quill.ui.main.BalanceUi
import com.benyamin.quill.ui.theme.QuillColors
import java.time.ZoneId

@Composable
fun BalanceCard(
    balance: BalanceUi?,
    now: Long,
    onHistory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(QuillColors.Surface1)
            .border(1.dp, QuillColors.Line, CardShape),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("BALANCE", style = LabelStyle)
                if (balance != null) {
                    Text(balance.bankLabel, fontSize = 12.sp, color = QuillColors.Text2)
                }
            }
            Spacer(Modifier.height(12.dp))
            if (balance == null) {
                Text("—", fontSize = 32.sp, color = QuillColors.Text2)
                Spacer(Modifier.height(8.dp))
                Text(
                    "No balance message yet",
                    fontSize = 12.sp,
                    color = QuillColors.Text2,
                    modifier = Modifier.padding(end = 48.dp),
                )
            } else {
                Text(
                    text = buildAnnotatedString {
                        append(formatT(balance.balanceRial).removeSuffix(" T"))
                        withStyle(
                            SpanStyle(
                                color = QuillColors.Primary,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 0.sp,
                            ),
                        ) {
                            append(" T")
                        }
                    },
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.64).sp,
                    color = QuillColors.Text,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    updatedLabel(now, balance.occurredAt, ZoneId.systemDefault()),
                    fontSize = 12.sp,
                    color = QuillColors.Text2,
                    modifier = Modifier.padding(end = 48.dp),
                )
            }
        }
        if (balance != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp)
                    .size(48.dp)
                    .clickable(role = Role.Button, onClick = onHistory)
                    .semantics { contentDescription = "Balance history" },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(ButtonShape)
                        .background(QuillColors.Surface3)
                        .border(1.dp, QuillColors.Line, ButtonShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_history),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = QuillColors.Text2,
                    )
                }
            }
        }
    }
}

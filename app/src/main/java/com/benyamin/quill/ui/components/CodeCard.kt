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
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.benyamin.quill.R
import com.benyamin.quill.ui.format.codeAge
import com.benyamin.quill.ui.format.formatT
import com.benyamin.quill.ui.main.CodeUi
import com.benyamin.quill.ui.theme.PersianFamily
import com.benyamin.quill.ui.theme.QuillColors
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.delay

@Composable
fun CodeCard(
    code: CodeUi?,
    now: Long,
    hazeState: HazeState,
    onCopyCode: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    var copied by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) {
            delay(2_000)
            copied = false
        }
    }
    GlassPanel(
        hazeState = hazeState,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    enabled = code != null,
                    role = Role.Button,
                    onClick = {
                        if (code != null) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onCopyCode(code.code)
                            copied = true
                        }
                    },
                )
                .semantics {
                    if (code != null) contentDescription = "Copy code ${code.code}"
                }
                .padding(16.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("LATEST CODE", style = LabelStyle)
                if (code != null) {
                    Text(codeAge(now, code.occurredAt), fontSize = 12.sp, color = QuillColors.Text2)
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    code?.code ?: "—",
                    fontSize = 32.sp,
                    lineHeight = 32.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.92.sp,
                    color = if (code == null) QuillColors.Text2 else QuillColors.Primary,
                )
                Box(
                    Modifier
                        .size(36.dp)
                        .clip(ButtonShape)
                        .background(QuillColors.GlassTile)
                        .border(1.dp, QuillColors.Line, ButtonShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_copy),
                        contentDescription = null,
                        modifier = Modifier.size(17.dp),
                        tint = if (code == null) QuillColors.Outline else QuillColors.Text2,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (code == null) {
                    Text(
                        "No code yet",
                        modifier = Modifier.weight(1f),
                        fontSize = 12.sp,
                        color = QuillColors.Text2,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else {
                    Text(
                        sourceLine(code),
                        modifier = Modifier.weight(1f),
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.Medium,
                        color = QuillColors.Text2,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        if (copied) "Copied" else "Tap to copy",
                        fontSize = 12.sp,
                        color = QuillColors.Text2,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

/**
 * A single line keeps a long merchant or sender from pushing the tap hint
 * onto a second row; the card ellipsizes instead.
 */
private fun sourceLine(code: CodeUi): AnnotatedString = buildAnnotatedString {
    val bankFamily = if (code.bankLabel.any { it in '\u0600'..'\u06FF' }) {
        PersianFamily
    } else {
        null
    }
    withStyle(SpanStyle(fontFamily = bankFamily)) { append(code.bankLabel) }
    code.merchant?.takeIf { it.isNotBlank() }?.let {
        withStyle(SpanStyle(fontSize = 12.sp, fontWeight = FontWeight.Normal)) {
            append(" · ")
        }
        withStyle(SpanStyle(fontFamily = PersianFamily)) { append(it) }
    }
    code.amountRial?.let {
        withStyle(SpanStyle(fontSize = 12.sp, fontWeight = FontWeight.Normal)) {
            append(" · " + formatT(it))
        }
    }
}

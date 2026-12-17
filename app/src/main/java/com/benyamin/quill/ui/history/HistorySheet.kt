package com.benyamin.quill.ui.history

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.benyamin.quill.R
import com.benyamin.quill.data.model.BalanceEvent
import com.benyamin.quill.ui.format.DayGroup
import com.benyamin.quill.ui.format.clockTime
import com.benyamin.quill.ui.format.formatSignedT
import com.benyamin.quill.ui.format.formatT
import com.benyamin.quill.ui.theme.PersianFamily
import com.benyamin.quill.ui.theme.QuillColors
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import java.time.ZoneId

@Composable
fun HistorySheet(
    bankLabel: String,
    balanceRial: Long,
    groups: List<DayGroup>,
    hazeState: HazeState,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onDismiss)
    val sheetShape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
    val style = remember {
        val saturation = ColorMatrix().apply { setToSaturation(1.15f) }
        HazeBlurStyle {
            blurRadius(9.dp)
            colorEffects(
                listOf(
                    HazeColorEffect.colorFilter(ColorFilter.colorMatrix(saturation)),
                    HazeColorEffect.tint(QuillColors.GlassSheet),
                ),
            )
            fallbackColorEffect(HazeColorEffect.tint(QuillColors.Surface3.copy(alpha = 0.96f)))
            noiseFactor(0f)
        }
    }
    Box(modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(onDismiss) {
                    detectTapGestures(onTap = { onDismiss() })
                },
        )
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.81f)
                .shadow(
                    elevation = QuillColors.GlassLift,
                    shape = sheetShape,
                    clip = false,
                    ambientColor = QuillColors.GlassShadow,
                    spotColor = QuillColors.GlassShadow,
                )
                .clip(sheetShape)
                .hazeBlur(input = HazeInput.Sources(hazeState), style = style)
                .drawBehind {
                    // CSS linear-gradient(160deg, rgba(255,255,255,0.03), transparent 46%)
                    val direction = Offset(0.342f, 0.9397f)
                    val length = size.width * direction.x + size.height * direction.y
                    val center = Offset(size.width / 2f, size.height / 2f)
                    drawRect(
                        Brush.linearGradient(
                            colorStops = arrayOf(
                                0f to QuillColors.GlassSheen,
                                0.46f to Color.Transparent,
                            ),
                            start = center - direction * (length / 2f),
                            end = center + direction * (length / 2f),
                        ),
                    )
                }
                .border(1.dp, QuillColors.GlassBorder, sheetShape)
                .drawWithContent {
                    drawContent()
                    drawLine(
                        color = QuillColors.GlassEdge,
                        start = Offset(0f, 0f),
                        end = Offset(size.width, 0f),
                        strokeWidth = 1.dp.toPx(),
                    )
                }
                .pointerInput(Unit) { detectTapGestures() }
                .navigationBarsPadding()
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(8.dp))
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .width(36.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(QuillColors.Gesture),
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Balance history",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp,
                    color = QuillColors.Text,
                )
                Box(
                    Modifier
                        .size(48.dp)
                        .clickable(role = Role.Button, onClick = onDismiss)
                        .semantics { contentDescription = "Close" },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = QuillColors.Text2,
                    )
                }
            }
            Text(
                "$bankLabel · ${formatT(balanceRial)}",
                modifier = Modifier.padding(top = 4.dp),
                fontSize = 12.sp,
                color = QuillColors.Text2,
            )
            LazyColumn(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("history-list"),
                contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
            ) {
                groups.forEach { group ->
                    item(key = "day-${group.label}") { DayHead(group) }
                    items(group.events, key = { it.id }) { event -> BalanceRow(event) }
                }
            }
        }
    }
}

@Composable
private fun DayHead(group: DayGroup) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 16.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                group.label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 1.44.sp,
                color = QuillColors.Text2,
            )
            Text(
                formatSignedT(group.deltaRial),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = signedColor(group.deltaRial),
            )
        }
        HorizontalDivider(color = QuillColors.Line)
    }
}

@Composable
private fun BalanceRow(event: BalanceEvent) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            val name = event.merchant ?: event.bankLabel
            Column(Modifier.weight(1f)) {
                Text(
                    name,
                    fontFamily = if (name.any { it.code in 0x0600..0x06FF }) {
                        PersianFamily
                    } else {
                        null
                    },
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = QuillColors.Text,
                )
                Text(
                    clockTime(event.occurredAt, ZoneId.systemDefault()),
                    modifier = Modifier.padding(top = 2.dp),
                    fontSize = 12.sp,
                    color = QuillColors.Text2,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    formatSignedT(event.deltaRial),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = signedColor(event.deltaRial),
                )
                Text(
                    formatT(event.balanceRial),
                    modifier = Modifier.padding(top = 2.dp),
                    fontSize = 12.sp,
                    color = QuillColors.Text2,
                )
            }
        }
        HorizontalDivider(color = QuillColors.LineSoft)
    }
}

private fun signedColor(deltaRial: Long): Color = when {
    deltaRial > 0 -> QuillColors.Profit
    deltaRial < 0 -> QuillColors.Loss
    else -> QuillColors.Text2
}

package com.benyamin.quill.ui.messages.components

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.benyamin.quill.R
import com.benyamin.quill.ui.components.LabelStyle
import com.benyamin.quill.ui.messages.SimChoice
import com.benyamin.quill.ui.theme.QuillColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SimPickerSheet(
    choices: List<SimChoice>,
    selectedSubId: Int?,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
        containerColor = QuillColors.Surface1,
        contentColor = QuillColors.Text,
        scrimColor = Color.Black.copy(alpha = 0.64f),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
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
            Spacer(Modifier.height(16.dp))
            Text("SEND FROM", style = LabelStyle)
            Spacer(Modifier.height(8.dp))
            choices.forEach { choice ->
                val active = choice.subId == selectedSubId
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(role = Role.Button) { onSelect(choice.subId) }
                        .semantics {
                            selected = active
                            contentDescription = choice.label
                        }
                        .testTag(simOptionTag(choice.subId))
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_phone),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = QuillColors.Text2,
                    )
                    Text(
                        choice.label,
                        modifier = Modifier.weight(1f),
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                        color = QuillColors.Text,
                    )
                    if (active) {
                        Icon(
                            painter = painterResource(R.drawable.ic_check),
                            contentDescription = "Selected",
                            modifier = Modifier.size(16.dp),
                            tint = QuillColors.Primary,
                        )
                    }
                }
            }
        }
    }
}

fun simOptionTag(subId: Int): String = "sim-option-$subId"

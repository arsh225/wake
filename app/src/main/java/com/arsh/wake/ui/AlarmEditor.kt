package com.arsh.wake.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arsh.wake.data.Alarm
import com.arsh.wake.data.Difficulty
import com.arsh.wake.data.Mission
import com.arsh.wake.ui.theme.Amber
import com.arsh.wake.ui.theme.Coral
import com.arsh.wake.ui.theme.Ink
import com.arsh.wake.ui.theme.InkElevated
import com.arsh.wake.ui.theme.TextMuted
import com.arsh.wake.ui.theme.TextPrimary
import java.time.LocalTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmEditor(
    initial: Alarm?,
    use24h: Boolean,
    onDismiss: () -> Unit,
    onSave: (Alarm) -> Unit,
    onDelete: (Alarm) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val start = remember {
        initial?.let { LocalTime.of(it.hour, it.minute) }
            ?: LocalTime.now().plusHours(1).withMinute(0).withSecond(0).withNano(0)
    }
    val timeState = rememberTimePickerState(
        initialHour = start.hour,
        initialMinute = start.minute,
        is24Hour = use24h,
    )
    var days by remember { mutableStateOf(initial?.days ?: emptySet<Int>()) }
    var mission by remember { mutableStateOf(initial?.mission ?: Mission.MATH) }
    var difficulty by remember { mutableStateOf(initial?.difficulty ?: Difficulty.MEDIUM) }
    var label by remember { mutableStateOf(initial?.label ?: "") }
    var snooze by remember { mutableStateOf(initial?.snoozeEnabled ?: true) }
    var theme by remember { mutableStateOf(initial?.theme ?: 0) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = InkElevated,
        dragHandle = { BottomSheetDefaults.DragHandle(color = Color.White.copy(alpha = 0.18f)) },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .navigationBarsPadding()
                .imePadding(),
        ) {
            Text(
                if (initial == null) "New alarm" else "Edit alarm",
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Wake up on your terms.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted,
            )
            Spacer(Modifier.height(12.dp))
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                TimeInput(state = timeState)
            }
            Spacer(Modifier.height(20.dp))

            SectionLabel("Repeat")
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Alarm.DAY_LABELS.forEachIndexed { index, short ->
                    val day = index + 1
                    DayChip(
                        short = short.take(1),
                        full = short,
                        selected = day in days,
                        onClick = { days = if (day in days) days - day else days + day },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                when {
                    days.isEmpty() -> "Rings once"
                    days.size == 7 -> "Every day"
                    days == Alarm.WEEKDAYS -> "Weekdays"
                    days == Alarm.WEEKEND -> "Weekends"
                    else -> "Custom schedule"
                },
                style = MaterialTheme.typography.labelMedium,
                color = TextMuted,
            )
            Spacer(Modifier.height(20.dp))

            SectionLabel("Mission")
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Mission.entries.forEach { option ->
                    ChoicePill(
                        selected = mission == option,
                        onClick = { mission = option },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(option.icon(), contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(option.title, fontSize = 13.sp)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))

            SectionLabel("Difficulty")
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Difficulty.entries.forEach { option ->
                    ChoicePill(
                        selected = difficulty == option,
                        onClick = { difficulty = option },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(option.title, fontSize = 13.sp)
                    }
                }
            }
            Spacer(Modifier.height(20.dp))

            SectionLabel("Alarm background")
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AlarmThemes.forEachIndexed { index, option ->
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(option.glow.copy(alpha = 0.9f), option.top)
                                    )
                                )
                                .clickable { theme = index }
                                .border(
                                    if (theme == index) 2.dp else 1.dp,
                                    if (theme == index) Amber else Color.White.copy(alpha = 0.14f),
                                    CircleShape,
                                ),
                        )
                        Spacer(Modifier.height(5.dp))
                        Text(
                            option.name,
                            fontSize = 10.sp,
                            color = if (theme == index) Amber else TextMuted,
                        )
                    }
                }
            }
            Spacer(Modifier.height(20.dp))

            OutlinedTextField(
                value = label,
                onValueChange = { label = it.take(32) },
                label = { Text("Label (optional)") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Amber,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.10f),
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    cursorColor = Amber,
                    focusedLabelColor = Amber,
                    unfocusedLabelColor = TextMuted,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))

            Row(
                Modifier.fillMaxWidth().padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Allow snooze", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text("One 5-minute snooze per ring", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                }
                Switch(
                    checked = snooze,
                    onCheckedChange = { snooze = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Ink,
                        checkedTrackColor = Amber,
                        uncheckedThumbColor = TextMuted,
                        uncheckedTrackColor = Color.White.copy(alpha = 0.07f),
                        uncheckedBorderColor = Color.White.copy(alpha = 0.12f),
                    ),
                )
            }
            Spacer(Modifier.height(12.dp))

            Button(
                onClick = {
                    onSave(
                        Alarm(
                            id = initial?.id ?: System.currentTimeMillis(),
                            hour = timeState.hour,
                            minute = timeState.minute,
                            days = days,
                            label = label.trim(),
                            mission = mission,
                            difficulty = difficulty,
                            enabled = initial?.enabled ?: true,
                            snoozeEnabled = snooze,
                            theme = theme,
                            nextTriggerAt = null,
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Amber, contentColor = Ink),
            ) {
                Text("Save alarm", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }

            if (initial != null) {
                TextButton(
                    onClick = { onDelete(initial) },
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 12.dp),
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = Coral, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Delete alarm", color = Coral, fontSize = 14.sp)
                }
            } else {
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = TextMuted,
        letterSpacing = 1.5.sp,
    )
}

@Composable
private fun DayChip(
    short: String,
    full: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val background by animateColorAsState(
        if (selected) Amber else Color.White.copy(alpha = 0.05f),
        label = "dayBg",
    )
    val foreground by animateColorAsState(
        if (selected) Ink else TextMuted,
        label = "dayFg",
    )
    Box(
        modifier
            .height(40.dp)
            .clip(CircleShape)
            .background(background)
            .clickable(onClick = onClick)
            .semantics { contentDescription = full },
        contentAlignment = Alignment.Center,
    ) {
        Text(short, color = foreground, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
    }
}

@Composable
private fun ChoicePill(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val border by animateColorAsState(
        if (selected) Amber.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.08f),
        label = "pillBorder",
    )
    val background by animateColorAsState(
        if (selected) Amber.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.035f),
        label = "pillBg",
    )
    val foreground by animateColorAsState(
        if (selected) Amber else TextMuted,
        label = "pillFg",
    )
    androidx.compose.material3.Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = background,
        border = BorderStroke(1.dp, border),
        contentColor = foreground,
    ) {
        Row(
            Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

private fun Mission.icon() = when (this) {
    Mission.MATH -> Icons.Rounded.Calculate
    Mission.TYPE -> Icons.Rounded.Keyboard
    Mission.SHAKE -> Icons.Rounded.Vibration
}

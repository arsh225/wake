package com.arsh.wake.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arsh.wake.data.Alarm
import com.arsh.wake.data.Weather
import com.arsh.wake.ui.theme.Amber
import com.arsh.wake.ui.theme.Ink
import com.arsh.wake.ui.theme.InkCard
import com.arsh.wake.ui.theme.Mint
import com.arsh.wake.ui.theme.TextMuted
import com.arsh.wake.ui.theme.TextPrimary
import kotlinx.coroutines.delay

private val AlarmClockStyle = TextStyle(
    fontSize = 58.sp,
    fontWeight = FontWeight.Light,
    fontFeatureSettings = "tnum",
)

@Composable
fun AlarmScreen(
    alarm: Alarm?,
    use24h: Boolean,
    weather: Weather?,
    onSolved: () -> Unit,
    onSnooze: (Long) -> Unit,
) {
    var solved by remember { mutableStateOf(false) }
    val scale = remember { Animatable(0.6f) }
    val theme = alarmTheme(alarm?.theme ?: 0)

    BackHandler(enabled = !solved) { /* Mission first. */ }

    LaunchedEffect(solved) {
        if (solved) {
            scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
            delay(900)
            onSolved()
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(theme.top, Ink, Ink)))
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(520.dp)
                .background(Brush.radialGradient(listOf(theme.glow.copy(alpha = 0.22f), Color.Transparent)))
        )
        AnimatedContent(
            targetState = solved,
            transitionSpec = { fadeIn(tween(400)) togetherWith fadeOut(tween(180)) },
            label = "alarmState",
        ) { done ->
            if (done) {
                SolvedContent(scale.value, weather)
            } else if (alarm == null) {
                MissingAlarm(onClose = onSolved)
            } else {
                RingingContent(
                    alarm = alarm,
                    use24h = use24h,
                    onSolved = { solved = true },
                    onSnooze = { onSnooze(alarm.id) },
                )
            }
        }
    }
}

@Composable
private fun RingingContent(
    alarm: Alarm,
    use24h: Boolean,
    onSolved: () -> Unit,
    onSnooze: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(alarm.clockText(use24h), style = AlarmClockStyle, color = TextPrimary)
                    if (!use24h) {
                        Text(
                            alarm.amPm,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextMuted,
                            modifier = Modifier.padding(start = 6.dp, bottom = 10.dp),
                        )
                    }
                }
                Text(
                    alarm.label.ifBlank { "Time to wake up" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted,
                )
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = Amber.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, Amber.copy(alpha = 0.3f)),
            ) {
                Text(
                    "${alarm.mission.title} · ${alarm.difficulty.title}",
                    style = MaterialTheme.typography.labelMedium,
                    color = Amber,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                )
            }
        }
        Spacer(Modifier.height(28.dp))
        Surface(
            modifier = Modifier.fillMaxWidth().weight(1f),
            shape = RoundedCornerShape(32.dp),
            color = InkCard.copy(alpha = 0.82f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f)),
        ) {
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                when (alarm.mission) {
                    com.arsh.wake.data.Mission.MATH -> MathMission(alarm.difficulty, onSolved)
                    com.arsh.wake.data.Mission.TYPE -> TypingMission(alarm.difficulty, onSolved)
                    com.arsh.wake.data.Mission.SHAKE -> ShakeMission(alarm.difficulty, onSolved)
                }
            }
        }
        if (alarm.snoozeEnabled) {
            Spacer(Modifier.height(16.dp))
            OutlinedButton(
                onClick = onSnooze,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, Amber.copy(alpha = 0.45f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Amber),
            ) {
                Icon(Icons.Rounded.Snooze, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Snooze 5 minutes", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            }
        } else {
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SolvedContent(scale: Float, weather: Weather?) {
    Column(
        Modifier.fillMaxSize().systemBarsPadding().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
    ) {
        Box(
            Modifier
                .size(116.dp)
                .graphicsLayer { scaleX = scale; scaleY = scale }
                .background(Mint.copy(alpha = 0.12f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = Mint, modifier = Modifier.size(56.dp))
        }
        Spacer(Modifier.height(26.dp))
        Text("Good morning.", style = MaterialTheme.typography.displayMedium, color = TextPrimary)
        Spacer(Modifier.height(8.dp))
        Text(
            "Alarm dismissed. Go win the day.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextMuted,
            textAlign = TextAlign.Center,
        )
        if (weather != null) {
            Spacer(Modifier.height(18.dp))
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.White.copy(alpha = 0.05f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.07f)),
            ) {
                Text(
                    "${weather.tempC}° · ${weather.city}",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                )
            }
        }
    }
}

@Composable
private fun MissingAlarm(onClose: () -> Unit) {
    Column(
        Modifier.fillMaxSize().systemBarsPadding().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
    ) {
        Text("This alarm is gone.", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
        Spacer(Modifier.height(8.dp))
        Text("It was deleted while ringing.", style = MaterialTheme.typography.bodyMedium, color = TextMuted)
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onClose,
            colors = ButtonDefaults.buttonColors(containerColor = Amber, contentColor = Ink),
        ) {
            Text("Close", fontWeight = FontWeight.Bold)
        }
    }
}

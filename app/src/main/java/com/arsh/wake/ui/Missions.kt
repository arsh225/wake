package com.arsh.wake.ui

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arsh.wake.data.Difficulty
import com.arsh.wake.ui.theme.Amber
import com.arsh.wake.ui.theme.Coral
import com.arsh.wake.ui.theme.TextMuted
import com.arsh.wake.ui.theme.TextPrimary
import kotlin.math.abs
import kotlin.random.Random

private data class MathProblem(val text: String, val answer: Int)

@Composable
fun MathMission(difficulty: Difficulty, onSolved: () -> Unit) {
    var problem by remember(difficulty) { mutableStateOf(newProblem(difficulty)) }
    var input by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current

    fun submit() {
        if (input.toIntOrNull() == problem.answer) {
            onSolved()
        } else {
            error = true
            input = ""
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("SOLVE TO STOP", style = MaterialTheme.typography.labelMedium, color = TextMuted, letterSpacing = 2.sp)
        Spacer(Modifier.height(18.dp))
        Text(
            problem.text,
            fontSize = 44.sp,
            fontWeight = FontWeight.Light,
            color = Amber,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(22.dp))
        OutlinedTextField(
            value = input,
            onValueChange = {
                input = it.filter(Char::isDigit).take(5)
                error = false
            },
            singleLine = true,
            textStyle = MaterialTheme.typography.displayMedium.copy(textAlign = TextAlign.Center),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { submit() }),
            isError = error,
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Amber,
                unfocusedBorderColor = Color.White.copy(alpha = 0.12f),
                errorBorderColor = Coral,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                cursorColor = Amber,
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        if (error) {
            Spacer(Modifier.height(8.dp))
            Text("Not quite. Try again.", style = MaterialTheme.typography.labelMedium, color = Coral)
        }
        Spacer(Modifier.height(18.dp))
        Button(
            onClick = { submit() },
            enabled = input.isNotEmpty(),
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Amber, contentColor = Color(0xFF07090E)),
        ) {
            Text("Unlock", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
    }
}

@Composable
fun TypingMission(difficulty: Difficulty, onSolved: () -> Unit) {
    var target by remember(difficulty) { mutableStateOf(PHRASES.getValue(difficulty).random()) }
    var input by remember { mutableStateOf("") }
    val matches = input.trim().replace(Regex("\\s+"), " ").equals(target, ignoreCase = true)

    LaunchedEffect(matches) {
        if (matches) onSolved()
    }

    val typed = input.trim()
    val common = target.commonPrefixWith(typed, ignoreCase = true)
    val prompt = buildAnnotatedString {
        withStyle(SpanStyle(color = Amber)) { append(target.substring(0, common.length)) }
        withStyle(SpanStyle(color = TextMuted)) { append(target.substring(common.length)) }
    }

    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("TYPE IT EXACTLY", style = MaterialTheme.typography.labelMedium, color = TextMuted, letterSpacing = 2.sp)
        Spacer(Modifier.height(18.dp))
        Text(
            prompt,
            fontSize = 22.sp,
            fontWeight = FontWeight.Medium,
            lineHeight = 32.sp,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(22.dp))
        OutlinedTextField(
            value = input,
            onValueChange = { input = it.take(target.length + 8) },
            singleLine = true,
            placeholder = { Text("Start typing…", color = TextMuted) },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Text,
                capitalization = androidx.compose.ui.text.input.KeyboardCapitalization.None,
                autoCorrectEnabled = false,
                imeAction = ImeAction.Done,
            ),
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Amber,
                unfocusedBorderColor = Color.White.copy(alpha = 0.12f),
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                cursorColor = Amber,
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))
        Text(
            "${common.length} / ${target.length}",
            style = MaterialTheme.typography.labelMedium,
            color = TextMuted,
        )
    }
}

@Composable
fun ShakeMission(difficulty: Difficulty, onSolved: () -> Unit) {
    val required = when (difficulty) {
        Difficulty.EASY -> 10
        Difficulty.MEDIUM -> 20
        Difficulty.HARD -> 35
    }
    var count by remember { mutableIntStateOf(0) }
    val context = LocalContext.current

    DisposableEffect(Unit) {
        val manager = context.getSystemService(SensorManager::class.java)
        val sensor = manager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        var lastShake = 0L
        var lastX = 0f
        var lastY = 0f
        var lastZ = 0f
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]
                val delta = abs(x - lastX) + abs(y - lastY) + abs(z - lastZ)
                lastX = x
                lastY = y
                lastZ = z
                val now = SystemClock.elapsedRealtime()
                if (delta > 13f && now - lastShake > 140) {
                    lastShake = now
                    count = (count + 1).coerceAtMost(required)
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        manager?.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
        onDispose { manager?.unregisterListener(listener) }
    }

    LaunchedEffect(count) {
        if (count >= required) onSolved()
    }

    val progress by animateFloatAsState(
        targetValue = count / required.toFloat(),
        animationSpec = spring(dampingRatio = 0.65f),
        label = "shakeProgress",
    )

    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("SHAKE TO STOP", style = MaterialTheme.typography.labelMedium, color = TextMuted, letterSpacing = 2.sp)
        Spacer(Modifier.height(22.dp))
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(190.dp)) {
            Canvas(Modifier.size(190.dp)) {
                val stroke = 10.dp.toPx()
                drawCircle(
                    color = Color.White.copy(alpha = 0.07f),
                    style = Stroke(width = stroke),
                )
                drawArc(
                    color = Amber,
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                    topLeft = Offset(stroke / 2, stroke / 2),
                    size = size.copy(width = size.width - stroke, height = size.height - stroke),
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    Icons.Rounded.Vibration,
                    contentDescription = null,
                    tint = Amber,
                    modifier = Modifier.size(42.dp),
                )
                Spacer(Modifier.height(8.dp))
                Text("$count / $required", fontSize = 24.sp, fontWeight = FontWeight.Light, color = TextPrimary)
            }
        }
        Spacer(Modifier.height(18.dp))
        Text(
            "Shake your phone firmly until the ring closes.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
    }
}

private fun newProblem(difficulty: Difficulty): MathProblem = when (difficulty) {
    Difficulty.EASY -> {
        val a = Random.nextInt(2, 10)
        val b = Random.nextInt(2, 10)
        MathProblem("$a + $b", a + b)
    }

    Difficulty.MEDIUM -> if (Random.nextBoolean()) {
        val a = Random.nextInt(11, 40)
        val b = Random.nextInt(11, 40)
        MathProblem("$a + $b", a + b)
    } else {
        val a = Random.nextInt(3, 10)
        val b = Random.nextInt(3, 10)
        MathProblem("$a × $b", a * b)
    }

    Difficulty.HARD -> {
        val a = Random.nextInt(6, 20)
        val b = Random.nextInt(6, 20)
        val c = Random.nextInt(2, 30)
        MathProblem("$a × $b + $c", a * b + c)
    }
}

private val PHRASES = mapOf(
    Difficulty.EASY to listOf(
        "I am awake",
        "Rise and shine",
        "Up and at them",
        "Eyes open now",
    ),
    Difficulty.MEDIUM to listOf(
        "The early bird catches the worm",
        "Discipline beats motivation today",
        "I choose the harder right over the easier wrong",
        "Today begins the moment I stand up",
    ),
    Difficulty.HARD to listOf(
        "Discipline is choosing between what you want now and what you want most",
        "The future depends on what you do today so get out of bed and begin",
        "Small daily improvements are the key to staggering long term results",
        "You do not rise to the level of your goals you fall to the level of your systems",
    ),
)

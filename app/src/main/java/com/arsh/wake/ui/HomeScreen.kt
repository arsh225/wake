package com.arsh.wake.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arsh.wake.data.Alarm
import com.arsh.wake.data.Weather
import com.arsh.wake.ui.theme.Amber
import com.arsh.wake.ui.theme.Coral
import com.arsh.wake.ui.theme.Ink
import com.arsh.wake.ui.theme.InkCard
import com.arsh.wake.ui.theme.Mint
import com.arsh.wake.ui.theme.TextMuted
import com.arsh.wake.ui.theme.TextPrimary
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.max

private val ClockStyle = TextStyle(
    fontWeight = FontWeight.Light,
    fontSize = 34.sp,
    fontFeatureSettings = "tnum",
)

@Composable
fun HomeScreen(
    alarms: List<Alarm>,
    now: Long,
    use24h: Boolean,
    weather: Weather?,
    weatherEnabled: Boolean,
    notificationsAllowed: Boolean,
    exactAlarmAllowed: Boolean,
    fullScreenAllowed: Boolean,
    onToggle24h: (Boolean) -> Unit,
    onToggleWeather: () -> Unit,
    onEnableNotifications: () -> Unit,
    onEnableExactAlarm: () -> Unit,
    onEnableFullScreen: () -> Unit,
    onToggle: (Alarm) -> Unit,
    onEdit: (Alarm) -> Unit,
    onNew: () -> Unit,
) {
    val zone = ZoneId.systemDefault()
    val current = Instant.ofEpochMilli(now).atZone(zone)
    val clockFormat = DateTimeFormatter.ofPattern(if (use24h) "HH:mm" else "h:mm")
    val ampmFormat = DateTimeFormatter.ofPattern("a", Locale.getDefault())
    val dateFormat = DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault())
    val next = alarms
        .filter { it.enabled && it.nextTriggerAt != null }
        .minByOrNull { it.nextTriggerAt ?: Long.MAX_VALUE }

    WakeBackground {
        Scaffold(
            containerColor = Color.Transparent,
            floatingActionButton = {
                Surface(
                    onClick = onNew,
                    shape = RoundedCornerShape(50),
                    color = Amber,
                    contentColor = Ink,
                    shadowElevation = 14.dp,
                ) {
                    Row(
                        Modifier.padding(horizontal = 22.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("New alarm", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    }
                }
            },
        ) { padding ->
            LazyColumn(
                modifier = Modifier.padding(padding),
                contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 18.dp, bottom = 120.dp),
            ) {
                item {
                    Header(current.hour)
                    Spacer(Modifier.height(26.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            current.format(clockFormat),
                            style = MaterialTheme.typography.displayLarge,
                            color = TextPrimary,
                        )
                        if (!use24h) {
                            Text(
                                current.format(ampmFormat),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextMuted,
                                modifier = Modifier.padding(start = 6.dp, bottom = 14.dp),
                            )
                        }
                    }
                    Text(
                        current.format(dateFormat),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted,
                    )
                    Spacer(Modifier.height(18.dp))
                    NextAlarmPill(next, now, use24h)
                    if (weather != null) {
                        Spacer(Modifier.height(8.dp))
                        WeatherPill(weather)
                    }
                    Spacer(Modifier.height(22.dp))
                }

                if (!notificationsAllowed || !exactAlarmAllowed || !fullScreenAllowed) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (!notificationsAllowed) {
                                PermissionBanner(
                                    icon = { Icon(Icons.Rounded.NotificationsOff, null, tint = Coral) },
                                    title = "Notifications are off",
                                    body = "Android will hide the alarm screen.",
                                    action = "Turn on",
                                    onClick = onEnableNotifications,
                                )
                            }
                            if (!exactAlarmAllowed) {
                                PermissionBanner(
                                    icon = { Icon(Icons.Rounded.WarningAmber, null, tint = Coral) },
                                    title = "Exact alarms are off",
                                    body = "Your alarm may ring late.",
                                    action = "Fix",
                                    onClick = onEnableExactAlarm,
                                )
                            }
                            if (!fullScreenAllowed) {
                                PermissionBanner(
                                    icon = { Icon(Icons.Rounded.WarningAmber, null, tint = Coral) },
                                    title = "Full-screen alarms are off",
                                    body = "You'll get a heads-up notification instead.",
                                    action = "Fix",
                                    onClick = onEnableFullScreen,
                                )
                            }
                        }
                        Spacer(Modifier.height(24.dp))
                    }
                }

                item {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Alarms", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                        Spacer(Modifier.weight(1f))
                        Text(
                            if (alarms.isEmpty()) "None" else "${alarms.count { it.enabled }} on",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextMuted,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                }

                if (alarms.isEmpty()) {
                    item { EmptyState() }
                } else {
                    items(alarms, key = { it.id }) { alarm ->
                        AlarmRow(
                            alarm = alarm,
                            use24h = use24h,
                            onToggle = { onToggle(alarm) },
                            onEdit = { onEdit(alarm) },
                            modifier = Modifier.animateItem(),
                        )
                        Spacer(Modifier.height(10.dp))
                    }
                }

                item {
                    Spacer(Modifier.height(18.dp))
                    SettingsCard(
                        use24h = use24h,
                        onToggle24h = onToggle24h,
                        weather = weather,
                        weatherEnabled = weatherEnabled,
                        onToggleWeather = onToggleWeather,
                    )
                }
            }
        }
    }
}

@Composable
private fun Header(hour: Int) {
    val greeting = when {
        hour < 5 -> "Still up?"
        hour < 12 -> "Good morning"
        hour < 18 -> "Good afternoon"
        else -> "Good evening"
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                "WAKE",
                style = MaterialTheme.typography.labelMedium,
                color = Amber,
                letterSpacing = 4.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(greeting, style = MaterialTheme.typography.bodyMedium, color = TextMuted)
        }
        LiveDot()
        Spacer(Modifier.width(8.dp))
        Text("LIVE", style = MaterialTheme.typography.labelMedium, color = TextMuted, letterSpacing = 1.sp)
    }
}

@Composable
private fun LiveDot() {
    val transition = rememberInfiniteTransition(label = "live")
    val alpha by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "liveAlpha",
    )
    Box(Modifier.size(8.dp).background(Mint.copy(alpha = alpha), CircleShape))
}

@Composable
private fun NextAlarmPill(next: Alarm?, now: Long, use24h: Boolean) {
    Surface(
        shape = RoundedCornerShape(50),
        color = Color.White.copy(alpha = 0.045f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f)),
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Timer, contentDescription = null, tint = Amber, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                if (next?.nextTriggerAt == null) {
                    "No alarm set"
                } else {
                    "Next ${next.timeText(use24h)} · ${countdown(next.nextTriggerAt - now)}"
                },
                style = MaterialTheme.typography.labelMedium,
                color = if (next == null) TextMuted else TextPrimary,
            )
        }
    }
}

@Composable
private fun WeatherPill(weather: Weather) {
    Surface(
        shape = RoundedCornerShape(50),
        color = Color.White.copy(alpha = 0.045f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f)),
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                weatherIcon(weather.code),
                contentDescription = null,
                tint = weatherTint(weather.code),
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                "${weather.tempC}° · ${weather.city}",
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary,
            )
        }
    }
}

@Composable
private fun PermissionBanner(
    icon: @Composable () -> Unit,
    title: String,
    body: String,
    action: String,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Coral.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, Coral.copy(alpha = 0.28f)),
    ) {
        Row(
            Modifier.padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            icon()
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                Text(body, fontSize = 11.sp, color = TextMuted)
            }
            TextButton(onClick = onClick) {
                Text(action, color = Coral, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun AlarmRow(
    alarm: Alarm,
    use24h: Boolean,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onEdit,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = InkCard,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f)),
    ) {
        Row(
            Modifier.padding(horizontal = 20.dp, vertical = 17.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        alarm.timeText(use24h),
                        style = ClockStyle,
                        color = if (alarm.enabled) TextPrimary else TextMuted,
                    )
                    if (alarm.label.isNotBlank()) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            alarm.label,
                            fontSize = 13.sp,
                            color = TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(bottom = 5.dp),
                        )
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    "${alarm.repeatText()} · ${alarm.mission.title} · ${alarm.difficulty.title}",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextMuted,
                )
            }
            Switch(
                checked = alarm.enabled,
                onCheckedChange = { onToggle() },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Ink,
                    checkedTrackColor = Amber,
                    uncheckedThumbColor = TextMuted,
                    uncheckedTrackColor = Color.White.copy(alpha = 0.07f),
                    uncheckedBorderColor = Color.White.copy(alpha = 0.12f),
                ),
            )
        }
    }
}

@Composable
private fun EmptyState() {
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = Color.White.copy(alpha = 0.03f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(24.dp)) {
            Icon(Icons.Rounded.Alarm, contentDescription = null, tint = Amber, modifier = Modifier.size(28.dp))
            Spacer(Modifier.height(12.dp))
            Text("Nothing to wake up for yet", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Spacer(Modifier.height(4.dp))
            Text(
                "Set an alarm with a mission you can't snooze through.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted,
            )
        }
    }
}

@Composable
private fun SettingsCard(
    use24h: Boolean,
    onToggle24h: (Boolean) -> Unit,
    weather: Weather?,
    weatherEnabled: Boolean,
    onToggleWeather: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = InkCard,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            SettingRow(
                title = "24-hour time",
                subtitle = if (use24h) "14:05" else "2:05 PM",
                checked = use24h,
                onCheckedChange = onToggle24h,
            )
            HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
            SettingRow(
                title = "Weather after alarms",
                subtitle = when {
                    weather != null -> "${weather.tempC}° · ${weather.city}"
                    weatherEnabled -> "Waiting for a location fix"
                    else -> "Temperature and city when you dismiss"
                },
                checked = weatherEnabled,
                onCheckedChange = { onToggleWeather() },
            )
        }
    }
}

@Composable
private fun SettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.labelMedium, color = TextMuted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Ink,
                checkedTrackColor = Amber,
                uncheckedThumbColor = TextMuted,
                uncheckedTrackColor = Color.White.copy(alpha = 0.07f),
                uncheckedBorderColor = Color.White.copy(alpha = 0.12f),
            ),
        )
    }
}

private fun weatherIcon(code: Int): ImageVector = when {
    code == 0 -> Icons.Rounded.WbSunny
    code in 1..3 -> Icons.Rounded.Cloud
    code in 51..67 || code in 80..82 -> Icons.Rounded.Grain
    code in 71..77 || code in 85..86 -> Icons.Rounded.AcUnit
    code >= 95 -> Icons.Rounded.Bolt
    else -> Icons.Rounded.Cloud
}

private fun weatherTint(code: Int) = when {
    code == 0 -> Amber
    code in 51..67 || code in 80..82 || code in 71..77 || code in 85..86 -> Mint
    else -> TextMuted
}

private fun countdown(ms: Long): String {
    if (ms <= 0) return "now"
    val minutes = ms / 60_000
    val hours = minutes / 60
    val days = hours / 24
    return when {
        days > 0 -> "in ${days}d ${hours % 24}h"
        hours > 0 -> "in ${hours}h ${minutes % 60}m"
        else -> "in ${max(1, minutes)}m"
    }
}

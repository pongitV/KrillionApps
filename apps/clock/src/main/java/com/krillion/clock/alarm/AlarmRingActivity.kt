package com.krillion.clock.alarm

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.krillion.clock.R
import com.krillion.clock.data.ClockRepository
import com.krillion.core.common.KrillionSuiteThemeSync
import com.krillion.core.common.ThemePreferencesRepository
import com.krillion.core.designsystem.locale.appString
import com.krillion.core.designsystem.theme.KrillionTheme
import kotlinx.coroutines.delay
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Full-screen lock-screen alarm overlay with animated day/night ocean & reacting shrimps
 * (or clean solid background if configured in Clock Settings). Audio/vibration is driven
 * reliably by [AlarmForegroundService].
 */
class AlarmRingActivity : ComponentActivity() {
    private var alarmId: String = ""
    private var alarmLabel: String = ""
    private var vibrateEnabled: Boolean = true
    private var alarmHour: Int = -1

    private val stopReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            finish()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_ALLOW_LOCK_WHILE_SCREEN_ON,
        )
        enableEdgeToEdge()

        alarmId = intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_ID).orEmpty()
        alarmLabel = intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_LABEL).orEmpty()
        vibrateEnabled = intent.getBooleanExtra(AlarmScheduler.EXTRA_ALARM_VIBRATE, true)
        alarmHour = intent.getIntExtra(AlarmScheduler.EXTRA_ALARM_HOUR, -1)

        ContextCompat.registerReceiver(
            this,
            stopReceiver,
            IntentFilter(AlarmReceiver.ACTION_STOP_RINGING),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )

        val isDark = ThemePreferencesRepository.isDarkThemeSync(applicationContext)
        val appearance = KrillionSuiteThemeSync.loadCachedSync(applicationContext)
            .resolveForPackage(applicationContext.packageName)
        val useSolidBg = rememberSolidBgFlag(applicationContext)
        val effectiveHour = if (alarmHour in 0..23) alarmHour else LocalTime.now().hour
        val isDayAlarm = effectiveHour in 6..17

        setContent {
            var nowText by remember { mutableStateOf(LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))) }
            LaunchedEffect(Unit) {
                while (true) {
                    nowText = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
                    delay(1000L)
                }
            }
            KrillionTheme(
                isDarkTheme = isDark,
                dynamicColor = false,
                suiteAppearance = appearance,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background),
                ) {
                    if (!useSolidBg) {
                        AnimatedAlarmOceanBackdrop(
                            isDay = isDayAlarm,
                            isDarkTheme = isDark,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    val contentText = if (useSolidBg) MaterialTheme.colorScheme.onBackground else Color.White
                    val subText = if (useSolidBg) MaterialTheme.colorScheme.primary else if (isDayAlarm) Color(0xFFFFF59D) else Color(0xFFFF9B5C)

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Spacer(modifier = Modifier.height(24.dp))
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (useSolidBg) MaterialTheme.colorScheme.primaryContainer else Color.Black.copy(alpha = 0.28f),
                                border = BorderStroke(1.2.dp, subText.copy(alpha = 0.55f)),
                                modifier = Modifier.size(84.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Alarm,
                                        contentDescription = null,
                                        tint = subText,
                                        modifier = Modifier.size(42.dp),
                                    )
                                }
                            }
                            Text(
                                text = nowText,
                                style = MaterialTheme.typography.displayLarge.copy(fontSize = 72.sp),
                                fontWeight = FontWeight.Bold,
                                color = contentText,
                            )
                            Text(
                                text = alarmLabel.ifBlank { appString(R.string.alarm_notification_title) },
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = subText,
                                textAlign = TextAlign.Center,
                            )
                        }
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Button(
                                onClick = { dismissAlarm() },
                                shape = RoundedCornerShape(999.dp),
                                colors = if (!useSolidBg) {
                                    ButtonDefaults.buttonColors(
                                        containerColor = if (isDark) Color(0xFFFF6D1A) else Color(0xFF5A5E66),
                                        contentColor = Color.White,
                                    )
                                } else {
                                    ButtonDefaults.buttonColors()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(58.dp),
                            ) {
                                Text(appString(R.string.btn_dismiss_alarm), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            }
                            OutlinedButton(
                                onClick = { snoozeAlarm() },
                                shape = RoundedCornerShape(999.dp),
                                border = if (!useSolidBg) BorderStroke(1.2.dp, Color.White.copy(alpha = 0.65f)) else null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                            ) {
                                Text(
                                    text = appString(R.string.btn_snooze_10m),
                                    color = contentText,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(stopReceiver) }
        super.onDestroy()
    }

    private fun rememberSolidBgFlag(context: Context): Boolean {
        return runCatching { ClockRepository(context).database.value.alarmScreenSolidBg }.getOrDefault(false)
    }

    private fun dismissAlarm() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        nm?.cancel(AlarmScheduler.requestCodeFor(alarmId.ifBlank { "krillion_alarm" }))
        AlarmForegroundService.stop(applicationContext)
        finish()
    }

    private fun snoozeAlarm() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        nm?.cancel(AlarmScheduler.requestCodeFor(alarmId.ifBlank { "krillion_alarm" }))
        AlarmForegroundService.stop(applicationContext)
        if (alarmId.isNotBlank()) {
            AlarmScheduler.scheduleSnooze(applicationContext, alarmId, alarmLabel, 10, vibrateEnabled, alarmHour)
        }
        finish()
    }
}

@Composable
private fun AnimatedAlarmOceanBackdrop(
    isDay: Boolean,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier,
) {
    val inf = rememberInfiniteTransition(label = "alarm_ocean")
    val wavePhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Restart),
        label = "alarm_wave",
    )
    val shrimpBounce by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(520, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "alarm_bounce",
    )
    val sunSpin by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(22000, easing = LinearEasing), RepeatMode.Restart),
        label = "alarm_sun",
    )

    val shrimpColor = if (isDarkTheme) Color(0xFFFF7043) else Color(0xFF5A5E66)
    val shrimpShade = if (isDarkTheme) Color(0xFFD84315) else Color(0xFF3E4147)

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        if (isDay) {
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF0284C7), Color(0xFF38BDF8), Color(0xFFBAE6FD)),
                    startY = 0f,
                    endY = h * 0.65f,
                ),
            )
            // Rotating sun
            val sunC = Offset(w * 0.78f, h * 0.16f)
            val sunR = minOf(w, h) * 0.085f
            rotate(sunSpin, sunC) {
                for (i in 0 until 8) {
                    val a = i * 45.0 * PI / 180.0
                    drawLine(
                        Color(0xFFFFE082),
                        Offset(sunC.x + sunR * 1.25f * cos(a).toFloat(), sunC.y + sunR * 1.25f * sin(a).toFloat()),
                        Offset(sunC.x + sunR * 1.75f * cos(a).toFloat(), sunC.y + sunR * 1.75f * sin(a).toFloat()),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }
            drawCircle(Color(0xFFFFD54F), sunR, sunC)
        } else {
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF020617), Color(0xFF0F172A), Color(0xFF1E293B)),
                    startY = 0f,
                    endY = h * 0.65f,
                ),
            )
            // Twinkling stars
            for (i in 0 until 18) {
                val sx = w * (((i * 37 + 11) % 97) / 97f)
                val sy = h * (0.06f + (((i * 19 + 5) % 45) / 100f))
                val tw = 0.35f + 0.65f * ((sin(wavePhase + i * 1.3f) + 1f) / 2f)
                drawCircle(Color(0xFFE2E8F0).copy(alpha = tw), (1.4f + (i % 3) * 0.6f).dp.toPx(), Offset(sx, sy))
            }
            // Crescent moon
            val moonC = Offset(w * 0.78f, h * 0.16f)
            val moonR = minOf(w, h) * 0.08f
            drawCircle(Color(0xFFE2E8F0), moonR, moonC)
            drawCircle(Color(0xFF090E1C), moonR * 0.85f, Offset(moonC.x + moonR * 0.38f, moonC.y - moonR * 0.25f))
        }

        val waterY = h * 0.62f
        drawAlarmWave(waterY - 6.dp.toPx(), 10.dp.toPx(), 2.2f, wavePhase + 0.9f, if (isDay) Color(0xFF0284C7) else Color(0xFF0C2340))

        // Three energetic shrimps bouncing & reacting to the alarm rhythm!
        val specs = listOf(
            Triple(0.24f, 0.95f, -14f + shrimpBounce * 26f),
            Triple(0.50f, 1.25f, 12f - shrimpBounce * 24f),
            Triple(0.76f, 0.90f, -10f + shrimpBounce * 22f),
        )
        specs.forEachIndexed { idx, (xFrac, sc, tilt) ->
            val bounceOffset = if (idx == 1) -shrimpBounce * 42.dp.toPx() else -(1f - shrimpBounce) * 28.dp.toPx()
            drawReactingShrimp(
                center = Offset(w * xFrac, waterY + 6.dp.toPx() + bounceOffset),
                scale = sc,
                tiltDeg = tilt,
                body = shrimpColor,
                shade = shrimpShade,
            )
        }

        drawAlarmWave(waterY + 18.dp.toPx(), 12.dp.toPx(), 2.8f, wavePhase, if (isDay) Color(0xFF0369A1).copy(alpha = 0.88f) else Color(0xFF061529).copy(alpha = 0.92f))
    }
}

private fun DrawScope.drawAlarmWave(surfaceY: Float, amp: Float, freq: Float, phase: Float, color: Color) {
    val w = size.width
    val h = size.height
    val path = Path()
    val steps = 40
    for (i in 0..steps) {
        val t = i / steps.toFloat()
        val x = t * w
        val y = surfaceY + sin(t * freq * 2.0 * PI + phase).toFloat() * amp
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.lineTo(w, h)
    path.lineTo(0f, h)
    path.close()
    drawPath(path, color = color)
}

private fun DrawScope.drawReactingShrimp(
    center: Offset,
    scale: Float,
    tiltDeg: Float,
    body: Color,
    shade: Color,
) {
    val u = 22.dp.toPx() * scale
    withTransform({
        translate(center.x, center.y)
        rotate(tiltDeg, Offset.Zero)
    }) {
        // Waving antennae
        val a1 = Path().apply {
            moveTo(u * 0.35f, -u * 0.45f)
            quadraticTo(u * 0.95f, -u * 1.15f, u * 1.35f, -u * 0.85f)
        }
        drawPath(a1, color = shade, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
        // Tail fan
        val tail = Path().apply {
            moveTo(-u * 0.72f, u * 0.14f)
            quadraticTo(-u * 1.30f, -u * 0.10f, -u * 1.16f, u * 0.45f)
            close()
        }
        drawPath(tail, color = shade)
        // Curved segmented body
        drawOval(body, Offset(-u * 0.78f, -u * 0.25f), Size(u * 0.70f, u * 0.62f))
        drawOval(shade, Offset(-u * 0.42f, -u * 0.45f), Size(u * 0.70f, u * 0.70f))
        drawOval(body, Offset(-u * 0.10f, -u * 0.62f), Size(u * 0.80f, u * 0.70f))
        // Excited wide eye
        val eye = Offset(u * 0.46f, -u * 0.34f)
        drawCircle(Color.White, u * 0.12f, eye)
        drawCircle(Color(0xFF14100E), u * 0.065f, eye)
    }
}

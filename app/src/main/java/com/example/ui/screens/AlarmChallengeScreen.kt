package com.example.ui.screens

import android.content.Context
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.AlarmOn
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import com.example.alarms.alarmNotificationId
import com.example.data.DismissChallenge
import com.example.ui.ActiveAlarmChallenge
import com.example.ui.components.StatusTagChip
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalBaseLayerColors
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

@Composable
fun AlarmChallengeOverlay(
    challenge: ActiveAlarmChallenge,
    onDismissSolved: () -> Unit,
    onSnooze: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalBaseLayerColors.current

    // Resolve RANDOM into either MATH or TILES once per ring
    val resolvedType = remember(challenge.alarmId, challenge.challengeKey) {
        val parsed = DismissChallenge.fromKey(challenge.challengeKey)
        when (parsed) {
            DismissChallenge.RANDOM -> if (Random.nextBoolean()) DismissChallenge.MATH else DismissChallenge.TILES
            else -> parsed
        }
    }

    // Play alarm chime & optional gentle vibration while overlay is open
    DisposableEffect(challenge.alarmId, challenge.soundEnabled, challenge.vibrationEnabled) {
        var ringtone: Ringtone? = null
        val vibrator: Vibrator? = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
        } catch (_: Exception) {
            null
        }

        if (challenge.soundEnabled) {
            try {
                val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                ringtone = RingtoneManager.getRingtone(context, uri)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    ringtone?.isLooping = true
                }
                ringtone?.play()
            } catch (_: Exception) { }
        }

        if (challenge.vibrationEnabled) {
            try {
                val pattern = longArrayOf(0, 450, 550)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(pattern, 0)
                }
            } catch (_: Exception) { }
        }

        onDispose {
            try { ringtone?.stop() } catch (_: Exception) { }
            try { vibrator?.cancel() } catch (_: Exception) { }
            NotificationManagerCompat.from(context).cancel(alarmNotificationId(challenge.alarmId))
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "alarm_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
        label = "pulse_scale"
    )

    val currentTimeText = remember {
        SimpleDateFormat("h:mm a", Locale.US).format(Date())
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF0A1412),
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surfaceContainerLowest
                    )
                )
            )
            .testTag("alarm_challenge_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 460.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (challenge.isPreview) {
                    StatusTagChip(
                        text = "TEST PREVIEW",
                        foreground = colors.amber,
                        background = colors.amberDim,
                        border = colors.amberBorder
                    )
                    Spacer(Modifier.height(10.dp))
                }
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .scale(pulseScale)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.AlarmOn,
                        contentDescription = "Ringing alarm",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(34.dp)
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = currentTimeText,
                    style = MaterialTheme.typography.displaySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = challenge.label,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = when (resolvedType) {
                        DismissChallenge.MATH -> "Solve the addition below to stop the alarm"
                        DismissChallenge.TILES -> "Remember and tap the glowing tiles to stop"
                        else -> "Tap below to stop this alarm"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(Modifier.height(20.dp))

            // Challenge Body
            when (resolvedType) {
                DismissChallenge.MATH -> MathAdditionChallenge(
                    difficulty = challenge.difficulty,
                    onSolved = onDismissSolved
                )
                DismissChallenge.TILES -> TileMemoryChallenge(
                    difficulty = challenge.difficulty,
                    onSolved = onDismissSolved
                )
                else -> {
                    Button(
                        onClick = onDismissSolved,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .testTag("simple_stop_alarm_button")
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Stop Alarm", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // Snooze button
            OutlinedButton(
                onClick = onSnooze,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("challenge_snooze_button"),
                border = BorderStroke(1.dp, colors.cardBorderStrong)
            ) {
                Icon(Icons.Rounded.Snooze, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Snooze for ${challenge.snoozeMinutes} min")
            }
        }
    }
}

private data class MathProblem(val label: String, val answer: Int)

private fun generateMathProblem(difficulty: Int): MathProblem {
    return if (difficulty >= 2) {
        val a = Random.nextInt(25, 89)
        val b = Random.nextInt(15, 69)
        val c = Random.nextInt(5, 25)
        MathProblem("$a + $b + $c", a + b + c)
    } else {
        val a = Random.nextInt(12, 49)
        val b = Random.nextInt(11, 49)
        MathProblem("$a + $b", a + b)
    }
}

@Composable
private fun MathAdditionChallenge(
    difficulty: Int,
    onSolved: () -> Unit
) {
    val colors = LocalBaseLayerColors.current
    val totalRounds = if (difficulty >= 2) 3 else 2
    var round by remember { mutableIntStateOf(1) }
    var problem by remember { mutableStateOf(generateMathProblem(difficulty)) }
    var input by remember { mutableStateOf("") }
    var isWrong by remember { mutableStateOf(false) }

    LaunchedEffect(isWrong) {
        if (isWrong) {
            delay(550)
            isWrong = false
            input = ""
        }
    }

    fun submit() {
        val parsed = input.toIntOrNull()
        if (parsed == problem.answer) {
            if (round >= totalRounds) {
                onSolved()
            } else {
                round++
                input = ""
                problem = generateMathProblem(difficulty)
            }
        } else {
            isWrong = true
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        StatusTagChip(
            text = "Problem $round of $totalRounds",
            foreground = colors.emerald,
            background = colors.emeraldDim
        )

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.5.dp, if (isWrong) colors.rose else colors.cardBorderStrong),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(vertical = 20.dp, horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "${problem.label} = ?",
                    style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = if (isWrong) "Try again!" else input.ifEmpty { "—" },
                    style = MaterialTheme.typography.displaySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = if (isWrong) colors.rose else MaterialTheme.colorScheme.primary
                )
            }
        }

        // Thumb-friendly numeric keypad
        val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf("DEL", "0", "OK")
        )
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                row.forEach { key ->
                    val isSubmit = key == "OK"
                    val isDel = key == "DEL"
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = when {
                            isSubmit -> MaterialTheme.colorScheme.primary
                            isDel -> MaterialTheme.colorScheme.surfaceContainerHigh
                            else -> MaterialTheme.colorScheme.surfaceContainer
                        },
                        border = BorderStroke(1.dp, if (isSubmit) MaterialTheme.colorScheme.primary else colors.cardBorderStrong),
                        onClick = {
                            when {
                                isSubmit -> submit()
                                isDel -> if (input.isNotEmpty()) input = input.dropLast(1)
                                else -> if (input.length < 4) input += key
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .testTag("math_key_$key")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            when {
                                isDel -> Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = "Delete digit", tint = MaterialTheme.colorScheme.onSurface)
                                isSubmit -> Text("GO", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
                                else -> Text(key, style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily), color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TileMemoryChallenge(
    difficulty: Int,
    onSolved: () -> Unit
) {
    val colors = LocalBaseLayerColors.current
    val gridSize = if (difficulty >= 2) 4 else 3
    val totalTiles = gridSize * gridSize
    val targetCount = if (difficulty >= 2) 5 else 4

    var patternSeed by remember { mutableIntStateOf(0) }
    val targetTiles = remember(patternSeed, totalTiles, targetCount) {
        (0 until totalTiles).shuffled().take(targetCount).toSet()
    }
    var selectedTiles by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var isShowingPattern by remember { mutableStateOf(true) }
    var wrongTile by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(patternSeed) {
        selectedTiles = emptySet()
        wrongTile = null
        isShowingPattern = true
        delay(2100)
        isShowingPattern = false
    }

    LaunchedEffect(wrongTile) {
        if (wrongTile != null) {
            delay(500)
            wrongTile = null
            selectedTiles = emptySet()
            isShowingPattern = true
            delay(1700)
            isShowingPattern = false
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.GridView, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            Text(
                text = when {
                    wrongTile != null -> "Oops! Watch the pattern again"
                    isShowingPattern -> "Memorize the glowing tiles…"
                    else -> "Tap ${targetCount - selectedTiles.size} remaining tile${if (targetCount - selectedTiles.size == 1) "" else "s"}"
                },
                style = MaterialTheme.typography.titleSmall,
                color = if (wrongTile != null) colors.rose else if (isShowingPattern) colors.amber else colors.emerald
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            for (row in 0 until gridSize) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    for (col in 0 until gridSize) {
                        val idx = row * gridSize + col
                        val isTarget = targetTiles.contains(idx)
                        val isSelected = selectedTiles.contains(idx)
                        val isWrong = wrongTile == idx

                        val tileColor by animateColorAsState(
                            targetValue = when {
                                isWrong -> colors.rose
                                isShowingPattern && isTarget -> MaterialTheme.colorScheme.primary
                                isSelected -> colors.emerald
                                else -> MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            animationSpec = tween(180),
                            label = "tile_$idx"
                        )

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = tileColor,
                            border = BorderStroke(
                                1.dp,
                                when {
                                    isWrong -> colors.rose
                                    (isShowingPattern && isTarget) || isSelected -> colors.emerald
                                    else -> colors.cardBorderStrong
                                }
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .testTag("tile_cell_$idx")
                                .clickable(enabled = !isShowingPattern && wrongTile == null && !isSelected) {
                                    if (isTarget) {
                                        val next = selectedTiles + idx
                                        selectedTiles = next
                                        if (next.size == targetTiles.size) {
                                            onSolved()
                                        }
                                    } else {
                                        wrongTile = idx
                                    }
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (isSelected) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = "Matched tile",
                                        tint = Color(0xFF04261B),
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Button(
            onClick = { patternSeed++ },
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface
            ),
            modifier = Modifier.height(48.dp)
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Flash New Pattern")
        }
    }
}

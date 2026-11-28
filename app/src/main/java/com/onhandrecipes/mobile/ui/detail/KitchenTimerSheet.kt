package com.onhandrecipes.mobile.ui.detail

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.onhandrecipes.mobile.data.model.Step
import com.onhandrecipes.mobile.ui.components.Kicker
import com.onhandrecipes.mobile.ui.components.Pill
import com.onhandrecipes.mobile.ui.components.PrimaryButton

private val PRESET_MINUTES = listOf(1, 3, 5, 10, 15, 30)

@Composable
fun KitchenTimerBottomBar(
    timers: List<KitchenTimer>,
    selectedTimerId: String?,
    onSelectTimer: (String) -> Unit,
    onTogglePlay: (String) -> Unit,
    onAdjustSeconds: (String, Int) -> Unit,
    onReset: (String) -> Unit,
    onDismiss: (String) -> Unit,
    onExpandSheet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val active = timers.firstOrNull { it.id == selectedTimerId } ?: timers.firstOrNull() ?: return

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(
                1.dp,
                if (active.isFinished) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outline,
            )
            .testTag("kitchen_timer_bottom_bar"),
    ) {
        LinearProgressIndicator(
            progress = { active.progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp),
            color = if (active.isFinished) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )

        if (timers.size > 1) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                timers.forEach { timer ->
                    val isSelected = timer.id == active.id
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (isSelected) {
                                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.18f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                            )
                            .border(
                                1.dp,
                                when {
                                    timer.isFinished -> MaterialTheme.colorScheme.tertiary
                                    isSelected -> MaterialTheme.colorScheme.secondary
                                    else -> MaterialTheme.colorScheme.outline
                                },
                                RoundedCornerShape(50),
                            )
                            .clickable { onSelectTimer(timer.id) }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            timer.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                        )
                        Text(
                            if (timer.isFinished) "Done" else RecipeCookingUtils.formatCountdown(timer.remainingSeconds),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (timer.isFinished) {
                                MaterialTheme.colorScheme.tertiary
                            } else {
                                MaterialTheme.colorScheme.secondary
                            },
                        )
                    }
                }
            }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onExpandSheet,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("expand_timer_sheet_button"),
            ) {
                Icon(
                    Icons.Filled.ExpandLess,
                    contentDescription = "Open all kitchen timers",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                Icons.Filled.Timer,
                contentDescription = null,
                tint = if (active.isFinished) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(8.dp))
            Column(
                Modifier
                    .weight(1f)
                    .clickable { onExpandSheet() },
            ) {
                Text(
                    if (active.isFinished) "${active.label} — Done!" else active.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (active.isFinished) {
                        MaterialTheme.colorScheme.tertiary
                    } else {
                        MaterialTheme.colorScheme.secondary
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    RecipeCookingUtils.formatCountdown(active.remainingSeconds),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            if (active.remainingSeconds > 60) {
                Box(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 40.dp)
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable { onAdjustSeconds(active.id, -60) }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .testTag("timer_minus_1m_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("-1m", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.width(4.dp))
            }
            Box(
                modifier = Modifier
                    .defaultMinSize(minHeight = 40.dp)
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable { onAdjustSeconds(active.id, 60) }
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .testTag("timer_plus_1m_button"),
                contentAlignment = Alignment.Center,
            ) {
                Text("+1m", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
            }
            IconButton(
                onClick = { onTogglePlay(active.id) },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("timer_play_pause_button"),
            ) {
                Icon(
                    if (active.isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (active.isRunning) "Pause timer" else "Start timer",
                    tint = MaterialTheme.colorScheme.secondary,
                )
            }
            IconButton(
                onClick = { onReset(active.id) },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("timer_reset_button"),
            ) {
                Icon(
                    Icons.Filled.Replay,
                    contentDescription = "Reset timer",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(
                onClick = { onDismiss(active.id) },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("timer_dismiss_button"),
            ) {
                Icon(
                    Icons.Filled.Close,
                    contentDescription = "Close timer",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun KitchenTimerSheet(
    steps: List<Step>,
    timers: List<KitchenTimer>,
    onStartTimer: (label: String, stepNumber: String?, durationSeconds: Int) -> Unit,
    onTogglePlay: (String) -> Unit,
    onAdjustSeconds: (String, Int) -> Unit,
    onReset: (String) -> Unit,
    onDismiss: (String) -> Unit,
    onClose: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var customMinutes by remember { mutableIntStateOf(5) }
    var customLabel by remember { mutableStateOf("") }

    val detectedSteps = remember(steps) {
        steps.mapIndexedNotNull { idx, step ->
            val suggestions = RecipeCookingUtils.extractStepTimers(step.text)
            if (suggestions.isEmpty()) null else Triple(idx, step, suggestions)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Kicker("Cooking companion")
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Kitchen timers",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            if (timers.isNotEmpty()) {
                Kicker("Active timers (${timers.size})", color = MaterialTheme.colorScheme.secondary)
                timers.forEach { timer ->
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(
                                1.dp,
                                if (timer.isFinished) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outline,
                                RoundedCornerShape(16.dp),
                            )
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    if (timer.isFinished) "${timer.label} — Done!" else timer.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (timer.isFinished) {
                                        MaterialTheme.colorScheme.tertiary
                                    } else {
                                        MaterialTheme.colorScheme.secondary
                                    },
                                )
                                Text(
                                    RecipeCookingUtils.formatCountdown(timer.remainingSeconds),
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onTogglePlay(timer.id) },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Icon(
                                        if (timer.isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                        contentDescription = if (timer.isRunning) "Pause" else "Start",
                                        tint = MaterialTheme.colorScheme.secondary,
                                    )
                                }
                                IconButton(
                                    onClick = { onReset(timer.id) },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Icon(
                                        Icons.Filled.Replay,
                                        contentDescription = "Reset",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(
                                    onClick = { onDismiss(timer.id) },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Icon(
                                        Icons.Filled.Close,
                                        contentDescription = "Dismiss",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                                    )
                                }
                            }
                        }
                        LinearProgressIndicator(
                            progress = { timer.progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = if (timer.isFinished) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (timer.remainingSeconds > 60) {
                                Pill(text = "-1m", onClick = { onAdjustSeconds(timer.id, -60) })
                            }
                            Pill(text = "+1m", onClick = { onAdjustSeconds(timer.id, 60) })
                            Pill(text = "+5m", onClick = { onAdjustSeconds(timer.id, 300) })
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }

            if (detectedSteps.isNotEmpty()) {
                Kicker("Detected from recipe steps", color = MaterialTheme.colorScheme.secondary)
                detectedSteps.forEach { (index, step, suggestions) ->
                    val stepNum = step.number.ifBlank { "${index + 1}" }
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            "Step $stepNum",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                        Text(
                            step.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            suggestions.forEach { suggestion ->
                                Pill(
                                    text = "Start ${suggestion.displayLabel}",
                                    onClick = {
                                        onStartTimer("Step $stepNum", stepNum, suggestion.durationSeconds)
                                    },
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }

            Kicker("Custom countdown timer", color = MaterialTheme.colorScheme.secondary)
            OutlinedTextField(
                value = customLabel,
                onValueChange = { customLabel = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_timer_label_input"),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedBorderColor = MaterialTheme.colorScheme.secondary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                ),
                placeholder = {
                    Text(
                        "Label (e.g. Rest meat, Simmer sauce)",
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                    )
                },
                singleLine = true,
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PRESET_MINUTES.forEach { mins ->
                    Pill(
                        text = "${mins}m",
                        selected = customMinutes == mins,
                        onClick = { customMinutes = mins },
                    )
                }
            }

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconButton(
                        onClick = { if (customMinutes > 1) customMinutes -= 1 },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                    ) {
                        Icon(
                            Icons.Filled.Remove,
                            contentDescription = "Decrease minutes",
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Text(
                        "$customMinutes min",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    IconButton(
                        onClick = { if (customMinutes < 720) customMinutes += 1 },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                    ) {
                        Icon(
                            Icons.Filled.Add,
                            contentDescription = "Increase minutes",
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                PrimaryButton(
                    text = "Start ${customMinutes}m",
                    modifier = Modifier.testTag("start_custom_timer_button"),
                    onClick = {
                        val label = customLabel.trim().ifBlank { "Kitchen timer (${customMinutes}m)" }
                        onStartTimer(label, null, customMinutes * 60)
                        customLabel = ""
                    },
                )
            }
        }
    }
}

fun playTimerFinishedAlert(context: Context) {
    runCatching {
        val tone = ToneGenerator(AudioManager.STREAM_ALARM, 80)
        tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 550)
    }
    runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator?.vibrate(
                VibrationEffect.createWaveform(longArrayOf(0, 220, 120, 260), -1),
            )
        } else {
            @Suppress("DEPRECATION")
            val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            @Suppress("DEPRECATION")
            vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 220, 120, 260), -1))
        }
    }
}

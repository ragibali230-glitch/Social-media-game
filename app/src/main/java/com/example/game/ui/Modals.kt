package com.example.game.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.GamePhase
import com.example.game.GameUiState
import com.example.game.Levels
import com.example.ui.theme.FocusAmber
import com.example.ui.theme.FocusCyan
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassDark
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.SlateVoid
import com.example.ui.theme.SmashCoral
import com.example.ui.theme.SmashCrimson
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun LevelCompleteModal(
    state: GameUiState,
    onNextLevel: () -> Unit,
    onRetry: () -> Unit,
    onOpenLevels: () -> Unit,
) {
    val isClear = state.phase == GamePhase.LEVEL_CLEAR
    val hasNext = state.currentLevel < Levels.all.size

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = GlassDark,
            border = BorderStroke(1.5.dp, if (isClear) FocusCyan.copy(alpha = 0.65f) else SmashCrimson.copy(alpha = 0.65f)),
            modifier = Modifier.widthIn(max = 380.dp).fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = if (isClear) stringResource(R.string.level_clear_title) else stringResource(R.string.level_fail_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = if (isClear) FocusCyan else SmashCoral,
                    textAlign = TextAlign.Center,
                )

                Text(
                    text = "Level ${state.currentLevel}: ${state.levelTitle}",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                )

                if (isClear) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (i in 1..3) {
                            Icon(
                                imageVector = if (i <= state.lastEarnedStars) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                contentDescription = null,
                                tint = if (i <= state.lastEarnedStars) FocusAmber else TextMuted,
                                modifier = Modifier.size(38.dp),
                            )
                        }
                    }
                    Text(
                        text = "Score: ${state.score}  •  Best: ${state.progress.highScore}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                } else {
                    Text(
                        text = state.failReason,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center,
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                if (isClear && hasNext) {
                    Button(
                        onClick = onNextLevel,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = FocusCyan, contentColor = SlateVoid),
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("modal_next_button"),
                    ) {
                        Text(stringResource(R.string.next_level_action), style = MaterialTheme.typography.labelLarge)
                    }
                } else {
                    Button(
                        onClick = onRetry,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isClear) FocusCyan else SmashCoral,
                            contentColor = SlateVoid,
                        ),
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("modal_retry_button"),
                    ) {
                        Text(stringResource(R.string.retry_action), style = MaterialTheme.typography.labelLarge)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onRetry,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, GlassBorder),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Text("Replay", color = TextPrimary, style = MaterialTheme.typography.labelLarge)
                    }
                    OutlinedButton(
                        onClick = onOpenLevels,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, GlassBorder),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Text(stringResource(R.string.menu_action), color = TextPrimary, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
fun LevelSelectModal(
    state: GameUiState,
    onSelectLevel: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = GlassDark,
            border = BorderStroke(1.dp, GlassBorder),
            modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Select Stage",
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary,
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_levels_button")) {
                        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cd_close), tint = TextPrimary)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(Levels.all) { lvl ->
                        val unlocked = lvl.number <= state.progress.unlockedUpTo
                        val stars = state.progress.starsByLevel[lvl.number] ?: 0
                        val accent = Color(lvl.accentColorHex)
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (unlocked) SlateElevated.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.05f),
                            border = BorderStroke(
                                1.dp,
                                if (unlocked && lvl.number == state.currentLevel) accent else GlassBorder,
                            ),
                            modifier = Modifier
                                .clickable(enabled = unlocked) { onSelectLevel(lvl.number) }
                                .testTag("level_card_${lvl.number}"),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "0${lvl.number}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (unlocked) accent else TextMuted,
                                    )
                                    if (!unlocked) {
                                        Icon(Icons.Filled.Lock, contentDescription = null, tint = TextMuted, modifier = Modifier.size(16.dp))
                                    } else {
                                        Row {
                                            for (s in 1..3) {
                                                Icon(
                                                    imageVector = if (s <= stars) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                                    contentDescription = null,
                                                    tint = if (s <= stars) FocusAmber else TextMuted,
                                                    modifier = Modifier.size(14.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                                Text(
                                    text = lvl.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (unlocked) TextPrimary else TextMuted,
                                    maxLines = 1,
                                )
                                Text(
                                    text = lvl.missionLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextSecondary,
                                    maxLines = 2,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsModal(
    state: GameUiState,
    onToggleParody: () -> Unit,
    onToggleSound: () -> Unit,
    onResetProgress: () -> Unit,
    onDismiss: () -> Unit,
) {
    var confirmReset by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = GlassDark,
            border = BorderStroke(1.dp, GlassBorder),
            modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary,
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_settings_button")) {
                        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cd_close), tint = TextPrimary)
                    }
                }

                // Safe Parody Mode Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = stringResource(R.string.parody_mode_label),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                        Text(
                            text = stringResource(R.string.parody_mode_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )
                    }
                    Switch(
                        checked = state.parodyMode,
                        onCheckedChange = { onToggleParody() },
                        colors = SwitchDefaults.colors(checkedThumbColor = SlateVoid, checkedTrackColor = FocusCyan),
                        modifier = Modifier.testTag("parody_mode_switch"),
                    )
                }

                HorizontalDivider(color = GlassBorder)

                // Sound SFX Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = stringResource(R.string.sound_label),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                        Text(
                            text = stringResource(R.string.sound_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )
                    }
                    Switch(
                        checked = !state.soundMuted,
                        onCheckedChange = { onToggleSound() },
                        colors = SwitchDefaults.colors(checkedThumbColor = SlateVoid, checkedTrackColor = FocusCyan),
                        modifier = Modifier.testTag("sound_switch"),
                    )
                }

                HorizontalDivider(color = GlassBorder)

                // Inline Reset Progress confirmation (no system alert/confirm dialogs!)
                if (!confirmReset) {
                    OutlinedButton(
                        onClick = { confirmReset = true },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, SmashCrimson.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("reset_progress_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.reset_progress_label),
                            color = SmashCoral,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = { confirmReset = false },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, GlassBorder),
                            modifier = Modifier.weight(1f).height(48.dp),
                        ) {
                            Text("Cancel", color = TextPrimary, style = MaterialTheme.typography.labelLarge)
                        }
                        Button(
                            onClick = {
                                confirmReset = false
                                onResetProgress()
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SmashCrimson, contentColor = TextPrimary),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("confirm_reset_button"),
                        ) {
                            Text("Confirm Reset", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

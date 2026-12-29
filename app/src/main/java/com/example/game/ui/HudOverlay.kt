package com.example.game.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.GamePhase
import com.example.game.GameUiState
import com.example.ui.theme.FocusAmber
import com.example.ui.theme.FocusCyan
import com.example.ui.theme.FocusTeal
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassDark
import com.example.ui.theme.SlateVoid
import com.example.ui.theme.SmashCoral
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun HudOverlay(
    state: GameUiState,
    onReset: () -> Unit,
    onToggleSound: () -> Unit,
    onCycleCamera: () -> Unit,
    onOpenLevels: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleBonusOrb: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        // TOP FROSTED-GLASS HUD CLUSTER
        Column(
            modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Level & Score chip
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = GlassDark,
                    border = BorderStroke(1.dp, GlassBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column {
                            Text(
                                text = "LVL ${state.currentLevel}",
                                style = MaterialTheme.typography.labelMedium,
                                color = FocusCyan,
                            )
                            Text(
                                text = "${state.score}",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                            )
                        }
                    }
                }

                // Right quick-action frosted bar (every IconButton keeps native 48.dp target)
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = GlassDark,
                    border = BorderStroke(1.dp, GlassBorder),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onReset, modifier = Modifier.testTag("hud_reset_button")) {
                            Icon(Icons.Filled.Refresh, contentDescription = stringResource(R.string.cd_reset), tint = TextPrimary, modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = onCycleCamera, modifier = Modifier.testTag("hud_camera_button")) {
                            Icon(Icons.Outlined.Videocam, contentDescription = stringResource(R.string.cd_camera), tint = TextPrimary, modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = onToggleSound, modifier = Modifier.testTag("hud_sound_button")) {
                            Icon(
                                if (state.soundMuted) Icons.Outlined.VolumeOff else Icons.Outlined.VolumeUp,
                                contentDescription = stringResource(R.string.cd_sound),
                                tint = if (state.soundMuted) TextSecondary else TextPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        IconButton(onClick = onOpenLevels, modifier = Modifier.testTag("hud_levels_button")) {
                            Icon(Icons.Filled.GridView, contentDescription = stringResource(R.string.cd_levels), tint = TextPrimary, modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("hud_settings_button")) {
                            Icon(Icons.Outlined.Settings, contentDescription = stringResource(R.string.cd_settings), tint = TextPrimary, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }

            // Second compact telemetry row: Mission pill + Targets Left + Shots orbs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = GlassDark,
                    border = BorderStroke(1.dp, GlassBorder),
                    modifier = Modifier.weight(1f, fill = false),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.TrackChanges,
                            contentDescription = null,
                            tint = SmashCoral,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = state.missionLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary,
                            maxLines = 1,
                        )
                    }
                }

                Spacer(modifier = Modifier.size(8.dp))

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = GlassDark,
                    border = BorderStroke(1.dp, GlassBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.TrackChanges,
                                contentDescription = "Targets left",
                                tint = SmashCoral,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "${state.targetsLeft}",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                            )
                        }
                        // Shots Left gleaming orb pips
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            repeat(state.totalShots) { idx ->
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (idx < state.shotsLeft) FocusCyan else Color.White.copy(alpha = 0.2f)
                                        ),
                                )
                            }
                        }
                    }
                }
            }

            // Optional badges row: AI Protect & Camera angle & Bonus Explosive Orb toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = GlassDark,
                    border = BorderStroke(1.dp, GlassBorder),
                ) {
                    Text(
                        text = state.cameraAngle.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }

                if (state.protectSafeTiles) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = FocusTeal.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, FocusTeal.copy(alpha = 0.6f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Filled.Shield, contentDescription = null, tint = FocusTeal, modifier = Modifier.size(13.dp))
                            Text(
                                text = "AI: ${state.safeAlive}",
                                style = MaterialTheme.typography.labelMedium,
                                color = FocusTeal,
                            )
                        }
                    }
                }

                if (state.bonusOrbReady && state.phase == GamePhase.AIMING) {
                    FilterChip(
                        selected = state.bonusOrbActive,
                        onClick = onToggleBonusOrb,
                        label = {
                            Text(
                                text = if (state.bonusOrbActive) "BOMB ON" else "BONUS ORB",
                                style = MaterialTheme.typography.labelMedium,
                            )
                        },
                        leadingIcon = {
                            Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = GlassDark,
                            labelColor = FocusAmber,
                            iconColor = FocusAmber,
                            selectedContainerColor = FocusAmber,
                            selectedLabelColor = SlateVoid,
                            selectedLeadingIconColor = SlateVoid,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = state.bonusOrbActive,
                            borderColor = FocusAmber.copy(alpha = 0.7f),
                            selectedBorderColor = FocusAmber,
                        ),
                        modifier = Modifier.testTag("bonus_orb_chip"),
                    )
                }
            }
        }

        // BOTTOM AIM HINT / POWER BAR
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = 320.dp)
                .padding(bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AnimatedVisibility(visible = state.isDragging) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = GlassDark,
                    border = BorderStroke(1.dp, FocusCyan.copy(alpha = 0.55f)),
                ) {
                    LinearProgressIndicator(
                        progress = { state.dragPowerFraction },
                        color = if (state.bonusOrbActive) FocusAmber else FocusCyan,
                        trackColor = Color.White.copy(alpha = 0.14f),
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(999.dp)),
                    )
                }
            }

            if (state.phase == GamePhase.AIMING && !state.isDragging) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = GlassDark,
                    border = BorderStroke(1.dp, GlassBorder),
                ) {
                    Text(
                        text = stringResource(R.string.drag_hint),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    )
                }
            }
        }
    }
}

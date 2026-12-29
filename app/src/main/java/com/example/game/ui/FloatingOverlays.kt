package com.example.game.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.game.FloatingToast
import com.example.game.TileLabelAnchor
import com.example.game.TileRole
import com.example.game.ToastTone
import com.example.ui.theme.FocusAmber
import com.example.ui.theme.FocusEmerald
import com.example.ui.theme.FocusTeal
import com.example.ui.theme.GlassDark
import com.example.ui.theme.SmashCoral
import com.example.ui.theme.SmashCrimson
import kotlin.math.roundToInt

@Composable
fun FloatingOverlays(
    toasts: List<FloatingToast>,
    anchors: List<TileLabelAnchor>,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val wPx = constraints.maxWidth.toFloat()
        val hPx = constraints.maxHeight.toFloat()

        // 3D-projected compact role badges ("SAFE" / "×2")
        for (anchor in anchors) {
            if (anchor.screenXFraction !in 0.04f..0.96f || anchor.screenYFraction !in 0.08f..0.88f) continue
            val isSafe = anchor.role == TileRole.SAFE
            val bg = if (isSafe) FocusTeal.copy(alpha = 0.88f) else FocusAmber.copy(alpha = 0.92f)
            val fg = Color(0xFF0A0F1C)
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = bg,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.55f)),
                modifier = Modifier.offset {
                    IntOffset(
                        (anchor.screenXFraction * wPx - 58f).roundToInt(),
                        (anchor.screenYFraction * hPx - 26f).roundToInt(),
                    )
                },
            ) {
                Text(
                    text = anchor.label,
                    color = fg,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
        }

        // 3D-projected funny Hinglish toast popups
        for (toast in toasts) {
            val life = 1f - (toast.ageSec / toast.maxAgeSec).coerceIn(0f, 1f)
            val alpha = if (toast.ageSec < 0.14f) toast.ageSec / 0.14f else life
            val accent = when (toast.tone) {
                ToastTone.GOOD -> FocusEmerald
                ToastTone.COMBO -> FocusAmber
                ToastTone.BAD -> SmashCrimson
                ToastTone.INFO -> SmashCoral
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = GlassDark,
                border = BorderStroke(1.5.dp, accent.copy(alpha = 0.85f)),
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (toast.screenXFraction * wPx - 140f).roundToInt(),
                            (toast.screenYFraction * hPx - 36f).roundToInt(),
                        )
                    }
                    .alpha(alpha.coerceIn(0f, 1f)),
            ) {
                Text(
                    text = toast.text,
                    color = accent,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                )
            }
        }
    }
}

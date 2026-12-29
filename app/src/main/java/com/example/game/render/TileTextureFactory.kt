package com.example.game.render

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.example.game.AppId
import com.example.game.AppsData
import kotlin.math.cos
import kotlin.math.sin

object TileTextureFactory {
    private const val SIZE = 512

    fun createTileBitmap(appId: AppId, parodyMode: Boolean, isBonusX2: Boolean): Bitmap {
        val info = AppsData.get(appId)
        val bitmap = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // 1. Rich multi-stop glossy gradient background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        bgPaint.shader = LinearGradient(
            0f, 0f, SIZE.toFloat(), SIZE.toFloat(),
            intArrayOf(info.topColorArgb, info.midColorArgb, info.bottomColorArgb),
            floatArrayOf(0f, 0.48f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, SIZE.toFloat(), SIZE.toFloat(), bgPaint)

        // Subtle inner studio radial glow from top-left
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        glowPaint.shader = RadialGradient(
            SIZE * 0.28f, SIZE * 0.22f, SIZE * 0.68f,
            intArrayOf(Color.argb(95, 255, 255, 255), Color.argb(0, 255, 255, 255)),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, SIZE.toFloat(), SIZE.toFloat(), glowPaint)

        // Subtle dark lower vignette for depth & emblem contrast
        val shadePaint = Paint(Paint.ANTI_ALIAS_FLAG)
        shadePaint.shader = LinearGradient(
            0f, SIZE * 0.55f, 0f, SIZE.toFloat(),
            Color.TRANSPARENT, Color.argb(72, 0, 0, 0),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, SIZE * 0.55f, SIZE.toFloat(), SIZE.toFloat(), shadePaint)

        // 2. Curved glossy glass highlight arc (subtle specular band)
        val sheenPath = Path().apply {
            moveTo(0f, 0f)
            lineTo(SIZE.toFloat(), 0f)
            lineTo(SIZE.toFloat(), SIZE * 0.30f)
            quadTo(SIZE * 0.46f, SIZE * 0.52f, 0f, SIZE * 0.40f)
            close()
        }
        val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, SIZE * 0.50f,
                Color.argb(58, 255, 255, 255), Color.argb(0, 255, 255, 255),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawPath(sheenPath, sheenPaint)

        // 3. Soft inner rounded bevel edge frame
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 10f
            shader = LinearGradient(
                0f, 0f, SIZE.toFloat(), SIZE.toFloat(),
                Color.argb(115, 255, 255, 255), Color.argb(24, 255, 255, 255),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRoundRect(RectF(20f, 20f, SIZE - 20f, SIZE - 20f), 96f, 96f, framePaint)

        // 4. Optional glowing golden rim for x2 Bonus Target tiles
        if (isBonusX2) {
            val bonusPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 22f
                color = Color.argb(230, 251, 191, 36)
            }
            canvas.drawRoundRect(RectF(22f, 22f, SIZE - 22f, SIZE - 22f), 92f, 92f, bonusPaint)
        }

        // 5. Crisp embossed white emblem (centered slightly higher if parody pill is shown)
        canvas.save()
        if (parodyMode) {
            canvas.translate(SIZE * 0.5f, SIZE * 0.44f)
            canvas.scale(0.84f, 0.84f)
            canvas.translate(-SIZE * 0.5f, -SIZE * 0.5f)
        }
        drawEmblemWithShadow(canvas, appId, info.emblemAccentArgb)
        canvas.restore()

        // 6. Subtle name pill in Safe Parody Mode
        if (parodyMode) {
            drawParodyBadge(canvas, info.parodyName)
        }

        // 7. Tiny x2 corner stamp for Bonus x2 tiles
        if (isBonusX2) {
            val badgeRect = RectF(SIZE - 150f, 38f, SIZE - 36f, 114f)
            val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(251, 191, 36) }
            canvas.drawRoundRect(badgeRect, 38f, 38f, pillPaint)
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(15, 23, 42)
                textSize = 48f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("×2", badgeRect.centerX(), badgeRect.centerY() + 17f, textPaint)
        }

        return bitmap
    }

    private fun drawParodyBadge(canvas: Canvas, name: String) {
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(145, 10, 15, 28)
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = Color.argb(95, 255, 255, 255)
        }
        val rect = RectF(74f, 384f, SIZE - 74f, 456f)
        canvas.drawRoundRect(rect, 36f, 36f, pillPaint)
        canvas.drawRoundRect(rect, 36f, 36f, strokePaint)

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 42f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(name, rect.centerX(), rect.centerY() + 15f, textPaint)
    }

    private fun drawEmblemWithShadow(canvas: Canvas, appId: AppId, accentColor: Int) {
        // Subtle drop shadow under embossed emblem
        canvas.save()
        canvas.translate(0f, 10f)
        drawEmblemShape(canvas, appId, Color.argb(80, 0, 0, 0), Color.argb(40, 0, 0, 0))
        canvas.restore()

        // Bright embossed white emblem
        drawEmblemShape(canvas, appId, Color.WHITE, accentColor)
    }

    private fun drawEmblemShape(canvas: Canvas, appId: AppId, primary: Int, accent: Int) {
        val cx = SIZE * 0.5f
        val cy = SIZE * 0.5f
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primary
            style = Paint.Style.FILL
        }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primary
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        when (appId) {
            AppId.INSTAGRAM -> {
                stroke.strokeWidth = 28f
                canvas.drawRoundRect(RectF(126f, 126f, 386f, 386f), 74f, 74f, stroke)
                canvas.drawCircle(cx, cy, 62f, stroke)
                canvas.drawCircle(332f, 180f, 18f, fill)
            }

            AppId.FACEBOOK -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = primary
                    textSize = 370f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }
                canvas.drawText("f", cx + 26f, cy + 162f, p)
            }

            AppId.TIKTOK -> {
                // Chromatic split offsets for authentic sleek feel
                if (primary == Color.WHITE) {
                    canvas.save()
                    canvas.translate(-12f, -8f)
                    drawNote(canvas, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent })
                    canvas.restore()
                    canvas.save()
                    canvas.translate(12f, 8f)
                    drawNote(canvas, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(254, 44, 85) })
                    canvas.restore()
                }
                drawNote(canvas, fill)
            }

            AppId.YOUTUBE -> {
                val pill = RectF(96f, 152f, 416f, 360f)
                stroke.strokeWidth = 26f
                canvas.drawRoundRect(pill, 58f, 58f, stroke)
                val tri = Path().apply {
                    moveTo(220f, 200f)
                    lineTo(324f, cy)
                    lineTo(220f, 312f)
                    close()
                }
                canvas.drawPath(tri, fill)
            }

            AppId.WHATSAPP -> {
                stroke.strokeWidth = 28f
                val bubble = RectF(126f, 122f, 386f, 376f)
                canvas.drawOval(bubble, stroke)
                val tail = Path().apply {
                    moveTo(176f, 356f)
                    lineTo(132f, 404f)
                    lineTo(222f, 370f)
                    close()
                }
                canvas.drawPath(tail, fill)
                // Clean handset arc
                val phone = Path().apply {
                    moveTo(202f, 206f)
                    cubicTo(192f, 260f, 244f, 312f, 300f, 300f)
                }
                stroke.strokeWidth = 34f
                canvas.drawPath(phone, stroke)
                canvas.drawCircle(206f, 198f, 20f, fill)
                canvas.drawCircle(306f, 298f, 20f, fill)
            }

            AppId.CHATGPT -> {
                stroke.strokeWidth = 24f
                for (i in 0 until 6) {
                    canvas.save()
                    canvas.rotate(i * 60f, cx, cy)
                    canvas.drawRoundRect(RectF(cx - 42f, 124f, cx + 42f, cy + 16f), 42f, 42f, stroke)
                    canvas.restore()
                }
            }

            AppId.CLAUDE -> {
                stroke.strokeWidth = 30f
                for (i in 0 until 10) {
                    val ang = Math.toRadians(i * 36.0 + 14.0)
                    val len = if (i % 2 == 0) 136f else 108f
                    val x2 = cx + cos(ang).toFloat() * len
                    val y2 = cy + sin(ang).toFloat() * len
                    canvas.drawLine(cx, cy, x2, y2, stroke)
                }
                canvas.drawCircle(cx, cy, 26f, fill)
            }

            AppId.GEMINI -> {
                // Iconic 4-point smooth concave star
                drawFourPointStar(canvas, cx - 10f, cy + 6f, 140f, fill)
                drawFourPointStar(canvas, cx + 108f, cy - 102f, 36f, fill)
            }

            AppId.SPOTIFY -> {
                stroke.strokeWidth = 28f
                canvas.drawCircle(cx, cy, 134f, stroke)
                val arc1 = RectF(158f, 184f, 354f, 340f)
                val arc2 = RectF(176f, 232f, 336f, 360f)
                val arc3 = RectF(196f, 276f, 316f, 378f)
                stroke.strokeWidth = 24f
                canvas.drawArc(arc1, 206f, 128f, false, stroke)
                stroke.strokeWidth = 20f
                canvas.drawArc(arc2, 206f, 128f, false, stroke)
                stroke.strokeWidth = 17f
                canvas.drawArc(arc3, 206f, 128f, false, stroke)
            }

            AppId.JIOSAAVN -> {
                stroke.strokeWidth = 26f
                canvas.drawCircle(cx, cy, 128f, stroke)
                val wave = Path().apply {
                    moveTo(166f, 294f)
                    cubicTo(192f, 198f, 268f, 192f, 286f, 290f)
                    cubicTo(302f, 346f, 338f, 268f, 348f, 214f)
                }
                stroke.strokeWidth = 24f
                canvas.drawPath(wave, stroke)
                canvas.drawCircle(216f, 216f, 18f, fill)
            }

            AppId.NETFLIX -> {
                // Sleek folded ribbon "N"
                val leftBar = RectF(156f, 118f, 218f, 394f)
                val rightBar = RectF(294f, 118f, 356f, 394f)
                val dimFill = Paint(fill).apply {
                    alpha = if (primary == Color.WHITE) 210 else 120
                }
                canvas.drawRect(leftBar, dimFill)
                canvas.drawRect(rightBar, dimFill)
                val diag = Path().apply {
                    moveTo(156f, 118f)
                    lineTo(222f, 118f)
                    lineTo(356f, 394f)
                    lineTo(290f, 394f)
                    close()
                }
                canvas.drawPath(diag, fill)
            }

            AppId.SONYLIV -> {
                stroke.strokeWidth = 24f
                canvas.drawRoundRect(RectF(126f, 148f, 386f, 364f), 64f, 64f, stroke)
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = primary
                    textSize = 128f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                    letterSpacing = 0.08f
                }
                canvas.drawText("LIV", cx, cy + 44f, p)
            }
        }
    }

    private fun drawNote(canvas: Canvas, paint: Paint) {
        val stem = RectF(264f, 120f, 314f, 312f)
        canvas.drawRoundRect(stem, 20f, 20f, paint)
        canvas.drawCircle(226f, 316f, 68f, paint)
        val innerCut = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 23, 42)
        }
        canvas.drawCircle(226f, 316f, 28f, innerCut)
        val flag = Path().apply {
            moveTo(292f, 120f)
            cubicTo(318f, 174f, 362f, 194f, 392f, 192f)
            lineTo(392f, 240f)
            cubicTo(348f, 242f, 312f, 224f, 290f, 192f)
            close()
        }
        canvas.drawPath(flag, paint)
    }

    private fun drawFourPointStar(canvas: Canvas, cx: Float, cy: Float, r: Float, paint: Paint) {
        val path = Path().apply {
            moveTo(cx, cy - r)
            quadTo(cx + r * 0.14f, cy - r * 0.14f, cx + r, cy)
            quadTo(cx + r * 0.14f, cy + r * 0.14f, cx, cy + r)
            quadTo(cx - r * 0.14f, cy + r * 0.14f, cx - r, cy)
            quadTo(cx - r * 0.14f, cy - r * 0.14f, cx, cy - r)
            close()
        }
        canvas.drawPath(path, paint)
    }
}

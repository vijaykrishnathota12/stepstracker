package com.steptracker.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import com.steptracker.ui.theme.AppColors

/**
 * The one canonical Orbitra brand mark — a gradient planet with a tilted
 * orbit ring and a traveling satellite. Used in the splash screen and the
 * Home header mini-logo so the app has a single consistent logo instead of
 * two different hand-drawn sketches.
 */
@Composable
fun OrbitraLogo(size: Dp, animated: Boolean = true, modifier: Modifier = Modifier) {
    val rotation = if (animated) {
        val infinite = rememberInfiniteTransition(label = "orbitra-logo")
        val angle by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(4000, easing = LinearEasing), RepeatMode.Restart),
            label = "angle"
        )
        angle
    } else 55f

    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val planet = this.size.minDimension * 0.28f
            val orbitR = this.size.minDimension * 0.44f

            // Outer ambient glow
            drawCircle(
                brush = AppColors.glow(AppColors.Blue),
                radius = orbitR + planet * 0.6f,
                center = Offset(cx, cy)
            )

            // Planet core shadow + gradient body
            drawCircle(color = Color(0xFF0D1B36), radius = planet + 3f, center = Offset(cx, cy))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(AppColors.Cyan, AppColors.Blue, AppColors.Purple, Color(0xFF0D1B36)),
                    center = Offset(cx - planet * 0.25f, cy - planet * 0.25f),
                    radius = planet * 1.6f
                ),
                radius = planet,
                center = Offset(cx, cy)
            )

            // Orbit ring — gradient stroke that fades out at both ends
            rotate(degrees = -22f, pivot = Offset(cx, cy)) {
                drawOval(
                    brush = Brush.linearGradient(
                        listOf(
                            AppColors.Purple.copy(alpha = 0f),
                            AppColors.Purple.copy(alpha = 0.85f),
                            AppColors.Pink.copy(alpha = 0.95f),
                            AppColors.Purple.copy(alpha = 0.85f),
                            AppColors.Purple.copy(alpha = 0f)
                        )
                    ),
                    topLeft = Offset(cx - orbitR, cy - orbitR * 0.36f),
                    size = Size(orbitR * 2, orbitR * 0.72f),
                    style = Stroke(width = this.size.minDimension * 0.035f)
                )
            }

            // Satellite traveling the ring
            val rad = Math.toRadians(rotation.toDouble())
            val sx = cx + (orbitR * Math.cos(rad)).toFloat()
            val sy = cy + (orbitR * 0.38f * Math.sin(rad)).toFloat()
            drawCircle(color = AppColors.Green.copy(alpha = 0.35f), radius = planet * 0.22f, center = Offset(sx, sy))
            drawCircle(color = AppColors.Green, radius = planet * 0.12f, center = Offset(sx, sy))
        }
    }
}

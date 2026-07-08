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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import com.steptracker.ui.theme.AppColors

/**
 * The one canonical Orbitra brand mark — an Earth-like planet (ocean blue
 * with green continents) with a tilted orbit ring and a traveling
 * satellite. Used in the splash screen and the Home header mini-logo so the
 * app has a single consistent logo instead of two different hand-drawn
 * sketches.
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
            val tiltDeg = -22f

            // Outer ambient glow
            drawCircle(
                brush = AppColors.glow(AppColors.Blue),
                radius = orbitR + planet * 0.6f,
                center = Offset(cx, cy)
            )

            // Saturn-style rings: a wide outer band plus a narrower inner band
            // (a hint of the Cassini division). Each is split into a back half,
            // drawn before the planet, and a front half, drawn after — so the
            // ring visually passes *behind* the planet on one side and *in
            // front* on the other, instead of a single stroke sitting flatly
            // on top of the planet's face.
            val outerStroke = Stroke(width = this.size.minDimension * 0.05f, cap = StrokeCap.Round)
            val innerStroke = Stroke(width = this.size.minDimension * 0.026f, cap = StrokeCap.Round)
            val outerBrush = Brush.linearGradient(
                listOf(
                    AppColors.Purple.copy(alpha = 0f),
                    AppColors.Purple.copy(alpha = 0.85f),
                    AppColors.Pink.copy(alpha = 0.95f),
                    AppColors.Purple.copy(alpha = 0.85f),
                    AppColors.Purple.copy(alpha = 0f)
                )
            )
            val innerBrush = Brush.linearGradient(
                listOf(
                    AppColors.Pink.copy(alpha = 0f),
                    AppColors.Pink.copy(alpha = 0.55f),
                    AppColors.Purple.copy(alpha = 0.65f),
                    AppColors.Pink.copy(alpha = 0.55f),
                    AppColors.Pink.copy(alpha = 0f)
                )
            )
            val outerTopLeft = Offset(cx - orbitR, cy - orbitR * 0.36f)
            val outerSize    = Size(orbitR * 2f, orbitR * 0.72f)
            val innerR       = orbitR * 0.76f
            val innerTopLeft = Offset(cx - innerR, cy - innerR * 0.36f)
            val innerSize    = Size(innerR * 2f, innerR * 0.72f)

            fun DrawScope.drawRingHalf(back: Boolean) {
                val startAngle = if (back) 180f else 0f
                rotate(degrees = tiltDeg, pivot = Offset(cx, cy)) {
                    drawArc(
                        brush = innerBrush, startAngle = startAngle, sweepAngle = 180f,
                        useCenter = false, topLeft = innerTopLeft, size = innerSize, style = innerStroke
                    )
                    drawArc(
                        brush = outerBrush, startAngle = startAngle, sweepAngle = 180f,
                        useCenter = false, topLeft = outerTopLeft, size = outerSize, style = outerStroke
                    )
                }
            }

            // Satellite position along the (tilted) outer ring — tilt is applied
            // manually here so we know, per-frame, whether it's on the back or
            // front half and can draw it in the matching pass below.
            val tiltRad = Math.toRadians(tiltDeg.toDouble())
            val cosT = Math.cos(tiltRad)
            val sinT = Math.sin(tiltRad)
            val rad = Math.toRadians(rotation.toDouble())
            val localX = orbitR.toDouble() * Math.cos(rad)
            val localY = orbitR.toDouble() * 0.38 * Math.sin(rad)
            val satBehindPlanet = Math.sin(rad) < 0.0
            val satCenter = Offset(
                (cx + (localX * cosT - localY * sinT)).toFloat(),
                (cy + (localX * sinT + localY * cosT)).toFloat()
            )

            fun DrawScope.drawSatellite() {
                drawCircle(color = AppColors.Green.copy(alpha = 0.35f), radius = planet * 0.22f, center = satCenter)
                drawCircle(color = AppColors.Green, radius = planet * 0.12f, center = satCenter)
            }

            // Back half of the rings (+ satellite, if it's currently there) — under the planet
            drawRingHalf(back = true)
            if (satBehindPlanet) drawSatellite()

            // Planet core shadow + ocean body
            val planetCenter = Offset(cx, cy)
            drawCircle(color = Color(0xFF0D1B36), radius = planet + 3f, center = planetCenter)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF6EC1E8), Color(0xFF2E75B6), Color(0xFF14385E)),
                    center = Offset(cx - planet * 0.3f, cy - planet * 0.3f),
                    radius = planet * 1.7f
                ),
                radius = planet,
                center = planetCenter
            )

            // Continents + cloud wisp, clipped to the planet's own circle
            clipPath(Path().apply { addOval(Rect(center = planetCenter, radius = planet)) }) {
                val continent1 = Path().apply {
                    moveTo(cx - planet * 0.55f, cy - planet * 0.35f)
                    cubicTo(
                        cx - planet * 0.10f, cy - planet * 0.75f,
                        cx + planet * 0.35f, cy - planet * 0.50f,
                        cx + planet * 0.12f, cy - planet * 0.05f
                    )
                    cubicTo(
                        cx - planet * 0.05f, cy + planet * 0.10f,
                        cx - planet * 0.65f, cy - planet * 0.02f,
                        cx - planet * 0.55f, cy - planet * 0.35f
                    )
                    close()
                }
                drawPath(continent1, color = Color(0xFF4F8B3B))

                val continent2 = Path().apply {
                    moveTo(cx + planet * 0.10f, cy + planet * 0.15f)
                    cubicTo(
                        cx + planet * 0.55f, cy + planet * 0.08f,
                        cx + planet * 0.60f, cy + planet * 0.58f,
                        cx + planet * 0.20f, cy + planet * 0.62f
                    )
                    cubicTo(
                        cx - planet * 0.02f, cy + planet * 0.52f,
                        cx - planet * 0.08f, cy + planet * 0.22f,
                        cx + planet * 0.10f, cy + planet * 0.15f
                    )
                    close()
                }
                drawPath(continent2, color = Color(0xFF3E7A34))

                drawCircle(
                    color = Color(0xFF4F8B3B),
                    radius = planet * 0.14f,
                    center = Offset(cx - planet * 0.4f, cy + planet * 0.4f)
                )

                // Faint cloud wisp for a touch of realism
                drawArc(
                    color = Color.White.copy(alpha = 0.28f),
                    startAngle = 200f, sweepAngle = 100f,
                    useCenter = false,
                    topLeft = Offset(cx - planet * 0.9f, cy - planet * 0.55f),
                    size = Size(planet * 1.8f, planet * 1.1f),
                    style = Stroke(width = planet * 0.12f, cap = StrokeCap.Round)
                )
            }

            // Front half of the rings (+ satellite, if it's currently there) —
            // drawn over the planet, hugging its lower edge like Saturn's rings.
            drawRingHalf(back = false)
            if (!satBehindPlanet) drawSatellite()
        }
    }
}

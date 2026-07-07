package com.steptracker.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.steptracker.ui.theme.AppColors
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(onFinished: () -> Unit) {

    // Fade in animation
    val alpha by animateFloatAsState(
        targetValue   = 1f,
        animationSpec = tween(1000),
        label         = "fade"
    )

    // Orbit ring rotation
    val rotation by rememberInfiniteTransition(label = "orbit").animateFloat(
        initialValue   = 0f,
        targetValue    = 360f,
        animationSpec  = infiniteRepeatable(
            animation  = tween(3000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )

    // Navigate away after 3 seconds
    LaunchedEffect(Unit) {
        delay(3000)
        onFinished()
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(AppColors.BgDeep),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {

            // ── Planet + Orbit Logo ──────────────────────────────────────
            Box(
                Modifier.size(180.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val cx     = size.width  / 2f
                    val cy     = size.height / 2f
                    val planet = size.minDimension * 0.28f
                    val orbitR = size.minDimension * 0.44f

                    // Outer glow ring
                    drawCircle(
                        color  = AppColors.Blue.copy(alpha = 0.08f),
                        radius = orbitR + 18f,
                        center = Offset(cx, cy)
                    )

                    // Orbit ring track
                    drawOval(
                        color   = AppColors.Blue.copy(alpha = 0.18f),
                        topLeft = Offset(cx - orbitR, cy - orbitR * 0.38f),
                        size    = Size(orbitR * 2, orbitR * 0.76f),
                        style   = Stroke(width = 2.5f)
                    )

                    // Planet body — gradient effect using layers
                    drawCircle(
                        color  = Color(0xFF1A3A6A),
                        radius = planet + 6f,
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        brush  = Brush.radialGradient(
                            colors = listOf(
                                AppColors.Blue,
                                Color(0xFF1A4A8A),
                                Color(0xFF0D1F3C)
                            ),
                            center = Offset(cx - planet * 0.2f, cy - planet * 0.2f),
                            radius = planet
                        ),
                        radius = planet,
                        center = Offset(cx, cy)
                    )

                    // Planet ring (Saturn style)
                    rotate(degrees = -25f, pivot = Offset(cx, cy)) {
                        drawOval(
                            brush   = Brush.linearGradient(
                                colors = listOf(
                                    AppColors.Blue.copy(alpha = 0.0f),
                                    AppColors.Blue.copy(alpha = 0.7f),
                                    AppColors.Purple.copy(alpha = 0.9f),
                                    AppColors.Blue.copy(alpha = 0.7f),
                                    AppColors.Blue.copy(alpha = 0.0f),
                                )
                            ),
                            topLeft = Offset(cx - planet * 1.7f, cy - planet * 0.22f),
                            size    = Size(planet * 3.4f, planet * 0.44f),
                            style   = Stroke(width = 5f)
                        )
                    }

                    // Orbiting dot (small moon)
                    val angleRad = Math.toRadians(rotation.toDouble())
                    val moonX    = cx + (orbitR * Math.cos(angleRad) * 1f).toFloat()
                    val moonY    = cy + (orbitR * 0.38f * Math.sin(angleRad)).toFloat()

                    // Moon glow
                    drawCircle(
                        color  = AppColors.Green.copy(alpha = 0.3f),
                        radius = 14f,
                        center = Offset(moonX, moonY)
                    )
                    // Moon
                    drawCircle(
                        color  = AppColors.Green,
                        radius = 7f,
                        center = Offset(moonX, moonY)
                    )
                }
            }

            Spacer(Modifier.height(32.dp))

            // ── App name ─────────────────────────────────────────────────
            Text(
                text       = "ORBITRA",
                fontSize   = 38.sp,
                fontWeight = FontWeight.Bold,
                color      = AppColors.TextPrimary,
                letterSpacing = 8.sp
            )

            Spacer(Modifier.height(8.dp))

            // ── Tagline ───────────────────────────────────────────────────
            Text(
                text      = "Your daily health, in motion",
                fontSize  = 14.sp,
                color     = AppColors.Blue,
                textAlign = TextAlign.Center,
                letterSpacing = 1.sp
            )

            Spacer(Modifier.height(60.dp))

            // ── Subtle loading dots ───────────────────────────────────────
            LoadingDots()
        }
    }
}

@Composable
private fun LoadingDots() {
    val infiniteTransition = rememberInfiniteTransition(label = "dots")

    val dot1 by infiniteTransition.animateFloat(
        initialValue  = 0.3f, targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(600), RepeatMode.Reverse,
            initialStartOffset = StartOffset(0)
        ), label = "d1"
    )
    val dot2 by infiniteTransition.animateFloat(
        initialValue  = 0.3f, targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(600), RepeatMode.Reverse,
            initialStartOffset = StartOffset(200)
        ), label = "d2"
    )
    val dot3 by infiniteTransition.animateFloat(
        initialValue  = 0.3f, targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(600), RepeatMode.Reverse,
            initialStartOffset = StartOffset(400)
        ), label = "d3"
    )

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(dot1, dot2, dot3).forEach { a ->
            Canvas(Modifier.size(8.dp)) {
                drawCircle(color = AppColors.Blue.copy(alpha = a))
            }
        }
    }
}
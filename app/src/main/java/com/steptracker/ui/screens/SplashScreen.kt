package com.steptracker.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.steptracker.ui.components.OrbitraLogo
import com.steptracker.ui.theme.AppColors
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(onFinished: () -> Unit) {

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

            OrbitraLogo(size = 180.dp)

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
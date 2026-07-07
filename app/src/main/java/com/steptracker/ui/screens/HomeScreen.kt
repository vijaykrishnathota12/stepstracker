package com.steptracker.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.SensorsOff
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.steptracker.ui.theme.AppColors
import com.steptracker.viewmodel.FitnessViewModel
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@Composable
fun HomeScreen(viewModel: FitnessViewModel) {
    val state    by viewModel.uiState.collectAsState()
    val dateStr  = LocalDate.now().format(DateTimeFormatter.ofPattern("EEE, MMM d"))
    val hour     = LocalTime.now().hour
    val greeting = when {
        hour < 12 -> "Good morning"
        hour < 17 -> "Good afternoon"
        else      -> "Good evening"
    }
    val firstName = if (state.userName.isNotEmpty())
        state.userName.split(" ").first() else ""

    Column(
        Modifier
            .fillMaxSize()
            .background(AppColors.BgDeep)
            .verticalScroll(rememberScrollState())
    ) {
        // ── Top hero section ──────────────────────────────────────────────
        Box(
            Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        if (AppColors.IsLight)
                            listOf(Color(0xFFEFF6FF), Color(0xFFF8FAFF))
                        else
                            listOf(Color(0xFF0F1E3D), AppColors.BgDeep)
                    )
                )
                .padding(horizontal = 20.dp, vertical = 24.dp)
        ) {
            Column {
                // Header row
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment     = Alignment.Top
                ) {
                    Column {
                        Text(
                            if (firstName.isEmpty()) "$greeting!" else "$greeting,",
                            fontSize   = 16.sp,
                            color      = AppColors.TextSecondary,
                            fontWeight = FontWeight.Normal
                        )
                        if (firstName.isNotEmpty()) {
                            Text(
                                "$firstName! 👋",
                                fontSize   = 28.sp,
                                fontWeight = FontWeight.Bold,
                                color      = AppColors.TextPrimary
                            )
                        } else {
                            Text(
                                "Welcome! 👋",
                                fontSize   = 28.sp,
                                fontWeight = FontWeight.Bold,
                                color      = AppColors.TextPrimary
                            )
                        }
                        Text(dateStr, fontSize = 13.sp, color = AppColors.TextMuted)
                    }
                    MiniPlanetLogo()
                }

                Spacer(Modifier.height(28.dp))

                // ── Big Step Ring ─────────────────────────────────────────
                BigStepRing(
                    steps = state.todaySteps,
                    goal  = state.stepGoal
                )

                Spacer(Modifier.height(24.dp))

                // ── Stats row ─────────────────────────────────────────────
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    QuickStat(
                        icon  = Icons.Filled.LocalFireDepartment,
                        value = "${state.calories}",
                        label = "kcal",
                        color = AppColors.Orange
                    )
                    StatVertDivider()
                    QuickStat(
                        icon  = Icons.Filled.Place,
                        value = "%.2f".format(state.distanceKm),
                        label = "km",
                        color = AppColors.Cyan
                    )
                    StatVertDivider()
                    QuickStat(
                        icon  = Icons.Filled.Timer,
                        value = "${state.activeMinutes}",
                        label = "min",
                        color = AppColors.Purple
                    )
                    StatVertDivider()
                    QuickStat(
                        icon  = Icons.Filled.Whatshot,
                        value = "${state.currentStreak}",
                        label = "streak",
                        color = AppColors.Amber
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        if (!state.hasStepSensor) {
            SensorUnavailableBanner(Modifier.padding(horizontal = 16.dp))
            Spacer(Modifier.height(16.dp))
        }

        // ── Water card ────────────────────────────────────────────────────
        WaterCard(
            totalMl  = state.waterMl,
            goalMl   = state.waterGoalMl,
            onAdd250 = { viewModel.logWater(250) },
            onAdd500 = { viewModel.logWater(500) },
            onRemove = { viewModel.logWater(-250) },
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(Modifier.height(16.dp))

        // ── Health grid ───────────────────────────────────────────────────
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            HealthCard(
                icon     = Icons.Filled.EmojiEvents,
                title    = "Best streak",
                value    = "${state.bestStreak} days",
                gradient = listOf(Color(0xFF7C3AED), Color(0xFF4F46E5)),
                modifier = Modifier.weight(1f)
            )
            HealthCard(
                icon     = Icons.Filled.MonitorWeight,
                title    = "BMI",
                value    = if (state.bmi > 0) "%.1f".format(state.bmi)
                else "Not set",
                gradient = when {
                    state.bmi <= 0f   -> listOf(Color(0xFF0369A1), Color(0xFF0284C7))
                    state.bmi < 18.5f -> listOf(Color(0xFFD97706), Color(0xFFF59E0B))
                    state.bmi < 25f   -> listOf(Color(0xFF059669), Color(0xFF10B981))
                    state.bmi < 30f   -> listOf(Color(0xFFD97706), Color(0xFFF59E0B))
                    else              -> listOf(Color(0xFFDC2626), Color(0xFFEF4444))
                },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(80.dp))
    }
}

// ── Big Step Ring ─────────────────────────────────────────────────────────────
@Composable
private fun BigStepRing(steps: Int, goal: Int) {
    val progress     = (steps.toFloat() / goal.toFloat()).coerceIn(0f, 1f)
    val animProgress by animateFloatAsState(
        targetValue   = progress,
        animationSpec = tween(1400, easing = FastOutSlowInEasing),
        label         = "ring"
    )

    Box(
        Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier.size(220.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val strokeWidth = 22.dp.toPx()
                val radius      = (size.minDimension - strokeWidth) / 2f
                val center      = Offset(size.width / 2f, size.height / 2f)
                val topLeft     = Offset(center.x - radius, center.y - radius)
                val arcSize     = Size(radius * 2, radius * 2)

                // Background track
                drawArc(
                    color      = if (AppColors.IsLight) Color(0xFFE2E8F0) else Color(0xFF1E2D4A),
                    startAngle = -90f, sweepAngle = 360f,
                    useCenter  = false, topLeft = topLeft, size = arcSize,
                    style      = Stroke(strokeWidth, cap = StrokeCap.Round)
                )

                // Colored progress arc
                if (animProgress > 0f) {
                    val arcColors = when {
                        progress >= 1f -> listOf(Color(0xFF10B981), Color(0xFF34D399))
                        progress > 0.6f -> listOf(Color(0xFF3B82F6), Color(0xFF8B5CF6))
                        progress > 0.3f -> listOf(Color(0xFF06B6D4), Color(0xFF3B82F6))
                        else           -> listOf(Color(0xFFF97316), Color(0xFFEF4444))
                    }
                    drawArc(
                        brush      = Brush.sweepGradient(arcColors, center = center),
                        startAngle = -90f,
                        sweepAngle = 360f * animProgress,
                        useCenter  = false,
                        topLeft    = topLeft,
                        size       = arcSize,
                        style      = Stroke(strokeWidth, cap = StrokeCap.Round)
                    )
                }
            }

            // Center content
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "%,d".format(steps),
                    fontSize   = 44.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color      = AppColors.TextPrimary,
                    letterSpacing = (-1).sp
                )
                Text(
                    "steps",
                    fontSize  = 14.sp,
                    color     = AppColors.TextSecondary
                )
                Spacer(Modifier.height(6.dp))
                // Goal pill
                val pillColor = when {
                    progress >= 1f  -> AppColors.Green
                    progress > 0.5f -> AppColors.Blue
                    else            -> AppColors.Orange
                }
                Box(
                    Modifier
                        .background(pillColor.copy(alpha = 0.15f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 14.dp, vertical = 5.dp)
                ) {
                    Text(
                        if (progress >= 1f) "🎉 Goal reached!"
                        else "${(progress * 100).toInt()}% of ${"%,d".format(goal)}",
                        fontSize   = 12.sp,
                        color      = pillColor,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickStat(icon: ImageVector, value: String, label: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
        Spacer(Modifier.height(4.dp))
        Text(value, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = color)
        Text(label, fontSize = 11.sp, color = AppColors.TextMuted)
    }
}

@Composable
private fun SensorUnavailableBanner(modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .background(AppColors.Amber.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
            .border(1.dp, AppColors.Amber.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.SensorsOff, contentDescription = null, tint = AppColors.Amber, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text(
            "This device has no step sensor, so steps can't be counted automatically.",
            fontSize = 12.sp, color = AppColors.TextSecondary, lineHeight = 16.sp
        )
    }
}

@Composable
private fun StatVertDivider() {
    Box(Modifier.width(1.dp).height(44.dp).background(AppColors.Border))
}

// ── Water Card ────────────────────────────────────────────────────────────────
@Composable
fun WaterCard(
    totalMl: Int, goalMl: Int,
    onAdd250: () -> Unit, onAdd500: () -> Unit, onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glasses      = (totalMl / 250).coerceAtMost(goalMl / 250)
    val totalGlasses = (goalMl / 250).coerceAtMost(8)
    val progress     = (totalMl.toFloat() / goalMl).coerceIn(0f, 1f)

    Column(
        modifier
            .fillMaxWidth()
            .background(AppColors.BgCard, RoundedCornerShape(24.dp))
            .border(1.dp, AppColors.Border, RoundedCornerShape(24.dp))
            .padding(20.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment     = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    Modifier.size(36.dp)
                        .background(AppColors.Cyan.copy(alpha = 0.15f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Filled.WaterDrop, contentDescription = null, tint = AppColors.Cyan, modifier = Modifier.size(18.dp)) }
                Column {
                    Text("Water intake", fontSize = 15.sp,
                        fontWeight = FontWeight.Bold, color = AppColors.TextPrimary)
                    Text("Goal: ${goalMl/1000}.0L", fontSize = 11.sp, color = AppColors.TextMuted)
                }
            }
            Text(
                if (totalMl >= 1000) "%.1fL".format(totalMl / 1000f) else "${totalMl}ml",
                fontSize   = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color      = AppColors.Cyan
            )
        }

        Spacer(Modifier.height(14.dp))

        // Progress bar
        Box(Modifier.fillMaxWidth().height(8.dp)
            .background(AppColors.BgInset, RoundedCornerShape(8.dp))) {
            Box(Modifier.fillMaxWidth(progress).height(8.dp)
                .background(
                    Brush.horizontalGradient(listOf(AppColors.Cyan, AppColors.Blue)),
                    RoundedCornerShape(8.dp)
                ))
        }

        Spacer(Modifier.height(14.dp))

        // Glasses row
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.Bottom) {
            val heights = listOf(28, 32, 36, 32, 34, 30, 32, 28)
            (0 until totalGlasses).forEach { i ->
                Box(
                    Modifier.weight(1f).height(heights[i % heights.size].dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (i < glasses) AppColors.Cyan else AppColors.BgInset)

                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // Buttons
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WaterActionBtn("−", onRemove, Modifier.weight(0.8f), false)
            WaterActionBtn("+250 ml", onAdd250, Modifier.weight(1.3f), true)
            WaterActionBtn("+500 ml", onAdd500, Modifier.weight(1f), false)
        }
    }
}

@Composable
private fun WaterActionBtn(label: String, onClick: () -> Unit, modifier: Modifier, primary: Boolean) {
    Box(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (primary)
                    AppColors.Cyan.copy(alpha = 0.15f)
                else AppColors.BgInset
            )
            .border(
                1.dp,
                if (primary) AppColors.Cyan.copy(alpha = 0.5f) else AppColors.Border,
                RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, fontSize = 13.sp,
            color      = if (primary) AppColors.Cyan else AppColors.TextSecondary,
            fontWeight = if (primary) FontWeight.Bold else FontWeight.Normal)
    }
}

// ── Health card ───────────────────────────────────────────────────────────────
@Composable
private fun HealthCard(icon: ImageVector, title: String, value: String, gradient: List<Color>, modifier: Modifier) {
    Box(
        modifier
            .height(90.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(gradient))
            .padding(16.dp)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                Text(title, fontSize = 11.sp, color = Color.White.copy(alpha = 0.8f))
            }
            Spacer(Modifier.height(8.dp))
            Text(value, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
    }
}

// ── Mini planet logo ──────────────────────────────────────────────────────────
@Composable
fun MiniPlanetLogo() {
    val rotation by rememberInfiniteTransition(label = "mini").animateFloat(
        initialValue  = 0f, targetValue   = 360f,
        animationSpec = infiniteRepeatable(tween(3000, easing = LinearEasing), RepeatMode.Restart),
        label         = "rot"
    )
    Box(Modifier.size(52.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val cx = size.width / 2f; val cy = size.height / 2f
            val planet = size.minDimension * 0.28f
            val orbitR = size.minDimension * 0.42f
            drawCircle(color = AppColors.Blue.copy(alpha = 0.12f), radius = orbitR + 5f, center = Offset(cx, cy))
            drawOval(color = AppColors.Blue.copy(alpha = 0.25f),
                topLeft = Offset(cx - orbitR, cy - orbitR * 0.38f),
                size = Size(orbitR * 2, orbitR * 0.76f), style = Stroke(1.5f))
            drawCircle(color = Color(0xFF1A3A6A), radius = planet + 2f, center = Offset(cx, cy))
            drawCircle(brush = Brush.radialGradient(
                listOf(AppColors.Cyan, AppColors.Blue, Color(0xFF0D1F3C)),
                center = Offset(cx - planet * 0.2f, cy - planet * 0.2f), radius = planet),
                radius = planet, center = Offset(cx, cy))
            rotate(-25f, Offset(cx, cy)) {
                drawOval(brush = Brush.linearGradient(listOf(
                    AppColors.Purple.copy(0f), AppColors.Purple.copy(0.8f),
                    AppColors.Pink.copy(0.9f), AppColors.Purple.copy(0.8f), AppColors.Purple.copy(0f))),
                    topLeft = Offset(cx - planet * 1.7f, cy - planet * 0.22f),
                    size = Size(planet * 3.4f, planet * 0.44f), style = Stroke(3f))
            }
            val rad = Math.toRadians(rotation.toDouble())
            val mx = cx + (orbitR * Math.cos(rad)).toFloat()
            val my = cy + (orbitR * 0.38f * Math.sin(rad)).toFloat()
            drawCircle(color = AppColors.Green.copy(0.3f), radius = 5f, center = Offset(mx, my))
            drawCircle(color = AppColors.Green, radius = 3f, center = Offset(mx, my))
        }
    }
}

// ── Step Ring Card (kept for compatibility) ───────────────────────────────────
@Composable
fun StepRingCard(steps: Int, goal: Int, calories: Int, distanceKm: Float, activeMin: Int) {
    BigStepRing(steps = steps, goal = goal)
}
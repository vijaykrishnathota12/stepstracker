package com.steptracker.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material.icons.filled.SensorsOff
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.core.content.ContextCompat
import com.steptracker.data.repository.WeatherInfo
import com.steptracker.ui.components.AchievementBadge
import com.steptracker.ui.components.MetricTile
import com.steptracker.ui.components.OrbitraLogo
import com.steptracker.ui.theme.AppColors
import com.steptracker.ui.theme.Season
import com.steptracker.util.ShareCards
import com.steptracker.viewmodel.FitnessViewModel
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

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

    // Weather is the app's one online feature — ask for coarse location once
    // per Home visit if not already granted, then fetch. A denial just means
    // no weather card shows; nothing else about the app depends on this.
    val context = LocalContext.current
    val requestLocationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> if (granted) viewModel.loadWeather() }
    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) viewModel.loadWeather()
        else requestLocationPermission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
    }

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
                .background(AppColors.seasonalHeroGradient())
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
                                "$firstName!",
                                fontSize   = 28.sp,
                                fontWeight = FontWeight.Bold,
                                color      = AppColors.TextPrimary
                            )
                        } else {
                            Text(
                                "Welcome!",
                                fontSize   = 28.sp,
                                fontWeight = FontWeight.Bold,
                                color      = AppColors.TextPrimary
                            )
                        }
                        Text("$dateStr  ${Season.current().emoji}", fontSize = 13.sp, color = AppColors.TextMuted)
                    }
                    OrbitraLogo(size = 52.dp)
                }

                Spacer(Modifier.height(20.dp))

                // ── Big Step Ring (with a halo, not a filled glow disc) ────
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Box(
                        Modifier
                            .size(252.dp)
                            .background(AppColors.ringGlow(AppColors.Blue), CircleShape)
                    )
                    BigStepRing(steps = state.todaySteps, goal = state.stepGoal, streak = state.currentStreak, dateStr = dateStr)
                }

                Spacer(Modifier.height(20.dp))

                // ── Stats row ─────────────────────────────────────────────
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricTile(Icons.Filled.LocalFireDepartment, "${state.calories}", "kcal", AppColors.Orange, Modifier.weight(1f))
                    MetricTile(Icons.Filled.Place, "%.2f".format(state.distanceKm), "km", AppColors.Cyan, Modifier.weight(1f))
                    MetricTile(Icons.Filled.Timer, "${state.activeMinutes}", "min", AppColors.Purple, Modifier.weight(1f))
                    MetricTile(Icons.Filled.LocalFireDepartment, "${state.currentStreak}", "streak", AppColors.Amber, Modifier.weight(1f))
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        val weather = state.weather
        if (weather != null) {
            WeatherCard(weather, Modifier.padding(horizontal = 16.dp))
            Spacer(Modifier.height(16.dp))
        }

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
        val daysWithSteps = state.weeklySteps.count { it > 0 }
        val weeklyAvg = if (daysWithSteps > 0) state.weeklySteps.sum() / daysWithSteps else 0

        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            HealthCard(
                icon     = Icons.Filled.EmojiEvents,
                title    = "Best streak",
                value    = "${state.bestStreak} days",
                gradient = listOf(Color(0xFF7C3AED), Color(0xFF4F46E5)),
                modifier = Modifier.weight(1f)
            )
            HealthCard(
                icon     = Icons.Filled.Scale,
                title    = "BMI",
                value    = if (state.bmi > 0) "%.1f".format(state.bmi) else "Not set",
                gradient = when {
                    state.bmi <= 0f   -> listOf(Color(0xFF0369A1), Color(0xFF0284C7))
                    state.bmi < 18.5f -> listOf(Color(0xFFD97706), Color(0xFFF59E0B))
                    state.bmi < 25f   -> listOf(Color(0xFF059669), Color(0xFF10B981))
                    state.bmi < 30f   -> listOf(Color(0xFFD97706), Color(0xFFF59E0B))
                    else              -> listOf(Color(0xFFDC2626), Color(0xFFEF4444))
                },
                modifier = Modifier.weight(1f)
            )
            HealthCard(
                icon     = Icons.AutoMirrored.Filled.TrendingUp,
                title    = "Weekly avg",
                value    = "%,d steps".format(weeklyAvg),
                gradient = listOf(Color(0xFF0E7490), Color(0xFF0369A1)),
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(16.dp))

        // ── Achievements ──────────────────────────────────────────────────
        Text(
            "ACHIEVEMENTS", fontSize = 11.sp, color = AppColors.TextMuted,
            fontWeight = FontWeight.Medium, letterSpacing = 0.4.sp,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(Modifier.height(10.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AchievementBadge(Icons.Filled.Flag, "Goal met", state.todaySteps >= state.stepGoal)
            AchievementBadge(Icons.Filled.LocalFireDepartment, "10K steps", state.todaySteps >= 10_000)
            AchievementBadge(Icons.Filled.WaterDrop, "Hydrated", state.waterMl >= state.waterGoalMl)
            AchievementBadge(Icons.Filled.EmojiEvents, "Week streak", state.currentStreak >= 7)
            AchievementBadge(Icons.Filled.MilitaryTech, "100K club", state.totalStepsAllTime >= 100_000)
        }

        Spacer(Modifier.height(80.dp))
    }
}

// ── Big Step Ring ─────────────────────────────────────────────────────────────
@Composable
private fun BigStepRing(steps: Int, goal: Int, streak: Int, dateStr: String) {
    val progress     = (steps.toFloat() / goal.toFloat()).coerceIn(0f, 1f)
    val animProgress by animateFloatAsState(
        targetValue   = progress,
        animationSpec = tween(1400, easing = FastOutSlowInEasing),
        label         = "ring"
    )
    val context = LocalContext.current

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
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

    if (progress >= 1f) {
        Spacer(Modifier.height(10.dp))
        Row(
            Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(AppColors.BgCardElevated)
                .clickable {
                    val bitmap = ShareCards.renderDailyCard(steps, goal, dateStr, streak)
                    ShareCards.shareToWhatsApp(
                        context, bitmap, "orbitra_daily_goal.png",
                        "I just hit %,d steps today on Orbitra! 🏆".format(steps)
                    )
                }
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(Icons.Filled.Share, contentDescription = null, tint = AppColors.Blue, modifier = Modifier.size(14.dp))
            Text("Share achievement", fontSize = 12.sp, color = AppColors.Blue, fontWeight = FontWeight.Medium)
        }
    }
    }
}

@Composable
private fun WeatherCard(weather: WeatherInfo, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .background(AppColors.BgCardElevated, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(weather.emoji, fontSize = 24.sp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                "${weather.temperatureC.roundToInt()}°C · ${weather.condition}",
                fontSize = 14.sp, fontWeight = FontWeight.Medium, color = AppColors.TextPrimary
            )
            Text(weather.placeName, fontSize = 11.sp, color = AppColors.TextMuted)
        }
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

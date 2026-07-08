package com.steptracker.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.steptracker.ui.components.ChartEmptyState
import com.steptracker.ui.components.SelectableChart
import com.steptracker.ui.theme.AppColors
import com.steptracker.util.ShareCards
import com.steptracker.viewmodel.FitnessViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.DayOfWeek
import java.time.temporal.TemporalAdjusters

@Composable
fun WeeklyScreen(viewModel: FitnessViewModel) {
    val state by viewModel.uiState.collectAsState()

    // Week navigation
    var weekOffset by remember { mutableIntStateOf(0) }

    // Calculate week start and end based on offset
    val today      = LocalDate.now()
    val weekStart  = today
        .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        .plusWeeks(weekOffset.toLong())
    val weekEnd    = weekStart.plusDays(6)
    val fmt        = DateTimeFormatter.ofPattern("MMM d")
    val weekLabel  = "${weekStart.format(fmt)} – ${weekEnd.format(fmt)}, ${weekStart.year}"

    val days       = listOf("Mon","Tue","Wed","Thu","Fri","Sat","Sun")

    // Get today's index in current week
    val todayIdx = if (weekOffset == 0)
        (today.dayOfWeek.value - 1).coerceIn(0, 6)
    else -1

    // Any week's real history lives in the DB — load it per navigation. Today's
    // cell (when the current week is showing) stays wired to the live ViewModel
    // state instead, so it keeps updating as new steps/water come in.
    var stepsByDate by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var waterByDate by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }

    LaunchedEffect(weekOffset) {
        stepsByDate = viewModel.getStepsInRange(weekStart.toString(), weekEnd.toString())
            .associate { it.dateKey to it.steps }
        waterByDate = viewModel.getWaterInRange(weekStart.toString(), weekEnd.toString())
            .associate { it.dateKey to it.total }
    }

    val steps = List(7) { i ->
        if (i == todayIdx) state.todaySteps
        else stepsByDate[weekStart.plusDays(i.toLong()).toString()] ?: 0
    }
    val water = List(7) { i ->
        val ml = if (i == todayIdx) state.waterMl
            else waterByDate[weekStart.plusDays(i.toLong()).toString()] ?: 0
        ml / 1000f
    }

    val totalSteps  = steps.sum()
    val totalWater  = water.sum()
    val daysElapsed = if (weekOffset == 0) todayIdx + 1 else 7
    val avgSteps    = if (daysElapsed > 0) totalSteps / daysElapsed else 0

    // Word-cloud data for the same two datasets — category words, not raw numbers.
    val stepsWords = (0..6).mapNotNull { i ->
        if (steps[i] > 0) (if (steps[i] >= state.stepGoal) "Goal met" else "Below goal") else null
    }.groupingBy { it }.eachCount().toList()
    val waterWords = (0..6).mapNotNull { i ->
        if (water[i] > 0f) (if (water[i] * 1000 >= state.waterGoalMl) "Hydrated" else "Under goal") else null
    }.groupingBy { it }.eachCount().toList()

    Column(
        Modifier
            .fillMaxSize()
            .background(AppColors.BgDeep)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(16.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment     = Alignment.CenterVertically
        ) {
            Text(
                when {
                    weekOffset == 0  -> "This week"
                    weekOffset == -1 -> "Last week"
                    weekOffset < 0   -> "${-weekOffset} weeks ago"
                    else             -> "This week"
                },
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold, color = AppColors.TextPrimary
            )

            if (totalSteps > 0) {
                ShareWeekButton(
                    totalSteps  = totalSteps,
                    avgSteps    = avgSteps,
                    activeDays  = steps.count { it > 0 },
                    weekLabel   = weekLabel
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // ── Week navigation ───────────────────────────────────────────────
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment     = Alignment.CenterVertically
        ) {
            // Previous week button
            Box(
                Modifier
                    .background(AppColors.BgCard, RoundedCornerShape(10.dp))
                    .border(1.dp, AppColors.Border, RoundedCornerShape(10.dp))
                    .clickable { weekOffset-- }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text("‹ Prev", fontSize = 13.sp, color = AppColors.Blue)
            }

            Text(weekLabel, fontSize = 12.sp, color = AppColors.TextMuted,
                textAlign = TextAlign.Center)

            // Next week button — disabled if on current week
            Box(
                Modifier
                    .background(
                        if (weekOffset < 0) AppColors.BgCard else AppColors.BgInset,
                        RoundedCornerShape(10.dp)
                    )
                    .border(1.dp, AppColors.Border, RoundedCornerShape(10.dp))
                    .clickable(enabled = weekOffset < 0) { weekOffset++ }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text("Next ›", fontSize = 13.sp,
                    color = if (weekOffset < 0) AppColors.Blue else AppColors.TextMuted)
            }
        }

        Spacer(Modifier.height(14.dp))

        // ── Summary badges ────────────────────────────────────────────────
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SummaryBadge(
                "%,d".format(totalSteps), "total steps",
                AppColors.Blue, Modifier.weight(1f)
            )
            SummaryBadge(
                "%.1fL".format(totalWater), "total water",
                AppColors.Green, Modifier.weight(1f)
            )
            SummaryBadge(
                "%,d".format(avgSteps), "avg/day",
                AppColors.Purple, Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(16.dp))

        // ── Steps chart ───────────────────────────────────────────────────
        WeekCard("Steps per day — goal: ${"%,d".format(state.stepGoal)}") {
            Spacer(Modifier.height(8.dp))
            if (totalSteps == 0) {
                ChartEmptyState("No step data for this week")
            } else {
                SelectableChart(
                    labels         = days,
                    values         = steps.map { it.toFloat() },
                    maxValue       = maxOf(state.stepGoal.toFloat(), steps.max().toFloat()),
                    color          = AppColors.Blue,
                    wordCloudWords = stepsWords,
                    highlightIndex = todayIdx,
                    valueLabel     = { v -> if (v >= 1000) "${"%.0f".format(v / 1000)}k" else "%.0f".format(v) }
                )
            }
        }
        Spacer(Modifier.height(14.dp))

        // ── Water chart ───────────────────────────────────────────────────
        WeekCard("Water intake per day (L) — goal: ${state.waterGoalMl/1000}.0L") {
            Spacer(Modifier.height(8.dp))
            if (totalWater == 0f) {
                ChartEmptyState("No water data for this week")
            } else {
                SelectableChart(
                    labels         = days,
                    values         = water,
                    maxValue       = maxOf(state.waterGoalMl / 1000f, water.max()),
                    color          = AppColors.Green,
                    wordCloudWords = waterWords,
                    highlightIndex = todayIdx,
                    valueLabel     = { v -> "%.1f".format(v) }
                )
            }
        }
        Spacer(Modifier.height(14.dp))

        // ── Day breakdown ─────────────────────────────────────────────────
        WeekCard("Day breakdown") {
            days.forEachIndexed { i, day ->
                val dayDate = weekStart.plusDays(i.toLong())
                val isPast  = dayDate.isBefore(today)
                val isToday = i == todayIdx

                Row(
                    Modifier.fillMaxWidth().padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        day,
                        fontSize   = 14.sp,
                        color      = if (isToday) AppColors.Blue else AppColors.TextPrimary,
                        fontWeight = if (isToday) FontWeight.SemiBold else FontWeight.Normal,
                        modifier   = Modifier.width(36.dp)
                    )
                    if (isToday) {
                        Box(
                            Modifier
                                .background(Color(0xFF162845), RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) { Text("today", fontSize = 9.sp, color = AppColors.Blue) }
                        Spacer(Modifier.width(4.dp))
                    }
                    Spacer(Modifier.weight(1f))

                    when {
                        steps[i] > 0 -> {
                            Column(horizontalAlignment = Alignment.End) {
                                Text("%,d steps".format(steps[i]),
                                    fontSize = 13.sp, color = AppColors.TextPrimary)
                                Text("%.1fL water".format(water[i]),
                                    fontSize = 11.sp, color = AppColors.TextMuted)
                            }
                            Spacer(Modifier.width(8.dp))
                            Box(
                                Modifier
                                    .background(
                                        if (steps[i] >= state.stepGoal) Color(0xFF0A2A1A)
                                        else Color(0xFF2A1208),
                                        RoundedCornerShape(8.dp)
                                    )
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    if (steps[i] >= state.stepGoal) "✓ Goal" else "Below",
                                    fontSize = 11.sp,
                                    color    = if (steps[i] >= state.stepGoal)
                                        AppColors.Green else Color(0xFFF97316)
                                )
                            }
                        }
                        isToday -> {
                            Text("Just started", fontSize = 12.sp, color = AppColors.TextMuted)
                        }
                        isPast || weekOffset < 0 -> {
                            Text("No data", fontSize = 12.sp, color = AppColors.TextMuted)
                        }
                        else -> {
                            Text("Upcoming", fontSize = 12.sp, color = AppColors.TextMuted)
                        }
                    }
                }
                if (i < days.size - 1)
                    HorizontalDivider(
                        color     = AppColors.Border.copy(alpha = 0.4f),
                        thickness = 0.5.dp
                    )
            }
        }

        Spacer(Modifier.height(80.dp))
    }
}

@Composable
private fun WeekCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(AppColors.BgCard, RoundedCornerShape(20.dp))
            .border(1.dp, AppColors.Border, RoundedCornerShape(20.dp))
            .padding(18.dp)
    ) {
        Text(title.uppercase(), fontSize = 11.sp, color = AppColors.TextMuted,
            fontWeight = FontWeight.Medium, letterSpacing = 0.4.sp)
        Spacer(Modifier.height(12.dp))
        content()
    }
}

@Composable
private fun ShareWeekButton(totalSteps: Int, avgSteps: Int, activeDays: Int, weekLabel: String) {
    val context = LocalContext.current
    Box(
        Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(AppColors.Blue.copy(alpha = 0.15f))
            .border(1.dp, AppColors.Blue.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
            .clickable {
                val bitmap = ShareCards.renderWeeklyCard(totalSteps, avgSteps, activeDays, weekLabel)
                ShareCards.shareToWhatsApp(
                    context, bitmap, "orbitra_weekly_recap.png",
                    "My step recap for $weekLabel on Orbitra: %,d steps! 🚶".format(totalSteps)
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.Filled.Share, contentDescription = "Share this week", tint = AppColors.Blue, modifier = Modifier.size(17.dp))
    }
}

@Composable
private fun SummaryBadge(value: String, label: String, color: Color, modifier: Modifier) {
    Column(
        modifier
            .background(AppColors.BgCardElevated, RoundedCornerShape(16.dp))
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = color)
        Text(label, fontSize = 10.sp, color = AppColors.TextMuted,
            textAlign = TextAlign.Center)
    }
}
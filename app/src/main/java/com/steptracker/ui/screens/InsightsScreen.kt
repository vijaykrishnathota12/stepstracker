package com.steptracker.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.steptracker.ui.components.SelectableChart
import com.steptracker.ui.theme.AppColors
import com.steptracker.viewmodel.FitnessViewModel
import com.steptracker.viewmodel.FitnessUiState
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun InsightsScreen(viewModel: FitnessViewModel) {
    val state        by viewModel.uiState.collectAsState()
    var selectedTab  by remember { mutableIntStateOf(0) }
    var monthOffset  by remember { mutableIntStateOf(0) }
    val tabs         = listOf("Overview", "Goals", "Heatmap")

    val today        = LocalDate.now()
    val currentMonth = today.plusMonths(monthOffset.toLong())
    val monthLabel   = currentMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy"))

    Column(
        Modifier
            .fillMaxSize()
            .background(AppColors.BgDeep)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(16.dp))
        Text("Insights", fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold, color = AppColors.TextPrimary)
        Spacer(Modifier.height(8.dp))

        // ── Month navigation ──────────────────────────────────────────────
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment     = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .background(AppColors.BgCard, RoundedCornerShape(10.dp))
                    .border(1.dp, AppColors.Border, RoundedCornerShape(10.dp))
                    .clickable { monthOffset-- }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) { Text("‹ Prev", fontSize = 13.sp, color = AppColors.Blue) }

            Text(monthLabel, fontSize = 13.sp,
                color = AppColors.TextMuted, fontWeight = FontWeight.Medium)

            Box(
                Modifier
                    .background(
                        if (monthOffset < 0) AppColors.BgCard else AppColors.BgInset,
                        RoundedCornerShape(10.dp)
                    )
                    .border(1.dp, AppColors.Border, RoundedCornerShape(10.dp))
                    .clickable(enabled = monthOffset < 0) { monthOffset++ }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text("Next ›", fontSize = 13.sp,
                    color = if (monthOffset < 0) AppColors.Blue else AppColors.TextMuted)
            }
        }

        Spacer(Modifier.height(14.dp))

        // ── Tab row ───────────────────────────────────────────────────────
        Row(
            Modifier
                .fillMaxWidth()
                .background(AppColors.BgCard, RoundedCornerShape(12.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            tabs.forEachIndexed { i, label ->
                Box(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(9.dp))
                        .background(
                            if (selectedTab == i) Color(0xFF162845) else Color.Transparent
                        )
                        .clickable { selectedTab = i }
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium,
                        color = if (selectedTab == i) AppColors.Blue else AppColors.TextMuted)
                }
            }
        }
        Spacer(Modifier.height(16.dp))

        when (selectedTab) {
            0 -> OverviewContent(state, monthOffset)
            1 -> GoalsContent(state)
            2 -> HeatmapContent(viewModel, state, currentMonth)
        }

        Spacer(Modifier.height(80.dp))
    }
}

@Composable
private fun OverviewContent(state: FitnessUiState, monthOffset: Int) {
    val isCurrentMonth = monthOffset == 0

    // "Today" and "last 7 days" are both anchored to the real current date —
    // they don't mean anything for a month the user has navigated away from,
    // so only show them alongside the current month (the Heatmap tab is
    // what shows real history for a browsed month/day).
    if (isCurrentMonth) {
        // ── Daily stats ───────────────────────────────────────────────────
        Text("TODAY", fontSize = 11.sp, color = AppColors.TextMuted,
            fontWeight = FontWeight.Medium, letterSpacing = 0.4.sp,
            modifier = Modifier.padding(bottom = 8.dp))

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KpiBox(
                if (state.todaySteps > 0) "%,d".format(state.todaySteps) else "—",
                "steps", "", true, Modifier.weight(1f)
            )
            KpiBox(
                if (state.waterMl > 0) "%.1fL".format(state.waterMl / 1000f) else "—",
                "water", "", true, Modifier.weight(1f)
            )
            KpiBox(
                if (state.calories > 0) "${state.calories}" else "—",
                "kcal", "", true, Modifier.weight(1f)
            )
            KpiBox(
                "${state.currentStreak}",
                "streak", "days", true, Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(14.dp))

        // ── Today's progress bars ─────────────────────────────────────────
        InsightCard("Today's progress") {
            val stepProgress  = (state.todaySteps.toFloat() / state.stepGoal).coerceIn(0f, 1f)
            val waterProgress = (state.waterMl.toFloat() / state.waterGoalMl).coerceIn(0f, 1f)

            ProgressRow("Steps",
                "%,d / %,d".format(state.todaySteps, state.stepGoal),
                stepProgress, AppColors.Blue)
            Spacer(Modifier.height(10.dp))
            ProgressRow("Water",
                "%,d / %,d ml".format(state.waterMl, state.waterGoalMl),
                waterProgress, AppColors.Green)
            Spacer(Modifier.height(10.dp))
            ProgressRow("Distance",
                "%.2f / 7.0 km".format(state.distanceKm),
                (state.distanceKm / 7f).coerceIn(0f, 1f), AppColors.Purple)
            Spacer(Modifier.height(10.dp))
            ProgressRow("Calories",
                "${state.calories} / 400 kcal",
                (state.calories / 400f).coerceIn(0f, 1f), AppColors.Amber)
        }
        Spacer(Modifier.height(14.dp))

        // ── Weekly summary ──────────────────────────────────────────────────
        // Deliberately labeled "last 7 days" rather than "this week" — this uses
        // a rolling window ending today, not the Mon-Sun calendar week the
        // Weekly tab shows, and the two totals can legitimately differ.
        Text("LAST 7 DAYS", fontSize = 11.sp, color = AppColors.TextMuted,
            fontWeight = FontWeight.Medium, letterSpacing = 0.4.sp,
            modifier = Modifier.padding(bottom = 8.dp))

        val weeklyTotal   = state.weeklySteps.sum()
        val daysWithSteps = state.weeklySteps.count { it > 0 }
        val weeklyAvg     = if (daysWithSteps > 0) weeklyTotal / daysWithSteps else 0

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KpiBox("%,d".format(weeklyTotal), "total steps", "", true, Modifier.weight(1f))
            KpiBox("%,d".format(weeklyAvg),   "avg/day",     "", true, Modifier.weight(1f))
            KpiBox("$daysWithSteps/7",        "active days", "", true, Modifier.weight(1f))
        }
        Spacer(Modifier.height(14.dp))

        // Weekly step bar chart
        if (weeklyTotal > 0) {
            InsightCard("Steps, last 7 days") {
                // state.weeklySteps is a rolling 7-day window ending today (see
                // FitnessViewModel.alignToLastWeek), NOT a fixed Mon-Sun week — so
                // labels must be derived from the actual dates in that window
                // rather than a hardcoded M..S sequence, which only lined up by
                // coincidence when "today" happened to be a Sunday.
                val today = LocalDate.now()
                val days  = (6 downTo 0).map { offset ->
                    today.minusDays(offset.toLong())
                        .dayOfWeek
                        .getDisplayName(java.time.format.TextStyle.NARROW, java.util.Locale.getDefault())
                }
                val words = state.weeklySteps
                    .mapNotNull { v -> if (v > 0) (if (v >= state.stepGoal) "Goal met" else "Below goal") else null }
                    .groupingBy { it }.eachCount().toList()
                SelectableChart(
                    labels         = days,
                    values         = state.weeklySteps.map { it.toFloat() },
                    maxValue       = maxOf(state.stepGoal.toFloat(), state.weeklySteps.maxOrNull()?.toFloat() ?: 0f),
                    color          = AppColors.Blue,
                    wordCloudWords = words,
                    highlightIndex = 6,
                    height         = 80.dp
                )
            }
            Spacer(Modifier.height(14.dp))
        }
    } else {
        InsightCard("Browsing a different month") {
            Text(
                "Switch to the Heatmap tab to see real step history for this month, or come back to the current month for today's stats.",
                fontSize = 12.sp, color = AppColors.TextMuted, lineHeight = 17.sp
            )
        }
        Spacer(Modifier.height(14.dp))
    }

    // ── Health tips ───────────────────────────────────────────────────────
    Text("HEALTH TIPS", fontSize = 11.sp, color = AppColors.TextMuted,
        fontWeight = FontWeight.Medium, letterSpacing = 0.4.sp,
        modifier = Modifier.padding(bottom = 8.dp))

    listOf(
        Triple(Icons.AutoMirrored.Filled.DirectionsWalk, "Start small",
            "Even 5,000 steps a day reduces risk of heart disease by 20%."),
        Triple(Icons.Filled.WaterDrop, "Hydration tip",
            "Drink a glass of water first thing in the morning to kickstart metabolism."),
        Triple(Icons.Filled.Schedule, "Best time to walk",
            "Morning walks boost energy and mood for the entire day."),
        Triple(Icons.Filled.Flag, "Goal setting",
            "Increase your step goal by 500 each week until you reach 10,000."),
    ).forEach { (icon, title, body) ->
        Row(
            Modifier.fillMaxWidth().padding(bottom = 8.dp)
                .background(AppColors.BgInset, RoundedCornerShape(14.dp))
                .border(1.dp, AppColors.Border, RoundedCornerShape(14.dp))
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                Modifier.size(32.dp)
                    .background(Color(0xFF0C2A4A), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) { Icon(icon, contentDescription = null, tint = AppColors.Blue, modifier = Modifier.size(15.dp)) }
            Column {
                Text(title, fontSize = 13.sp,
                    fontWeight = FontWeight.Medium, color = Color(0xFFC8D8F0))
                Text(body, fontSize = 11.sp,
                    color = AppColors.TextMuted, lineHeight = 16.sp)
            }
        }
    }
}

@Composable
private fun ProgressRow(label: String, valueText: String, progress: Float, color: Color) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 12.sp, color = AppColors.TextSecondary)
        Text(valueText, fontSize = 12.sp, color = color, fontWeight = FontWeight.Medium)
    }
    Spacer(Modifier.height(5.dp))
    Box(
        Modifier.fillMaxWidth().height(8.dp)
            .background(AppColors.BgInset, RoundedCornerShape(8.dp))
    ) {
        Box(
            Modifier.fillMaxWidth(progress).height(8.dp)
                .background(color, RoundedCornerShape(8.dp))
        )
    }
}

@Composable
private fun GoalsContent(state: FitnessUiState) {
    InsightCard("Today's goal achievement") {
        val stepPct  = (state.todaySteps.toFloat() / state.stepGoal).coerceIn(0f, 1f)
        val waterPct = (state.waterMl.toFloat() / state.waterGoalMl).coerceIn(0f, 1f)
        val calPct   = (state.calories.toFloat() / 400f).coerceIn(0f, 1f)
        val distPct  = (state.distanceKm / 7f).coerceIn(0f, 1f)

        listOf(
            Triple("Steps (${"%,d".format(state.stepGoal)}/day)",   stepPct,  AppColors.Blue),
            Triple("Water (${state.waterGoalMl/1000}.0L/day)",       waterPct, AppColors.Green),
            Triple("Distance (7km/day)",                              distPct,  AppColors.Purple),
            Triple("Calorie burn (400/day)",                          calPct,   AppColors.Amber),
        ).forEach { (label, pct, color) ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(label, fontSize = 12.sp, color = AppColors.TextSecondary)
                Text(
                    "${(pct * 100).toInt()}%",
                    fontSize = 12.sp, color = color, fontWeight = FontWeight.Medium
                )
            }
            Spacer(Modifier.height(5.dp))
            Box(
                Modifier.fillMaxWidth().height(8.dp)
                    .background(AppColors.BgInset, RoundedCornerShape(8.dp))
            ) {
                Box(
                    Modifier.fillMaxWidth(pct).height(8.dp)
                        .background(color, RoundedCornerShape(8.dp))
                )
            }
            Spacer(Modifier.height(12.dp))
        }
    }
    Spacer(Modifier.height(14.dp))

    // Today's stats summary
    InsightCard("Today's stats") {
        val statRows = listOf(
            Triple(Icons.AutoMirrored.Filled.DirectionsWalk,      "Steps walked",   "%,d".format(state.todaySteps)),
            Triple(Icons.Filled.WaterDrop,           "Water logged",   "%,d ml".format(state.waterMl)),
            Triple(Icons.Filled.LocalFireDepartment, "Calories burned","%,d kcal".format(state.calories)),
            Triple(Icons.Filled.Place,               "Distance",       "%.2f km".format(state.distanceKm)),
            Triple(Icons.Filled.Timer,               "Active minutes", "${state.activeMinutes} min"),
        )
        statRows.forEach { (icon, label, value) ->
            Row(
                Modifier.fillMaxWidth().padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(icon, contentDescription = null, tint = AppColors.TextSecondary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(10.dp))
                Text(label, fontSize = 13.sp,
                    color = AppColors.TextSecondary, modifier = Modifier.weight(1f))
                Text(value, fontSize = 13.sp,
                    color = AppColors.TextPrimary, fontWeight = FontWeight.Medium)
            }
            HorizontalDivider(color = AppColors.Border.copy(alpha = 0.3f), thickness = 0.5.dp)
        }
    }
}

@Composable
private fun HeatmapContent(
    viewModel: FitnessViewModel,
    state: FitnessUiState,
    currentMonth: java.time.LocalDate
) {
    val today      = LocalDate.now()
    val firstDay   = currentMonth.withDayOfMonth(1)
    val daysInMonth = currentMonth.lengthOfMonth()
    val lastDay    = currentMonth.withDayOfMonth(daysInMonth)
    val startOffset = firstDay.dayOfWeek.value - 1

    var stepsByDate by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    LaunchedEffect(currentMonth) {
        stepsByDate = viewModel.getStepsInRange(firstDay.toString(), lastDay.toString())
            .associate { it.dateKey to it.steps }
    }

    // Build step data — real for today and every past day in this month, from the DB
    var todayGridIndex = -1
    val stepData = buildList {
        repeat(startOffset) { add(0) }
        repeat(daysInMonth) { day ->
            val date = firstDay.plusDays(day.toLong())
            if (date == today) todayGridIndex = size
            add(
                when {
                    date == today  -> state.todaySteps
                    date > today   -> -1  // future
                    else           -> stepsByDate[date.toString()] ?: 0
                }
            )
        }
        // Pad to complete grid
        while (size % 7 != 0) add(-1)
    }

    val heatLow    = Color(0xFF7B1A1A)
    val heatMid    = Color(0xFFB45309)
    val heatHigh   = Color(0xFF22C55E)
    val noDataColor = Color(0xFF141F33)

    fun colorForFraction(fraction: Float): Color =
        if (fraction < 0.5f) lerp(heatLow, heatMid, fraction * 2f)
        else lerp(heatMid, heatHigh, (fraction - 0.5f) * 2f)

    InsightCard("Step activity — ${currentMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy"))}") {
        val dayLabels = listOf("M","T","W","T","F","S","S")
        Row(Modifier.fillMaxWidth()) {
            dayLabels.forEach { d ->
                Text(d, Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    fontSize  = 9.sp,
                    color     = AppColors.TextMuted)
            }
        }
        Spacer(Modifier.height(4.dp))

        val rows = (stepData.size + 6) / 7
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            (0 until rows).forEach { row ->
                Row(Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    (0 until 7).forEach { col ->
                        val idx = row * 7 + col
                        val v   = if (idx < stepData.size) stepData[idx] else -1
                        val bg  = when {
                            v < 0  -> Color(0xFF0A0F1E)   // future/padding — very dark
                            v == 0 -> noDataColor
                            else   -> colorForFraction((v.toFloat() / state.stepGoal).coerceIn(0f, 1f))
                        }
                        Box(
                            Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(bg)
                                .then(
                                    if (idx == todayGridIndex)
                                        Modifier.border(1.5.dp, AppColors.Blue, RoundedCornerShape(6.dp))
                                    else Modifier
                                )
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(
            verticalAlignment     = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("None", fontSize = 10.sp, color = AppColors.TextMuted)
            (listOf(noDataColor) + (0..3).map { colorForFraction(it / 3f) }).forEach { c ->
                Box(Modifier.size(14.dp).clip(RoundedCornerShape(4.dp)).background(c))
            }
            Text("Goal+", fontSize = 10.sp, color = AppColors.TextMuted)
        }
    }
}

@Composable
fun InsightCard(title: String, content: @Composable ColumnScope.() -> Unit) {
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
private fun KpiBox(
    value: String, label: String, trend: String,
    up: Boolean, modifier: Modifier
) {
    Column(
        modifier
            .background(AppColors.BgInset, RoundedCornerShape(14.dp))
            .border(1.dp, AppColors.Border, RoundedCornerShape(14.dp))
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold, color = AppColors.TextPrimary)
        Text(label, fontSize = 9.sp, color = AppColors.TextMuted)
        if (trend.isNotEmpty()) {
            Text(trend, fontSize = 9.sp,
                color = if (up) AppColors.Green else AppColors.Red)
        }
    }
}
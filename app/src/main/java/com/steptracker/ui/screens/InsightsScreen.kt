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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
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

    // ── Daily stats ───────────────────────────────────────────────────────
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

    // ── Today's progress bars ─────────────────────────────────────────────
    if (isCurrentMonth) {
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
    }

    // ── Weekly summary ────────────────────────────────────────────────────
    Text("THIS WEEK", fontSize = 11.sp, color = AppColors.TextMuted,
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
        InsightCard("Steps this week") {
            val days  = listOf("Mon","Tue","Wed","Thu","Fri","Sat","Sun")
            val maxV  = state.weeklySteps.maxOrNull()?.toFloat()?.coerceAtLeast(1f) ?: 1f
            val today = java.time.LocalDate.now().dayOfWeek.value - 1

            Row(
                Modifier.fillMaxWidth().height(80.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment     = Alignment.Bottom
            ) {
                days.forEachIndexed { i, day ->
                    val v    = state.weeklySteps.getOrElse(i) { 0 }
                    val frac = if (v > 0) (v / maxV).coerceIn(0.02f, 1f) else 0.02f
                    Column(
                        Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Box(
                            Modifier.fillMaxWidth().fillMaxHeight(frac)
                                .clip(androidx.compose.foundation.shape.RoundedCornerShape(
                                    topStart = 4.dp, topEnd = 4.dp))
                                .background(
                                    if (i == today) AppColors.Purple
                                    else if (v >= state.stepGoal) AppColors.Green
                                    else AppColors.Blue.copy(alpha = 0.6f)
                                )
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(day.first().toString(), fontSize = 9.sp, color = AppColors.TextMuted)
                    }
                }
            }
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
    val stepData = buildList {
        repeat(startOffset) { add(0) }
        repeat(daysInMonth) { day ->
            val date = firstDay.plusDays(day.toLong())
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

    val stepColors = listOf(
        Color(0xFF0D1626),  // no data
        Color(0xFF3B0A0A),  // very low — dark red
        Color(0xFF7B1A1A),  // low — red
        Color(0xFF1A4A1A),  // medium — dark green
        Color(0xFF22C55E)   // excellent — bright green
    )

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
                            v == 0 -> stepColors[0]        // no data
                            else   -> {
                                val ci = ((v.toFloat() / state.stepGoal * 4).toInt()).coerceIn(1, 4)
                                stepColors[ci]
                            }
                        }
                        Box(
                            Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .background(bg, RoundedCornerShape(4.dp))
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
            stepColors.forEach { c ->
                Box(Modifier.size(14.dp).background(c, RoundedCornerShape(3.dp)))
            }
            Text("Goal+", fontSize = 10.sp, color = AppColors.TextMuted)        }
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
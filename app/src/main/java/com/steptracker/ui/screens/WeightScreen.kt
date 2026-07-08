package com.steptracker.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.steptracker.data.model.WeightEntry
import com.steptracker.ui.components.BmiGradientScale
import com.steptracker.ui.components.ChartEmptyState
import com.steptracker.ui.components.GradientAreaChart
import com.steptracker.ui.components.PrimaryButton
import com.steptracker.ui.components.SelectableChart
import com.steptracker.ui.theme.AppColors
import com.steptracker.viewmodel.FitnessViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun WeightScreen(viewModel: FitnessViewModel) {
    val state        by viewModel.uiState.collectAsState()
    var newWeight    by remember { mutableStateOf("") }
    var saved        by remember { mutableStateOf(false) }
    var weekOffset   by remember { mutableIntStateOf(0) }

    val today      = LocalDate.now()
    val weekStart  = today.minusDays(today.dayOfWeek.value - 1L)
        .plusWeeks(weekOffset.toLong())
    val weekEnd    = weekStart.plusDays(6)
    val fmt        = DateTimeFormatter.ofPattern("MMM d")
    val weekLabel  = "${weekStart.format(fmt)} – ${weekEnd.format(fmt)}"

    // Query the real range for the browsed week — the "recent weights" state
    // only holds the latest 30 entries, which isn't enough once you page back
    // further than that many logged days.
    var weekWeights by remember { mutableStateOf<List<WeightEntry>>(emptyList()) }
    LaunchedEffect(weekOffset) {
        weekWeights = viewModel.getWeightsInRange(weekStart.toString(), weekEnd.toString())
    }

    val latestWeight = state.recentWeights.firstOrNull()?.weightKg ?: state.userWeightKg
    // state.bmi is the single shared source of truth (FitnessViewModel.observeBmi) —
    // keeping this screen's BMI in sync with Profile/Home rather than recomputing
    // it from a possibly-stale weight source.
    val bmi = state.bmi

    val bmiCategory = when {
        bmi <= 0f   -> "Set height in profile"
        bmi < 18.5f -> "Underweight"
        bmi < 25f   -> "Normal weight"
        bmi < 30f   -> "Overweight"
        else        -> "Obese"
    }

    val bmiColor = when {
        bmi <= 0f   -> AppColors.TextMuted
        bmi < 18.5f -> AppColors.Amber
        bmi < 25f   -> AppColors.Green
        bmi < 30f   -> AppColors.Amber
        else        -> AppColors.Red
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(AppColors.BgDeep)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(16.dp))
        Text("Weight & BMI", fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold, color = AppColors.TextPrimary)
        Spacer(Modifier.height(20.dp))

        // ── Current stats ─────────────────────────────────────────────────
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard(
                "%.1f".format(latestWeight),
                "kg", "Current weight",
                AppColors.Blue, Modifier.weight(1f)
            )
            StatCard(
                if (bmi > 0) "%.1f".format(bmi) else "—",
                "", "BMI",
                bmiColor, Modifier.weight(1f)
            )
            StatCard(
                bmiCategory.split(" ").first(),
                "", "Status",
                bmiColor, Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(14.dp))

        // ── Log today's weight ────────────────────────────────────────────
        Column(
            Modifier
                .fillMaxWidth()
                .background(AppColors.BgCard, RoundedCornerShape(20.dp))
                .border(1.dp, AppColors.Border, RoundedCornerShape(20.dp))
                .padding(18.dp)
        ) {
            Text("LOG TODAY'S WEIGHT", fontSize = 11.sp,
                color = AppColors.TextMuted, fontWeight = FontWeight.Medium,
                letterSpacing = 0.4.sp)
            Spacer(Modifier.height(12.dp))

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment     = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value         = newWeight,
                    onValueChange = { newWeight = it; saved = false },
                    placeholder   = {
                        Text("e.g. 70.5", fontSize = 14.sp, color = AppColors.TextMuted)
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine    = true,
                    modifier      = Modifier.weight(1f),
                    colors        = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor   = AppColors.Blue,
                        unfocusedBorderColor = AppColors.Border,
                        focusedTextColor     = AppColors.TextPrimary,
                        unfocusedTextColor   = AppColors.TextPrimary,
                        cursorColor          = AppColors.Blue
                    ),
                    suffix = {
                        Text("kg", fontSize = 14.sp, color = AppColors.TextMuted)
                    }
                )

                PrimaryButton(
                    text = "Log",
                    isSaved = saved,
                    savedText = "✓",
                    fullWidth = false,
                    horizontalPadding = 20.dp,
                    onClick = {
                        newWeight.toFloatOrNull()?.let { w ->
                            viewModel.logWeight(w)
                            saved = true
                        }
                    }
                )
            }

            if (state.todayWeightKg > 0f) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "Today: %.1f kg logged".format(state.todayWeightKg),
                    fontSize = 12.sp, color = AppColors.Green
                )
            }
        }
        Spacer(Modifier.height(14.dp))

        // ── Week navigation ───────────────────────────────────────────────
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment     = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .background(AppColors.BgCard, RoundedCornerShape(10.dp))
                    .border(1.dp, AppColors.Border, RoundedCornerShape(10.dp))
                    .clickable { weekOffset-- }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) { Text("‹ Prev", fontSize = 13.sp, color = AppColors.Blue) }

            Text(weekLabel, fontSize = 12.sp, color = AppColors.TextMuted)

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

        // ── Weekly weight chart ───────────────────────────────────────────
        Column(
            Modifier
                .fillMaxWidth()
                .background(AppColors.BgCard, RoundedCornerShape(20.dp))
                .border(1.dp, AppColors.Border, RoundedCornerShape(20.dp))
                .padding(18.dp)
        ) {
            Text("WEIGHT THIS WEEK (KG)", fontSize = 11.sp,
                color = AppColors.TextMuted, fontWeight = FontWeight.Medium,
                letterSpacing = 0.4.sp)
            Spacer(Modifier.height(14.dp))

            if (weekWeights.isEmpty()) {
                ChartEmptyState("No weight logged this week")
            } else {
                val days = listOf("Mon","Tue","Wed","Thu","Fri","Sat","Sun")
                val weightMap = weekWeights.associate { it.dateKey to it.weightKg }
                val values = (0..6).map { i -> weightMap[weekStart.plusDays(i.toLong()).toString()] ?: 0f }
                GradientAreaChart(
                    labels = days.map { it.first().toString() },
                    values = values,
                    color  = AppColors.Blue
                )
            }
        }
        Spacer(Modifier.height(14.dp))

        // ── BMI info card ─────────────────────────────────────────────────
        Column(
            Modifier
                .fillMaxWidth()
                .background(AppColors.BgCard, RoundedCornerShape(20.dp))
                .border(1.dp, AppColors.Border, RoundedCornerShape(20.dp))
                .padding(18.dp)
        ) {
            Text("BMI SCALE", fontSize = 11.sp,
                color = AppColors.TextMuted, fontWeight = FontWeight.Medium,
                letterSpacing = 0.4.sp)
            Spacer(Modifier.height(14.dp))
            BmiGradientScale(bmi)
            Spacer(Modifier.height(16.dp))

            listOf(
                Triple("< 18.5",     "Underweight", AppColors.Amber),
                Triple("18.5 – 24.9","Normal",      AppColors.Green),
                Triple("25 – 29.9",  "Overweight",  AppColors.Amber),
                Triple("> 30",       "Obese",        AppColors.Red),
            ).forEach { (range, label, color) ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(10.dp)
                            .background(color, RoundedCornerShape(3.dp))
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(label, fontSize = 13.sp,
                        color = AppColors.TextPrimary, modifier = Modifier.weight(1f))
                    Text(range, fontSize = 12.sp, color = AppColors.TextMuted)
                }
                if (label != "Obese") {
                    HorizontalDivider(
                        color = AppColors.Border.copy(alpha = 0.3f),
                        thickness = 0.5.dp
                    )
                }
            }
        }

        // ── BMI history (selectable graph type) ───────────────────────────
        if (state.userHeightCm > 0 && state.recentWeights.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(AppColors.BgCard, RoundedCornerShape(20.dp))
                    .border(1.dp, AppColors.Border, RoundedCornerShape(20.dp))
                    .padding(18.dp)
            ) {
                Text("BMI HISTORY", fontSize = 11.sp,
                    color = AppColors.TextMuted, fontWeight = FontWeight.Medium,
                    letterSpacing = 0.4.sp)
                Spacer(Modifier.height(14.dp))

                val bmiEntries = state.recentWeights.take(10).sortedBy { it.dateKey }
                val heightM    = state.userHeightCm / 100f
                val bmiLabels  = bmiEntries.map { LocalDate.parse(it.dateKey).format(DateTimeFormatter.ofPattern("M/d")) }
                val bmiValues  = bmiEntries.map { it.weightKg / (heightM * heightM) }
                val bmiWords   = bmiValues.map { v ->
                    when {
                        v < 18.5f -> "Underweight"
                        v < 25f   -> "Normal"
                        v < 30f   -> "Overweight"
                        else      -> "Obese"
                    }
                }.groupingBy { it }.eachCount().toList()

                SelectableChart(
                    labels         = bmiLabels,
                    values         = bmiValues,
                    maxValue       = 35f,
                    color          = AppColors.Purple,
                    wordCloudWords = bmiWords,
                    valueLabel     = { v -> "%.1f".format(v) }
                )
            }
        }

        // ── Weight history list ───────────────────────────────────────────
        if (state.recentWeights.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(AppColors.BgCard, RoundedCornerShape(20.dp))
                    .border(1.dp, AppColors.Border, RoundedCornerShape(20.dp))
                    .padding(18.dp)
            ) {
                Text("WEIGHT HISTORY", fontSize = 11.sp,
                    color = AppColors.TextMuted, fontWeight = FontWeight.Medium,
                    letterSpacing = 0.4.sp)
                Spacer(Modifier.height(12.dp))

                state.recentWeights.take(10).forEachIndexed { index, entry ->
                    val date = LocalDate.parse(entry.dateKey)
                    val entryBmi = if (state.userHeightCm > 0) {
                        val h = state.userHeightCm / 100f
                        entry.weightKg / (h * h)
                    } else 0f

                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                date.format(DateTimeFormatter.ofPattern("EEE, MMM d yyyy")),
                                fontSize = 13.sp, color = AppColors.TextPrimary
                            )
                            if (entryBmi > 0) {
                                Text("BMI: %.1f".format(entryBmi),
                                    fontSize = 11.sp, color = AppColors.TextMuted)
                            }
                        }
                        Text(
                            "%.1f kg".format(entry.weightKg),
                            fontSize   = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color      = AppColors.Blue
                        )
                    }
                    if (index < state.recentWeights.take(10).size - 1) {
                        HorizontalDivider(
                            color     = AppColors.Border.copy(alpha = 0.3f),
                            thickness = 0.5.dp
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(80.dp))
    }
}

@Composable
private fun StatCard(
    value: String, unit: String, label: String,
    color: Color, modifier: Modifier
) {
    Column(
        modifier
            .background(AppColors.BgCard, RoundedCornerShape(16.dp))
            .border(1.dp, AppColors.Border, RoundedCornerShape(16.dp))
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(value, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = color)
            if (unit.isNotEmpty()) {
                Spacer(Modifier.width(2.dp))
                Text(unit, fontSize = 11.sp, color = AppColors.TextMuted)
            }
        }
        Text(label, fontSize = 10.sp, color = AppColors.TextMuted,
            textAlign = TextAlign.Center)
    }
}
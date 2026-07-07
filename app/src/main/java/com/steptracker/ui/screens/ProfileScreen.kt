package com.steptracker.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Female
import androidx.compose.material.icons.filled.Height
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Male
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.*
import com.steptracker.ui.components.MetricTile
import com.steptracker.ui.components.PrimaryButton
import com.steptracker.ui.theme.AppColors
import com.steptracker.viewmodel.FitnessViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun ProfileScreen(viewModel: FitnessViewModel) {
    val state by viewModel.uiState.collectAsState()

    var name     by remember(state.userName)     { mutableStateOf(state.userName) }
    var age      by remember(state.userAge)      { mutableStateOf(if (state.userAge > 0) state.userAge.toString() else "") }
    var height   by remember(state.userHeightCm) { mutableStateOf(if (state.userHeightCm > 0) state.userHeightCm.toString() else "") }
    var weight   by remember(state.userWeightKg) { mutableStateOf(if (state.userWeightKg > 0) state.userWeightKg.toString() else "") }
    var gender   by remember(state.userGender)   { mutableStateOf(state.userGender) }
    var saved    by remember { mutableStateOf(false) }

    val bmi = if (height.toFloatOrNull() != null && weight.toFloatOrNull() != null &&
        height.toFloat() > 0) {
        val h = height.toFloat() / 100f
        weight.toFloat() / (h * h)
    } else state.bmi

    val bmiCategory = when {
        bmi <= 0f    -> "—"
        bmi < 18.5f  -> "Underweight"
        bmi < 25f    -> "Normal"
        bmi < 30f    -> "Overweight"
        else         -> "Obese"
    }

    val bmiColor = when {
        bmi <= 0f    -> AppColors.TextMuted
        bmi < 18.5f  -> AppColors.Amber
        bmi < 25f    -> AppColors.Green
        bmi < 30f    -> AppColors.Amber
        else         -> AppColors.Red
    }

    val memberSince = state.memberSinceDate?.let {
        LocalDate.parse(it).format(DateTimeFormatter.ofPattern("MMM yyyy"))
    } ?: "New"

    Column(
        Modifier
            .fillMaxSize()
            .background(AppColors.BgDeep)
            .verticalScroll(rememberScrollState())
    ) {
        Spacer(Modifier.height(16.dp))
        Text(
            "Profile", fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold, color = AppColors.TextPrimary,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(Modifier.height(16.dp))

        // ── Header banner: avatar + name + BMI pill ────────────────────────
        Column(
            Modifier
                .fillMaxWidth()
                .background(AppColors.heroGradient(), RoundedCornerShape(24.dp))
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .padding(horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                Modifier
                    .size(96.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF1E3A5F))
                    .border(
                        3.dp,
                        Brush.sweepGradient(listOf(AppColors.Blue, AppColors.Purple, AppColors.Cyan, AppColors.Blue)),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (name.isNotEmpty()) name.first().uppercase() else "?",
                    fontSize   = 38.sp,
                    fontWeight = FontWeight.Bold,
                    color      = AppColors.Blue
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                if (name.isNotEmpty()) name else "Your name",
                fontSize   = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color      = AppColors.TextPrimary
            )
            if (age.isNotEmpty()) {
                Text("Age $age", fontSize = 13.sp, color = AppColors.TextMuted)
            }
            Spacer(Modifier.height(12.dp))

            if (bmi > 0f) {
                Box(
                    Modifier
                        .background(bmiColor.copy(alpha = 0.16f), RoundedCornerShape(20.dp))
                        .border(1.dp, bmiColor.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Text(
                        "BMI %.1f · $bmiCategory".format(bmi),
                        fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = bmiColor
                    )
                }
            } else {
                Text(
                    "Fill in your details below to calculate BMI",
                    fontSize = 12.sp, color = AppColors.TextMuted
                )
            }
        }
        Spacer(Modifier.height(16.dp))

        // ── Stats overview ─────────────────────────────────────────────────
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MetricTile(
                Icons.Filled.CalendarMonth, memberSince, "member since",
                AppColors.Cyan, Modifier.weight(1f)
            )
            MetricTile(
                Icons.Filled.LocalFireDepartment, "${state.currentStreak}", "day streak",
                AppColors.Amber, Modifier.weight(1f)
            )
            MetricTile(
                Icons.AutoMirrored.Filled.DirectionsWalk, "%,d".format(state.totalStepsAllTime), "lifetime steps",
                AppColors.Purple, Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(16.dp))

        // ── BMI scale ─────────────────────────────────────────────────────
        if (bmi > 0f) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .background(AppColors.BgCard, RoundedCornerShape(20.dp))
                    .border(1.dp, AppColors.Border, RoundedCornerShape(20.dp))
                    .padding(18.dp)
            ) {
                Text("BMI SCALE", fontSize = 11.sp, color = AppColors.TextMuted,
                    fontWeight = FontWeight.Medium, letterSpacing = 0.4.sp)
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth()) {
                    BmiScaleBar("< 18.5", "Under-\nweight", AppColors.Amber,   Modifier.weight(1f))
                    BmiScaleBar("18.5-25","Normal",         AppColors.Green,   Modifier.weight(1f))
                    BmiScaleBar("25-30",  "Over-\nweight",  AppColors.Amber,   Modifier.weight(1f))
                    BmiScaleBar("> 30",   "Obese",          AppColors.Red,     Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
                // Indicator
                val pct = ((bmi - 10f) / 30f).coerceIn(0f, 1f)
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .background(AppColors.BgInset, RoundedCornerShape(6.dp))
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(pct)
                            .height(6.dp)
                            .background(bmiColor, RoundedCornerShape(6.dp))
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Your BMI: %.1f — %s".format(bmi, bmiCategory),
                    fontSize = 12.sp, color = bmiColor, fontWeight = FontWeight.Medium
                )
            }
            Spacer(Modifier.height(16.dp))
        }

        // ── Personal details form ─────────────────────────────────────────
        Column(Modifier.padding(horizontal = 16.dp)) {
            SettingSection("Personal details") {
                ProfileField(Icons.Filled.Person, "Full name", name, "Enter your name", KeyboardType.Text) {
                    name = it; saved = false
                }
                Spacer(Modifier.height(14.dp))

                // Gender selector
                Text("Gender", fontSize = 12.sp, color = AppColors.TextMuted)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        Triple("Male", Icons.Filled.Male, AppColors.Blue),
                        Triple("Female", Icons.Filled.Female, AppColors.Pink),
                        Triple("Other", Icons.Filled.Person, AppColors.Purple)
                    ).forEach { (g, icon, accent) ->
                        val selected = gender == g
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(if (selected) accent.copy(alpha = 0.18f) else AppColors.BgInset)
                                .border(
                                    1.dp,
                                    if (selected) accent else AppColors.Border,
                                    RoundedCornerShape(20.dp)
                                )
                                .clickable { gender = g; saved = false }
                                .padding(horizontal = 14.dp, vertical = 7.dp)
                        ) {
                            Icon(icon, contentDescription = null, tint = if (selected) accent else AppColors.TextMuted, modifier = Modifier.size(15.dp))
                            Text(g, fontSize = 12.sp, color = if (selected) accent else AppColors.TextMuted)
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))

            // ── Body measurements ─────────────────────────────────────────
            SettingSection("Body measurements") {
                ProfileField(Icons.Filled.Cake, "Age", age, "Years", KeyboardType.Number) {
                    age = it; saved = false
                }
                Spacer(Modifier.height(14.dp))
                ProfileField(Icons.Filled.Height, "Height (cm)", height, "e.g. 175", KeyboardType.Decimal) {
                    height = it; saved = false
                }
                Spacer(Modifier.height(14.dp))
                ProfileField(Icons.Filled.Scale, "Weight (kg)", weight, "e.g. 70.5", KeyboardType.Decimal) {
                    weight = it; saved = false
                }
            }
            Spacer(Modifier.height(20.dp))

            PrimaryButton(
                text = "Save profile",
                isSaved = saved,
                savedText = "✓ Profile saved!",
                onClick = {
                    viewModel.saveProfile(
                        name     = name,
                        age      = age.toIntOrNull() ?: 0,
                        heightCm = height.toFloatOrNull() ?: 0f,
                        weightKg = weight.toFloatOrNull() ?: 0f,
                        gender   = gender
                    )
                    saved = true
                }
            )

            Spacer(Modifier.height(80.dp))
        }
    }
}

@Composable
private fun ProfileField(
    icon: ImageVector,
    label: String,
    value: String,
    placeholder: String,
    keyboardType: KeyboardType,
    onValueChange: (String) -> Unit
) {
    Text(label, fontSize = 12.sp, color = AppColors.TextMuted)
    Spacer(Modifier.height(5.dp))
    OutlinedTextField(
        value         = value,
        onValueChange = onValueChange,
        placeholder   = {
            Text(placeholder, fontSize = 14.sp, color = AppColors.TextMuted)
        },
        leadingIcon = {
            Icon(icon, contentDescription = null, tint = AppColors.TextSecondary, modifier = Modifier.size(18.dp))
        },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        singleLine    = true,
        modifier      = Modifier.fillMaxWidth(),
        colors        = OutlinedTextFieldDefaults.colors(
            focusedBorderColor   = AppColors.Blue,
            unfocusedBorderColor = AppColors.Border,
            focusedTextColor     = AppColors.TextPrimary,
            unfocusedTextColor   = AppColors.TextPrimary,
            cursorColor          = AppColors.Blue
        )
    )
}

@Composable
private fun BmiScaleBar(range: String, label: String, color: Color, modifier: Modifier) {
    Column(modifier.padding(horizontal = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(8.dp)
                .background(color.copy(alpha = 0.3f), RoundedCornerShape(4.dp))
        )
        Spacer(Modifier.height(4.dp))
        Text(range, fontSize = 8.sp, color = color, fontWeight = FontWeight.Medium)
        Text(label, fontSize = 8.sp, color = AppColors.TextMuted)
    }
}

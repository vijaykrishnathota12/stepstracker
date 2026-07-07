package com.steptracker.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.unit.*
import com.steptracker.ui.theme.AppColors
import com.steptracker.viewmodel.FitnessViewModel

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

    Column(
        Modifier
            .fillMaxSize()
            .background(AppColors.BgDeep)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(16.dp))
        Text("Profile", fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold, color = AppColors.TextPrimary)
        Spacer(Modifier.height(20.dp))

        // ── Avatar + BMI card ─────────────────────────────────────────────
        Column(
            Modifier
                .fillMaxWidth()
                .background(AppColors.BgCard, RoundedCornerShape(20.dp))
                .border(1.dp, AppColors.Border, RoundedCornerShape(20.dp))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Avatar circle
            Box(
                Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF1E3A5F)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (name.isNotEmpty()) name.first().uppercase() else "?",
                    fontSize   = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color      = AppColors.Blue
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                if (name.isNotEmpty()) name else "Your name",
                fontSize   = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color      = AppColors.TextPrimary
            )
            if (age.isNotEmpty()) {
                Text("Age $age", fontSize = 13.sp, color = AppColors.TextMuted)
            }
            Spacer(Modifier.height(16.dp))

            // BMI display
            if (bmi > 0f) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    BmiStat("BMI", "%.1f".format(bmi), bmiColor)
                    BmiStat("Status", bmiCategory, bmiColor)
                    BmiStat("Weight", "${weight}kg", AppColors.Blue)
                    BmiStat("Height", "${height}cm", AppColors.Purple)
                }
            } else {
                Text(
                    "Fill in your details below to calculate BMI",
                    fontSize = 12.sp,
                    color    = AppColors.TextMuted
                )
            }
        }
        Spacer(Modifier.height(16.dp))

        // ── BMI scale ─────────────────────────────────────────────────────
        if (bmi > 0f) {
            Column(
                Modifier
                    .fillMaxWidth()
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
        SettingSection("Personal details") {
            ProfileField("Full name", name, "Enter your name", KeyboardType.Text) {
                name = it; saved = false
            }
            Spacer(Modifier.height(10.dp))

            // Gender selector
            Text("Gender", fontSize = 12.sp, color = AppColors.TextMuted)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Male", "Female", "Other").forEach { g ->
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                if (gender == g) Color(0xFF1E3A5F) else AppColors.BgInset
                            )
                            .border(
                                1.dp,
                                if (gender == g) AppColors.Blue else AppColors.Border,
                                RoundedCornerShape(20.dp)
                            )
                            .clickable { gender = g; saved = false }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(g, fontSize = 12.sp,
                            color = if (gender == g) AppColors.Blue else AppColors.TextMuted)
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))

        // ── Body measurements ─────────────────────────────────────────────
        SettingSection("Body measurements") {
            ProfileField("Age", age, "Years", KeyboardType.Number) {
                age = it; saved = false
            }
            Spacer(Modifier.height(10.dp))
            ProfileField("Height (cm)", height, "e.g. 175", KeyboardType.Decimal) {
                height = it; saved = false
            }
            Spacer(Modifier.height(10.dp))
            ProfileField("Weight (kg)", weight, "e.g. 70.5", KeyboardType.Decimal) {
                weight = it; saved = false
            }
        }
        Spacer(Modifier.height(20.dp))

        // ── Save button ───────────────────────────────────────────────────
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(if (saved) Color(0xFF0A2A1A) else Color(0xFF1E3A5F))
                .clickable {
                    viewModel.saveProfile(
                        name     = name,
                        age      = age.toIntOrNull() ?: 0,
                        heightCm = height.toFloatOrNull() ?: 0f,
                        weightKg = weight.toFloatOrNull() ?: 0f,
                        gender   = gender
                    )
                    saved = true
                }
                .padding(vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                if (saved) "✓ Profile saved!" else "Save profile",
                fontSize   = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color      = if (saved) AppColors.Green else AppColors.Blue
            )
        }

        Spacer(Modifier.height(80.dp))
    }
}

@Composable
private fun ProfileField(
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
private fun BmiStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = color)
        Text(label, fontSize = 10.sp, color = AppColors.TextMuted)
    }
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
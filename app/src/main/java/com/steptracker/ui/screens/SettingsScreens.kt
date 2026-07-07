package com.steptracker.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.navigation.NavController
import com.steptracker.ui.theme.AppColors
import com.steptracker.viewmodel.FitnessViewModel

@Composable
fun SettingsScreen(viewModel: FitnessViewModel, navController: NavController) {
    val state by viewModel.uiState.collectAsState()

    Column(
        Modifier
            .fillMaxSize()
            .background(AppColors.BgDeep)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(16.dp))
        Text("Settings", fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold, color = AppColors.TextPrimary)
        Spacer(Modifier.height(20.dp))

        SettingSection("Profile") {
            SettingRow(
                "👤",
                if (state.userName.isNotEmpty()) state.userName else "Set up profile",
                if (state.userAge > 0) "Age ${state.userAge}" else "Tap to set up"
            ) { navController.navigate("profile") }
        }
        Spacer(Modifier.height(14.dp))

        SettingSection("Health tracking") {
            SettingRow(
                "⚖️", "Weight & BMI",
                if (state.userWeightKg > 0) "%.1f kg".format(state.userWeightKg) else "Not set"
            ) { navController.navigate("weight") }
        }
        Spacer(Modifier.height(14.dp))

        SettingSection("Goals") {
            SettingRow(
                "🎯", "Daily step goal",
                "%,d steps".format(state.stepGoal)
            ) { navController.navigate("goals") }
            SDivider()
            SettingRow(
                "💧", "Daily water goal",
                "%.1fL".format(state.waterGoalMl / 1000f)
            ) { navController.navigate("goals") }
        }
        Spacer(Modifier.height(14.dp))

        SettingSection("Notifications") {
            SettingRow("🔔", "Reminders", "5 active") {
                navController.navigate("reminders")
            }
        }
        Spacer(Modifier.height(14.dp))

        SettingSection("Appearance") {
            Row(
                Modifier.fillMaxWidth().padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("🌙", fontSize = 18.sp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        if (state.isDarkTheme) "Dark mode" else "Light mode",
                        fontSize = 14.sp, color = AppColors.TextPrimary,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        if (state.isDarkTheme) "Switch to light mode" else "Switch to dark mode",
                        fontSize = 11.sp, color = AppColors.TextMuted
                    )
                }
                Switch(
                    checked         = state.isDarkTheme,
                    onCheckedChange = { viewModel.toggleTheme() },
                    colors          = SwitchDefaults.colors(
                        checkedThumbColor   = Color.White,
                        checkedTrackColor   = AppColors.Blue,
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = AppColors.TextMuted
                    )
                )
            }
        }
        Spacer(Modifier.height(14.dp))

        SettingSection("About") {
            SettingRow("🌍", "App name",     "Orbitra") {}
            SDivider()
            SettingRow("🗄", "Data storage", "On-device (SQLite)") {}
            SDivider()
            SettingRow("🔒", "Privacy",      "No data leaves device") {}
            SDivider()
            SettingRow("📱", "Version",      "1.0.0") {}
        }

        Spacer(Modifier.height(80.dp))
    }
}

data class Reminder(
    val id: Int, val time: String,
    val label: String, val desc: String,
    val on: Boolean
)

@Composable
fun ReminderSettingsScreen() {
    val reminders = remember {
        mutableStateListOf(
            Reminder(1, "7:30 AM",  "Morning nudge",      "Start your day with a step goal reminder",  true),
            Reminder(2, "12:00 PM", "Midday water check", "Drink water and move around",               true),
            Reminder(3, "3:00 PM",  "Afternoon activity", "A short walk beats the afternoon slump",    false),
            Reminder(4, "8:00 PM",  "Evening check-in",   "See how close you are to your daily goal",  true),
            Reminder(5, "9:30 PM",  "Goal summary",       "Full summary of today's steps and water",   true),
        )
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(AppColors.BgDeep)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(16.dp))
        Text("Reminders", fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold, color = AppColors.TextPrimary)
        Text(
            "All notifications are local — no internet needed.",
            fontSize = 13.sp, color = AppColors.TextMuted, lineHeight = 18.sp
        )
        Spacer(Modifier.height(16.dp))

        Column(
            Modifier
                .fillMaxWidth()
                .background(Color(0xFF0C2A4A), RoundedCornerShape(14.dp))
                .border(1.dp, Color(0xFF1A4A80), RoundedCornerShape(14.dp))
                .padding(14.dp)
        ) {
            Text("How reminders work", fontSize = 13.sp,
                fontWeight = FontWeight.Medium, color = AppColors.Blue)
            Spacer(Modifier.height(4.dp))
            Text(
                "Uses Android AlarmManager — fires even when the app is closed. " +
                        "Restarts automatically after reboot.",
                fontSize = 12.sp, color = Color(0xFF7AA8D0), lineHeight = 17.sp
            )
        }
        Spacer(Modifier.height(16.dp))

        SettingSection("Daily reminders") {
            reminders.forEachIndexed { i, r ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .background(AppColors.BgInset, RoundedCornerShape(10.dp))
                            .border(1.dp, AppColors.Border, RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(r.time, fontSize = 12.sp,
                            color = AppColors.Blue, fontWeight = FontWeight.Medium)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(r.label, fontSize = 14.sp,
                            color = AppColors.TextPrimary, fontWeight = FontWeight.Medium)
                        Text(r.desc, fontSize = 11.sp,
                            color = AppColors.TextMuted, lineHeight = 15.sp)
                    }
                    Switch(
                        checked         = r.on,
                        onCheckedChange = { reminders[i] = r.copy(on = it) },
                        colors          = SwitchDefaults.colors(
                            checkedTrackColor   = AppColors.Blue,
                            uncheckedTrackColor = AppColors.BgInset
                        )
                    )
                }
                if (i < reminders.size - 1) SDivider()
            }
        }

        Spacer(Modifier.height(80.dp))
    }
}

@Composable
fun GoalSettingsScreen(viewModel: FitnessViewModel) {
    val state     by viewModel.uiState.collectAsState()
    var stepGoal  by remember { mutableIntStateOf(state.stepGoal) }
    var waterGoal by remember { mutableIntStateOf(state.waterGoalMl) }
    var saved     by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .background(AppColors.BgDeep)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(16.dp))
        Text("Daily goals", fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold, color = AppColors.TextPrimary)
        Spacer(Modifier.height(20.dp))

        SettingSection("Step goal") {
            Spacer(Modifier.height(8.dp))
            Text("%,d steps / day".format(stepGoal), fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold, color = AppColors.Blue)
            Spacer(Modifier.height(10.dp))
            Slider(
                value         = stepGoal.toFloat(),
                onValueChange = { stepGoal = it.toInt(); saved = false },
                valueRange    = 3000f..20000f,
                steps         = 16,
                colors        = SliderDefaults.colors(
                    thumbColor         = AppColors.Blue,
                    activeTrackColor   = AppColors.Blue,
                    inactiveTrackColor = AppColors.Border
                )
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("3,000",  fontSize = 11.sp, color = AppColors.TextMuted)
                Text("20,000", fontSize = 11.sp, color = AppColors.TextMuted)
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(5000, 7500, 10000, 12000, 15000).forEach { p ->
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                if (stepGoal == p) Color(0xFF1E3A5F)
                                else AppColors.BgInset
                            )
                            .border(
                                1.dp,
                                if (stepGoal == p) AppColors.Blue else AppColors.Border,
                                RoundedCornerShape(20.dp)
                            )
                            .clickable { stepGoal = p; saved = false }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text("${p / 1000}k", fontSize = 12.sp,
                            color = if (stepGoal == p) AppColors.Blue else AppColors.TextMuted)
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))

        SettingSection("Water goal") {
            Spacer(Modifier.height(8.dp))
            Text("%.1f L / day".format(waterGoal / 1000f), fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold, color = AppColors.Green)
            Spacer(Modifier.height(10.dp))
            Slider(
                value         = waterGoal.toFloat(),
                onValueChange = { waterGoal = it.toInt(); saved = false },
                valueRange    = 500f..4000f,
                steps         = 6,
                colors        = SliderDefaults.colors(
                    thumbColor         = AppColors.Green,
                    activeTrackColor   = AppColors.Green,
                    inactiveTrackColor = AppColors.Border
                )
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("0.5L", fontSize = 11.sp, color = AppColors.TextMuted)
                Text("4L",   fontSize = 11.sp, color = AppColors.TextMuted)
            }
        }
        Spacer(Modifier.height(20.dp))

        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(if (saved) Color(0xFF0A2A1A) else Color(0xFF1E3A5F))
                .clickable { viewModel.updateGoals(stepGoal, waterGoal); saved = true }
                .padding(vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                if (saved) "✓ Goals saved!" else "Save goals",
                fontSize   = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color      = if (saved) AppColors.Green else AppColors.Blue
            )
        }

        Spacer(Modifier.height(80.dp))
    }
}

@Composable
fun SettingSection(title: String, content: @Composable ColumnScope.() -> Unit) {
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
fun SettingRow(icon: String, label: String, value: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(icon,  fontSize = 18.sp)
        Spacer(Modifier.width(12.dp))
        Text(label, fontSize = 14.sp,
            color = AppColors.TextPrimary, modifier = Modifier.weight(1f))
        Text(value, fontSize = 13.sp, color = AppColors.TextMuted)
        Spacer(Modifier.width(6.dp))
        Text("›", fontSize = 18.sp, color = AppColors.TextMuted)
    }
}

@Composable
fun SDivider() = HorizontalDivider(
    modifier  = Modifier.padding(start = 30.dp),
    color     = AppColors.Border.copy(alpha = 0.5f),
    thickness = 0.5.dp
)
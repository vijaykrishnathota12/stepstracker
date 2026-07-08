package com.steptracker

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.*
import com.steptracker.data.db.AppDatabase
import com.steptracker.data.repository.FitnessRepository
import com.steptracker.data.repository.WeatherRepository
import com.steptracker.notifications.NotificationHelper
import com.steptracker.ui.components.PrimaryButton
import com.steptracker.ui.screens.*
import com.steptracker.ui.theme.AppColors
import com.steptracker.ui.theme.StepTrackerTheme
import com.steptracker.util.AchievementSound
import com.steptracker.util.ShareCards
import com.steptracker.viewmodel.DailyGoalReached
import com.steptracker.viewmodel.FitnessViewModel
import com.steptracker.viewmodel.FitnessViewModelFactory
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class MainActivity : ComponentActivity() {

    private lateinit var repo: FitnessRepository

    private val requestNotificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) syncReminders()
    }

    private val requestActivityPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            StepCounterService.start(this)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        repo = FitnessRepository(AppDatabase.getInstance(this), this)
        val weatherRepo = WeatherRepository(this)

        // Set up notification channels
        NotificationHelper.setup(this)

        // Ask activity recognition (step sensor) permission first — it's the
        // app's core purpose, asked before notifications on Android 10+.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val ok = ContextCompat.checkSelfPermission(
                this, Manifest.permission.ACTIVITY_RECOGNITION
            ) == PackageManager.PERMISSION_GRANTED
            if (ok) {
                StepCounterService.start(this)
            } else {
                requestActivityPermission.launch(Manifest.permission.ACTIVITY_RECOGNITION)
            }
        } else {
            // Below Android 10 — no permission needed
            StepCounterService.start(this)
        }

        // Ask notification permission on Android 13+, after the sensor prompt.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val ok = ContextCompat.checkSelfPermission(
                this, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (ok) syncReminders()
            else requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            syncReminders()
        }

        setContent {
            val vm: FitnessViewModel = viewModel(
                factory = FitnessViewModelFactory(repo, weatherRepo)
            )
            AppRoot(vm)
        }
    }

    private fun syncReminders() {
        lifecycleScope.launch {
            try {
                NotificationHelper.syncReminders(this@MainActivity, repo.getRemindersOnce())
            } catch (e: Exception) {
                Log.e("MainActivity", "Failed to sync reminders", e)
            }
        }
    }
}

// ── Root composable ───────────────────────────────────────────────────────────
@Composable
fun AppRoot(viewModel: FitnessViewModel) {
    var showSplash by remember { mutableStateOf(true) }
    val state      by viewModel.uiState.collectAsState()

    StepTrackerTheme(isDark = state.isDarkTheme) {
        if (showSplash) {
            SplashScreen(onFinished = { showSplash = false })
        } else {
            MainScreen(viewModel)
        }
    }
}

// ── Main screen with navigation ───────────────────────────────────────────────
@Composable
fun MainScreen(viewModel: FitnessViewModel) {
    val navController = rememberNavController()
    val currentRoute  = navController
        .currentBackStackEntryAsState().value?.destination?.route

    Box(
        Modifier
            .fillMaxSize()
            .background(AppColors.BgDeep)
            .systemBarsPadding()
    ) {
        NavHost(
            navController    = navController,
            startDestination = "home",
            modifier         = Modifier
                .fillMaxSize()
                .padding(bottom = 96.dp)
        ) {
            composable("home")      { HomeScreen(viewModel) }
            composable("weekly")    { WeeklyScreen(viewModel) }
            composable("insights")  { InsightsScreen(viewModel) }
            composable("settings")  { SettingsScreen(viewModel, navController) }
            composable("reminders") { ReminderSettingsScreen(viewModel) }
            composable("goals")     { GoalSettingsScreen(viewModel) }
            composable("profile")   { ProfileScreen(viewModel) }
            composable("weight")    { WeightScreen(viewModel) }
        }

        BottomNav(
            current  = currentRoute ?: "home",
            onNav    = { route ->
                navController.navigate(route) {
                    popUpTo("home") { saveState = true }
                    launchSingleTop = true
                    restoreState    = true
                }
            },
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        // Lives here (not inside HomeScreen) so it keeps working — and doesn't
        // replay — no matter which tab is showing when the goal is crossed.
        GoalCelebrationHost(viewModel)
    }
}

// ── Goal-reached celebration: sound + share prompt ──────────────────────────
@Composable
private fun GoalCelebrationHost(viewModel: FitnessViewModel) {
    val context by rememberUpdatedState(LocalContext.current)
    val state by viewModel.uiState.collectAsState()
    var celebration by remember { mutableStateOf<DailyGoalReached?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.goalCelebrations.collect { event ->
            AchievementSound.play(context)
            celebration = event
        }
    }

    val event = celebration ?: return
    val dateLabel = remember(event) {
        LocalDate.now().format(DateTimeFormatter.ofPattern("MMM d, yyyy"))
    }
    val bitmap = remember(event) {
        ShareCards.renderDailyCard(event.steps, event.goal, dateLabel, state.currentStreak)
    }

    Dialog(onDismissRequest = { celebration = null }) {
        Column(
            Modifier
                .clip(RoundedCornerShape(28.dp))
                .background(AppColors.BgCardElevated)
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("🎉 Goal reached!", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = AppColors.TextPrimary)
            Spacer(Modifier.height(4.dp))
            Text(
                "You hit %,d steps today".format(event.steps),
                fontSize = 13.sp, color = AppColors.TextMuted
            )
            Spacer(Modifier.height(16.dp))
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Achievement card",
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(20.dp))
            )
            Spacer(Modifier.height(16.dp))
            PrimaryButton(
                text = "Share to WhatsApp",
                onClick = {
                    ShareCards.shareToWhatsApp(
                        context, bitmap, "orbitra_daily_goal.png",
                        "I just hit %,d steps today on Orbitra! 🏆".format(event.steps)
                    )
                    celebration = null
                }
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "Maybe later",
                fontSize = 13.sp,
                color = AppColors.TextMuted,
                modifier = Modifier
                    .clickable { celebration = null }
                    .padding(6.dp)
            )
        }
    }
}

// ── Bottom Navigation Bar — floating pill, active tab expands with a label ────
@Composable
fun BottomNav(
    current: String,
    onNav: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val items = listOf(
        Triple("home",     "Home",     Icons.Filled.Home),
        Triple("weekly",   "Weekly",   Icons.Filled.CalendarMonth),
        Triple("insights", "Insights", Icons.Filled.BarChart),
        Triple("settings", "Settings", Icons.Filled.Settings),
    )

    Row(
        modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .shadow(14.dp, RoundedCornerShape(28.dp), ambientColor = AppColors.Blue.copy(alpha = 0.5f), spotColor = AppColors.Blue.copy(alpha = 0.5f))
            .clip(RoundedCornerShape(28.dp))
            .background(if (AppColors.IsLight) Color.White else AppColors.BgCardElevated)
            .border(1.dp, AppColors.Border.copy(alpha = 0.5f), RoundedCornerShape(28.dp))
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEach { (route, label, icon) ->
            val active = current == route
            // Fixed-width slot per tab (not sized-to-content) — otherwise the
            // active tab expanding to fit its label reflows every other tab's
            // position via SpaceAround, which makes one-handed repeat tapping
            // (e.g. Home -> Weekly -> Home) land on the wrong tab.
            Box(
                Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                // Stacked (icon above label), not side-by-side — a fixed ~78dp
                // slot is too narrow to fit "Insights"/"Settings" next to an
                // icon on one line, which was wrapping into two lines.
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            if (active) Brush.verticalGradient(listOf(AppColors.Blue.copy(alpha = 0.20f), AppColors.Purple.copy(alpha = 0.20f)))
                            else Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                        )
                        .clickable { onNav(route) }
                        .padding(vertical = 8.dp)
                ) {
                    Icon(
                        icon, contentDescription = if (active) null else label,
                        tint = if (active) AppColors.Blue else AppColors.TextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                    if (active) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            label, fontSize = 10.sp, color = AppColors.Blue,
                            fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false
                        )
                    }
                }
            }
        }
    }
}
package com.steptracker

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.*
import com.steptracker.data.db.AppDatabase
import com.steptracker.data.repository.FitnessRepository
import com.steptracker.notifications.NotificationHelper
import com.steptracker.ui.screens.*
import com.steptracker.ui.theme.AppColors
import com.steptracker.ui.theme.StepTrackerTheme
import com.steptracker.viewmodel.FitnessViewModel
import com.steptracker.viewmodel.FitnessViewModelFactory
import kotlinx.coroutines.launch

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

        // Set up notification channels
        NotificationHelper.setup(this)

        // Ask notification permission on Android 13+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val ok = ContextCompat.checkSelfPermission(
                this, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (ok) syncReminders()
            else requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            syncReminders()
        }

        // Ask activity recognition permission immediately on Android 10+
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

        setContent {
            val vm: FitnessViewModel = viewModel(
                factory = FitnessViewModelFactory(repo)
            )
            AppRoot(vm)
        }
    }

    private fun syncReminders() {
        lifecycleScope.launch {
            NotificationHelper.syncReminders(this@MainActivity, repo.getRemindersOnce())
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
                .padding(bottom = 72.dp)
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
    }
}

// ── Bottom Navigation Bar ─────────────────────────────────────────────────────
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
            .background(
                if (AppColors.IsLight) Color.White else Color(0xFF0D1526)
            )
            .padding(horizontal = 8.dp, vertical = 10.dp)
            .navigationBarsPadding(),
        horizontalArrangement = Arrangement.SpaceAround
    ) {
        items.forEach { (route, label, icon) ->
            val active = current == route
            Column(
                Modifier
                    .weight(1f)
                    .clickable { onNav(route) }
                    .padding(vertical = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Decorative — the visible label text below already provides
                // the accessible name for this clickable region.
                Icon(
                    icon, contentDescription = null,
                    tint = if (active) AppColors.Blue else AppColors.TextMuted,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    label,
                    fontSize   = 10.sp,
                    color      = if (active) AppColors.Blue else AppColors.TextMuted,
                    fontWeight = if (active) FontWeight.Medium else FontWeight.Normal
                )
                if (active) {
                    Spacer(Modifier.height(3.dp))
                    Box(
                        Modifier
                            .size(4.dp)
                            .background(AppColors.Blue, CircleShape)
                    )
                }
            }
        }
    }
}
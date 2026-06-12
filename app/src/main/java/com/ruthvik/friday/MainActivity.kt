package com.ruthvik.friday

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.ruthvik.friday.data.local.SessionManager
import com.ruthvik.friday.ui.home.CategoryDisplay
import com.ruthvik.friday.ui.home.HomeScreen
import com.ruthvik.friday.ui.home.category.CategoryDetailScreen
import com.ruthvik.friday.ui.insights.InsightsScreen
import com.ruthvik.friday.ui.onboarding.OnboardingScreen
import com.ruthvik.friday.ui.onboarding.ProfileSetupScreen
import com.ruthvik.friday.ui.planner.PlannerScreen
import com.ruthvik.friday.ui.profile.ProfileScreen
import com.ruthvik.friday.ui.reports.ReportsScreen
import com.ruthvik.friday.ui.theme.Black
import com.ruthvik.friday.ui.theme.FRIDAYTheme
import com.ruthvik.friday.ui.theme.PremiumGold
import com.ruthvik.friday.ui.theme.TextSecondary

enum class AppState {
    ONBOARDING, PROFILE_SETUP, MAIN_APP
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val sessionManager = SessionManager(this)
        
        // CRITICAL: Initialize session BEFORE UI starts
        sessionManager.getUserId()?.let { id ->
            com.ruthvik.friday.data.local.ActiveSessionManager.currentUserId = id
            com.ruthvik.friday.data.local.ActiveSessionManager.cachedProfile = sessionManager.getUserProfile()
            com.ruthvik.friday.data.local.ActiveSessionManager.cachedAnalytics = sessionManager.getLatestAnalytics()
            android.util.Log.d("LifeOS", "Session Restored: $id")
        }

        enableEdgeToEdge()
        setContent {
            FRIDAYTheme {
                var appState by remember { 
                    mutableStateOf(
                        if (sessionManager.isOnboardingComplete()) AppState.MAIN_APP 
                        else AppState.ONBOARDING
                    ) 
                }

                when (appState) {
                    AppState.ONBOARDING -> {
                        OnboardingScreen(onGetStarted = {
                            appState = AppState.PROFILE_SETUP
                        })
                    }
                    AppState.PROFILE_SETUP -> {
                        ProfileSetupScreen(onProfileCreated = { profile ->
                            sessionManager.saveUserId(profile.id)
                            sessionManager.saveUserProfile(profile)
                            com.ruthvik.friday.data.local.ActiveSessionManager.currentUserId = profile.id
                            com.ruthvik.friday.data.local.ActiveSessionManager.cachedProfile = profile
                            appState = AppState.MAIN_APP
                        })
                    }
                    AppState.MAIN_APP -> {
                        MainLayout(onLogout = {
                            sessionManager.logout()
                            com.ruthvik.friday.data.local.ActiveSessionManager.currentUserId = ""
                            com.ruthvik.friday.data.local.ActiveSessionManager.cachedProfile = null
                            com.ruthvik.friday.data.local.ActiveSessionManager.cachedAnalytics = null
                            appState = AppState.ONBOARDING
                        })
                    }
                }
            }
        }
    }
}

@Composable
fun MainLayout(onLogout: () -> Unit) {
    var selectedItem by remember { mutableStateOf(0) }
    var selectedCategory by remember { mutableStateOf<CategoryDisplay?>(null) }

    val items = listOf(
        NavigationItem("Home", Icons.Filled.Home),
        NavigationItem("Planner", Icons.Filled.DateRange),
        NavigationItem("Reports", Icons.AutoMirrored.Filled.List),
        NavigationItem("Insights", Icons.Filled.Info),
        NavigationItem("Profile", Icons.Filled.Person)
    )

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            if (selectedCategory == null) {
                NavigationBar(
                    containerColor = Black,
                    tonalElevation = 0.dp
                ) {
                    items.forEachIndexed { index, item ->
                        NavigationBarItem(
                            icon = { Icon(item.icon, contentDescription = item.title) },
                            label = { Text(item.title) },
                            selected = selectedItem == index,
                            onClick = { 
                                selectedItem = index
                                selectedCategory = null // Reset category when switching tabs
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = PremiumGold,
                                selectedTextColor = PremiumGold,
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary,
                                indicatorColor = Color.Transparent
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(if (selectedCategory == null) innerPadding else PaddingValues(0.dp))) {
            when (selectedItem) {
                0 -> {
                    if (selectedCategory != null) {
                        CategoryDetailScreen(
                            category = selectedCategory!!,
                            onBack = { selectedCategory = null },
                            onActivityStarted = { selectedCategory = null }
                        )
                    } else {
                        HomeScreen(onCategoryClick = { selectedCategory = it })
                    }
                }
                1 -> PlannerScreen()
                2 -> ReportsScreen()
                3 -> InsightsScreen()
                4 -> ProfileScreen(onLogout = onLogout)
            }
        }
    }
}

data class NavigationItem(val title: String, val icon: ImageVector)

package com.ruthvik.friday.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.health.connect.client.records.ExerciseSessionRecord
import com.ruthvik.friday.data.local.ActiveSessionManager
import com.ruthvik.friday.data.model.DailyAnalytics
import com.ruthvik.friday.data.model.PieChartData
import com.ruthvik.friday.data.model.PlannerItem
import com.ruthvik.friday.data.utils.HealthConnectHelper
import com.ruthvik.friday.ui.components.GlassCard
import android.speech.RecognizerIntent
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.ruthvik.friday.ui.components.ScoreRing
import com.ruthvik.friday.ui.components.SegmentedProgressBar
import com.ruthvik.friday.ui.home.viewmodel.HomeViewModel
import com.ruthvik.friday.ui.theme.*
import com.ruthvik.friday.ui.ai.FridayViewModel
import com.ruthvik.friday.ui.ai.FridayInterface
import androidx.compose.material.icons.filled.Mic

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel = viewModel(),
    fridayViewModel: FridayViewModel = viewModel(),
    onCategoryClick: (CategoryDisplay) -> Unit
) {
    val analytics = viewModel.dailyAnalytics
    val profile = viewModel.userProfile
    val plannerItems = viewModel.todayPlannerItems
    val context = androidx.compose.ui.platform.LocalContext.current
    
    var hasHealthPermission by remember { mutableStateOf(true) }
    var showFridaySheet by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState()
    
    val permissionLauncher = rememberLauncherForActivityResult(
        androidx.health.connect.client.PermissionController.createRequestPermissionResultContract()
    ) { granted ->
        hasHealthPermission = granted.containsAll(HealthConnectHelper.permissions)
        if (hasHealthPermission) {
            viewModel.triggerLocalRefresh()
        }
    }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val data = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spokenText = data?.get(0) ?: ""
            if (spokenText.isNotBlank()) {
                fridayViewModel.userInput = spokenText
                fridayViewModel.onSendCommand()
            }
        }
    }

    LaunchedEffect(Unit) {
        hasHealthPermission = HealthConnectHelper.hasAllPermissions(context)
    }
    
    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Black)
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(modifier = Modifier.height(60.dp))

            // Hero Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Welcome back,",
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextSecondary
                    )
                    Text(
                        text = profile?.name ?: "User", 
                        style = MaterialTheme.typography.displayLarge,
                        color = TextPrimary
                    )
                }
                ScoreRing(
                    score = analytics?.life_score ?: 0, 
                    size = 100.dp
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Friday AI OS Embedded Interface (Replaces the Card)
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                glowColor = PremiumGold.copy(alpha = 0.15f)
            ) {
                FridayInterface(
                    viewModel = fridayViewModel,
                    onMicClick = {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            putExtra(RecognizerIntent.EXTRA_PROMPT, "Command Friday OS")
                        }
                        voiceLauncher.launch(intent)
                    },
                    showHeader = false
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Health Connect Sync Card
            if (!hasHealthPermission && HealthConnectHelper.isAvailable(context)) {
                HealthSyncPromptCard {
                    android.util.Log.d("LifeOS", "HomeScreen: Sync Button Clicked")
                    permissionLauncher.launch(HealthConnectHelper.permissions)
                }
                Spacer(modifier = Modifier.height(24.dp))
            }

            // Life Score Breakdown Card
            LifeScoreBreakdownCard(analytics)

            Spacer(modifier = Modifier.height(24.dp))

            // Active Session Card
            AnimatedVisibility(
                visible = ActiveSessionManager.isRunning,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                ActiveSessionCard()
                Spacer(modifier = Modifier.height(24.dp))
            }

            // Today Timeline Summary (Dynamic from Planner)
            TodayTimelineCard(plannerItems)

            Spacer(modifier = Modifier.height(24.dp))

            // Segmented Day Progress (Dynamic from DB)
            TodayDayProgress(analytics)

            Spacer(modifier = Modifier.height(32.dp))

            // Quick Log
            Text(
                text = "Quick Log",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(16.dp))
            
            QuickLogSection(analytics = analytics, onCategoryClick = onCategoryClick)

            Spacer(modifier = Modifier.height(100.dp))
        }

        // Floating Friday OS Button
        FloatingActionButton(
            onClick = { showFridaySheet = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 100.dp),
            containerColor = PremiumGold,
            contentColor = Black,
            shape = CircleShape
        ) {
            Icon(Icons.Default.AutoAwesome, contentDescription = "Friday AI OS")
        }
    }

    if (showFridaySheet) {
        ModalBottomSheet(
            onDismissRequest = { showFridaySheet = false },
            sheetState = sheetState,
            containerColor = SurfaceGray,
            dragHandle = { BottomSheetDefaults.DragHandle(color = PremiumGold) }
        ) {
            FridayInterface(
                viewModel = fridayViewModel,
                onMicClick = {
                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        putExtra(RecognizerIntent.EXTRA_PROMPT, "Command Friday OS")
                    }
                    voiceLauncher.launch(intent)
                },
                showHeader = true
            )
        }
    }
}

@Composable
fun LifeScoreBreakdownCard(analytics: DailyAnalytics?) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column {
            Text(text = "Score Breakdown", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Spacer(modifier = Modifier.height(12.dp))
            
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                ScoreFactor("Productivity", analytics?.productivity_score ?: 0f, 30, CategoryAcademics)
                ScoreFactor("Health", analytics?.health_score ?: 0f, 25, CategoryFitness)
                ScoreFactor("Consistency", analytics?.consistency_score ?: 0f, 20, PremiumGold)
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                ScoreFactor("Balance", analytics?.balance_score ?: 0f, 15, CategoryPersonal)
                ScoreFactor("Focus", analytics?.focus_score ?: 0f, 10, CategoryGaming)
                Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun RowScope.ScoreFactor(label: String, score: Float, max: Int, color: Color) {
    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, style = TextStyle(fontSize = 10.sp, color = TextSecondary))
        Text(
            text = "${score.toInt()}/$max", 
            style = MaterialTheme.typography.titleSmall, 
            color = color, 
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun TodayDayProgress(analytics: DailyAnalytics?) {
    val totalMinutes = analytics?.total_tracked_minutes ?: 0
    val screenMinutes = analytics?.screen_time_minutes ?: 0
    val displayTotal = totalMinutes + screenMinutes
    val totalHoursStr = if (displayTotal < 60) "${displayTotal}m" else String.format("%.1fh", displayTotal / 60.0)
    
    val dayDistribution = mutableListOf<PieChartData>()
    
    analytics?.let {
        if (it.work_minutes > 0) dayDistribution.add(PieChartData("Work", it.work_minutes.toFloat(), CategoryWork, ""))
        if (it.academics_minutes > 0) dayDistribution.add(PieChartData("Academics", it.academics_minutes.toFloat(), CategoryAcademics, ""))
        if (it.fitness_minutes > 0) dayDistribution.add(PieChartData("Fitness", it.fitness_minutes.toFloat(), CategoryFitness, ""))
        if (it.gaming_minutes > 0) dayDistribution.add(PieChartData("Gaming", it.gaming_minutes.toFloat(), CategoryGaming, ""))
        if (it.personal_minutes > 0) dayDistribution.add(PieChartData("Personal", it.personal_minutes.toFloat(), CategoryPersonal, ""))
        if (it.screen_time_minutes > 0) dayDistribution.add(PieChartData("Screen Time", it.screen_time_minutes.toFloat(), Color(0xFF607D8B), ""))
    }
    
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(text = "Day Distribution", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Text(text = "$totalHoursStr tracked", style = MaterialTheme.typography.labelSmall, color = PremiumGold)
            }
            Spacer(modifier = Modifier.height(12.dp))
            if (dayDistribution.isNotEmpty()) {
                SegmentedProgressBar(segments = dayDistribution, height = 12.dp)
            } else {
                Box(Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(6.dp)).background(SurfaceGray))
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "${analytics?.productive_minutes ?: 0} minutes of productive focus",
                style = TextStyle(fontSize = 10.sp, color = TextSecondary)
            )
        }
    }
}

data class CategoryDisplay(val name: String, val color: Color)

@Composable
fun QuickLogSection(analytics: DailyAnalytics?, onCategoryClick: (CategoryDisplay) -> Unit) {
    val categories = listOf(
        Triple("Fitness", CategoryFitness, analytics?.fitness_minutes ?: 0),
        Triple("Work", CategoryWork, analytics?.work_minutes ?: 0),
        Triple("Academics", CategoryAcademics, analytics?.academics_minutes ?: 0),
        Triple("Gaming", CategoryGaming, analytics?.gaming_minutes ?: 0),
        Triple("Personal", CategoryPersonal, analytics?.personal_minutes ?: 0)
    )

    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(categories) { (name, color, minutes) ->
            val timeStr = if (minutes < 60) "${minutes}m" else String.format("%.1fh", minutes / 60.0)
            QuickLogCard(name, color, timeStr) { onCategoryClick(CategoryDisplay(name, color)) }
        }
    }
}

@Composable
fun QuickLogCard(name: String, color: Color, time: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(width = 140.dp, height = 160.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        color.copy(alpha = 0.15f),
                        color.copy(alpha = 0.05f)
                    )
                )
            )
            .border(1.dp, color.copy(alpha = 0.2f), RoundedCornerShape(24.dp))
            .clickable { onClick() }
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Box(
                    modifier = Modifier.size(32.dp).clip(RoundedCornerShape(8.dp)).background(color.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = name.take(1), color = color, fontWeight = FontWeight.Bold)
                }
            }
            
            Column {
                Text(text = name, style = MaterialTheme.typography.titleSmall, color = color, fontWeight = FontWeight.Bold)
                Text(text = time, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
        }
    }
}

@Composable
fun ActiveSessionCard() {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, PremiumGold.copy(alpha = 0.5f), RoundedCornerShape(24.dp)),
        glowColor = PremiumGold.copy(alpha = 0.1f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Tracking Now",
                    style = MaterialTheme.typography.labelSmall,
                    color = PremiumGold
                )
                Text(
                    text = ActiveSessionManager.activeActivityName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary,
                    maxLines = 1
                )
                Text(
                    text = ActiveSessionManager.formatTime(),
                    style = TextStyle(
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                )
            }
            
            Button(
                onClick = { ActiveSessionManager.stopSession() },
                colors = ButtonDefaults.buttonColors(containerColor = PremiumGold),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Stop", color = Black, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun TodayTimelineCard(plannerItems: List<PlannerItem>) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column {
            Text(
                text = "Today's Schedule",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(12.dp))
            
            if (plannerItems.isEmpty()) {
                Text(
                    text = "No activities planned for today.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            } else {
                plannerItems.forEach { item ->
                    TimelineItem(
                        time = "${item.planned_minutes}m target",
                        title = item.activity_name,
                        color = plannerCategoryColor(item.category_name),
                        isCompleted = item.is_completed
                    )
                }
            }
        }
    }
}

@Composable
fun TimelineItem(time: String, title: String, color: Color, isCompleted: Boolean) {
    Row(
        modifier = Modifier.padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (isCompleted) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (isCompleted) color else TextSecondary,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(text = time, style = MaterialTheme.typography.labelSmall, color = TextSecondary, modifier = Modifier.width(80.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = if (isCompleted) TextPrimary else TextSecondary,
            fontWeight = if (isCompleted) FontWeight.Medium else FontWeight.Normal
        )
    }
}

@Composable
fun HealthSyncPromptCard(onRequestPermissions: () -> Unit) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        glowColor = CategoryFitness.copy(alpha = 0.2f)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(vertical = 4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(CategoryFitness.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "🏃", fontSize = 20.sp)
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Sync Google Fit",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Import fitness activities automatically.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
            Button(
                onClick = onRequestPermissions,
                colors = ButtonDefaults.buttonColors(containerColor = CategoryFitness.copy(alpha = 0.2f)),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                modifier = Modifier.height(32.dp)
            ) {
                Text("Sync", color = CategoryFitness, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            }
        }
    }
}

private fun plannerCategoryColor(category: String): Color {
    return when (category) {
        "Fitness" -> CategoryFitness
        "Academics" -> CategoryAcademics
        "Work" -> CategoryWork
        "Gaming" -> CategoryGaming
        "Personal" -> CategoryPersonal
        "Relationships" -> Color(0xFFFF4081)
        "Entertainment" -> Color(0xFFFF1744)
        "Finance" -> Color(0xFF00C853)
        "Creative" -> Color(0xFFFFD740)
        else -> SurfaceGray
    }
}

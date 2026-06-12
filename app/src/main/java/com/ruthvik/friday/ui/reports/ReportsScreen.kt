package com.ruthvik.friday.ui.reports

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ruthvik.friday.data.model.PieChartData
import com.ruthvik.friday.ui.components.GlassCard
import com.ruthvik.friday.ui.components.PremiumPieChart
import com.ruthvik.friday.ui.reports.viewmodel.ReportsViewModel
import com.ruthvik.friday.ui.theme.*

@Composable
fun ReportsScreen(viewModel: ReportsViewModel = viewModel()) {
    val selectedRange = viewModel.selectedRange
    val distributionData = viewModel.mainDistributionData
    val categoryReports = viewModel.categoryInsights

    // Instant refresh when entering the screen
    LaunchedEffect(Unit) {
        viewModel.setRange(selectedRange)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Black)
            .padding(horizontal = 20.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Spacer(modifier = Modifier.height(60.dp))

        // Premium Header
        Text(
            text = "Analytics",
            style = MaterialTheme.typography.displayLarge,
            color = TextPrimary
        )
        
        // Narrative Summary
        Text(
            text = "Dynamic reports from your cloud database.",
            style = MaterialTheme.typography.bodyMedium,
            color = PremiumGold
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Time Range Selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(SurfaceGray.copy(alpha = 0.5f))
                .padding(4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            listOf("Daily", "Weekly", "Monthly").forEachIndexed { index, label ->
                val isSelected = selectedRange == index
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) SurfaceGray else Color.Transparent)
                        .clickable { viewModel.setRange(index) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = if (isSelected) PremiumGold else TextSecondary,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        // 1. Key Performance
        Text(
            text = "Key Performance",
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary
        )
        Spacer(modifier = Modifier.height(16.dp))
        
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MiniScoreCard("Productivity", "${viewModel.productivityScore.toInt()}", CategoryAcademics, Modifier.weight(1f))
            MiniScoreCard("Consistency", "${viewModel.consistencyScore.toInt()}", CategoryFitness, Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(32.dp))

        // 2. Life Balance
        Text(
            text = "Life Balance",
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary
        )
        Spacer(modifier = Modifier.height(16.dp))
        
        BalanceDistributionCard(distributionData, viewModel.totalTimeStr)

        Spacer(modifier = Modifier.height(32.dp))

        // 3. Category Insights
        Text(
            text = "Category Insights",
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary
        )
        Spacer(modifier = Modifier.height(16.dp))

        if (categoryReports.isEmpty()) {
            Box(Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.Center) {
                Text("No activities logged for this period.", color = TextSecondary)
            }
        } else {
            categoryReports.forEach { report ->
                NarrativeCategoryCard(
                    categoryName = report.name,
                    totalTime = report.totalTime,
                    growth = report.growth,
                    color = report.color,
                    details = report.activities
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        Spacer(modifier = Modifier.height(100.dp))
    }
}

@Composable
fun MiniScoreCard(label: String, score: String, color: Color, modifier: Modifier) {
    GlassCard(modifier = modifier) {
        Column {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Row(verticalAlignment = Alignment.Bottom) {
                Text(text = score, style = MaterialTheme.typography.headlineMedium, color = color, fontWeight = FontWeight.Bold)
                Text(text = "/100", style = MaterialTheme.typography.labelSmall, color = TextSecondary, modifier = Modifier.padding(bottom = 4.dp, start = 2.dp))
            }
        }
    }
}

@Composable
fun BalanceDistributionCard(data: List<PieChartData>, totalTime: String) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        glowColor = PremiumGold.copy(alpha = 0.05f)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PremiumPieChart(
                    data = if (data.isEmpty()) listOf(PieChartData("None", 1f, SurfaceGray, "0h")) else data,
                    size = 160.dp,
                    thickness = 24.dp,
                    centerTitle = "Total",
                    centerValue = totalTime
                )
                
                Spacer(modifier = Modifier.width(24.dp))
                
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    // FIX: Show ALL categories (Increased from take(5))
                    data.forEach { item ->
                        LegendItemWithDetail(item)
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // Narrative Insight
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(SurfaceGray.copy(alpha = 0.3f))
                    .padding(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                        contentDescription = null, 
                        tint = CategoryFitness, 
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = if (data.isNotEmpty()) "${data.first().label} dominated your life during this period." else "Start tracking to see life balance insights.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary
                    )
                }
            }
        }
    }
}

@Composable
fun LegendItemWithDetail(item: PieChartData) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Box(modifier = Modifier.size(8.dp).clip(RoundedCornerShape(2.dp)).background(item.color))
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = item.label, style = MaterialTheme.typography.labelSmall, color = TextPrimary, maxLines = 1)
        }
        Text(text = item.durationText, style = TextStyle(fontSize = 10.sp, color = TextSecondary))
    }
}

@Composable
fun NarrativeCategoryCard(
    categoryName: String,
    totalTime: String,
    growth: String,
    color: Color,
    details: List<PieChartData>
) {
    var isExpanded by remember { mutableStateOf(false) }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { isExpanded = !isExpanded }
            .border(
                1.dp, 
                if (isExpanded) color.copy(alpha = 0.3f) else Color.Transparent, 
                RoundedCornerShape(24.dp)
            )
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(text = categoryName, style = MaterialTheme.typography.titleMedium, color = color, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = totalTime, style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = growth, style = MaterialTheme.typography.labelSmall, color = CategoryFitness)
                    }
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(12.dp)
                )
            }
            
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column {
                    Spacer(modifier = Modifier.height(24.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PremiumPieChart(
                            data = details,
                            size = 100.dp,
                            thickness = 14.dp,
                            centerTitle = "Sub",
                            centerValue = totalTime
                        )
                        Spacer(modifier = Modifier.width(24.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                            details.forEach { activity ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(activity.label, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                    Text(activity.durationText, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                }
                                LinearProgressIndicator(
                                    progress = { 
                                        val total = details.sumOf { it.value.toDouble() }.toFloat()
                                        if (total > 0) activity.value / total else 0f
                                    },
                                    modifier = Modifier.fillMaxWidth().height(2.dp).clip(RoundedCornerShape(1.dp)),
                                    color = activity.color,
                                    trackColor = SurfaceGray
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

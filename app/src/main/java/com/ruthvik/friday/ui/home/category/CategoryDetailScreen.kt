package com.ruthvik.friday.ui.home.category

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ruthvik.friday.data.local.ActiveSessionManager
import com.ruthvik.friday.data.model.Activity
import com.ruthvik.friday.data.model.ActivityLog
import com.ruthvik.friday.data.remote.SupabaseRepository
import com.ruthvik.friday.ui.home.CategoryDisplay
import com.ruthvik.friday.ui.theme.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.IsoFields

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryDetailScreen(
    category: CategoryDisplay,
    onBack: () -> Unit,
    onActivityStarted: () -> Unit
) {
    var activities by remember { mutableStateOf<List<Activity>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var showAddDialog by remember { mutableStateOf(false) }
    var customActivityName by remember { mutableStateOf("") }
    var customActivityError by remember { mutableStateOf<String?>(null) }
    var isAddingCustomActivity by remember { mutableStateOf(false) }
    
    // Logging Method States
    var selectedActivityForLog by remember { mutableStateOf<Activity?>(null) }
    var showMethodDialog by remember { mutableStateOf(false) }
    var showManualEntryDialog by remember { mutableStateOf(false) }
    var manualMinutes by remember { mutableStateOf("") }

    val scope = rememberCoroutineScope()
    val userId = ActiveSessionManager.currentUserId

    LaunchedEffect(category.name) {
        activities = SupabaseRepository.getActivitiesByCategory(category.name, userId)
        if (activities.isEmpty()) {
            activities = getDefaultActivities(category.name)
        }
        isLoading = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(category.name, color = TextPrimary, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Black)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = category.color,
                contentColor = Black
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Activity")
            }
        },
        containerColor = Black
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp)
        ) {
            Text(
                text = "Select an activity to start tracking",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            
            Spacer(modifier = Modifier.height(24.dp))

            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = category.color)
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 80.dp)
                ) {
                    items(activities) { activity ->
                        ActivityItem(
                            name = activity.name,
                            color = category.color,
                            onClick = {
                                selectedActivityForLog = activity
                                showMethodDialog = true
                            }
                        )
                    }
                }
            }
        }
    }

    // Dialog 1: Choose Method
    if (showMethodDialog && selectedActivityForLog != null) {
        AlertDialog(
            onDismissRequest = { showMethodDialog = false },
            containerColor = SurfaceGray,
            title = { Text("Log ${selectedActivityForLog!!.name}", color = TextPrimary) },
            text = { Text("Choose how you want to record this activity.", color = TextSecondary) },
            confirmButton = {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        modifier = Modifier.weight(1f),
                        onClick = {
                            ActiveSessionManager.startSession(selectedActivityForLog!!.name, category.name)
                            showMethodDialog = false
                            onActivityStarted()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = category.color)
                    ) {
                        Icon(Icons.Default.Timer, contentDescription = null, modifier = Modifier.size(18.dp), tint = Black)
                        Spacer(Modifier.width(8.dp))
                        Text("Timer", color = Black)
                    }
                    Button(
                        modifier = Modifier.weight(1f),
                        onClick = {
                            showMethodDialog = false
                            showManualEntryDialog = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SurfaceGray),
                        border = BorderStroke(1.dp, category.color.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(18.dp), tint = category.color)
                        Spacer(Modifier.width(8.dp))
                        Text("Manual", color = category.color)
                    }
                }
            }
        )
    }

    // Dialog 2: Manual Entry
    if (showManualEntryDialog && selectedActivityForLog != null) {
        AlertDialog(
            onDismissRequest = { showManualEntryDialog = false },
            containerColor = SurfaceGray,
            title = { Text("Manual Entry", color = TextPrimary) },
            text = {
                Column {
                    Text(text = "Enter duration in minutes for ${selectedActivityForLog!!.name}", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(16.dp))
                    TextField(
                        value = manualMinutes,
                        onValueChange = { if (it.all { char -> char.isDigit() }) manualMinutes = it },
                        placeholder = { Text("Minutes (e.g. 30)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Black,
                            unfocusedContainerColor = Black,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val minutes = manualMinutes.toIntOrNull() ?: 0
                    if (minutes > 0) {
                        scope.launch {
                            val now = LocalDate.now()
                            val startTime = ZonedDateTime.now().minusMinutes(minutes.toLong())
                            val log = ActivityLog(
                                user_id = userId,
                                activity_name = selectedActivityForLog!!.name,
                                category_name = category.name,
                                start_time = startTime.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME),
                                end_time = ZonedDateTime.now().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME),
                                duration_minutes = minutes,
                                date = now.toString(),
                                week = now.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR),
                                month = now.monthValue,
                                year = now.year
                            )
                            SupabaseRepository.insertActivityLog(log)
                            ActiveSessionManager.onSessionEnded?.invoke()
                            
                            showManualEntryDialog = false
                            manualMinutes = ""
                            onActivityStarted()
                        }
                    }
                }) {
                    Text("Save", color = category.color)
                }
            },
            dismissButton = {
                TextButton(onClick = { showManualEntryDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = SurfaceGray,
            title = { Text("New ${category.name} Activity", color = TextPrimary) },
            text = {
                Column {
                    TextField(
                        value = customActivityName,
                        onValueChange = {
                            customActivityName = it
                            customActivityError = null
                        },
                        placeholder = { Text("Activity name...") },
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Black,
                            unfocusedContainerColor = Black,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )
                    customActivityError?.let { message ->
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(message, color = CategoryGaming, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !isAddingCustomActivity,
                    onClick = {
                    if (customActivityName.isNotBlank() && userId.isNotEmpty()) {
                        scope.launch {
                            isAddingCustomActivity = true
                            val newActivity = Activity(
                                user_id = userId,
                                category_name = category.name,
                                name = customActivityName.trim(),
                                is_custom = true
                            )
                            if (SupabaseRepository.addCustomActivity(newActivity)) {
                                activities = (activities + newActivity).sortedBy { it.name.lowercase() }
                                showAddDialog = false
                                customActivityName = ""
                                customActivityError = null
                            } else {
                                customActivityError = "Could not save activity to Supabase."
                            }
                            isAddingCustomActivity = false
                        }
                    } else if (customActivityName.isBlank()) {
                        customActivityError = "Enter an activity name."
                    } else if (userId.isEmpty()) {
                        customActivityError = "Create or restore your profile before adding activities."
                    }
                }) {
                    if (isAddingCustomActivity) {
                        CircularProgressIndicator(color = category.color, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Text("Add", color = category.color)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
fun ActivityItem(name: String, color: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SurfaceGray.copy(alpha = 0.5f))
            .border(1.dp, color.copy(alpha = 0.2f), RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(20.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(text = name, color = TextPrimary, style = MaterialTheme.typography.titleMedium)
            Icon(Icons.Default.Add, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
        }
    }
}

fun getDefaultActivities(categoryName: String): List<Activity> {
    val names = when (categoryName) {
        "Fitness" -> listOf("Walking", "Running", "Gym", "Yoga", "Swimming")
        "Academics" -> listOf("C++", "Java", "DSA", "Web Dev", "Mathematics")
        "Work" -> listOf("Coding", "Meetings", "Email", "Planning")
        "Gaming" -> listOf("RPG", "FPS", "Strategy", "Casual")
        else -> listOf("Reading", "Meditation", "Journaling")
    }
    return names.map { Activity(category_name = categoryName, name = it, is_custom = false) }
}

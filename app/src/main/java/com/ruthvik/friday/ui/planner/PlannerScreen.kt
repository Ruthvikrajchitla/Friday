package com.ruthvik.friday.ui.planner

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.ruthvik.friday.data.local.ActiveSessionManager
import com.ruthvik.friday.data.model.ActivityLog
import com.ruthvik.friday.data.model.PlannerItem
import com.ruthvik.friday.data.remote.SupabaseRepository
import com.ruthvik.friday.ui.components.GlassCard
import com.ruthvik.friday.ui.theme.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.IsoFields

private data class PlannerDay(val shortName: String, val fullName: String)

private val plannerDays = listOf(
    PlannerDay("Mon", "Monday"),
    PlannerDay("Tue", "Tuesday"),
    PlannerDay("Wed", "Wednesday"),
    PlannerDay("Thu", "Thursday"),
    PlannerDay("Fri", "Friday"),
    PlannerDay("Sat", "Saturday"),
    PlannerDay("Sun", "Sunday")
)

private val plannerCategories = listOf(
    "Work",
    "Academics",
    "Fitness",
    "Personal",
    "Gaming",
    "Relationships",
    "Creative",
    "Entertainment",
    "Finance"
)

@Composable
fun PlannerScreen() {
    var selectedDayIndex by remember { mutableStateOf(0) }
    var items by remember { mutableStateOf<List<PlannerItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    
    var showAddDialog by remember { mutableStateOf(false) }
    var itemToEdit by remember { mutableStateOf<PlannerItem?>(null) }
    var itemToComplete by remember { mutableStateOf<PlannerItem?>(null) }

    val scope = rememberCoroutineScope()
    val userId = ActiveSessionManager.currentUserId
    val selectedDay = plannerDays[selectedDayIndex]

    fun loadPlannerItems() {
        if (userId.isEmpty()) return

        scope.launch {
            isLoading = true
            errorMessage = null
            items = SupabaseRepository.getPlannerItemsForDay(userId, selectedDay.fullName)
            isLoading = false
        }
    }

    LaunchedEffect(userId, selectedDay.fullName) {
        loadPlannerItems()
    }

    Box(modifier = Modifier.fillMaxSize().background(Black)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(modifier = Modifier.height(60.dp))

            Text(
                text = "Planner",
                style = MaterialTheme.typography.displayLarge,
                color = TextPrimary
            )
            Text(
                text = "Assign time targets to activities.",
                style = MaterialTheme.typography.bodyMedium,
                color = PremiumGold
            )

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                plannerDays.forEachIndexed { index, day ->
                    DayItem(
                        label = day.shortName,
                        isSelected = selectedDayIndex == index,
                        onClick = { selectedDayIndex = index }
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            DailyPlanSummary(
                dayName = selectedDay.fullName,
                itemCount = items.size,
                plannedMinutes = items.sumOf { it.planned_minutes }
            )

            Spacer(modifier = Modifier.height(32.dp))

            if (userId.isEmpty()) {
                EmptyPlannerState("Create or restore a profile before planning your week.")
            } else if (isLoading) {
                LoadingPlannerState()
            } else {
                if (items.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(SurfaceGray.copy(alpha = 0.3f))
                            .clickable { showAddDialog = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.Add, contentDescription = null, tint = PremiumGold, modifier = Modifier.size(48.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("No activities planned for ${selectedDay.shortName}", color = TextSecondary)
                            Text("Tap to add your first activity", color = PremiumGold, fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    SavedPlanSection(
                        dayName = selectedDay.fullName,
                        items = items,
                        onEditMinutes = { itemToEdit = it },
                        onComplete = { itemToComplete = it },
                        onDelete = { item ->
                            scope.launch {
                                if (SupabaseRepository.deletePlannerItem(item.id)) {
                                    items = items.filterNot { it.id == item.id }
                                } else {
                                    errorMessage = "Could not delete this planned activity."
                                }
                            }
                        }
                    )
                    
                    Spacer(modifier = Modifier.height(24.dp))
                    
                    // Add Button at the end of the list
                    Button(
                        onClick = { showAddDialog = true },
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SurfaceGray.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = PremiumGold)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("ADD ACTIVITY", color = TextPrimary, fontWeight = FontWeight.Bold)
                    }
                }
            }

            errorMessage?.let { message ->
                Spacer(modifier = Modifier.height(16.dp))
                Text(message, color = CategoryGaming, style = MaterialTheme.typography.bodySmall)
            }

            Spacer(modifier = Modifier.height(120.dp))
        }

        // Floating Action Button
        FloatingActionButton(
            onClick = { showAddDialog = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(24.dp),
            containerColor = PremiumGold,
            contentColor = Black
        ) {
            Icon(Icons.Default.Add, contentDescription = "Add Activity")
        }
    }

    if (showAddDialog) {
        AddActivityDialog(
            dayName = selectedDay.fullName,
            isSaving = isSaving,
            onDismiss = { showAddDialog = false },
            onSave = { name, category, minutes ->
                scope.launch {
                    isSaving = true
                    errorMessage = null
                    val item = PlannerItem(
                        user_id = userId,
                        day_name = selectedDay.fullName,
                        category_name = category,
                        activity_name = name,
                        planned_minutes = minutes
                    )

                    if (SupabaseRepository.addPlannerItem(item)) {
                        items = (items + item).sortedBy { it.category_name + it.activity_name }
                        showAddDialog = false
                    } else {
                        errorMessage = "Could not save this planned activity."
                    }
                    isSaving = false
                }
            }
        )
    }

    itemToEdit?.let { item ->
        PlanMinutesDialog(
            title = item.activity_name,
            subtitle = "Update target time",
            initialMinutes = item.planned_minutes.toString(),
            isSaving = isSaving,
            onDismiss = { if (!isSaving) itemToEdit = null },
            onSave = { minutes ->
                scope.launch {
                    isSaving = true
                    errorMessage = null
                    if (SupabaseRepository.updatePlannerItemMinutes(item.id, minutes)) {
                        items = items.map {
                            if (it.id == item.id) it.copy(planned_minutes = minutes) else it
                        }
                        itemToEdit = null
                    } else {
                        errorMessage = "Could not update target time."
                    }
                    isSaving = false
                }
            }
        )
    }

    itemToComplete?.let { item ->
        PlannerCompletionDialog(
            plannerItem = item,
            isSaving = isSaving,
            onDismiss = { if (!isSaving) itemToComplete = null },
            onConfirm = { minutes ->
                scope.launch {
                    isSaving = true
                    errorMessage = null
                    val now = LocalDate.now()
                    val startTime = ZonedDateTime.now().minusMinutes(minutes.toLong())
                    val log = ActivityLog(
                        user_id = userId,
                        activity_name = item.activity_name,
                        category_name = item.category_name,
                        duration_minutes = minutes,
                        start_time = startTime.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME),
                        end_time = ZonedDateTime.now().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME),
                        date = now.toString(),
                        week = now.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR),
                        month = now.monthValue,
                        year = now.year
                    )
                    
                    if (SupabaseRepository.insertActivityLog(log)) {
                        // Completion is now automatically detected by the repository on next fetch
                        loadPlannerItems()
                        itemToComplete = null
                    } else {
                        errorMessage = "Could not log completion."
                    }
                    isSaving = false
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddActivityDialog(
    dayName: String,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (name: String, category: String, minutes: Int) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(plannerCategories[0]) }
    var minutesText by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }

    val minutes = minutesText.toIntOrNull() ?: 0
    val canSave = name.isNotBlank() && minutes > 0 && !isSaving

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceGray,
        title = { Text("Plan Activity", color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(dayName, color = PremiumGold, style = MaterialTheme.typography.bodySmall)

                TextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Activity Name") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    colors = plannerTextFieldColors()
                )

                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = !expanded }
                ) {
                    TextField(
                        value = category,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Category") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        colors = plannerTextFieldColors(),
                        modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable, true).fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false },
                        modifier = Modifier.background(SurfaceGray)
                    ) {
                        plannerCategories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat, color = TextPrimary) },
                                onClick = {
                                    category = cat
                                    expanded = false
                                }
                            )
                        }
                    }
                }

                TextField(
                    value = minutesText,
                    onValueChange = { if (it.all { char -> char.isDigit() }) minutesText = it },
                    label = { Text("Target Minutes") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = plannerTextFieldColors()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, category, minutes) },
                enabled = canSave,
                colors = ButtonDefaults.buttonColors(containerColor = PremiumGold)
            ) {
                if (isSaving) {
                    CircularProgressIndicator(color = Black, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text("Save", color = Black, fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}

@Composable
fun DailyPlanSummary(dayName: String, itemCount: Int, plannedMinutes: Int) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        glowColor = PremiumGold.copy(alpha = 0.06f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(dayName, color = TextPrimary, style = MaterialTheme.typography.titleLarge)
                Text(
                    "$itemCount activities planned",
                    color = TextSecondary,
                    style = MaterialTheme.typography.labelSmall
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    formatPlannerMinutes(plannedMinutes),
                    color = PremiumGold,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Text("target time", color = TextSecondary, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
fun SavedPlanSection(
    dayName: String,
    items: List<PlannerItem>,
    onEditMinutes: (PlannerItem) -> Unit,
    onComplete: (PlannerItem) -> Unit,
    onDelete: (PlannerItem) -> Unit
) {
    Text(
        text = "$dayName Plan",
        style = MaterialTheme.typography.titleLarge,
        color = TextPrimary
    )
    Spacer(modifier = Modifier.height(16.dp))

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        items.forEach { item ->
            PlannerItemCard(
                item = item,
                onEditMinutes = { onEditMinutes(item) },
                onComplete = { onComplete(item) },
                onDelete = { onDelete(item) }
            )
        }
    }
}

@Composable
fun PlannerItemCard(
    item: PlannerItem, 
    onEditMinutes: () -> Unit, 
    onComplete: () -> Unit,
    onDelete: () -> Unit
) {
    val color = plannerCategoryColor(item.category_name)

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, if (item.is_completed) color.copy(alpha = 0.6f) else color.copy(alpha = 0.25f), RoundedCornerShape(24.dp)),
        glowColor = if (item.is_completed) color.copy(alpha = 0.1f) else color.copy(alpha = 0.04f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(52.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (item.is_completed) color else color.copy(alpha = 0.4f))
            )

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    item.activity_name,
                    color = if (item.is_completed) TextPrimary else TextPrimary.copy(alpha = 0.8f),
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    item.category_name,
                    color = color,
                    style = MaterialTheme.typography.labelSmall
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!item.is_completed) {
                    IconButton(onClick = onComplete) {
                        Icon(Icons.Default.CheckCircle, contentDescription = "Complete", tint = color.copy(alpha = 0.6f))
                    }
                } else {
                    Icon(Icons.Default.Check, contentDescription = "Completed", tint = color, modifier = Modifier.padding(12.dp))
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Black)
                        .clickable { onEditMinutes() }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Schedule, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        formatPlannerMinutes(item.planned_minutes),
                        color = TextPrimary,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete plan", tint = TextSecondary)
                }
            }
        }
    }
}

@Composable
fun PlanMinutesDialog(
    title: String,
    subtitle: String,
    initialMinutes: String,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (minutes: Int) -> Unit
) {
    var minutesText by remember(title, initialMinutes) { mutableStateOf(initialMinutes) }
    val minutes = minutesText.toIntOrNull() ?: 0
    val canSave = minutes > 0 && !isSaving

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceGray,
        title = { Text(title, color = TextPrimary) },
        text = {
            Column {
                Text(subtitle, color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                Spacer(modifier = Modifier.height(16.dp))
                TextField(
                    value = minutesText,
                    onValueChange = { value ->
                        if (value.all { it.isDigit() }) minutesText = value
                    },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Target minutes, e.g. 90") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = plannerTextFieldColors()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(minutes) },
                enabled = canSave,
                colors = ButtonDefaults.buttonColors(containerColor = PremiumGold)
            ) {
                if (isSaving) {
                    CircularProgressIndicator(color = Black, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text("Save", color = Black, fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}

@Composable
fun PlannerCompletionDialog(
    plannerItem: PlannerItem,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (minutes: Int) -> Unit
) {
    var minutesText by remember { mutableStateOf(plannerItem.planned_minutes.toString()) }
    val minutes = minutesText.toIntOrNull() ?: 0
    val canConfirm = minutes > 0 && !isSaving

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceGray,
        title = { Text("Complete Activity", color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Did you complete ${plannerItem.activity_name} fully (${plannerItem.planned_minutes} min)?",
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    "Or enter the actual duration below:",
                    color = TextSecondary,
                    style = MaterialTheme.typography.labelSmall
                )
                TextField(
                    value = minutesText,
                    onValueChange = { if (it.all { char -> char.isDigit() }) minutesText = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = plannerTextFieldColors()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(minutes) },
                enabled = canConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = PremiumGold)
            ) {
                if (isSaving) {
                    CircularProgressIndicator(color = Black, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text("YES, LOG IT", color = Black, fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) {
                Text("CANCEL", color = TextSecondary)
            }
        }
    )
}

@Composable
fun LoadingPlannerState() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(150.dp),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(color = PremiumGold)
    }
}

@Composable
fun EmptyPlannerState(message: String) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(message, color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
fun DayItem(label: String, isSelected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(width = 45.dp, height = 60.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (isSelected) PremiumGold else SurfaceGray)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = label,
                color = if (isSelected) Black else TextSecondary,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold
            )
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Black)
                )
            }
        }
    }
}

@Composable
private fun plannerTextFieldColors() = TextFieldDefaults.colors(
    focusedContainerColor = Black,
    unfocusedContainerColor = Black,
    focusedIndicatorColor = PremiumGold,
    unfocusedIndicatorColor = BorderGray,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    focusedPlaceholderColor = TextSecondary,
    unfocusedPlaceholderColor = TextSecondary,
    focusedLabelColor = PremiumGold,
    unfocusedLabelColor = TextSecondary
)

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

private fun formatPlannerMinutes(minutes: Int): String {
    val hours = minutes / 60
    val remaining = minutes % 60
    return if (hours > 0) "${hours}h ${remaining}m" else "${remaining}m"
}

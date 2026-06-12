package com.ruthvik.friday.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ruthvik.friday.data.model.UserProfile
import com.ruthvik.friday.ui.components.GlassCard
import com.ruthvik.friday.ui.components.ScoreRing
import com.ruthvik.friday.ui.theme.*

@Composable
fun ProfileScreen(
    onLogout: () -> Unit,
    viewModel: ProfileViewModel = viewModel()
) {
    var showEditDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Black)
            .padding(horizontal = 20.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Spacer(modifier = Modifier.height(60.dp))

        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(text = "YOU", style = MaterialTheme.typography.labelSmall, color = TextSecondary, letterSpacing = 2.sp)
                Text(text = "Profile", style = MaterialTheme.typography.displayLarge, color = TextPrimary)
            }
            IconButton(
                onClick = { showEditDialog = true },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(SurfaceGray.copy(alpha = 0.5f))
            ) {
                Icon(Icons.Default.Edit, contentDescription = "Edit Profile", tint = PremiumGold)
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        if (viewModel.isLoading && viewModel.userProfile == null) {
            Box(modifier = Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = PremiumGold)
            }
        } else {
            // Main Profile Card
            MainProfileCard(viewModel)

            Spacer(modifier = Modifier.height(24.dp))

            // Stats Grid
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatItem(label = "TOTAL HOURS", value = viewModel.lifetimeHours, subValue = "Lifetime tracked", modifier = Modifier.weight(1f))
                StatItem(label = "ACTIVITIES", value = viewModel.totalActivities, subValue = "Across ${viewModel.uniqueCategories} categories", modifier = Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatItem(label = "LONGEST STREAK", value = viewModel.longestStreak, subValue = "Personal Best", modifier = Modifier.weight(1f))
                StatItem(label = "AVG / DAY", value = viewModel.averageProductiveTime, subValue = "Productive time", modifier = Modifier.weight(1f))
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Achievements Section
        Text(text = "ACHIEVEMENTS", style = MaterialTheme.typography.labelSmall, color = TextSecondary, letterSpacing = 2.sp)
        Spacer(modifier = Modifier.height(16.dp))
        AchievementsList()

        Spacer(modifier = Modifier.height(24.dp))

        // Year in Review Gradient Card
        YearInReviewCard(viewModel)

        Spacer(modifier = Modifier.height(32.dp))

        // Settings Section
        Text(text = "SETTINGS", style = MaterialTheme.typography.labelSmall, color = TextSecondary, letterSpacing = 2.sp)
        Spacer(modifier = Modifier.height(16.dp))
        SettingsList(onLogout)

        Spacer(modifier = Modifier.height(100.dp))
    }

    if (showEditDialog) {
        EditProfileDialog(
            profile = viewModel.userProfile,
            isUpdating = viewModel.isUpdating,
            onDismiss = { showEditDialog = false },
            onSave = { name, age ->
                viewModel.updateProfile(name, age)
                showEditDialog = false
            }
        )
    }
}

@Composable
fun MainProfileCard(viewModel: ProfileViewModel) {
    val profile = viewModel.userProfile
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        glowColor = CategoryAcademics.copy(alpha = 0.1f)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Avatar
                Box(contentAlignment = Alignment.BottomEnd) {
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(CategoryAcademics, CategoryFitness))),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = profile?.name?.take(1)?.uppercase() ?: "?", fontSize = 32.sp, color = Black, fontWeight = FontWeight.Bold)
                    }
                    // PRO Badge
                    Surface(
                        color = CategoryFitness,
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.offset(x = 4.dp, y = 4.dp)
                    ) {
                        Text(
                            text = "PRO",
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = Black,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                
                Spacer(modifier = Modifier.width(20.dp))
                
                Column {
                    Text(text = profile?.name ?: "User", style = MaterialTheme.typography.headlineMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Email, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = profile?.email ?: "", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CalendarToday, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "Age ${profile?.age ?: ""}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    // Streak Pill
                    Surface(
                        color = SurfaceGray,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.border(1.dp, PremiumGold.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(text = "🔥", fontSize = 12.sp)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = viewModel.currentStreak, style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                        }
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(32.dp))
            
            // Score Ring
            ScoreRing(score = viewModel.lifeScore, size = 160.dp, thickness = 16.dp, color = CategoryAcademics)
        }
    }
}

@Composable
fun StatItem(label: String, value: String, subValue: String, modifier: Modifier) {
    GlassCard(modifier = modifier) {
        Column {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextSecondary, fontSize = 10.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = value, style = MaterialTheme.typography.headlineSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
            Text(text = subValue, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        }
    }
}

@Composable
fun AchievementsList() {
    val items = listOf(
        "Year One" to Icons.Default.EmojiEvents,
        "30d Streak" to Icons.Default.LocalFireDepartment,
        "1000 Hrs" to Icons.Default.Schedule
    )
    LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        items(items) { (title, icon) ->
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(SurfaceGray.copy(alpha = 0.5f))
                    .border(1.dp, BorderGray, RoundedCornerShape(24.dp)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Brush.radialGradient(listOf(PremiumGold.copy(alpha = 0.2f), Color.Transparent))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, contentDescription = null, tint = PremiumGold, modifier = Modifier.size(24.dp))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = title, style = MaterialTheme.typography.labelSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun YearInReviewCard(viewModel: ProfileViewModel) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(80.dp)
            .clip(RoundedCornerShape(40.dp))
            .background(Brush.linearGradient(listOf(CategoryGaming, CategoryPersonal)))
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(40.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = Color.White)
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    val year = java.time.LocalDate.now().year
                    Text(text = "$year Year in Review", color = Color.White, fontWeight = FontWeight.Bold)
                    Text(text = "${viewModel.lifetimeHours} · Achievements Unlocked", color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.labelSmall)
                }
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Color.White)
        }
    }
}

@Composable
fun SettingsList(onLogout: () -> Unit) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column {
            SettingsItem(icon = Icons.Default.Palette, title = "Theme · Aurora Dark", subTitle = "System tone matched")
            HorizontalDivider(color = BorderGray, modifier = Modifier.padding(vertical = 12.dp))
            SettingsItem(icon = Icons.Default.Download, title = "Export Data", subTitle = "CSV · JSON · iCal")
            HorizontalDivider(color = BorderGray, modifier = Modifier.padding(vertical = 12.dp))
            SettingsItem(icon = Icons.Default.Settings, title = "Preferences", subTitle = "Notifications · Privacy · Sync")
            HorizontalDivider(color = BorderGray, modifier = Modifier.padding(vertical = 12.dp))
            TextButton(onClick = onLogout, modifier = Modifier.fillMaxWidth()) {
                Text(text = "Logout", color = CategoryGaming)
            }
        }
    }
}

@Composable
fun SettingsItem(icon: ImageVector, title: String, subTitle: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(36.dp).clip(CircleShape).background(SurfaceGray),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = TextPrimary, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
            Text(text = subTitle, color = TextSecondary, style = MaterialTheme.typography.labelSmall)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
    }
}

@Composable
fun EditProfileDialog(
    profile: UserProfile?,
    isUpdating: Boolean,
    onDismiss: () -> Unit,
    onSave: (name: String, age: Int) -> Unit
) {
    var name by remember { mutableStateOf(profile?.name ?: "") }
    var ageText by remember { mutableStateOf(profile?.age?.toString() ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceGray,
        title = { Text("Edit Profile", color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                TextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = profileTextFieldColors()
                )
                TextField(
                    value = ageText,
                    onValueChange = { if (it.all { char -> char.isDigit() }) ageText = it },
                    label = { Text("Age") },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = profileTextFieldColors()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, ageText.toIntOrNull() ?: 0) },
                enabled = name.isNotBlank() && ageText.isNotBlank() && !isUpdating,
                colors = ButtonDefaults.buttonColors(containerColor = PremiumGold)
            ) {
                if (isUpdating) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Black, strokeWidth = 2.dp)
                } else {
                    Text("Save", color = Black, fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isUpdating) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}

@Composable
fun profileTextFieldColors() = TextFieldDefaults.colors(
    focusedContainerColor = Black,
    unfocusedContainerColor = Black,
    focusedIndicatorColor = PremiumGold,
    unfocusedIndicatorColor = BorderGray,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    focusedLabelColor = PremiumGold,
    unfocusedLabelColor = TextSecondary
)

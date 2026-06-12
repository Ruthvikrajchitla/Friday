package com.ruthvik.friday.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import com.ruthvik.friday.data.model.UserProfile
import com.ruthvik.friday.data.remote.SupabaseRepository
import com.ruthvik.friday.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun ProfileSetupScreen(onProfileCreated: (UserProfile) -> Unit) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var age by remember { mutableStateOf("") }
    var isSaving by remember { mutableStateOf(false) }
    
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Black)
            .padding(24.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Spacer(modifier = Modifier.height(60.dp))

                Text(
            text = "Create Profile",
            style = MaterialTheme.typography.displayLarge,
            color = TextPrimary
        )
        Text(
            text = "Step into the next version of yourself.",
            style = MaterialTheme.typography.bodyMedium,
            color = PremiumGold
        )

        Spacer(modifier = Modifier.height(48.dp))

        PremiumTextField(value = name, onValueChange = { name = it }, label = "Full Name")
        Spacer(modifier = Modifier.height(24.dp))
        
        PremiumTextField(value = email, onValueChange = { email = it }, label = "Email Address")
        Spacer(modifier = Modifier.height(24.dp))
        
        PremiumTextField(value = age, onValueChange = { age = it }, label = "Age")

        Spacer(modifier = Modifier.height(64.dp))

        Button(
            onClick = {
                if (name.isNotEmpty() && email.isNotEmpty() && age.isNotEmpty()) {
                    isSaving = true
                    scope.launch {
                        val profile = UserProfile(
                            name = name,
                            email = email,
                            age = age.toIntOrNull() ?: 0
                        )
                        try {
                            val (savedProfile, technicalError) = SupabaseRepository.saveProfile(profile)
                            if (savedProfile != null) {
                                onProfileCreated(savedProfile)
                            } else {
                                isSaving = false
                                android.util.Log.e("LifeOS", "Failed. Technical Error: $technicalError")
                                Toast.makeText(context, "ERROR: $technicalError", Toast.LENGTH_LONG).show()
                            }
                        } catch (e: Exception) {
                            isSaving = false
                            Toast.makeText(context, "UI ERROR: ${e.message}", Toast.LENGTH_LONG).show()
                        }
                    }
                } else {
                    Toast.makeText(context, "Please fill all fields", Toast.LENGTH_SHORT).show()
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PremiumGold),
            shape = RoundedCornerShape(16.dp),
            enabled = !isSaving
        ) {
            if (isSaving) {
                CircularProgressIndicator(color = Black, modifier = Modifier.size(24.dp))
            } else {
                Text("FINISH SETUP", color = Black, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun PremiumTextField(value: String, onValueChange: (String) -> Unit, label: String) {
    Column {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        Spacer(modifier = Modifier.height(8.dp))
        TextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .fillMaxWidth(),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = SurfaceGray,
                unfocusedContainerColor = SurfaceGray,
                focusedIndicatorColor = PremiumGold,
                unfocusedIndicatorColor = Color.Transparent,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            ),
            shape = RoundedCornerShape(12.dp)
        )
    }
}

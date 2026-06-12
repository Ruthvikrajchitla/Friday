package com.ruthvik.friday.ui.ai

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ruthvik.friday.ui.theme.*

@Composable
fun FridayInterface(
    viewModel: FridayViewModel, 
    onMicClick: () -> Unit,
    modifier: Modifier = Modifier,
    showHeader: Boolean = true
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(if (showHeader) 24.dp else 0.dp)
    ) {
        if (showHeader) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Friday OS",
                    style = MaterialTheme.typography.headlineSmall,
                    color = PremiumGold,
                    fontWeight = FontWeight.Bold
                )
                IconButton(
                    onClick = onMicClick,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(PremiumGold.copy(alpha = 0.15f))
                ) {
                    Icon(Icons.Default.Mic, contentDescription = "Speak", tint = PremiumGold)
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        } else {
            // Minimal header for embedded version
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Friday AI OS",
                    style = MaterialTheme.typography.labelSmall,
                    color = PremiumGold,
                    fontWeight = FontWeight.Bold
                )
                IconButton(
                    onClick = onMicClick,
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(Icons.Default.Mic, contentDescription = "Speak", tint = PremiumGold, modifier = Modifier.size(18.dp))
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = if (showHeader) 100.dp else 60.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(if (showHeader) Black else SurfaceGray.copy(alpha = 0.3f))
                .padding(16.dp)
        ) {
            if (viewModel.isThinking) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = PremiumGold, strokeWidth = 2.dp)
            } else {
                Text(
                    text = viewModel.responseText,
                    style = if (showHeader) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodySmall,
                    color = TextPrimary
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = viewModel.userInput,
            onValueChange = { viewModel.userInput = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Command Friday...", color = TextSecondary, fontSize = 14.sp) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = PremiumGold,
                unfocusedBorderColor = BorderGray.copy(alpha = 0.5f),
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                cursorColor = PremiumGold,
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent
            ),
            shape = RoundedCornerShape(12.dp),
            trailingIcon = {
                IconButton(onClick = { viewModel.onSendCommand() }) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = PremiumGold, modifier = Modifier.size(20.dp))
                }
            },
            textStyle = TextStyle(fontSize = 14.sp)
        )
    }
}

package com.ruthvik.friday.ui.ai

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ruthvik.friday.ai.FridayEngine
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class FridayViewModel : ViewModel() {
    var responseText by mutableStateOf("How can I assist your life today?")
    var isThinking by mutableStateOf(false)
    var userInput by mutableStateOf("")

    fun onSendCommand() {
        if (userInput.isBlank()) return
        val command = userInput
        userInput = ""
        
        viewModelScope.launch {
            isThinking = true
            delay(800) // Simulate processing time
            
            val result = if (command.trim().startsWith("{")) {
                FridayEngine.executeTool(command)
            } else {
                processNaturalLanguage(command)
            }
            
            responseText = result
            isThinking = false
        }
    }

    private suspend fun processNaturalLanguage(text: String): String {
        val lower = text.lowercase().trim()
        
        // 1. Basic Greetings & Identity
        if (lower == "hi" || lower == "hello" || lower == "hey") {
            return "Hello! Friday AI OS is online. Ready to optimize your day."
        }
        if (lower.contains("who are you") || lower.contains("what are you")) {
            return "I am Friday, your personal AI Operating System. I manage your productivity, health, and goals."
        }

        // 2. Intent: STOP TIMER
        if (lower == "stop" || lower.contains("stop timer") || lower.contains("end session")) {
            return FridayEngine.executeTool("{\"tool\":\"stop_timer\"}")
        }

        // 3. Intent: START TIMER
        // Matches "start [activity]" or "begin [activity]"
        val startRegex = Regex("(?:start|begin|track)\\s+([\\w\\s+]+)")
        val startMatch = startRegex.find(lower)
        if (startMatch != null) {
            val activity = startMatch.groupValues[1].trim()
            return FridayEngine.executeTool("{\"tool\":\"start_timer\", \"activity\":\"$activity\"}")
        }

        // 4. Intent: LOG ACTIVITY
        // Matches "log [number] mins of [activity]" or "[activity] for [number] minutes"
        val logRegex = Regex("(?:log|recorded|did)\\s+(\\d+)\\s*(?:mins|minutes|m)\\s*(?:of)?\\s*([\\w\\s+]+)")
        val logMatch = logRegex.find(lower)
        if (logMatch != null) {
            val minutes = logMatch.groupValues[1]
            val activity = logMatch.groupValues[2].trim()
            return FridayEngine.executeTool("{\"tool\":\"log_activity\", \"activity\":\"$activity\", \"minutes\":$minutes}")
        }

        // Alternate Log: "[activity] [number] minutes"
        val altLogRegex = Regex("([\\w\\s+]+)\\s+(\\d+)\\s*(?:mins|minutes|m)")
        val altLogMatch = altLogRegex.find(lower)
        if (altLogMatch != null) {
            val activity = altLogMatch.groupValues[1].trim()
            val minutes = altLogMatch.groupValues[2]
            return FridayEngine.executeTool("{\"tool\":\"log_activity\", \"activity\":\"$activity\", \"minutes\":$minutes}")
        }

        // 5. Intent: ADD TO PLANNER
        if (lower.contains("add") && (lower.contains("planner") || lower.contains("schedule") || lower.contains("plan"))) {
            val plannerRegex = Regex("add\\s+([\\w\\s+]+)\\s+(?:to\\s+)?(?:my\\s+)?(?:planner|schedule|plan)")
            val plannerMatch = plannerRegex.find(lower)
            val activity = plannerMatch?.groupValues?.get(1)?.trim() ?: "New Activity"
            return FridayEngine.executeTool("{\"tool\":\"create_planner_item\", \"activity\":\"$activity\"}")
        }

        // 6. Intent: CREATE GOAL
        if (lower.contains("goal") && (lower.contains("create") || lower.contains("set"))) {
            val goalRegex = Regex("(?:create|set)\\s+(?:a\\s+)?([\\w\\s+]+)\\s+goal\\s+(?:of|for)\\s+(\\d+)\\s*(?:hours|h)")
            val goalMatch = goalRegex.find(lower)
            if (goalMatch != null) {
                val name = goalMatch.groupValues[1].trim()
                val hours = goalMatch.groupValues[2]
                return FridayEngine.executeTool("{\"tool\":\"create_goal\", \"goal_name\":\"$name\", \"target_hours\":$hours}")
            }
        }

        // 7. Contextual Fallback
        return "Command received: '$text'. I'm still learning complex phrasing, but I can start timers, log minutes, and create goals if you use simple commands like 'Start Gym' or 'Log 30 mins of C++'."
    }
}

package com.example.ui

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.WaterLog
import com.example.viewmodel.DaySummary
import com.example.viewmodel.WaterViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WaterTrackerScreen(viewModel: WaterViewModel) {
    val todayTotal by viewModel.todayTotal.collectAsState()
    val dailyGoal by viewModel.dailyGoal.collectAsState()
    val todayLogs by viewModel.todayLogs.collectAsState()
    val historySummaries by viewModel.historySummaries.collectAsState()
    val persistentNotificationEnabled by viewModel.persistentNotificationEnabled.collectAsState()
    val reminderEnabled by viewModel.reminderEnabled.collectAsState()
    val reminderIntervalHours by viewModel.reminderIntervalHours.collectAsState()

    var showCustomLogDialog by remember { mutableStateOf(false) }
    var showGoalDialog by remember { mutableStateOf(false) }
    var showAlarmCreatorDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val progressRatio = if (dailyGoal > 0) todayTotal.toFloat() / dailyGoal.toFloat() else 0f

    val isDark = isSystemInDarkTheme()

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(
                                    color = if (isDark) Color(0xFF00497E) else Color(0xFFD3E4FF),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("💧", fontSize = 18.sp)
                        }
                        Text(
                            "AquaSync",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.5).sp
                            ),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = Color.Transparent
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxSize()
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(bottom = 16.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Section 1: Animated Circle & Main Progress Stat Header (Goal Progress Card)
            item {
                Card(
                    shape = RoundedCornerShape(32.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(1.dp, RoundedCornerShape(32.dp))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "DAILY INTAKE",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isDark) Color(0xFF86D0FF).copy(alpha = 0.8f) else Color(0xFF44474E),
                            modifier = Modifier.padding(bottom = 16.dp)
                        )
                        
                        Box(contentAlignment = Alignment.Center) {
                            LiquidProgressCircle(progress = progressRatio)
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        val litersToday = todayTotal.toFloat() / 1000f
                        val litersGoal = dailyGoal.toFloat() / 1000f
                        
                        Text(
                            text = "%.1fL / %.1fL".format(litersToday, litersGoal),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Black,
                                fontSize = 24.sp
                            ),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        
                        Text(
                            text = if (progressRatio >= 1f) "Splendid work today!" else "Keep it up, Champ!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isDark) Color(0xFF86D0FF) else Color(0xFF44474E),
                            modifier = Modifier.padding(top = 2.dp)
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Button to edit goal matching HTML pill border
                        OutlinedButton(
                            onClick = { showGoalDialog = true },
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth(0.8f)
                        ) {
                            Icon(Icons.Default.Settings, contentDescription = "Edit Goal", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Adjust Goal Limit", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Section 1.5: Quick Stats Grid (Synced from clock & Streak progress)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Card 1: Next Reminder
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isDark) Color(0xFF1B2228) else Color(0xFFE1E2E5)
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "NEXT REMINDER",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isDark) Color.White.copy(0.6f) else Color(0xFF44474E)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (reminderEnabled) "In ${reminderIntervalHours}h" else "Off",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (isDark) Color.White else Color(0xFF1A1C1E)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (reminderEnabled) "Synced with Clock" else "Ready to sync",
                                style = MaterialTheme.typography.bodySmall.copy(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic, fontSize = 10.sp),
                                color = if (isDark) Color.White.copy(0.5f) else Color(0xFF44474E)
                            )
                        }
                    }

                    // Card 2: Daily Streak
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isDark) Color(0xFF00497E) else Color(0xFFD3E4FF)
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "DAILY STREAK",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isDark) Color(0xFF86D0FF) else Color(0xFF001D35)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "12 Days",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (isDark) Color.White else Color(0xFF001D35)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Personal Best! 🔥",
                                style = MaterialTheme.typography.bodySmall.copy(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic, fontSize = 10.sp),
                                color = if (isDark) Color.White.copy(0.8f) else Color(0xFF001D35)
                            )
                        }
                    }
                }
            }

            // Section 2: Shortcuts & Logging Options
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "Log Hydration 🥤",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QuickLogButton(
                                amountLabel = "150 ml",
                                emoji = "🥛",
                                containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                                onClick = { viewModel.logWater(150) },
                                modifier = Modifier.weight(1f)
                            )
                            QuickLogButton(
                                amountLabel = "250 ml",
                                emoji = "🍵",
                                containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                onClick = { viewModel.logWater(250) },
                                modifier = Modifier.weight(1f)
                            )
                            QuickLogButton(
                                amountLabel = "500 ml",
                                emoji = "🧴",
                                containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                onClick = { viewModel.logWater(500) },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedButton(
                            onClick = { showCustomLogDialog = true },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth(),
                            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Custom Log")
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Log Custom Amount", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Section 3: Clock reminders & alarms setting
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Reminders & Clock App ⏰",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            "Create automatic system reminds/alarms on native Clock App, or enable dynamic continuous background interval notifications",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        // Switch: Continuous Ongoing Notification
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                                    RoundedCornerShape(12.dp)
                                )
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Continuous Status Bar Card 📲",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    "Persistent lockscreen progress tracker. Log directly from notifications!",
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                )
                            }
                            Switch(
                                checked = persistentNotificationEnabled,
                                onCheckedChange = { viewModel.setPersistentNotificationEnabled(it) }
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Switch: AlarmManager periodic alerts
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                                    RoundedCornerShape(12.dp)
                                )
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Background Interval Alerts ⏱️",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    "Trigger internal device reminders every $reminderIntervalHours hour${if (reminderIntervalHours > 1) "s" else ""}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                )
                            }
                            Switch(
                                checked = reminderEnabled,
                                onCheckedChange = { viewModel.setReminderEnabled(it) }
                            )
                        }

                        if (reminderEnabled) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Interval:", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                val intervals = listOf(1, 2, 3, 4)
                                intervals.forEach { hours ->
                                    val isSelected = hours == reminderIntervalHours
                                    Box(
                                        modifier = Modifier
                                            .border(
                                                width = 1.dp,
                                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f),
                                                shape = RoundedCornerShape(8.dp)
                                            )
                                            .background(
                                                color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f) else Color.Transparent,
                                                shape = RoundedCornerShape(8.dp)
                                            )
                                            .clickable { viewModel.setReminderInterval(hours) }
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "${hours}h",
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))

                        // Clock Integration Buttons
                        Button(
                            onClick = { viewModel.autoSetSystemClockAlarms() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Notifications, contentDescription = "Sync Clock")
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Auto-Set Alarms in Clock App", fontWeight = FontWeight.Bold)
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedButton(
                            onClick = { showAlarmCreatorDialog = true },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Notifications, contentDescription = "Clock Single Alarm")
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Set Custom Hour in Clock App", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Section 4: History Visual Chart
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "Weekly Hydration Index 📊",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        HistoryBarChart(summaries = historySummaries, goalMl = dailyGoal)
                    }
                }
            }

            // Section 5: Today's detailed tracking log items
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Today's History 💧",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (todayLogs.isNotEmpty()) {
                        TextButton(onClick = { viewModel.clearAllLogs() }) {
                            Icon(Icons.Default.Delete, contentDescription = "Clear All")
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Clear All")
                        }
                    }
                }
            }

            if (todayLogs.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("💧", fontSize = 42.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "No water logged yet today.",
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                        )
                        Text(
                            "Hydration fuels energy. Log a glass now!",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                items(todayLogs) { log ->
                    LogItemRow(log = log, onDelete = { viewModel.deleteLog(log.id) })
                }
            }
        }
    }

    // Modal Dialog: Custom Add Amount
    if (showCustomLogDialog) {
        var mlText by remember { mutableStateOf("") }
        Dialog(onDismissRequest = { showCustomLogDialog = false }) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "Log Water Volume 💧",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = mlText,
                        onValueChange = { if (it.all { char -> char.isDigit() }) mlText = it },
                        label = { Text("Milliliters (ml)") },
                        suffix = { Text("ml") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TextButton(
                            onClick = { showCustomLogDialog = false },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Cancel", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                        }
                        Button(
                            onClick = {
                                val amount = mlText.toIntOrNull() ?: 0
                                if (amount > 0) {
                                    viewModel.logWater(amount)
                                    showCustomLogDialog = false
                                } else {
                                    Toast.makeText(context, "Please enter a valid amount", Toast.LENGTH_SHORT).show()
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Add Log")
                        }
                    }
                }
            }
        }
    }

    // Modal Dialog: Set daily Goal
    if (showGoalDialog) {
        var goalText by remember { mutableStateOf(dailyGoal.toString()) }
        Dialog(onDismissRequest = { showGoalDialog = false }) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "Configure Daily Target 🎯",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = goalText,
                        onValueChange = { if (it.all { char -> char.isDigit() }) goalText = it },
                        label = { Text("Daily Intake Goal (ml)") },
                        suffix = { Text("ml") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TextButton(
                            onClick = { showGoalDialog = false },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Cancel", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                        }
                        Button(
                            onClick = {
                                val goal = goalText.toIntOrNull() ?: 0
                                if (goal > 100) {
                                    viewModel.updateDailyGoal(goal)
                                    showGoalDialog = false
                                    Toast.makeText(context, "Goal updated to $goal ml", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "Minimum daily goal is 100ml", Toast.LENGTH_SHORT).show()
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Save Goal")
                        }
                    }
                }
            }
        }
    }

    // Modal Dialog: Single Alarm Scheduler on clock app
    if (showAlarmCreatorDialog) {
        var hourText by remember { mutableStateOf("08") }
        var minuteText by remember { mutableStateOf("00") }
        Dialog(onDismissRequest = { showAlarmCreatorDialog = false }) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "Add Clock Reminder ⏰",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Registers directly inside the system's official Clock application.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = hourText,
                            onValueChange = { if (it.length <= 2 && it.all { char -> char.isDigit() }) hourText = it },
                            label = { Text("Hour (0-23)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = minuteText,
                            onValueChange = { if (it.length <= 2 && it.all { char -> char.isDigit() }) minuteText = it },
                            label = { Text("Minute (0-59)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TextButton(
                            onClick = { showAlarmCreatorDialog = false },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Cancel", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                        }
                        Button(
                            onClick = {
                                val h = hourText.toIntOrNull() ?: -1
                                val m = minuteText.toIntOrNull() ?: -1
                                if (h in 0..23 && m in 0..59) {
                                    viewModel.setClockAlarm(h, m)
                                    showAlarmCreatorDialog = false
                                } else {
                                    Toast.makeText(context, "Invalid time parameters (Hour: 0-23, Min: 0-59)", Toast.LENGTH_LONG).show()
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Set System Alarm")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LiquidProgressCircle(
    progress: Float,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "wave_anim")
    val waveOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_offset"
    )

    val primaryColor = MaterialTheme.colorScheme.primary
    val animationRatio by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1.1f),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "fluid_progress"
    )

    Box(
        modifier = modifier
            .size(210.dp)
            .shadow(4.dp, CircleShape)
            .background(MaterialTheme.colorScheme.surface, CircleShape)
            .border(12.dp, MaterialTheme.colorScheme.surfaceVariant, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(12.dp).clip(CircleShape)) {
            val width = size.width
            val height = size.height

            // Calculate liquid height dynamically using animated ratios
            val waterLevelHeight = (1f - animationRatio.coerceIn(0f, 1f)) * height

            // Render First Fluid Wave Layer
            val path = androidx.compose.ui.graphics.Path()
            path.moveTo(0f, height)
            path.lineTo(0f, waterLevelHeight)

            val amplitude = 12.dp.toPx()
            val frequency = 2 * Math.PI / width

            for (x in 0..width.toInt()) {
                val y = (amplitude * kotlin.math.sin(frequency * x + waveOffset) + waterLevelHeight).toFloat()
                path.lineTo(x.toFloat(), y)
            }

            path.lineTo(width, height)
            path.close()

            drawPath(
                path = path,
                color = primaryColor.copy(alpha = 0.75f)
            )

            // Render Second Offset Wave Layer for Ripple Depth
            val path2 = androidx.compose.ui.graphics.Path()
            path2.moveTo(0f, height)
            path2.lineTo(0f, waterLevelHeight + 4.dp.toPx())
            for (x in 0..width.toInt()) {
                val y = (amplitude * kotlin.math.sin(frequency * x - waveOffset + Math.PI / 2) + waterLevelHeight + 4.dp.toPx()).toFloat()
                path2.lineTo(x.toFloat(), y)
            }
            path2.lineTo(width, height)
            path2.close()

            drawPath(
                path = path2,
                color = primaryColor.copy(alpha = 0.45f)
            )
        }

        // Decorative floating bubble absolute offset in Circle
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 22.dp, end = 22.dp)
                .size(20.dp)
                .background(MaterialTheme.colorScheme.primary, CircleShape)
        )

        // Concentric central numeric percentage text inside wave
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = "${(progress * 100).toInt()}",
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontWeight = FontWeight.Black,
                        fontSize = 58.sp
                    ),
                    color = if (progress > 0.48f) Color.White else MaterialTheme.colorScheme.onBackground
                )
                Text(
                    "%",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    ),
                    color = if (progress > 0.48f) Color.White.copy(alpha = 0.8f) else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = 8.dp, start = 1.dp)
                )
            }
            Text(
                "HYDRATED",
                style = MaterialTheme.typography.labelSmall,
                color = if (progress > 0.48f) Color.White.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
            )
        }
    }
}

@Composable
fun QuickLogButton(
    amountLabel: String,
    emoji: String,
    containerColor: Color,
    isPrimary: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val contentColor = if (isPrimary) Color.White else MaterialTheme.colorScheme.primary
    val displayContainerColor = if (isPrimary) MaterialTheme.colorScheme.primary else containerColor
    
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = displayContainerColor),
        elevation = if (isPrimary) CardDefaults.cardElevation(defaultElevation = 4.dp) else CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .height(88.dp)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(emoji, fontSize = 28.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                amountLabel,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                color = contentColor
            )
        }
    }
}

@Composable
fun HistoryBarChart(
    summaries: List<DaySummary>,
    goalMl: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(150.dp)
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Bottom
    ) {
        summaries.forEach { summary ->
            val ratio = if (goalMl > 0) summary.amountMl.toFloat() / goalMl.toFloat() else 0f
            val barHeightPercentage = ratio.coerceIn(0.04f, 1.2f) // Cap visual height slightly above 100% if overdrank

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(0.55f),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    // Empty grey background column
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth()
                            .background(
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f),
                                RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)
                            )
                    )
                    // Blue filled column progress level
                    Box(
                        modifier = Modifier
                            .fillMaxHeight(barHeightPercentage / 1.2f) // Scale to fit constraints
                            .fillMaxWidth()
                            .background(
                                brush = Brush.verticalGradient(
                                    colors = if (ratio >= 1f) {
                                        listOf(MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.primary)
                                    } else {
                                        listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
                                    }
                                ),
                                shape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)
                            )
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = summary.label,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                    maxLines = 1
                )
                Text(
                    text = "${summary.amountMl}ml",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                    color = if (ratio >= 1f) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun LogItemRow(
    log: WaterLog,
    onDelete: () -> Unit
) {
    val formatter = remember { SimpleDateFormat("hh:mm a", Locale.getDefault()) }
    val timeLabel = formatter.format(Date(log.timestamp))

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val emoji = when {
                    log.amountMl <= 150 -> "🥛"
                    log.amountMl <= 300 -> "🍵"
                    else -> "🧴"
                }
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(emoji, fontSize = 20.sp)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "${log.amountMl} ml Logged",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = timeLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }
            }

            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Delete entry",
                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f)
                )
            }
        }
    }
}

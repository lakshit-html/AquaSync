package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.WaterDatabase
import com.example.data.WaterLog
import com.example.data.WaterRepository
import com.example.notification.NotificationHelper
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Calendar

data class DaySummary(val label: String, val amountMl: Int, val timestamp: Long)

class WaterViewModel(application: Application) : AndroidViewModel(application) {
    private val database = WaterDatabase.getDatabase(application)
    private val repository = WaterRepository(database.waterDao)

    // Flow of all logs
    val allLogs: StateFlow<List<WaterLog>> = repository.allLogsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Flow of preferences
    private val allPreferences: StateFlow<Map<String, String>> = repository.allPreferencesFlow
        .map { list -> list.associate { it.key to it.value } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    // Today's Logs helper Flow
    val todayLogs: StateFlow<List<WaterLog>> = allLogs.map { logs ->
        val cal = Calendar.getInstance()
        val todayYear = cal.get(Calendar.YEAR)
        val todayDay = cal.get(Calendar.DAY_OF_YEAR)
        logs.filter {
            val logCal = Calendar.getInstance().apply { timeInMillis = it.timestamp }
            logCal.get(Calendar.YEAR) == todayYear && logCal.get(Calendar.DAY_OF_YEAR) == todayDay
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Today's total water intake
    val todayTotal: StateFlow<Int> = todayLogs.map { logs ->
        logs.sumOf { it.amountMl }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // Last 7 days summaries
    val historySummaries: StateFlow<List<DaySummary>> = allLogs.map { logs ->
        val summaries = mutableListOf<DaySummary>()
        val cal = Calendar.getInstance()

        for (i in 0..6) {
            val targetCal = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, -i)
            }
            val targetYear = targetCal.get(Calendar.YEAR)
            val targetDay = targetCal.get(Calendar.DAY_OF_YEAR)

            val total = logs.filter {
                val logCal = Calendar.getInstance().apply { timeInMillis = it.timestamp }
                logCal.get(Calendar.YEAR) == targetYear && logCal.get(Calendar.DAY_OF_YEAR) == targetDay
            }.sumOf { it.amountMl }

            val format = when (i) {
                0 -> "Today"
                1 -> "Yesterday"
                else -> {
                    when (targetCal.get(Calendar.DAY_OF_WEEK)) {
                        Calendar.SUNDAY -> "Sun"
                        Calendar.MONDAY -> "Mon"
                        Calendar.TUESDAY -> "Tue"
                        Calendar.WEDNESDAY -> "Wed"
                        Calendar.THURSDAY -> "Thu"
                        Calendar.FRIDAY -> "Fri"
                        Calendar.SATURDAY -> "Sat"
                        else -> ""
                    }
                }
            }
            summaries.add(DaySummary(format, total, targetCal.timeInMillis))
        }
        summaries.reversed() // Oldest first
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Preferences bindings
    val dailyGoal: StateFlow<Int> = allPreferences.map { prefs ->
        prefs["daily_goal"]?.toIntOrNull() ?: 2000
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 2000)

    val persistentNotificationEnabled: StateFlow<Boolean> = allPreferences.map { prefs ->
        prefs["persistent_notification"]?.toBoolean() ?: false
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val reminderEnabled: StateFlow<Boolean> = allPreferences.map { prefs ->
        prefs["reminder_enabled"]?.toBoolean() ?: true
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val reminderIntervalHours: StateFlow<Int> = allPreferences.map { prefs ->
        prefs["reminder_interval_hours"]?.toIntOrNull() ?: 2
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 2)

    init {
        // Run DB initialization for missing values on startup
        viewModelScope.launch {
            if (repository.getPreference("daily_goal") == null) {
                repository.setPreference("daily_goal", "2000")
            }
            if (repository.getPreference("persistent_notification") == null) {
                repository.setPreference("persistent_notification", "false")
            }
            if (repository.getPreference("reminder_enabled") == null) {
                repository.setPreference("reminder_enabled", "true")
            }
            if (repository.getPreference("reminder_interval_hours") == null) {
                repository.setPreference("reminder_interval_hours", "2")
            }
        }

        // Live combine watcher to keep ongoing notifications and local alarms perfectly updated
        viewModelScope.launch {
            combine(todayTotal, dailyGoal, persistentNotificationEnabled) { total, goal, enabled ->
                Triple(total, goal, enabled)
            }.collect { (total, goal, enabled) ->
                if (enabled) {
                    NotificationHelper.showOngoingWaterProgressNotification(getApplication(), total, goal)
                } else {
                    NotificationHelper.cancelOngoingNotification(getApplication())
                }
            }
        }

        viewModelScope.launch {
            combine(reminderEnabled, reminderIntervalHours) { enabled, interval ->
                Pair(enabled, interval)
            }.collect { (enabled, interval) ->
                if (enabled) {
                    NotificationHelper.scheduleRepeatingReminders(getApplication(), interval)
                } else {
                    NotificationHelper.cancelRepeatingReminders(getApplication())
                }
            }
        }
    }

    // Interactive commands
    fun logWater(amountMl: Int) {
        viewModelScope.launch {
            repository.insertLog(WaterLog(amountMl = amountMl))
        }
    }

    fun deleteLog(id: Long) {
        viewModelScope.launch {
            repository.deleteLogById(id)
        }
    }

    fun clearAllLogs() {
        viewModelScope.launch {
            repository.clearAllLogs()
        }
    }

    fun updateDailyGoal(goalMl: Int) {
        viewModelScope.launch {
            repository.setPreference("daily_goal", goalMl.toString())
        }
    }

    fun setPersistentNotificationEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setPreference("persistent_notification", enabled.toString())
        }
    }

    fun setReminderEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setPreference("reminder_enabled", enabled.toString())
        }
    }

    fun setReminderInterval(hours: Int) {
        viewModelScope.launch {
            repository.setPreference("reminder_interval_hours", hours.toString())
        }
    }

    // Set alarms directly into standard Alarm/Clock App
    fun setClockAlarm(hour: Int, minute: Int) {
        val context = getApplication<Application>()
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour)
            putExtra(AlarmClock.EXTRA_MINUTES, minute)
            putExtra(AlarmClock.EXTRA_MESSAGE, "Water Hydration 💧 Drink Water!")
            putExtra(AlarmClock.EXTRA_SKIP_UI, true)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
            Toast.makeText(context, "System alarm requested for %02d:%02d".format(hour, minute), Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(context, "Failed to launch native Clock App", Toast.LENGTH_SHORT).show()
            e.printStackTrace()
        }
    }

    // Multi Clock Alarm creation helper ("Auto-Set")
    fun autoSetSystemClockAlarms() {
        val context = getApplication<Application>()
        val systemAlarmTimes = listOf(
            Pair(9, 0),
            Pair(12, 0),
            Pair(15, 0),
            Pair(18, 0),
            Pair(21, 0)
        )
        var successCount = 0
        for ((hour, minute) in systemAlarmTimes) {
            val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                putExtra(AlarmClock.EXTRA_HOUR, hour)
                putExtra(AlarmClock.EXTRA_MINUTES, minute)
                putExtra(AlarmClock.EXTRA_MESSAGE, "Hydration Reminder 💧")
                putExtra(AlarmClock.EXTRA_SKIP_UI, true)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(intent)
                successCount++
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        if (successCount > 0) {
            Toast.makeText(context, "Successfully created $successCount Water Alarms in System Clock app! ⏰", Toast.LENGTH_LONG).show()
        } else {
            Toast.makeText(context, "Could not open System Clock App automatically.", Toast.LENGTH_SHORT).show()
        }
    }
}

package com.example.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast
import com.example.data.WaterDatabase
import com.example.data.WaterLog
import com.example.notification.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar

class WaterActionReceiver : BroadcastReceiver() {
    companion object {
        const val ACTION_QUICK_ADD_250 = "com.example.action.QUICK_ADD_250"
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_QUICK_ADD_250) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val db = WaterDatabase.getDatabase(context)
                    val dao = db.waterDao
                    
                    // Insert a log
                    dao.insertLog(WaterLog(amountMl = 250))
                    
                    // Re-calculate today's total to update the notification if enabled
                    val logs = dao.getAllLogs()
                    val calendar = Calendar.getInstance()
                    val todayYear = calendar.get(Calendar.YEAR)
                    val todayDay = calendar.get(Calendar.DAY_OF_YEAR)
                    
                    val todayTotal = logs.filter {
                        val logCal = Calendar.getInstance().apply { timeInMillis = it.timestamp }
                        logCal.get(Calendar.YEAR) == todayYear && logCal.get(Calendar.DAY_OF_YEAR) == todayDay
                    }.sumOf { it.amountMl }
                    
                    // Get goal preference
                    val goalPref = dao.getPreference("daily_goal")
                    val goalMl = goalPref?.value?.toIntOrNull() ?: 2000
                    
                    val ongoingPref = dao.getPreference("persistent_notification")
                    val isOngoingEnabled = ongoingPref?.value?.toBoolean() ?: false
                    
                    if (isOngoingEnabled) {
                        NotificationHelper.showOngoingWaterProgressNotification(context, todayTotal, goalMl)
                    }
                    
                    // We must show Toast on UI thread
                    CoroutineScope(Dispatchers.Main).launch {
                        Toast.makeText(context, "Log Added: +250ml 💧", Toast.LENGTH_SHORT).show()
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}

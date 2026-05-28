package com.example.data

import kotlinx.coroutines.flow.Flow

class WaterRepository(private val waterDao: WaterDao) {
    val allLogsFlow: Flow<List<WaterLog>> = waterDao.getAllLogsFlow()
    val allPreferencesFlow: Flow<List<UserPreference>> = waterDao.getAllPreferencesFlow()

    suspend fun getAllLogs(): List<WaterLog> = waterDao.getAllLogs()

    suspend fun insertLog(log: WaterLog): Long = waterDao.insertLog(log)

    suspend fun deleteLogById(id: Long) = waterDao.deleteLogById(id)

    suspend fun clearAllLogs() = waterDao.clearAllLogs()

    suspend fun getPreference(key: String): String? {
        return waterDao.getPreference(key)?.value
    }

    suspend fun setPreference(key: String, value: String) {
        waterDao.insertPreference(UserPreference(key, value))
    }
}

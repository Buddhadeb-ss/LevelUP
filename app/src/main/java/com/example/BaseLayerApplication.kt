package com.example

import android.app.Application
import com.example.alarms.AlarmScheduler
import com.example.data.AppDatabase
import com.example.data.BaseLayerRepository
import com.example.data.PreferencesManager

class BaseLayerApplication : Application() {
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val preferencesManager: PreferencesManager by lazy { PreferencesManager(this) }
    val alarmScheduler: AlarmScheduler by lazy { AlarmScheduler(this) }
    val repository: BaseLayerRepository by lazy {
        BaseLayerRepository(database, preferencesManager, alarmScheduler)
    }

    override fun onCreate() {
        super.onCreate()
        alarmScheduler.ensureNotificationChannel()
    }
}

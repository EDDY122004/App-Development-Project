package com.example.taskappreminder.Receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.taskappreminder.Database.TaskDatabase
import com.example.taskappreminder.alarm.AlarmScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val database = TaskDatabase.getDatabase(context)
            val alarmScheduler = AlarmScheduler(context)

            val pendingResult = goAsync()
            
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val tasks = database.taskDao().getAllTasksSnapshot()
                    for (task in tasks) {
                        alarmScheduler.schedule(task)
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}

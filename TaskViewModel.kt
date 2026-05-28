package com.example.taskappreminder.ViewModel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.viewModelScope
import com.example.taskappreminder.Model.Task
import com.example.taskappreminder.Repository.TaskRepository
import com.example.taskappreminder.alarm.AlarmScheduler
import kotlinx.coroutines.launch

class TaskViewModel(
    application: Application,
    private val repository: TaskRepository
) : AndroidViewModel(application) {

    private val alarmScheduler = AlarmScheduler(application)

    val tasks: LiveData<List<Task>> = repository.getAllTasks()

    fun insertTask(task: Task) {
        viewModelScope.launch {
            try {
                val id = repository.insertTask(task)
                val taskWithId = task.copy(id = id.toInt())
                alarmScheduler.schedule(taskWithId)
                
            } catch (e: Exception) {
                Log.e("TaskViewModel", "Error inserting task", e)
            }
        }
    }

    fun updateTask(task: Task) {
        viewModelScope.launch {
            try {
                repository.updateTask(task)
                alarmScheduler.cancel(task)
                alarmScheduler.schedule(task)
            } catch (e: Exception) {
                Log.e("TaskViewModel", "Error updating task", e)
            }
        }
    }

    fun deleteTask(task: Task) {
        viewModelScope.launch {
            try {
                alarmScheduler.cancel(task)
                repository.deleteTask(task)
            } catch (e: Exception) {
                Log.e("TaskViewModel", "Error deleting task", e)
            }
        }
    }
}

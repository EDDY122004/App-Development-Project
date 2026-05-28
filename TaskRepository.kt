package com.example.taskappreminder.Repository

import androidx.lifecycle.LiveData
import com.example.taskappreminder.Database.TaskDao
import com.example.taskappreminder.Model.Task

class TaskRepository(private val taskDao: TaskDao) {
    
    suspend fun insertTask(task: Task): Long {
        return taskDao.insertTask(task)
    }

    suspend fun updateTask(task: Task) {
        taskDao.updateTask(task)
    }

    suspend fun deleteTask(task: Task) {
        taskDao.deleteTask(task)
    }

    fun getAllTasks(): LiveData<List<Task>> = taskDao.getAllTasks()
}

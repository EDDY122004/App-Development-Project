package com.example.taskappreminder.Model
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey(autoGenerate = true)
    val id: Int,
    val title: String,
    val description: String?,
    val dueDate: Long,
    val dueTime: Long,
    val category: String = "General",
    val mediaUri: String? = null, // URI to the image or video file
    val mediaType: String? = null // "image" or "video"
)

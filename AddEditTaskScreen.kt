package com.example.taskappreminder.ui.screens

import android.app.Activity
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.DatePicker
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.taskappreminder.Model.Task
import com.example.taskappreminder.util.DateUtils
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditTaskScreen(
    onSave: (Task) -> Unit,
    onNavigateUp: () -> Unit
) {
    val context = LocalContext.current
    val contentResolver = context.contentResolver
    
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    
    val categories = listOf("General", "Work", "Personal", "Shopping", "Health", "Ideas")
    var selectedCategory by remember { mutableStateOf("General") }
    
    var dueDate by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var dueTime by remember { mutableLongStateOf(System.currentTimeMillis()) }

    var selectedMediaUri by remember { mutableStateOf<String?>(null) }
    var selectedMediaType by remember { mutableStateOf<String?>(null) }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val data = result.data
            val resultData = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spokenText = resultData?.get(0) ?: ""
            
            if (title.isEmpty()) {
                title = spokenText
            } else {
                description = if (description.isEmpty()) spokenText else "$description $spokenText"
            }
        }
    }

    val mediaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val flag = Intent.FLAG_GRANT_READ_URI_PERMISSION
            try {
                contentResolver.takePersistableUriPermission(uri, flag)
            } catch (e: SecurityException) {
                e.printStackTrace()
            }
            
            selectedMediaUri = uri.toString()
            val mimeType = contentResolver.getType(uri)
            selectedMediaType = if (mimeType?.startsWith("video") == true) "video" else "image"
        }
    }

    fun startVoiceInput() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your task...")
        }
        try {
            voiceLauncher.launch(intent)
        } catch (e: Exception) {
            Toast.makeText(context, "Voice input not supported on this device", Toast.LENGTH_SHORT).show()
        }
    }
    
    fun showDatePicker() {
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = dueDate
        
        DatePickerDialog(
            context,
            { _: DatePicker, year: Int, month: Int, dayOfMonth: Int ->
                val newDate = Calendar.getInstance()
                newDate.set(year, month, dayOfMonth)
                dueDate = newDate.timeInMillis
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    fun showTimePicker() {
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = dueTime

        TimePickerDialog(
            context,
            { _, hourOfDay, minute ->
                val newTime = Calendar.getInstance()
                newTime.set(Calendar.HOUR_OF_DAY, hourOfDay)
                newTime.set(Calendar.MINUTE, minute)
                dueTime = newTime.timeInMillis
            },
            calendar.get(Calendar.HOUR_OF_DAY),
            calendar.get(Calendar.MINUTE),
            true // Is 24 hour view
        ).show()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Add Task") },
                actions = {
                    IconButton(onClick = { startVoiceInput() }) {
                        Icon(Icons.Default.PlayArrow, contentDescription = "Voice Input")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title") },
                modifier = Modifier.fillMaxWidth(),
                trailingIcon = {
                    IconButton(onClick = { startVoiceInput() }) {
                        Icon(Icons.Default.PlayArrow, contentDescription = "Speak Title")
                    }
                }
            )

            Spacer(modifier = Modifier.height(16.dp))
            
            Text("Category", style = MaterialTheme.typography.labelLarge)
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow {
                items(categories) { category ->
                    FilterChip(
                        selected = (category == selectedCategory),
                        onClick = { selectedCategory = category },
                        label = { Text(category) },
                        modifier = Modifier.padding(end = 8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description (Optional)") },
                modifier = Modifier.fillMaxWidth()
            )
            
            Spacer(modifier = Modifier.height(16.dp))

            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Button(onClick = { 
                    mediaPickerLauncher.launch(arrayOf("image/*", "video/*"))
                }) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.padding(4.dp))
                    Text("Add Image/Video")
                }
            }
            
            if (selectedMediaUri != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = "Media selected: $selectedMediaType", style = MaterialTheme.typography.bodySmall)
                if (selectedMediaType == "image") {
                    AsyncImage(
                        model = selectedMediaUri,
                        contentDescription = "Selected Image",
                        modifier = Modifier.size(100.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = DateUtils.formatDate(dueDate),
                onValueChange = { },
                label = { Text("Due Date") },
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showDatePicker() }, 
                enabled = false, 
                trailingIcon = {
                    Icon(Icons.Default.DateRange, contentDescription = "Select Date")
                }
            )
            Button(onClick = { showDatePicker() }) {
                Text("Select Date")
            }

            Spacer(modifier = Modifier.height(16.dp))
            
             OutlinedTextField(
                value = DateUtils.formatTime(dueTime),
                onValueChange = { },
                label = { Text("Due Time") },
                modifier = Modifier.fillMaxWidth(),
                enabled = false
            )
            Button(onClick = { showTimePicker() }) {
                Text("Select Time")
            }

            Spacer(modifier = Modifier.height(32.dp))

            Button(
                onClick = {
                    val combinedCalendar = Calendar.getInstance()
                    val dateCal = Calendar.getInstance().apply { timeInMillis = dueDate }
                    val timeCal = Calendar.getInstance().apply { timeInMillis = dueTime }
                    
                    combinedCalendar.set(
                        dateCal.get(Calendar.YEAR),
                        dateCal.get(Calendar.MONTH),
                        dateCal.get(Calendar.DAY_OF_MONTH),
                        timeCal.get(Calendar.HOUR_OF_DAY),
                        timeCal.get(Calendar.MINUTE),
                        0
                    )
                    
                    val newTask = Task(
                        id = 0,
                        title = title,
                        description = description,
                        dueDate = combinedCalendar.timeInMillis,
                        dueTime = 0L,
                        category = selectedCategory,
                        mediaUri = selectedMediaUri,
                        mediaType = selectedMediaType
                    )
                    onSave(newTask)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Task")
            }
        }
    }
}

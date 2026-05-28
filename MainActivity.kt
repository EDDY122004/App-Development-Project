package com.example.taskappreminder

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import coil.compose.AsyncImage
import com.example.taskappreminder.Database.TaskDatabase
import com.example.taskappreminder.Model.Task
import com.example.taskappreminder.Repository.TaskRepository
import com.example.taskappreminder.ViewModel.TaskViewModel
import com.example.taskappreminder.ViewModel.TaskViewModelFactory
import com.example.taskappreminder.ui.navigation.Screen
import com.example.taskappreminder.ui.screens.AddEditTaskScreen
import com.example.taskappreminder.ui.theme.TaskAppReminderTheme
import com.example.taskappreminder.util.BiometricAuthenticator
import com.example.taskappreminder.util.DateUtils

class MainActivity : FragmentActivity() {

    private val database by lazy { TaskDatabase.getDatabase(this) }
    private val repository by lazy { TaskRepository(database.taskDao()) }
    private val viewModelFactory by lazy { TaskViewModelFactory(this.application, repository) }

    private val viewModel: TaskViewModel by viewModels { viewModelFactory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            TaskAppReminderTheme {
                val navController = rememberNavController()
                val tasks by viewModel.tasks.observeAsState(initial = emptyList())

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val context = LocalContext.current
                    val permissionLauncher = rememberLauncherForActivityResult(
                        contract = ActivityResultContracts.RequestPermission(),
                        onResult = { isGranted ->
                            if (!isGranted) {
                                Toast.makeText(context, "Notifications permission denied", Toast.LENGTH_SHORT).show()
                            }
                        }
                    )

                    LaunchedEffect(Unit) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            if (ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS
                                ) != PackageManager.PERMISSION_GRANTED
                            ) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }
                    }

                    Scaffold(
                        bottomBar = {
                            val navBackStackEntry by navController.currentBackStackEntryAsState()
                            val currentRoute = navBackStackEntry?.destination?.route
                            
                            if (currentRoute == Screen.TaskList.route || currentRoute == Screen.Folders.route) {
                                NavigationBar {
                                    val items = listOf(Screen.TaskList, Screen.Folders)
                                    items.forEach { screen ->
                                        NavigationBarItem(
                                            icon = { Icon(screen.icon!!, contentDescription = screen.title) },
                                            label = { Text(screen.title!!) },
                                            selected = currentRoute == screen.route,
                                            onClick = {
                                                navController.navigate(screen.route) {
                                                    popUpTo(navController.graph.findStartDestination().id) {
                                                        saveState = true
                                                    }
                                                    launchSingleTop = true
                                                    restoreState = true
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        NavHost(
                            navController = navController,
                            startDestination = Screen.TaskList.route,
                            modifier = Modifier.padding(innerPadding)
                        ) {
                            composable(Screen.TaskList.route) {
                                TaskListScreen(
                                    tasks = tasks,
                                    onAddTaskClick = { navController.navigate(Screen.AddEditTask.route) },
                                    onDeleteTask = { task -> viewModel.deleteTask(task) }
                                )
                            }
                            composable(Screen.Folders.route) {
                                FoldersScreen(
                                    tasks = tasks,
                                    onCategoryClick = { categoryName ->
                                        navController.navigate(Screen.CategoryDetail.createRoute(categoryName))
                                    }
                                )
                            }
                            composable(Screen.AddEditTask.route) {
                                AddEditTaskScreen(
                                    onSave = { newTask ->
                                        viewModel.insertTask(newTask)
                                        navController.popBackStack()
                                    },
                                    onNavigateUp = { navController.popBackStack() }
                                )
                            }
                            composable(
                                route = Screen.CategoryDetail.route,
                                arguments = listOf(navArgument("categoryName") { type = NavType.StringType })
                            ) { backStackEntry ->
                                val categoryName = backStackEntry.arguments?.getString("categoryName") ?: "Category"
                                val categoryTasks = tasks.filter { it.category == categoryName }
                                
                                CategoryDetailScreen(
                                    categoryName = categoryName,
                                    tasks = categoryTasks,
                                    onNavigateUp = { navController.popBackStack() },
                                    onDeleteTask = { task -> viewModel.deleteTask(task) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskListScreen(
    tasks: List<Task>,
    onAddTaskClick: () -> Unit,
    onDeleteTask: (Task) -> Unit
) {
    val context = LocalContext.current
    val protectedCategories = listOf("Personal", "Health")
    var isBioAuthenticated by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("My Tasks") },
                actions = {
                    if (isBioAuthenticated) {
                        IconButton(onClick = { isBioAuthenticated = false }) {
                            Icon(Icons.Default.Lock, contentDescription = "Lock", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddTaskClick) {
                Icon(Icons.Default.Add, contentDescription = "Add Task")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                placeholder = { Text("Search tasks...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true
            )

            val filteredTasks = if (searchQuery.isBlank()) {
                tasks
            } else {
                tasks.filter {
                    it.title.contains(searchQuery, ignoreCase = true) ||
                    (it.description?.contains(searchQuery, ignoreCase = true) == true)
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
            ) {
                items(filteredTasks) { task ->
                    val isProtected = protectedCategories.contains(task.category)
                    if (isProtected && !isBioAuthenticated) {
                        LockedTaskItem(
                            category = task.category,
                            onClick = {
                                BiometricAuthenticator.authenticate(
                                    context = context,
                                    onSuccess = { isBioAuthenticated = true },
                                    onError = { msg -> Toast.makeText(context, "Auth Failed: $msg", Toast.LENGTH_SHORT).show() }
                                )
                            }
                        )
                    } else {
                        TaskItem(task = task, onDeleteClick = { onDeleteTask(task) })
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryDetailScreen(
    categoryName: String,
    tasks: List<Task>,
    onNavigateUp: () -> Unit,
    onDeleteTask: (Task) -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(categoryName) },
                navigationIcon = {
                    IconButton(onClick = onNavigateUp) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        if (tasks.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("No tasks in this folder", style = MaterialTheme.typography.bodyLarge)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp)
            ) {
                items(tasks) { task ->
                    TaskItem(task = task, onDeleteClick = { onDeleteTask(task) })
                }
            }
        }
    }
}

@Composable
fun LockedTaskItem(category: String, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .clickable { onClick() },
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.Lock,
                contentDescription = "Locked",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(end = 16.dp)
            )
            Column {
                Text(text = "Locked Task", fontWeight = FontWeight.Bold)
                Text(text = "Category: $category • Tap to unlock", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
fun TaskItem(task: Task, onDeleteClick: () -> Unit) {
    val context = LocalContext.current

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = task.title, fontWeight = FontWeight.Bold)
                Text(
                    text = if (task.category != "General") "${task.category} • " else "",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(text = task.description ?: "No description") 
                
                if (task.mediaUri != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    if (task.mediaType == "video") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable {
                                val intent = Intent(Intent.ACTION_VIEW).apply {
                                    setDataAndType(Uri.parse(task.mediaUri), "video/*")
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(intent, "Play Video"))
                            }
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "Video Attached", tint = MaterialTheme.colorScheme.secondary)
                            Text(" Play Video", style = MaterialTheme.typography.bodySmall)
                        }
                    } else {
                        AsyncImage(
                            model = task.mediaUri,
                            contentDescription = "Task Attachment",
                            modifier = Modifier
                                .size(100.dp)
                                .padding(4.dp),
                            contentScale = ContentScale.Crop
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
                Text(text = "Due: ${DateUtils.formatDateTime(task.dueDate)}")
            }
            IconButton(onClick = onDeleteClick) {
                Icon(Icons.Default.Delete, contentDescription = "Delete Task", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoldersScreen(
    tasks: List<Task>,
    onCategoryClick: (String) -> Unit
) {
    val context = LocalContext.current
    val groupedTasks = tasks.groupBy { it.category }
    val categories = groupedTasks.keys.toList().sorted()
    val protectedCategories = listOf("Personal", "Health")

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Folders") })
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
        ) {
            items(categories) { category ->
                val count = groupedTasks[category]?.size ?: 0
                val isProtected = protectedCategories.contains(category)

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                        .clickable {
                            if (isProtected) {
                                BiometricAuthenticator.authenticate(
                                    context = context,
                                    onSuccess = { onCategoryClick(category) },
                                    onError = { msg -> Toast.makeText(context, "Auth Failed", Toast.LENGTH_SHORT).show() }
                                )
                            } else {
                                onCategoryClick(category)
                            }
                        },
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            if (isProtected) Icons.Default.Lock else Icons.Default.Home, 
                            contentDescription = null,
                            tint = if (isProtected) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(end = 16.dp)
                        )
                        Column {
                            Text(text = category, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                            Text(text = "$count tasks", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}

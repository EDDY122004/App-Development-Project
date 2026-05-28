package com.example.taskappreminder.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.example.taskappreminder.Model.Task
import com.example.taskappreminder.TaskListScreen
import com.example.taskappreminder.ViewModel.TaskViewModel
import com.example.taskappreminder.ui.screens.AddEditTaskScreen

@Composable
fun TaskAppNavGraph(
    navController: NavHostController,
    viewModel: TaskViewModel,
    tasks: List<Task>
) {
    NavHost(
        navController = navController,
        startDestination = Screen.TaskList.route
    ) {
        composable(Screen.TaskList.route) {
            TaskListScreen(
                tasks = tasks,
                onAddTaskClick = { navController.navigate(Screen.AddEditTask.route) },
                onDeleteTask = { task -> viewModel.deleteTask(task) }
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
    }
}

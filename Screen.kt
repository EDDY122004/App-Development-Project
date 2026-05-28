package com.example.taskappreminder.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(val route: String, val title: String? = null, val icon: ImageVector? = null) {
    object TaskList : Screen("task_list", "Tasks", Icons.Default.List)
    object Folders : Screen("folders", "Folders", Icons.Default.Home)
    object AddEditTask : Screen("add_edit_task")
    
    // New route for viewing specific category pages
    object CategoryDetail : Screen("category_detail/{categoryName}") {
        fun createRoute(categoryName: String) = "category_detail/$categoryName"
    }
}

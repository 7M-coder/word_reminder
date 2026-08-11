package com.wordtranslator.app.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.wordtranslator.app.ui.screens.InputScreen
import com.wordtranslator.app.ui.screens.NotificationSettingsScreen
import com.wordtranslator.app.ui.screens.SavedWordsScreen
import com.wordtranslator.app.viewmodel.WordViewModel

private sealed class Destination(val route: String, val label: String) {
    data object Input : Destination("input", "Translate")
    data object Saved : Destination("saved", "Saved Words")
    data object Settings : Destination("settings", "Notifications")
}

private val destinations = listOf(Destination.Input, Destination.Saved, Destination.Settings)

@Composable
fun AppNavHost(viewModel: WordViewModel) {
    val navController = rememberNavController()

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = NavigationBarDefaults.Elevation
            ) {
                val backStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = backStackEntry?.destination

                destinations.forEach { destination ->
                    val selected = currentDestination?.hierarchy?.any { it.route == destination.route } == true
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            navController.navigate(destination.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        icon = {
                            val icon = when (destination) {
                                Destination.Input -> Icons.Default.Search
                                Destination.Saved -> Icons.Default.List
                                Destination.Settings -> Icons.Default.Notifications
                            }
                            Icon(icon, contentDescription = destination.label)
                        },
                        label = { Text(destination.label) }
                    )
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Destination.Input.route,
            modifier = Modifier.padding(padding)
        ) {
            composable(Destination.Input.route) { InputScreen(viewModel) }
            composable(Destination.Saved.route) { SavedWordsScreen(viewModel) }
            composable(Destination.Settings.route) { NotificationSettingsScreen(viewModel) }
        }
    }
}

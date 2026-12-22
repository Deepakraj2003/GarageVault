package com.garagevault.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.garagevault.app.ui.GarageViewModel
import com.garagevault.app.ui.screens.BackupScreen
import com.garagevault.app.ui.screens.HomeScreen
import com.garagevault.app.ui.screens.VehicleDetailScreen
import com.garagevault.app.ui.theme.GarageVaultTheme

class MainActivity : ComponentActivity() {
    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestNotificationPermissionIfNeeded()

        val appGraph = (application as GarageVaultApplication).appGraph
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                GarageViewModel(appGraph) as T
        }

        setContent {
            val viewModel: GarageViewModel = viewModel(factory = factory)
            val override by viewModel.darkThemeOverride.collectAsState()
            val darkTheme = override ?: isSystemInDarkTheme()

            GarageVaultTheme(darkTheme = darkTheme) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    GarageVaultApp(viewModel = viewModel, darkTheme = darkTheme)
                }
            }
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}

@Composable
private fun GarageVaultApp(viewModel: GarageViewModel, darkTheme: Boolean) {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = "home") {
        composable("home") {
            HomeScreen(
                viewModel = viewModel,
                darkTheme = darkTheme,
                onToggleTheme = { viewModel.setDarkTheme(!darkTheme) },
                onOpenVehicle = { id, tab -> navController.navigate("vehicle/$id?tab=$tab") },
                onOpenBackup = { navController.navigate("backup") }
            )
        }
        composable(
            route = "vehicle/{vehicleId}?tab={tab}",
            arguments = listOf(
                navArgument("vehicleId") { type = NavType.LongType },
                navArgument("tab") { type = NavType.IntType; defaultValue = 0 }
            )
        ) { backStackEntry ->
            val vehicleId = backStackEntry.arguments?.getLong("vehicleId") ?: 0L
            val initialTab = backStackEntry.arguments?.getInt("tab") ?: 0
            VehicleDetailScreen(
                vehicleId = vehicleId,
                initialTab = initialTab,
                viewModel = viewModel,
                darkTheme = darkTheme,
                onBack = { navController.popBackStack() }
            )
        }
        composable("backup") {
            BackupScreen(
                viewModel = viewModel,
                darkTheme = darkTheme,
                onBack = { navController.popBackStack() }
            )
        }
    }
}

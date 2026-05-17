package com.weathersnap.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.weathersnap.ui.camera.CameraScreen
import com.weathersnap.ui.createreport.CreateReportScreen
import com.weathersnap.ui.savedreports.SavedReportsScreen
import com.weathersnap.ui.weather.WeatherScreen

private const val ANIM_DURATION = 400

@Composable
fun WeatherSnapNavGraph() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Screen.Weather.route,
        enterTransition = {
            slideIntoContainer(
                AnimatedContentTransitionScope.SlideDirection.Left,
                tween(ANIM_DURATION)
            ) + fadeIn(tween(ANIM_DURATION))
        },
        exitTransition = {
            slideOutOfContainer(
                AnimatedContentTransitionScope.SlideDirection.Left,
                tween(ANIM_DURATION)
            ) + fadeOut(tween(ANIM_DURATION))
        },
        popEnterTransition = {
            slideIntoContainer(
                AnimatedContentTransitionScope.SlideDirection.Right,
                tween(ANIM_DURATION)
            ) + fadeIn(tween(ANIM_DURATION))
        },
        popExitTransition = {
            slideOutOfContainer(
                AnimatedContentTransitionScope.SlideDirection.Right,
                tween(ANIM_DURATION)
            ) + fadeOut(tween(ANIM_DURATION))
        }
    ) {
        composable(Screen.Weather.route) {
            WeatherScreen(
                onCreateReport = { weatherJson ->
                    navController.navigate(Screen.CreateReport.createRoute(weatherJson))
                },
                onViewReports = {
                    navController.navigate(Screen.SavedReports.route)
                }
            )
        }

        composable(
            route = Screen.CreateReport.route,
            arguments = listOf(
                navArgument("weatherJson") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val imagePath = backStackEntry.savedStateHandle.get<String>("capturedImagePath")

            CreateReportScreen(
                capturedImagePath = imagePath,
                onNavigateBack = { navController.popBackStack() },
                onOpenCamera = { navController.navigate(Screen.Camera.route) },
                onReportSaved = {
                    navController.navigate(Screen.SavedReports.route) {
                        popUpTo(Screen.Weather.route) { inclusive = false }
                    }
                }
            )
        }

        composable(Screen.Camera.route) {
            CameraScreen(
                onImageCaptured = { path ->
                    navController.previousBackStackEntry
                        ?.savedStateHandle
                        ?.set("capturedImagePath", path)
                    navController.popBackStack()
                },
                onClose = { navController.popBackStack() }
            )
        }

        composable(Screen.SavedReports.route) {
            SavedReportsScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}

package com.example.myapplication.ui.weather

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.myapplication.data.WeatherCache
import com.example.myapplication.model.StateInfo
import com.example.myapplication.model.indianStates

/**
 * The app's two screens. Voice navigation uses the same encoded route as a card tap.
 */
@Composable
fun WeatherNavHost(
    navController: NavHostController,
    weatherViewModel: WeatherViewModel,
    onMicClick: () -> Unit,
    lastSavedForecast: Pair<StateInfo, WeatherCache.CachedWeather>? = null
) {
    NavHost(navController = navController, startDestination = "home") {
        composable("home") {
            HomeScreen(
                onStateSelected = { stateName ->
                    navController.navigate("detail/${Uri.encode(stateName)}")
                },
                onMicClick = onMicClick,
                lastSavedForecast = lastSavedForecast
            )
        }
        composable(
            "detail/{stateName}",
            arguments = listOf(navArgument("stateName") { type = NavType.StringType })
        ) { backStackEntry ->
            val stateName = backStackEntry.arguments
                ?.getString("stateName")
                ?.let(Uri::decode)
            val stateInfo = indianStates.find { it.name == stateName }
            if (stateInfo != null) {
                DetailScreen(
                    stateInfo = stateInfo,
                    viewModel = weatherViewModel,
                    onBack = { navController.popBackStack() },
                    onMicClick = onMicClick
                )
            }
        }
    }
}

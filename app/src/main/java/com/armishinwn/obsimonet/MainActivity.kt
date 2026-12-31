package com.armishinwn.obsimonet

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.armishinwn.obsimonet.presentation.image_palette.ImagePaletteScreen
import com.armishinwn.obsimonet.presentation.image_palette.ImagePaletteViewModel
import com.armishinwn.obsimonet.presentation.main_screen.MainScreen
import com.armishinwn.obsimonet.presentation.main_screen.MainScreenViewModel
import com.armishinwn.obsimonet.ui.theme.ObsiMonetTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as ObsiMonetApplication).container

        setContent {
            ObsiMonetTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val navController = rememberNavController()
                    val popDuration =
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) 200 else 300

                    NavHost(
                        navController = navController,
                        startDestination = "main",
                        enterTransition = {
                            slideInHorizontally(tween(300)) { it } + fadeIn(tween(300))
                        },
                        exitTransition = {
                            slideOutHorizontally(tween(300)) { -it / 4 } + fadeOut(tween(300))
                        },
                        popEnterTransition = {
                            slideInHorizontally(tween(popDuration)) { -it / 4 } + fadeIn(tween(popDuration))
                        },
                        popExitTransition = {
                            slideOutHorizontally(tween(popDuration)) { it } + fadeOut(tween(popDuration))
                        },
                    ) {
                        composable("main") {
                            val vm: MainScreenViewModel = viewModel(
                                factory = MainScreenViewModel.Factory(container),
                            )
                            MainScreen(
                                viewModel = vm,
                                onOpenImagePalette = { navController.navigate("image_palette") },
                                onEditPalette = { id -> navController.navigate("image_palette/$id") },
                            )
                        }
                        composable("image_palette") {
                            val vm: ImagePaletteViewModel = viewModel(
                                factory = ImagePaletteViewModel.Factory(container, paletteId = -1),
                            )
                            ImagePaletteScreen(
                                viewModel = vm,
                                onBack = { navController.popBackStack() },
                            )
                        }
                        composable("image_palette/{paletteId}") { entry ->
                            val paletteId = entry.arguments?.getString("paletteId")?.toIntOrNull() ?: -1
                            val vm: ImagePaletteViewModel = viewModel(
                                factory = ImagePaletteViewModel.Factory(container, paletteId = paletteId),
                            )
                            ImagePaletteScreen(
                                viewModel = vm,
                                onBack = { navController.popBackStack() },
                            )
                        }
                    }
                }
            }
        }
    }
}

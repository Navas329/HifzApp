package com.navaf.hifz

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.navaf.hifz.ui.AppViewModel
import com.navaf.hifz.ui.HifzTheme
import com.navaf.hifz.ui.HomeScreen
import com.navaf.hifz.ui.RevisionScreen
import com.navaf.hifz.ui.SurahScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Keep the screen on while memorizing
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent {
            HifzTheme {
                val vm: AppViewModel = viewModel()
                val nav = rememberNavController()
                NavHost(navController = nav, startDestination = "home") {
                    composable("home") {
                        HomeScreen(
                            vm = vm,
                            openSurah = { nav.navigate("surah/$it") },
                            openRevision = { nav.navigate("revision") },
                        )
                    }
                    composable(
                        "surah/{n}",
                        arguments = listOf(navArgument("n") { type = NavType.IntType }),
                    ) { entry ->
                        val n = entry.arguments?.getInt("n") ?: 1
                        SurahScreen(vm = vm, number = n, onBack = { vm.player.stop(); nav.popBackStack() })
                    }
                    composable("revision") {
                        RevisionScreen(vm = vm, onBack = { vm.player.stop(); nav.popBackStack() })
                    }
                }
            }
        }
    }
}

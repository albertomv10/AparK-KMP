package com.albertomedina.apark.presentation.splash

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SplashScreen(
    onNavigateToHome: () -> Unit,
    onNavigateToWelcome: () -> Unit,
    onNavigateToEntry: () -> Unit,
    viewModel: SplashViewModel = koinViewModel()
) {
    LaunchedEffect(Unit) {
        when (viewModel.destination()) {
            StartDestination.Home -> onNavigateToHome()
            StartDestination.Welcome -> onNavigateToWelcome()
            StartDestination.Entry -> onNavigateToEntry()
        }
    }
}

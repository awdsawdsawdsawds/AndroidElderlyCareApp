package com.example.myapplication.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.myapplication.data.repository.ApiElderCareRepository
import com.example.myapplication.feature.login.LoginScreen
import com.example.myapplication.feature.login.LoginViewModel
import com.example.myapplication.feature.main.AppViewModel
import com.example.myapplication.feature.main.MainScreen
import com.example.myapplication.ui.theme.MyApplicationTheme

@Composable
fun AppRoot() {
    val repository = remember { ApiElderCareRepository() }
    val loginViewModel: LoginViewModel = viewModel(
        factory = LoginViewModel.Factory(repository)
    )
    val appViewModel: AppViewModel = viewModel(
        factory = AppViewModel.Factory(repository)
    )

    MyApplicationTheme(largeFontEnabled = appViewModel.uiState.largeFontEnabled) {
        if (appViewModel.uiState.session == null) {
            LoginScreen(
                viewModel = loginViewModel,
                onLoginSuccess = appViewModel::onLoginSuccess
            )
        } else {
            MainScreen(appViewModel = appViewModel)
        }
    }
}

package com.mhss.app.mybrain

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.mhss.app.mybrain.presentation.app_lock.AppLockManager
import com.mhss.app.mybrain.presentation.app_lock.AuthResult
import com.mhss.app.mybrain.presentation.app_lock.AuthScreen
import com.mhss.app.mybrain.presentation.main.MainViewModel
import com.mhss.app.mybrain.presentation.navigation.AppNavigation
import com.mhss.app.ui.AppFont
import com.mhss.app.ui.Res
import com.mhss.app.ui.auth_failed
import com.mhss.app.ui.auth_no_hardware
import com.mhss.app.ui.navigation.Screen
import com.mhss.app.ui.snackbar.LocalisedSnackbarHost
import com.mhss.app.ui.snackbar.showSnackbar
import com.mhss.app.ui.theme.MyBrainTheme
import com.mhss.app.ui.theme.toFontFamily
import com.mhss.app.ui.toAppFont
import com.mhss.app.ui.toFontSizeScale
import com.mhss.app.ui.toStartUpScreen
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@Composable
fun MyBrainApp(
    modifier: Modifier = Modifier,
    viewModel: MainViewModel,
    isDarkMode: Boolean,
    appLockManager: AppLockManager,
    initialDestination: Screen? = null,
    navigationRequests: Flow<Screen> = emptyFlow(),
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var appUnlocked by remember { mutableStateOf(true) }
    val useMaterialYou by viewModel.useMaterialYou.collectAsStateWithLifecycle(false)
    val lifecycleOwner = LocalLifecycleOwner.current
    val font = viewModel.font.collectAsStateWithLifecycle(AppFont.IBM_PLEX.value)
    val fontSize = viewModel.fontSize.collectAsStateWithLifecycle(1)
    var startUpScreen: Screen? by remember { mutableStateOf(null) }
    LaunchedEffect(viewModel) {
        startUpScreen = viewModel.defaultStartUpScreen.first().toStartUpScreen().screen
    }
    LaunchedEffect(Unit) {
        lifecycleOwner.lifecycleScope.launch {
            lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                if (viewModel.lockApp.first()) {
                    appUnlocked = false
                    appLockManager.showAuthPrompt()
                }
                appLockManager.resultFlow.collectLatest { authResult ->
                    when (authResult) {
                        is AuthResult.Error -> {
                            snackbarHostState.showSnackbar(
                                authResult.message
                            )
                        }

                        AuthResult.Failed -> {
                            snackbarHostState.showSnackbar(Res.string.auth_failed)
                        }

                        AuthResult.NoHardware, AuthResult.HardwareUnavailable -> {
                            snackbarHostState.showSnackbar(Res.string.auth_no_hardware)
                        }

                        AuthResult.Success -> {
                            appUnlocked = true
                        }

                        AuthResult.NoneEnrolled -> {
                            viewModel.disableAppLock()
                            appUnlocked = true
                        }
                    }
                }
            }
        }
    }
    MyBrainTheme(
        darkTheme = isDarkMode,
        useDynamicColors = useMaterialYou,
        fontFamily = font.value.toAppFont().toFontFamily(),
        fontSizeScale = fontSize.value.toFontSizeScale()
    ) {
        Scaffold(
            modifier = modifier.fillMaxSize().semantics { testTagsAsResourceId = true },
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { LocalisedSnackbarHost(snackbarHostState) }
        ) { paddingValues ->
            startUpScreen?.let { screen ->
                AppNavigation(
                    startUpScreen = screen,
                    appLockManager = appLockManager,
                    initialDestination = initialDestination,
                    contentPadding = paddingValues,
                    navigationRequests = navigationRequests,
                )
            }
            if (!appUnlocked) {
                AuthScreen {
                    appLockManager.showAuthPrompt()
                }
            }
        }
    }
}

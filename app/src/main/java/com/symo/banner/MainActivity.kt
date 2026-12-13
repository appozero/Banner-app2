package com.symo.banner

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.symo.banner.ui.screens.BannerStudioScreen
import com.symo.banner.ui.screens.CropSettingsScreen
import com.symo.banner.ui.screens.HomeScreen
import com.symo.banner.ui.theme.MyApplicationTheme
import com.symo.banner.ui.theme.PrimaryIndigo
import com.symo.banner.ui.theme.PureWhite
import com.symo.banner.ui.viewmodel.BannerViewModel
import com.symo.banner.ui.viewmodel.ScreenDestination

class MainActivity : ComponentActivity() {

    private val bannerViewModel: BannerViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT
            )
        )
        setContent {
            MyApplicationTheme {
                // Set Arabic RTL as default layout direction
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    BannerApp(viewModel = bannerViewModel)
                }
            }
        }
    }
}

@Composable
fun BannerApp(viewModel: BannerViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.snackbarMessage) {
        uiState.snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    // Handle back button according to flow
    BackHandler(enabled = uiState.currentScreen != ScreenDestination.Home) {
        when (uiState.currentScreen) {
            ScreenDestination.BannerStudio -> viewModel.navigateTo(ScreenDestination.CropSettings)
            ScreenDestination.CropSettings -> viewModel.resetToHome()
            ScreenDestination.Home -> { /* Default finish */ }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            modifier = Modifier.fillMaxSize()
        ) { innerPadding ->
            AnimatedContent(
                targetState = uiState.currentScreen,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "screen_navigation",
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) { screen ->
                when (screen) {
                    ScreenDestination.Home -> HomeScreen(
                        viewModel = viewModel,
                        uiState = uiState
                    )
                    ScreenDestination.CropSettings -> CropSettingsScreen(
                        viewModel = viewModel,
                        uiState = uiState
                    )
                    ScreenDestination.BannerStudio -> BannerStudioScreen(
                        viewModel = viewModel,
                        uiState = uiState
                    )
                }
            }
        }

        // Top-aligned floating toast/snackbar notification
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) { data ->
            Snackbar(
                shape = RoundedCornerShape(14.dp),
                containerColor = PrimaryIndigo,
                contentColor = PureWhite
            ) {
                Text(
                    text = data.visuals.message,
                    fontWeight = FontWeight.SemiBold,
                    color = PureWhite
                )
            }
        }
    }
}

package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.ThemeMode
import com.example.ui.components.ServerScriptDialog
import com.example.ui.components.SharedClipboardSheet
import com.example.ui.components.TopStatusBar
import com.example.ui.screens.ConnectionScreen
import com.example.ui.screens.ScreenMirrorScreen
import com.example.ui.screens.SettingsDialog
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.TrackpadScreen
import com.example.ui.theme.DeskLinkTheme
import com.example.viewmodel.AppTab
import com.example.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val themeMode by viewModel.themeMode.collectAsState()
            val systemDark = isSystemInDarkTheme()
            val isDarkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            DeskLinkTheme(darkTheme = isDarkTheme) {
                val showSplash by viewModel.showSplashScreen.collectAsState()
                Crossfade(targetState = showSplash, label = "splash_crossfade") { isSplash ->
                    if (isSplash) {
                        SplashScreen(
                            onAnimationFinished = { viewModel.dismissSplash() }
                        )
                    } else {
                        MainScreen(
                            viewModel = viewModel,
                            isDarkTheme = isDarkTheme
                        )
                    }
                }
            }
        }
    }
}

private data class NavDestination(
    val tab: AppTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@Composable
fun MainScreen(
    viewModel: MainViewModel,
    isDarkTheme: Boolean
) {
    val colors = DeskLinkTheme.colors
    val currentTab by viewModel.currentTab.collectAsState()
    val isMirrorFullScreen by viewModel.isMirrorFullScreen.collectAsState()
    val connectionState by viewModel.effectiveConnectionState.collectAsState()
    val latencyMs by viewModel.client.latencyMs.collectAsState()
    val showServerDialog by viewModel.showServerDialog.collectAsState()
    val showSettingsDialog by viewModel.showSettingsDialog.collectAsState()
    val showClipboardSheet by viewModel.showClipboardSheet.collectAsState()
    val isClipboardMirrorOn by viewModel.autoClipboardSyncEnabled.collectAsState()
    val isFloatingKeyboardOpen by viewModel.showFloatingKeyboard.collectAsState()

    // Automatically mirror newly copied phone clipboard text when returning to the app
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPhoneClipboard()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Back gesture: first exit fullscreen mirror, otherwise return to Trackpad
    BackHandler(enabled = isMirrorFullScreen) {
        viewModel.setMirrorFullScreen(false)
    }
    BackHandler(enabled = !isMirrorFullScreen && currentTab != AppTab.TRACKPAD) {
        viewModel.selectTab(AppTab.TRACKPAD)
    }

    val destinations = listOf(
        NavDestination(
            tab = AppTab.TRACKPAD,
            label = "Trackpad",
            selectedIcon = Icons.Rounded.TouchApp,
            unselectedIcon = Icons.Outlined.TouchApp
        ),
        NavDestination(
            tab = AppTab.SCREEN,
            label = "Screen",
            selectedIcon = Icons.Rounded.DesktopWindows,
            unselectedIcon = Icons.Outlined.DesktopWindows
        ),
        NavDestination(
            tab = AppTab.CONNECT,
            label = "Connect",
            selectedIcon = Icons.Rounded.Link,
            unselectedIcon = Icons.Outlined.Link
        )
    )

    Scaffold(
        modifier = if (isMirrorFullScreen) {
            Modifier
                .fillMaxSize()
                .background(Color.Black)
        } else {
            Modifier
                .fillMaxSize()
                .background(colors.background)
                .statusBarsPadding()
                .navigationBarsPadding()
        },
        containerColor = if (isMirrorFullScreen) Color.Black else colors.background,
        topBar = {
            if (!isMirrorFullScreen) {
                TopStatusBar(
                    connectionState = connectionState,
                    latencyMs = latencyMs,
                    isClipboardMirrorOn = isClipboardMirrorOn,
                    isDarkTheme = isDarkTheme,
                    onToggleTheme = { viewModel.toggleLightDark(isDarkTheme) },
                    onOpenClipboard = { viewModel.setShowClipboardSheet(true) },
                    onOpenSettings = { viewModel.setShowSettingsDialog(true) },
                    onConnectClick = { viewModel.selectTab(AppTab.CONNECT) }
                )
            }
        },
        bottomBar = {
            if (!isMirrorFullScreen && !isFloatingKeyboardOpen) {
                HorizontalDivider(color = colors.border.copy(alpha = 0.65f), thickness = 1.dp)
                NavigationBar(
                    containerColor = colors.surface,
                    tonalElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bottom_nav_bar")
                ) {
                    destinations.forEach { dest ->
                        val isSelected = currentTab == dest.tab
                        NavigationBarItem(
                            selected = isSelected,
                            onClick = { viewModel.selectTab(dest.tab) },
                            icon = {
                                Icon(
                                    imageVector = if (isSelected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = dest.label
                                )
                            },
                            label = {
                                Text(
                                    text = dest.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = colors.primary,
                                selectedTextColor = colors.primary,
                                unselectedIconColor = colors.textSecondary,
                                unselectedTextColor = colors.textSecondary,
                                indicatorColor = colors.primaryContainer
                            ),
                            modifier = Modifier.testTag("nav_${dest.tab.name.lowercase()}")
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (isMirrorFullScreen) PaddingValues(0.dp) else innerPadding)
        ) {
            AnimatedContent(
                targetState = currentTab,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "tab_transition"
            ) { target ->
                when (target) {
                    AppTab.TRACKPAD -> TrackpadScreen(viewModel = viewModel)
                    AppTab.SCREEN -> ScreenMirrorScreen(viewModel = viewModel)
                    AppTab.CONNECT -> ConnectionScreen(
                        viewModel = viewModel,
                        onOpenServerDialog = { viewModel.setShowServerDialog(true) },
                        onOpenSettings = { viewModel.setShowSettingsDialog(true) }
                    )
                }
            }
        }
    }

    if (showClipboardSheet) {
        SharedClipboardSheet(
            viewModel = viewModel,
            onDismiss = { viewModel.setShowClipboardSheet(false) }
        )
    }

    if (showServerDialog) {
        ServerScriptDialog(
            onDismiss = { viewModel.setShowServerDialog(false) }
        )
    }

    if (showSettingsDialog) {
        SettingsDialog(
            viewModel = viewModel,
            onDismiss = { viewModel.setShowSettingsDialog(false) },
            onOpenServerScript = {
                viewModel.setShowSettingsDialog(false)
                viewModel.setShowServerDialog(true)
            }
        )
    }
}

package com.freefall.android.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.RemoveRedEye
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.freefall.android.data.model.AiRuntimeState
import com.freefall.android.ui.screens.AiChatScreen
import com.freefall.android.ui.screens.AiModelSettingsScreen
import com.freefall.android.ui.screens.AutomationCenterScreen
import com.freefall.android.ui.screens.DashboardScreen
import com.freefall.android.ui.screens.PermissionCenterScreen
import com.freefall.android.ui.screens.PrivacyCenterScreen
import com.freefall.android.ui.screens.ScreenUnderstandingScreen
import com.freefall.android.ui.screens.SystemSettingsScreen
import com.freefall.android.ui.screens.TaskHistoryScreen
import com.freefall.android.ui.screens.VoiceAssistantScreen
import com.freefall.android.ui.theme.JarvisAmber
import com.freefall.android.ui.theme.JarvisCrimson
import com.freefall.android.ui.theme.JarvisEmerald
import kotlinx.coroutines.launch

enum class AppScreen(val route: String, val title: String, val icon: ImageVector) {
    DASHBOARD("dashboard", "AI Dashboard", Icons.Default.Dashboard),
    VOICE("voice", "Voice Assistant", Icons.Default.Mic),
    CHAT("chat", "AI Chat", Icons.AutoMirrored.Filled.Chat),
    SCREEN("screen", "Screen Understanding", Icons.Default.RemoveRedEye),
    AUTOMATION("automation", "Automation Center", Icons.Default.AutoAwesome),
    HISTORY("history", "Task History", Icons.Default.History),
    MODELS("models", "AI Model Settings", Icons.Default.Memory),
    PERMISSIONS("permissions", "Permission Center", Icons.Default.Security),
    PRIVACY("privacy", "Privacy Center", Icons.Default.PrivacyTip),
    SETTINGS("settings", "System Settings", Icons.Default.Settings)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FreefallRootApp(
    viewModel: MainViewModel,
    initialRoute: String,
    onRequestRuntimePermissions: () -> Unit,
    onRequestScreenshotConsent: () -> Unit
) {
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: initialRoute
    val currentScreen = AppScreen.entries.firstOrNull { it.route == currentRoute } ?: AppScreen.DASHBOARD

    val runtimeState by viewModel.runtimeState.collectAsState()
    val pendingConfirmation by viewModel.pendingConfirmation.collectAsState()
    val banner by viewModel.statusBanner.collectAsState()

    LaunchedEffect(banner) {
        if (!banner.isNullOrBlank()) {
            snackbarHostState.showSnackbar(banner!!)
            viewModel.clearBanner()
        }
    }

    val bottomTabs = listOf(
        AppScreen.DASHBOARD,
        AppScreen.VOICE,
        AppScreen.CHAT,
        AppScreen.AUTOMATION,
        AppScreen.SCREEN
    )

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "FREEFALL ANDROID AI",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Personal Assistant 2027 • Jarvis",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                AppScreen.entries.forEach { screen ->
                    NavigationDrawerItem(
                        label = { Text(screen.title) },
                        selected = currentRoute == screen.route,
                        icon = { Icon(screen.icon, contentDescription = screen.title) },
                        onClick = {
                            scope.launch { drawerState.close() }
                            navController.navigate(screen.route) {
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
                    )
                }
            }
        }
    ) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                Column {
                    TopAppBar(
                        title = {
                            Column {
                                Text(
                                    text = currentScreen.title,
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    val dotColor = when (runtimeState) {
                                        AiRuntimeState.CONTROLLING_SCREEN, AiRuntimeState.OBSERVING_SCREEN -> JarvisAmber
                                        AiRuntimeState.STOPPED -> JarvisCrimson
                                        else -> JarvisEmerald
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(dotColor)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = runtimeState.labelMs,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        },
                        navigationIcon = {
                            IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                Icon(Icons.Default.Menu, contentDescription = "Menu")
                            }
                        },
                        actions = {
                            Surface(
                                onClick = { viewModel.triggerEmergencyStop() },
                                color = JarvisCrimson,
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier.padding(end = 10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        Icons.Default.StopCircle,
                                        contentDescription = "Emergency Stop",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "STOP",
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    )
                }
            },
            bottomBar = {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    bottomTabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = {
                                navController.navigate(tab.route) {
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = tab.title) },
                            label = {
                                Text(
                                    text = tab.title.substringBefore(" "),
                                    maxLines = 1
                                )
                            }
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                NavHost(
                    navController = navController,
                    startDestination = initialRoute
                ) {
                    composable(AppScreen.DASHBOARD.route) {
                        DashboardScreen(
                            viewModel = viewModel,
                            onNavigate = { route -> navController.navigate(route) { launchSingleTop = true } }
                        )
                    }
                    composable(AppScreen.VOICE.route) {
                        VoiceAssistantScreen(viewModel = viewModel)
                    }
                    composable(AppScreen.CHAT.route) {
                        AiChatScreen(viewModel = viewModel)
                    }
                    composable(AppScreen.SCREEN.route) {
                        ScreenUnderstandingScreen(
                            viewModel = viewModel,
                            onRequestScreenshotConsent = onRequestScreenshotConsent
                        )
                    }
                    composable(AppScreen.AUTOMATION.route) {
                        AutomationCenterScreen(viewModel = viewModel)
                    }
                    composable(AppScreen.HISTORY.route) {
                        TaskHistoryScreen(viewModel = viewModel)
                    }
                    composable(AppScreen.MODELS.route) {
                        AiModelSettingsScreen(viewModel = viewModel)
                    }
                    composable(AppScreen.PERMISSIONS.route) {
                        PermissionCenterScreen(
                            viewModel = viewModel,
                            onRequestRuntimePermissions = onRequestRuntimePermissions
                        )
                    }
                    composable(AppScreen.PRIVACY.route) {
                        PrivacyCenterScreen(viewModel = viewModel)
                    }
                    composable(AppScreen.SETTINGS.route) {
                        SystemSettingsScreen(viewModel = viewModel)
                    }
                }
            }
        }
    }

    // Mandatory confirmation dialog before sensitive actions (messages, payments, deletions, settings)
    pendingConfirmation?.let { pending ->
        AlertDialog(
            onDismissRequest = { viewModel.respondConfirmation(false) },
            title = { Text("Pengesahan Keselamatan Diperlukan") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(pending.reason, fontWeight = FontWeight.SemiBold)
                    Text("Arahan: ${pending.command}")
                    Text("Langkah ${pending.step.stepIndex}: ${pending.step.description}")
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.respondConfirmation(true) },
                    colors = ButtonDefaults.buttonColors(containerColor = JarvisAmber)
                ) {
                    Text("Benarkan Tindakan")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { viewModel.respondConfirmation(false) }) {
                    Text("Batalkan")
                }
            }
        )
    }
}

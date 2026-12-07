package com.example

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.service.IntercomMediaService
import com.example.ui.RsDostViewModel
import com.example.ui.screens.CockpitScreen
import com.example.ui.screens.IntercomSettingsScreen
import com.example.ui.screens.LogAndRoutesScreen
import com.example.ui.theme.RsDostTheme

private const val ROUTE_COCKPIT = "cockpit"
private const val ROUTE_LOG = "log_and_routes"
private const val ROUTE_SETTINGS = "intercom_settings"

private data class NavTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {

    private val viewModel: RsDostViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleTriggerIntent(intent)

        setContent {
            RsDostTheme {
                RsDostAppShell(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleTriggerIntent(intent)
    }

    private fun handleTriggerIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(IntercomMediaService.EXTRA_TRIGGER_VOICE, false) == true) {
            intent.removeExtra(IntercomMediaService.EXTRA_TRIGGER_VOICE)
            viewModel.startVoiceListening()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RsDostAppShell(viewModel: RsDostViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshPermissionsAndDevices()
        viewModel.refreshWeather()
    }

    val requestAllNeededPermissions = {
        val perms = buildList {
            add(Manifest.permission.RECORD_AUDIO)
            add(Manifest.permission.READ_PHONE_STATE)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(Manifest.permission.BLUETOOTH_CONNECT)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.toTypedArray()
        permissionLauncher.launch(perms)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissionsAndDevices()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val tabs = listOf(
        NavTab(
            route = ROUTE_COCKPIT,
            labelRes = R.string.nav_cockpit,
            selectedIcon = Icons.Filled.Speed,
            unselectedIcon = Icons.Outlined.Speed,
            testTag = "nav_tab_cockpit"
        ),
        NavTab(
            route = ROUTE_LOG,
            labelRes = R.string.nav_log,
            selectedIcon = Icons.Filled.Forum,
            unselectedIcon = Icons.Outlined.Forum,
            testTag = "nav_tab_log"
        ),
        NavTab(
            route = ROUTE_SETTINGS,
            labelRes = R.string.nav_settings,
            selectedIcon = Icons.Filled.Bluetooth,
            unselectedIcon = Icons.Outlined.Bluetooth,
            testTag = "nav_tab_settings"
        )
    )

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val navigateToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge
                        )
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground
                    )
                )
            },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        tabs.forEach { tab ->
                            val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                            val label = stringResource(tab.labelRes)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        tabs.forEach { tab ->
                            val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                            val label = stringResource(tab.labelRes)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_COCKPIT,
                    modifier = Modifier.fillMaxSize()
                ) {
                    composable(ROUTE_COCKPIT) {
                        CockpitScreen(
                            uiState = uiState,
                            onToggleVoice = {
                                if (uiState.isListening) {
                                    viewModel.stopVoiceListening()
                                } else if (!uiState.permissions.recordAudioGranted) {
                                    requestAllNeededPermissions()
                                } else {
                                    viewModel.startVoiceListening()
                                }
                            },
                            onSubmitCommand = { cmd -> viewModel.handleUserCommand(cmd) },
                            onToggleDrivingMode = { viewModel.toggleDrivingService() },
                            onRefreshWeather = { viewModel.refreshWeather() },
                            onRequestWeatherPermissions = requestAllNeededPermissions
                        )
                    }

                    composable(ROUTE_LOG) {
                        LogAndRoutesScreen(
                            uiState = uiState,
                            onSpeakBusyMessage = { viewModel.speakText(uiState.busyCallMessage) },
                            onLaunchNavigation = { dest -> viewModel.launchNavigation(dest) },
                            onClearLog = { viewModel.clearLog() }
                        )
                    }

                    composable(ROUTE_SETTINGS) {
                        IntercomSettingsScreen(
                            uiState = uiState,
                            onTargetIntercomChange = viewModel::updateTargetIntercomName,
                            onAutoLaunchChange = viewModel::updateAutoLaunchEnabled,
                            onAutoSpeakGreetingChange = viewModel::updateAutoSpeakGreeting,
                            onCallAlertChange = viewModel::updateCallAlertEnabled,
                            onRiderNameChange = viewModel::updateRiderName,
                            onBusyCallMessageChange = viewModel::updateBusyCallMessage,
                            onWeatherCityChange = viewModel::updateWeatherCity,
                            onRefreshWeather = viewModel::refreshWeather,
                            onRefreshDevicesAndPermissions = viewModel::refreshPermissionsAndDevices,
                            onRequestRuntimePermissions = requestAllNeededPermissions,
                            onOpenNotificationListenerSettings = {
                                context.startActivity(
                                    Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

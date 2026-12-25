package com.example

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.prefs.AngleUnit
import com.example.security.BiometricHelper
import com.example.ui.MainViewModel
import com.example.ui.components.GlassCard
import com.example.ui.components.LiquidGlassBackground
import com.example.ui.screens.*
import com.example.ui.theme.LocalGlassStyle
import com.example.ui.theme.MrCalculatorTheme

object Routes {
    const val CALC = "calc"
    const val SCI = "sci"
    const val CONVERT = "convert"
    const val TOOLS = "tools"
    const val MORE = "more"
    const val VAULT = "vault"
    const val FILES = "files"
    const val HISTORY = "history"
    const val SETTINGS = "settings"
    const val ABOUT = "about"
    const val LICENSES = "licenses"
    const val PRIVACY = "privacy"
    const val PERMISSIONS = "permissions"
    const val SYSINFO = "sysinfo"
    const val ADMIN = "admin"
}

private data class NavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val primaryTabs = listOf(
    NavTab(Routes.CALC, "Calc", Icons.Rounded.Calculate, Icons.Outlined.Calculate),
    NavTab(Routes.SCI, "Sci", Icons.Rounded.Functions, Icons.Outlined.Functions),
    NavTab(Routes.CONVERT, "Convert", Icons.Rounded.SwapHoriz, Icons.Outlined.SwapHoriz),
    NavTab(Routes.TOOLS, "Tools", Icons.Rounded.GridView, Icons.Outlined.GridView),
    NavTab(Routes.MORE, "More", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard)
)

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val prefs by viewModel.preferences.collectAsStateWithLifecycle()
            val appUnlocked by viewModel.appUnlocked.collectAsStateWithLifecycle()

            // Observe app lifecycle to automatically lock the vault on backgrounding
            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_STOP -> viewModel.onAppBackgrounded()
                        Lifecycle.Event.ON_START -> viewModel.onAppResumed()
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            MrCalculatorTheme(
                themeMode = prefs.themeMode,
                liquidGlassEnabled = prefs.liquidGlassEnabled
            ) {
                LiquidGlassBackground {
                    if (!appUnlocked) {
                        AppLockOverlay(
                            viewModel = viewModel,
                            biometricEnabled = prefs.biometricEnabled
                        )
                    } else {
                        MrCalculatorApp(viewModel)
                    }
                }
            }
        }
    }
}

@Composable
private fun AppLockOverlay(viewModel: MainViewModel, biometricEnabled: Boolean) {
    val context = LocalContext.current
    val session by viewModel.vaultSession.collectAsStateWithLifecycle()
    var pwd by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp)) {
            Icon(Icons.Rounded.Lock, null, Modifier.size(44.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(10.dp))
            Text("MR Calculator Locked", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text("Enter your vault password or PIN to continue.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(14.dp))
            OutlinedTextField(
                value = pwd,
                onValueChange = { pwd = it },
                label = { Text("Password / PIN") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
            session.errorMessage?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = { viewModel.unlockVault(pwd, isForAppLock = true) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) { Text("Unlock") }
            if (biometricEnabled && BiometricHelper.isBiometricAvailable(context)) {
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        (context as? Activity)?.let { act ->
                            BiometricHelper.authenticate(act, "Unlock MR Calculator", "Verify your identity", {
                                viewModel.unlockWithBiometricSuccess()
                            }, {})
                        }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Fingerprint, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Use Biometric")
                }
            }
        }
    }
}

@Composable
private fun MrCalculatorApp(viewModel: MainViewModel) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.CALC
    val showBottomBar = currentRoute in primaryTabs.map { it.route }

    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val calcState by viewModel.calcState.collectAsStateWithLifecycle()
    val sciState by viewModel.sciState.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val vaultFiles by viewModel.vaultFiles.collectAsStateWithLifecycle()
    val vaultSession by viewModel.vaultSession.collectAsStateWithLifecycle()
    val cachedRates by viewModel.cachedRates.collectAsStateWithLifecycle()
    val rateStatus by viewModel.rateStatus.collectAsStateWithLifecycle()
    val adminSession by viewModel.adminSession.collectAsStateWithLifecycle()
    val adminLogs by viewModel.adminLogs.collectAsStateWithLifecycle()
    val syncState by viewModel.remoteSyncState.collectAsStateWithLifecycle()
    val openSourceLibraries by viewModel.openSourceLibraries.collectAsStateWithLifecycle()

    val visibleTabs = remember(prefs.features) {
        primaryTabs.filter { tab ->
            when (tab.route) {
                Routes.SCI -> prefs.features.scientificEnabled
                Routes.CONVERT -> prefs.features.converterEnabled
                Routes.TOOLS -> prefs.features.toolsEnabled
                else -> true
            }
        }
    }

    fun navigateTopTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 680.dp
        val glass = LocalGlassStyle.current

        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (showBottomBar && !useRail) {
                    Surface(
                        color = glass.navBarFill,
                        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                        tonalElevation = 0.dp
                    ) {
                        NavigationBar(
                            containerColor = Color.Transparent,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            visibleTabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTopTab(tab.route) },
                                    icon = {
                                        Icon(
                                            if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label, maxLines = 1) },
                                    modifier = Modifier.testTag("nav_${tab.route}")
                                )
                            }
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
                if (useRail && showBottomBar) {
                    NavigationRail(containerColor = glass.navBarFill) {
                        Spacer(Modifier.height(12.dp))
                        visibleTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopTab(tab.route) },
                                icon = {
                                    Icon(
                                        if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = Routes.CALC,
                        modifier = Modifier.fillMaxSize().widthIn(max = 720.dp)
                    ) {
                        composable(Routes.CALC) {
                            CalculatorScreen(
                                state = calcState,
                                prefs = prefs,
                                onKeyInput = { viewModel.onKeyInput(it, false) },
                                onExpressionEdited = { viewModel.onExpressionEdited(it, false) },
                                onSmartParen = { viewModel.onSmartParenthesis(false) },
                                onToggleSign = { viewModel.onToggleSign(false) },
                                onClearAll = { viewModel.onClearAll(false) },
                                onBackspace = { viewModel.onBackspace(false) },
                                onEvaluate = { viewModel.onEvaluate(false) },
                                onMemoryClear = { viewModel.memoryClear() },
                                onMemoryRecall = { viewModel.memoryRecall(false) },
                                onMemoryAdd = { viewModel.memoryAdd(false) },
                                onMemorySubtract = { viewModel.memorySubtract(false) },
                                onOpenScientific = { navigateTopTab(Routes.SCI) },
                                onOpenConverter = { navigateTopTab(Routes.CONVERT) },
                                onOpenTools = { navigateTopTab(Routes.TOOLS) },
                                onOpenVault = { navController.navigate(Routes.VAULT) },
                                onOpenHistory = { navController.navigate(Routes.HISTORY) },
                                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                                onDismissAnnouncement = { viewModel.dismissAnnouncement(it) }
                            )
                        }
                        composable(Routes.SCI) {
                            ScientificScreen(
                                state = sciState,
                                prefs = prefs,
                                onToggleAngleUnit = {
                                    viewModel.setAngleUnit(if (prefs.angleUnit == AngleUnit.DEG) AngleUnit.RAD else AngleUnit.DEG)
                                },
                                onKeyInput = { viewModel.onKeyInput(it, true) },
                                onSmartParen = { viewModel.onSmartParenthesis(true) },
                                onClearAll = { viewModel.onClearAll(true) },
                                onBackspace = { viewModel.onBackspace(true) },
                                onEvaluate = { viewModel.onEvaluate(true) }
                            )
                        }
                        composable(Routes.CONVERT) {
                            ConverterScreen(
                                prefs = prefs,
                                cachedRates = cachedRates,
                                rateStatus = rateStatus,
                                commonCurrencies = viewModel.container.currencyRepository.commonCurrencies,
                                onRefreshCurrency = { viewModel.refreshCurrencyRates() }
                            )
                        }
                        composable(Routes.TOOLS) {
                            SpecialToolsScreen()
                        }
                        composable(Routes.MORE) {
                            MoreHubScreen(
                                prefs = prefs,
                                syncState = syncState,
                                onRefreshSync = { viewModel.syncRemoteConfigNow() },
                                historyCount = history.size,
                                vaultCount = vaultFiles.size,
                                onOpenVault = { navController.navigate(Routes.VAULT) },
                                onOpenFileManager = { navController.navigate(Routes.FILES) },
                                onOpenHistory = { navController.navigate(Routes.HISTORY) },
                                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                                onOpenAbout = { navController.navigate(Routes.ABOUT) },
                                onOpenLicenses = { navController.navigate(Routes.LICENSES) },
                                onOpenPrivacy = { navController.navigate(Routes.PRIVACY) },
                                onOpenPermissions = { navController.navigate(Routes.PERMISSIONS) },
                                onOpenSystemInfo = { navController.navigate(Routes.SYSINFO) },
                                onOpenAdmin = { navController.navigate(Routes.ADMIN) },
                                onToggleLiquidGlass = { viewModel.setLiquidGlass(it) }
                            )
                        }
                        composable(Routes.VAULT) {
                            FileVaultScreen(
                                viewModel = viewModel,
                                prefs = prefs,
                                session = vaultSession,
                                files = vaultFiles,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(Routes.FILES) {
                            FileManagerScreen(onBack = { navController.popBackStack() })
                        }
                        composable(Routes.HISTORY) {
                            HistoryScreen(
                                history = history,
                                onReuse = { entry ->
                                    viewModel.reuseHistoryEntry(entry)
                                    navigateTopTab(Routes.CALC)
                                },
                                onToggleFavorite = { viewModel.toggleFavorite(it) },
                                onDelete = { viewModel.deleteHistoryItem(it) },
                                onClearAll = { viewModel.clearHistory() },
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(Routes.SETTINGS) {
                            SettingsScreen(
                                viewModel = viewModel,
                                prefs = prefs,
                                syncState = syncState,
                                onRefreshSync = { viewModel.syncRemoteConfigNow() },
                                onOpenHistory = { navController.navigate(Routes.HISTORY) },
                                onOpenVault = { navController.navigate(Routes.VAULT) },
                                onOpenAbout = { navController.navigate(Routes.ABOUT) },
                                onOpenLicenses = { navController.navigate(Routes.LICENSES) },
                                onOpenPrivacy = { navController.navigate(Routes.PRIVACY) },
                                onOpenPermissions = { navController.navigate(Routes.PERMISSIONS) },
                                onOpenSystemInfo = { navController.navigate(Routes.SYSINFO) },
                                onOpenAdmin = { navController.navigate(Routes.ADMIN) },
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(Routes.ABOUT) {
                            AboutAppScreen(
                                prefs = prefs,
                                syncState = syncState,
                                onRefreshSync = { viewModel.syncRemoteConfigNow() },
                                onOpenLicenses = { navController.navigate(Routes.LICENSES) },
                                onOpenPrivacy = { navController.navigate(Routes.PRIVACY) },
                                onOpenPermissions = { navController.navigate(Routes.PERMISSIONS) },
                                onOpenSystemInfo = { navController.navigate(Routes.SYSINFO) },
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(Routes.LICENSES) {
                            OpenSourceLicensesScreen(
                                libraries = openSourceLibraries,
                                syncState = syncState,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(Routes.PRIVACY) {
                            PrivacyPolicyScreen(
                                prefs = prefs,
                                syncState = syncState,
                                onAcceptPolicy = { viewModel.acceptPrivacyPolicy() },
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(Routes.PERMISSIONS) {
                            AppPermissionsScreen(onBack = { navController.popBackStack() })
                        }
                        composable(Routes.SYSINFO) {
                            SystemInfoScreen(onBack = { navController.popBackStack() })
                        }
                        composable(Routes.ADMIN) {
                            AdminPanelScreen(
                                viewModel = viewModel,
                                prefs = prefs,
                                syncState = syncState,
                                session = adminSession,
                                logs = adminLogs,
                                historyCount = history.size,
                                vaultCount = vaultFiles.size,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}

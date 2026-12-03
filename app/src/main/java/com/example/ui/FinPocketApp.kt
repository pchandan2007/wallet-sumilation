package com.example.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.repository.ThemeMode
import com.example.ui.components.AddMoneyBottomSheet
import com.example.ui.components.AnimatedResultDialog
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.FinTeachScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InsightsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SendMoneyScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.FinPocketTheme
import com.example.viewmodel.FinTeachViewModel
import com.example.viewmodel.WalletViewModel
import kotlinx.serialization.Serializable

sealed interface AppRoute {
    @Serializable data object Home : AppRoute
    @Serializable data object History : AppRoute
    @Serializable data object Learn : AppRoute
    @Serializable data object Profile : AppRoute
    @Serializable data object SendMoney : AppRoute
    @Serializable data object Insights : AppRoute
}

private data class BottomNavTab(
    val route: AppRoute,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@Composable
fun FinPocketApp(
    walletViewModel: WalletViewModel,
    finTeachViewModel: FinTeachViewModel
) {
    val walletState by walletViewModel.uiState.collectAsStateWithLifecycle()
    val finTeachState by finTeachViewModel.uiState.collectAsStateWithLifecycle()

    val isDarkTheme = when (walletState.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    FinPocketTheme(darkTheme = isDarkTheme) {
        when {
            walletState.isBootstrapping -> SplashScreen()
            walletState.activeUser == null -> {
                var biometricError by remember { mutableStateOf<String?>(null) }
                AuthScreen(
                    state = walletState.copy(
                        authErrorMessage = biometricError ?: walletState.authErrorMessage
                    ),
                    onLogin = { phone, pin ->
                        biometricError = null
                        walletViewModel.loginWithPin(phone, pin)
                    },
                    onRegister = { name, phone, pin, confirmPin ->
                        biometricError = null
                        walletViewModel.register(name, phone, pin, confirmPin)
                    },
                    onBiometricSuccess = {
                        biometricError = null
                        walletViewModel.loginWithBiometricSuccess()
                    },
                    onBiometricError = { err -> biometricError = err },
                    onSwitchRememberedAccount = {
                        biometricError = null
                        walletViewModel.switchAccountClearRemembered()
                    },
                    onClearError = {
                        biometricError = null
                        walletViewModel.clearAuthError()
                    }
                )
            }
            else -> {
                AuthenticatedWalletShell(
                    walletViewModel = walletViewModel,
                    finTeachViewModel = finTeachViewModel,
                    walletState = walletState,
                    finTeachState = finTeachState
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedWalletShell(
    walletViewModel: WalletViewModel,
    finTeachViewModel: FinTeachViewModel,
    walletState: com.example.viewmodel.WalletUiState,
    finTeachState: com.example.viewmodel.FinTeachUiState
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    var showAddMoneySheet by remember { mutableStateOf(false) }

    val tabs = remember {
        listOf(
            BottomNavTab(
                route = AppRoute.Home,
                labelRes = R.string.nav_home,
                selectedIcon = Icons.Filled.Home,
                unselectedIcon = Icons.Outlined.Home,
                testTag = "nav_home"
            ),
            BottomNavTab(
                route = AppRoute.History,
                labelRes = R.string.nav_history,
                selectedIcon = Icons.Filled.History,
                unselectedIcon = Icons.Outlined.History,
                testTag = "nav_history"
            ),
            BottomNavTab(
                route = AppRoute.Learn,
                labelRes = R.string.nav_learn,
                selectedIcon = Icons.Filled.School,
                unselectedIcon = Icons.Outlined.School,
                testTag = "nav_learn"
            ),
            BottomNavTab(
                route = AppRoute.Profile,
                labelRes = R.string.nav_profile,
                selectedIcon = Icons.Filled.Person,
                unselectedIcon = Icons.Outlined.Person,
                testTag = "nav_profile"
            )
        )
    }

    val isTopLevelRoute = currentDestination?.let { dest ->
        tabs.any { dest.hasRoute(it.route::class) }
    } ?: true

    fun navigateTopLevel(route: AppRoute) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            bottomBar = {
                if (isTopLevelRoute && !useRail) {
                    NavigationBar {
                        tabs.forEach { tab ->
                            val selected = currentDestination?.hasRoute(tab.route::class) == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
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
                if (isTopLevelRoute && useRail) {
                    NavigationRail {
                        tabs.forEach { tab ->
                            val selected = currentDestination?.hasRoute(tab.route::class) == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = AppRoute.Home
                    ) {
                        composable<AppRoute.Home> {
                            HomeScreen(
                                state = walletState,
                                onToggleHideBalance = walletViewModel::toggleHideBalance,
                                onOpenAddMoney = { showAddMoneySheet = true },
                                onNavigateSendMoney = { navController.navigate(AppRoute.SendMoney) },
                                onNavigateInsights = { navController.navigate(AppRoute.Insights) },
                                onNavigateLearn = { navigateTopLevel(AppRoute.Learn) },
                                onNavigateHistory = { navigateTopLevel(AppRoute.History) }
                            )
                        }
                        composable<AppRoute.History> {
                            HistoryScreen(
                                state = walletState,
                                onFilterChange = walletViewModel::setHistoryFilter,
                                onQueryChange = walletViewModel::setHistoryQuery
                            )
                        }
                        composable<AppRoute.Learn> {
                            FinTeachScreen(
                                state = finTeachState,
                                onToggleExpand = finTeachViewModel::toggleLessonExpanded,
                                onToggleComplete = finTeachViewModel::toggleLessonCompleted,
                                onStartQuiz = finTeachViewModel::startQuiz,
                                onExitQuiz = finTeachViewModel::exitQuiz,
                                onSelectAnswer = finTeachViewModel::selectAnswer,
                                onNextQuestion = finTeachViewModel::nextQuestion
                            )
                        }
                        composable<AppRoute.Profile> {
                            ProfileScreen(
                                state = walletState,
                                onToggleBiometric = walletViewModel::setBiometricEnabled,
                                onSelectTheme = walletViewModel::setThemeMode,
                                onLockWallet = walletViewModel::logout,
                                onSwitchAccount = walletViewModel::switchAccountClearRemembered
                            )
                        }
                        composable<AppRoute.SendMoney> {
                            SendMoneyScreen(
                                state = walletState,
                                onBack = { navController.popBackStack() },
                                onSendMoney = { toPhone, amountText, note, pin, onDone ->
                                    walletViewModel.sendMoneyWithPin(
                                        toPhone = toPhone,
                                        amountText = amountText,
                                        note = note,
                                        pin = pin,
                                        onTransferCompleted = onDone
                                    )
                                }
                            )
                        }
                        composable<AppRoute.Insights> {
                            InsightsScreen(
                                state = walletState,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddMoneySheet) {
        AddMoneyBottomSheet(
            isBusy = walletState.isOperationBusy,
            onDismiss = { showAddMoneySheet = false },
            onConfirmAdd = { amountText, note ->
                showAddMoneySheet = false
                walletViewModel.addMoney(amountText, note)
            }
        )
    }

    AnimatedResultDialog(
        state = walletState.dialogState,
        onDismiss = walletViewModel::dismissDialog
    )
}

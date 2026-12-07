package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.components.AddTransactionBottomSheet
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.theme.CardSurfaceWhite
import com.example.ui.theme.LaPlataTheme
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyLightContainer
import com.example.ui.theme.TextSecondaryGray
import com.example.ui.viewmodel.TransactionViewModel
import kotlinx.coroutines.launch

object LaPlataRoutes {
    const val ROUTE_DASHBOARD = "dashboard"
    const val ROUTE_HISTORY = "history"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appContainer = (application as LaPlataApplication).container

        setContent {
            LaPlataTheme {
                val viewModel: TransactionViewModel = viewModel(
                    factory = TransactionViewModel.Factory(appContainer.transactionRepository)
                )
                LaPlataApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun LaPlataApp(viewModel: TransactionViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: LaPlataRoutes.ROUTE_DASHBOARD

    var showAddSheet by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    // Mostrar aviso amigable en español cuando falle la actualización de la tasa
    LaunchedEffect(uiState.rateErrorMessage) {
        val message = uiState.rateErrorMessage
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Short
            )
            viewModel.dismissRateError()
        }
    }

    val navigateToRoute: (String) -> Unit = { route ->
        if (currentRoute != route) {
            navController.navigate(route) {
                popUpTo(LaPlataRoutes.ROUTE_DASHBOARD) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            floatingActionButton = {
                if (!useRail) {
                    FloatingActionButton(
                        onClick = { showAddSheet = true },
                        containerColor = NavyDeep,
                        contentColor = Color.White,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.testTag("add_transaction_fab")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.cd_add_transaction)
                        )
                    }
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = CardSurfaceWhite,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        NavigationBarItem(
                            selected = currentRoute == LaPlataRoutes.ROUTE_DASHBOARD,
                            onClick = { navigateToRoute(LaPlataRoutes.ROUTE_DASHBOARD) },
                            icon = {
                                Icon(
                                    imageVector = if (currentRoute == LaPlataRoutes.ROUTE_DASHBOARD) {
                                        Icons.Rounded.Dashboard
                                    } else {
                                        Icons.Outlined.Dashboard
                                    },
                                    contentDescription = "Resumen"
                                )
                            },
                            label = { Text("Resumen") },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = NavyDeep,
                                selectedTextColor = NavyDeep,
                                indicatorColor = NavyLightContainer,
                                unselectedIconColor = TextSecondaryGray,
                                unselectedTextColor = TextSecondaryGray
                            ),
                            modifier = Modifier.testTag("nav_dashboard")
                        )
                        NavigationBarItem(
                            selected = currentRoute == LaPlataRoutes.ROUTE_HISTORY,
                            onClick = { navigateToRoute(LaPlataRoutes.ROUTE_HISTORY) },
                            icon = {
                                Icon(
                                    imageVector = if (currentRoute == LaPlataRoutes.ROUTE_HISTORY) {
                                        Icons.Rounded.History
                                    } else {
                                        Icons.Outlined.History
                                    },
                                    contentDescription = "Historial"
                                )
                            },
                            label = { Text("Historial") },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = NavyDeep,
                                selectedTextColor = NavyDeep,
                                indicatorColor = NavyLightContainer,
                                unselectedIconColor = TextSecondaryGray,
                                unselectedTextColor = TextSecondaryGray
                            ),
                            modifier = Modifier.testTag("nav_history")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = CardSurfaceWhite,
                        header = {
                            FloatingActionButton(
                                onClick = { showAddSheet = true },
                                containerColor = NavyDeep,
                                contentColor = Color.White,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .padding(top = 8.dp, bottom = 12.dp)
                                    .testTag("add_transaction_rail_fab")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = stringResource(R.string.cd_add_transaction)
                                )
                            }
                        }
                    ) {
                        NavigationRailItem(
                            selected = currentRoute == LaPlataRoutes.ROUTE_DASHBOARD,
                            onClick = { navigateToRoute(LaPlataRoutes.ROUTE_DASHBOARD) },
                            icon = {
                                Icon(
                                    imageVector = if (currentRoute == LaPlataRoutes.ROUTE_DASHBOARD) {
                                        Icons.Rounded.Dashboard
                                    } else {
                                        Icons.Outlined.Dashboard
                                    },
                                    contentDescription = "Resumen"
                                )
                            },
                            label = { Text("Resumen") },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = NavyDeep,
                                selectedTextColor = NavyDeep,
                                indicatorColor = NavyLightContainer
                            )
                        )
                        NavigationRailItem(
                            selected = currentRoute == LaPlataRoutes.ROUTE_HISTORY,
                            onClick = { navigateToRoute(LaPlataRoutes.ROUTE_HISTORY) },
                            icon = {
                                Icon(
                                    imageVector = if (currentRoute == LaPlataRoutes.ROUTE_HISTORY) {
                                        Icons.Rounded.History
                                    } else {
                                        Icons.Outlined.History
                                    },
                                    contentDescription = "Historial"
                                )
                            },
                            label = { Text("Historial") },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = NavyDeep,
                                selectedTextColor = NavyDeep,
                                indicatorColor = NavyLightContainer
                            )
                        )
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = LaPlataRoutes.ROUTE_DASHBOARD,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(LaPlataRoutes.ROUTE_DASHBOARD) {
                        DashboardScreen(
                            uiState = uiState,
                            onSelectMonth = viewModel::selectMonth,
                            onToggleCurrency = viewModel::toggleDisplayCurrency,
                            onRefreshRate = viewModel::refreshExchangeRate,
                            onSaveManualRate = viewModel::saveManualRate,
                            onNavigateToHistory = { navigateToRoute(LaPlataRoutes.ROUTE_HISTORY) },
                            onDeleteTransaction = { tx ->
                                viewModel.deleteTransaction(tx)
                                coroutineScope.launch {
                                    val res = snackbarHostState.showSnackbar(
                                        message = "Movimiento eliminado",
                                        actionLabel = "Deshacer",
                                        duration = SnackbarDuration.Short
                                    )
                                    if (res == SnackbarResult.ActionPerformed) {
                                        viewModel.restoreTransaction(tx)
                                    }
                                }
                            }
                        )
                    }

                    composable(LaPlataRoutes.ROUTE_HISTORY) {
                        HistoryScreen(
                            uiState = uiState,
                            onToggleCurrency = viewModel::toggleDisplayCurrency,
                            onDeleteTransaction = { tx ->
                                viewModel.deleteTransaction(tx)
                                coroutineScope.launch {
                                    val res = snackbarHostState.showSnackbar(
                                        message = "Movimiento eliminado",
                                        actionLabel = "Deshacer",
                                        duration = SnackbarDuration.Short
                                    )
                                    if (res == SnackbarResult.ActionPerformed) {
                                        viewModel.restoreTransaction(tx)
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }

        if (showAddSheet) {
            AddTransactionBottomSheet(
                initialDisplayCurrency = uiState.displayCurrency,
                usdToCupRate = uiState.usdToCupRate,
                incomeCategories = uiState.incomeCategories,
                expenseCategories = uiState.expenseCategories,
                onDismiss = { showAddSheet = false },
                onSaveTransaction = { type, category, amount, currency, note ->
                    viewModel.addTransaction(
                        type = type,
                        category = category,
                        amount = amount,
                        inputCurrency = currency,
                        note = note
                    )
                    showAddSheet = false
                },
                onAddCategory = viewModel::addCustomCategory,
                onRenameCategory = viewModel::renameCategory,
                onDeleteCustomCategory = viewModel::deleteCustomCategory
            )
        }
    }
}

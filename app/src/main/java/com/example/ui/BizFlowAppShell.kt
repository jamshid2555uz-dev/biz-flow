package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.auth.signOutUser
import com.example.localization.AppLanguage
import com.example.localization.LocalStrings
import com.example.model.Business
import com.example.model.ReminderType
import com.example.model.TransactionType
import com.example.model.UiState
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingStateView
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.CreateOrderSheet
import com.example.ui.screens.CustomerDetailScreen
import com.example.ui.screens.CustomersScreen
import com.example.ui.screens.FinanceScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.OnboardingBusinessScreen
import com.example.ui.screens.OrderDetailScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.ReminderEditorDialog
import com.example.ui.screens.RemindersScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TransactionEditorDialog
import com.example.ui.viewmodel.BizFlowViewModel
import com.example.ui.viewmodel.FeedbackType
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

const val ROUTE_HOME = "home"
const val ROUTE_ORDERS = "orders"
const val ROUTE_CUSTOMERS = "customers"
const val ROUTE_FINANCE = "finance"
const val ROUTE_SETTINGS = "settings"
const val ROUTE_REMINDERS = "reminders"
const val ROUTE_ADMIN = "admin_panel"
const val ROUTE_ORDER_DETAIL = "order_detail/{orderId}"
const val ROUTE_CUSTOMER_DETAIL = "customer_detail/{customerId}"

private data class BottomTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private data class ReminderPrefill(
    val type: ReminderType = ReminderType.ORDER_DUE,
    val title: String = "",
    val orderId: String? = null,
    val customerId: String? = null,
    val customerName: String? = null
)

@Composable
fun BizFlowMainGate(
    viewModel: BizFlowViewModel,
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit
) {
    val businessesState by viewModel.businessesState.collectAsStateWithLifecycle()
    val activeBusiness by viewModel.activeBusiness.collectAsStateWithLifecycle()
    val isMutating by viewModel.isMutating.collectAsStateWithLifecycle()

    when (val state = businessesState) {
        is UiState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing),
                contentAlignment = Alignment.Center
            ) {
                LoadingStateView()
            }
        }

        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing),
                contentAlignment = Alignment.Center
            ) {
                ErrorStateView(message = state.message)
            }
        }

        is UiState.Success -> {
            val biz = activeBusiness
            if (biz == null) {
                OnboardingBusinessScreen(
                    currentLanguage = currentLanguage,
                    isMutating = isMutating,
                    onSelectLanguage = onSelectLanguage,
                    onCreateBusiness = { name, type, phone, currency, lang ->
                        onSelectLanguage(lang)
                        viewModel.createBusiness(name, type, phone, currency, lang)
                    }
                )
            } else {
                BizFlowAppShell(
                    viewModel = viewModel,
                    business = biz,
                    currentLanguage = currentLanguage,
                    onSelectLanguage = { lang ->
                        onSelectLanguage(lang)
                        viewModel.changeLanguage(lang)
                    }
                )
            }
        }
    }
}

@Composable
private fun BizFlowAppShell(
    viewModel: BizFlowViewModel,
    business: Business,
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit
) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val businessesState by viewModel.businessesState.collectAsStateWithLifecycle()
    val customersState by viewModel.customersState.collectAsStateWithLifecycle()
    val ordersState by viewModel.ordersState.collectAsStateWithLifecycle()
    val transactionsState by viewModel.transactionsState.collectAsStateWithLifecycle()
    val remindersState by viewModel.remindersState.collectAsStateWithLifecycle()
    val metrics by viewModel.dashboardMetrics.collectAsStateWithLifecycle()
    val adminMetrics by viewModel.adminMetrics.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()

    val allBusinesses = (businessesState as? UiState.Success)?.data.orEmpty()
    val customers = (customersState as? UiState.Success)?.data.orEmpty()
    val orders = (ordersState as? UiState.Success)?.data.orEmpty()
    val transactions = (transactionsState as? UiState.Success)?.data.orEmpty()
    val reminders = (remindersState as? UiState.Success)?.data.orEmpty()

    var showCreateOrderSheet by remember { mutableStateOf(false) }
    var preselectedCustomerId by remember { mutableStateOf<String?>(null) }
    var txDialogType by remember { mutableStateOf<TransactionType?>(null) }
    var reminderPrefill by remember { mutableStateOf<ReminderPrefill?>(null) }

    LaunchedEffect(viewModel, s) {
        viewModel.feedback.collect { event ->
            val msg = when (event.type) {
                FeedbackType.SAVED -> s.savedSuccess
                FeedbackType.PAYMENT_RECORDED -> s.paymentRecordedSuccess
                FeedbackType.STATUS_UPDATED -> s.statusUpdatedSuccess
                FeedbackType.REMINDER_DELETED -> s.reminderDeletedSuccess
                FeedbackType.ERROR -> event.detail?.takeIf { it.isNotBlank() } ?: s.errorGeneric
            }
            snackbarHostState.showSnackbar(msg)
        }
    }

    if (showCreateOrderSheet) {
        CreateOrderSheet(
            customers = customers,
            currency = business.currency,
            language = currentLanguage,
            preselectedCustomerId = preselectedCustomerId,
            onDismiss = {
                showCreateOrderSheet = false
                preselectedCustomerId = null
            },
            onSubmit = { existingCust, newName, newPhone, service, price, qty, paid, method, orderDate, dueDate, notes ->
                showCreateOrderSheet = false
                preselectedCustomerId = null
                viewModel.createOrder(
                    existingCustomer = existingCust,
                    newCustomerName = newName,
                    newCustomerPhone = newPhone,
                    serviceName = service,
                    unitPrice = price,
                    quantity = qty,
                    paidAmount = paid,
                    paymentMethod = method,
                    orderDateMillis = orderDate,
                    dueDateMillis = dueDate,
                    notes = notes
                )
            }
        )
    }

    txDialogType?.let { type ->
        TransactionEditorDialog(
            initialType = type,
            language = currentLanguage,
            onDismiss = { txDialogType = null },
            onConfirm = { finalType, amount, method, dateMillis, category, notes ->
                txDialogType = null
                viewModel.addManualTransaction(finalType, amount, method, dateMillis, category, notes)
            }
        )
    }

    reminderPrefill?.let { prefill ->
        ReminderEditorDialog(
            initialType = prefill.type,
            initialTitle = prefill.title,
            language = currentLanguage,
            onDismiss = { reminderPrefill = null },
            onConfirm = { type, title, notes, remindAt ->
                val p = prefill
                reminderPrefill = null
                viewModel.createReminder(
                    type = type,
                    title = title,
                    notes = notes,
                    remindAtMillis = remindAt,
                    orderId = p.orderId,
                    customerId = p.customerId,
                    customerName = p.customerName
                )
            }
        )
    }

    val tabs = listOf(
        BottomTab(ROUTE_HOME, s.navHome, Icons.Filled.Home, Icons.Outlined.Home),
        BottomTab(ROUTE_ORDERS, s.navOrders, Icons.AutoMirrored.Filled.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong),
        BottomTab(ROUTE_CUSTOMERS, s.navCustomers, Icons.Filled.Groups, Icons.Outlined.Groups),
        BottomTab(ROUTE_FINANCE, s.navFinance, Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
        BottomTab(ROUTE_SETTINGS, s.navSettings, Icons.Filled.Settings, Icons.Outlined.Settings)
    )

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val isTopLevelRoute = tabs.any { tab ->
        currentDestination?.hierarchy?.any { it.route == tab.route } == true
    }

    fun navigateToTab(route: String) {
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
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail && isTopLevelRoute) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        tabs.forEach { tab ->
                            val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag("bottom_nav_${tab.route}")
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
                if (useRail && isTopLevelRoute) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        tabs.forEach { tab ->
                            val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag("rail_nav_${tab.route}")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_HOME,
                        modifier = Modifier
                            .widthIn(max = 840.dp)
                            .fillMaxSize()
                    ) {
                        composable(ROUTE_HOME) {
                            HomeDashboardScreen(
                                business = business,
                                language = currentLanguage,
                                metrics = metrics,
                                reminders = reminders,
                                isOnline = isOnline,
                                onOpenAdminPanel = { navController.navigate(ROUTE_ADMIN) },
                                onOpenReminders = { navController.navigate(ROUTE_REMINDERS) },
                                onNewOrder = {
                                    preselectedCustomerId = null
                                    showCreateOrderSheet = true
                                },
                                onAddIncome = { txDialogType = TransactionType.INCOME },
                                onAddExpense = { txDialogType = TransactionType.EXPENSE },
                                onAddReminder = { reminderPrefill = ReminderPrefill() },
                                onToggleReminder = { viewModel.toggleReminder(it) },
                                onOpenOrder = { id -> navController.navigate("order_detail/$id") },
                                onOpenOrdersTab = { navigateToTab(ROUTE_ORDERS) },
                                onOpenFinanceTab = { navigateToTab(ROUTE_FINANCE) }
                            )
                        }

                        composable(ROUTE_ORDERS) {
                            OrdersScreen(
                                ordersState = ordersState,
                                currency = business.currency,
                                language = currentLanguage,
                                onCreateOrder = {
                                    preselectedCustomerId = null
                                    showCreateOrderSheet = true
                                },
                                onOpenOrder = { id -> navController.navigate("order_detail/$id") }
                            )
                        }

                        composable(ROUTE_CUSTOMERS) {
                            CustomersScreen(
                                customersState = customersState,
                                orders = orders,
                                currency = business.currency,
                                language = currentLanguage,
                                onOpenCustomer = { id -> navController.navigate("customer_detail/$id") },
                                onSaveCustomer = { id, name, phone, notes ->
                                    viewModel.saveCustomer(id, name, phone, notes)
                                }
                            )
                        }

                        composable(ROUTE_FINANCE) {
                            FinanceScreen(
                                transactionsState = transactionsState,
                                orders = orders,
                                metrics = metrics,
                                currency = business.currency,
                                language = currentLanguage,
                                onAddTransaction = { type -> txDialogType = type },
                                onRecordOrderPayment = { order, amt, method, dateMillis, notes ->
                                    viewModel.recordOrderPayment(order, amt, method, dateMillis, notes)
                                }
                            )
                        }

                        composable(ROUTE_SETTINGS) {
                            val firebaseUser = Firebase.auth.currentUser
                            SettingsScreen(
                                business = business,
                                userProfile = userProfile,
                                fallbackEmail = firebaseUser?.email,
                                fallbackName = firebaseUser?.displayName,
                                fallbackPhotoUrl = firebaseUser?.photoUrl?.toString(),
                                currentLanguage = currentLanguage,
                                isOnline = isOnline,
                                onSelectLanguage = onSelectLanguage,
                                onUpdateBusiness = { name, type, phone, cur ->
                                    viewModel.updateBusiness(name, type, phone, cur)
                                },
                                onOpenAdminPanel = { navController.navigate(ROUTE_ADMIN) },
                                onSignOut = {
                                    signOutUser(credentialManager, scope)
                                }
                            )
                        }

                        composable(ROUTE_ADMIN) {
                            val firebaseUser = Firebase.auth.currentUser
                            AdminPanelScreen(
                                activeBusiness = business,
                                allBusinesses = allBusinesses,
                                userProfile = userProfile,
                                fallbackName = firebaseUser?.displayName,
                                fallbackEmail = firebaseUser?.email,
                                isOnline = isOnline,
                                auditMetrics = adminMetrics,
                                language = currentLanguage,
                                onBack = { navController.popBackStack() },
                                onSwitchBusiness = { bizId -> viewModel.switchActiveBusiness(bizId) },
                                onCreateBusiness = { name, type, phone, cur ->
                                    viewModel.createBusiness(name, type, phone, cur, currentLanguage)
                                },
                                onOpenOrder = { id -> navController.navigate("order_detail/$id") }
                            )
                        }

                        composable(ROUTE_REMINDERS) {
                            RemindersScreen(
                                remindersState = remindersState,
                                language = currentLanguage,
                                onBack = { navController.popBackStack() },
                                onAddReminder = { reminderPrefill = ReminderPrefill() },
                                onToggleReminder = { viewModel.toggleReminder(it) },
                                onDeleteReminder = { viewModel.deleteReminder(it) }
                            )
                        }

                        composable(
                            route = ROUTE_ORDER_DETAIL,
                            arguments = listOf(navArgument("orderId") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val orderId = backStackEntry.arguments?.getString("orderId").orEmpty()
                            val order = orders.firstOrNull { it.id == orderId }
                            if (order == null) {
                                LoadingStateView()
                            } else {
                                val linked = transactions.filter { it.orderId == order.id }
                                OrderDetailScreen(
                                    order = order,
                                    linkedTransactions = linked,
                                    currency = business.currency,
                                    language = currentLanguage,
                                    onBack = { navController.popBackStack() },
                                    onUpdateStatus = { status -> viewModel.updateOrderStatus(order, status) },
                                    onRecordPayment = { amt, method, dateMillis, notes ->
                                        viewModel.recordOrderPayment(order, amt, method, dateMillis, notes)
                                    },
                                    onAddReminder = {
                                        reminderPrefill = ReminderPrefill(
                                            type = if (order.remainingAmount > 0) ReminderType.PAYMENT_DUE else ReminderType.ORDER_DUE,
                                            title = "${order.customerName} — ${order.serviceName}",
                                            orderId = order.id,
                                            customerId = order.customerId,
                                            customerName = order.customerName
                                        )
                                    }
                                )
                            }
                        }

                        composable(
                            route = ROUTE_CUSTOMER_DETAIL,
                            arguments = listOf(navArgument("customerId") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val customerId = backStackEntry.arguments?.getString("customerId").orEmpty()
                            val customer = customers.firstOrNull { it.id == customerId }
                            if (customer == null) {
                                LoadingStateView()
                            } else {
                                val customerOrders = orders.filter { it.customerId == customer.id }
                                CustomerDetailScreen(
                                    customer = customer,
                                    customerOrders = customerOrders,
                                    currency = business.currency,
                                    language = currentLanguage,
                                    onBack = { navController.popBackStack() },
                                    onEditCustomer = { name, phone, notes ->
                                        viewModel.saveCustomer(customer.id, name, phone, notes)
                                    },
                                    onOpenOrder = { orderId -> navController.navigate("order_detail/$orderId") },
                                    onNewOrderForCustomer = {
                                        preselectedCustomerId = customer.id
                                        showCreateOrderSheet = true
                                    },
                                    onAddReminderForCustomer = {
                                        reminderPrefill = ReminderPrefill(
                                            type = ReminderType.CUSTOMER_FOLLOW_UP,
                                            title = customer.name,
                                            customerId = customer.id,
                                            customerName = customer.name
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

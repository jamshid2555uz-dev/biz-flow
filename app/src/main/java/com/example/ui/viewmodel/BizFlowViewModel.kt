package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BizFlowRepository
import com.example.data.LanguagePreferences
import com.example.data.NetworkMonitor
import com.example.localization.AppLanguage
import com.example.model.Business
import com.example.model.BusinessType
import com.example.model.CurrencyCode
import com.example.model.Customer
import com.example.model.FinanceTransaction
import com.example.model.Order
import com.example.model.OrderStatus
import com.example.model.PaymentMethod
import com.example.model.Reminder
import com.example.model.ReminderType
import com.example.model.TransactionType
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.util.BizFormatters
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface RecentActivityItem {
    val id: String
    val timestampMillis: Long

    data class OrderActivity(val order: Order) : RecentActivityItem {
        override val id: String = "ord_${order.id}"
        override val timestampMillis: Long = order.orderDateMillis
    }

    data class TransactionActivity(val transaction: FinanceTransaction) : RecentActivityItem {
        override val id: String = "tx_${transaction.id}"
        override val timestampMillis: Long = transaction.transactionDateMillis
    }
}

data class DashboardMetrics(
    val todayIncome: Double = 0.0,
    val todayExpense: Double = 0.0,
    val todayNetCashFlow: Double = 0.0,
    val monthIncome: Double = 0.0,
    val monthExpense: Double = 0.0,
    val monthNetCashFlow: Double = 0.0,
    val totalOrders: Int = 0,
    val inProgressOrders: Int = 0,
    val completedOrders: Int = 0,
    val totalReceivables: Double = 0.0,
    val activeRemindersCount: Int = 0,
    val recentActivities: List<RecentActivityItem> = emptyList()
)

data class AdminAuditMetrics(
    val allTimeIncome: Double = 0.0,
    val allTimeExpense: Double = 0.0,
    val allTimeNet: Double = 0.0,
    val totalReceivables: Double = 0.0,
    val newOrdersCount: Int = 0,
    val inProgressOrdersCount: Int = 0,
    val completedOrdersCount: Int = 0,
    val cancelledOrdersCount: Int = 0,
    val totalCustomersCount: Int = 0,
    val activeRemindersCount: Int = 0,
    val overdueOrders: List<Order> = emptyList(),
    val unpaidOrders: List<Order> = emptyList()
)

enum class FeedbackType {
    SAVED,
    PAYMENT_RECORDED,
    STATUS_UPDATED,
    REMINDER_DELETED,
    ERROR
}

data class UiFeedback(
    val type: FeedbackType,
    val detail: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class BizFlowViewModel(
    private val repository: BizFlowRepository,
    private val languagePrefs: LanguagePreferences,
    private val currentUserId: String,
    private val networkMonitor: NetworkMonitor? = null
) : ViewModel() {

    private val _feedback = MutableSharedFlow<UiFeedback>(extraBufferCapacity = 8)
    val feedback: SharedFlow<UiFeedback> = _feedback.asSharedFlow()

    private val _isMutating = MutableStateFlow(false)
    val isMutating: StateFlow<Boolean> = _isMutating.asStateFlow()

    val isOnline: StateFlow<Boolean> = networkMonitor?.isOnline ?: MutableStateFlow(true)

    val currentLanguage: StateFlow<AppLanguage> = languagePrefs.languageFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppLanguage.UZ)

    val userProfile: StateFlow<UserProfile?> = repository.observeUserProfile(currentUserId)
        .catch { error ->
            unwrapAndLog(error, "observeUserProfile")
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val businessesState: StateFlow<UiState<List<Business>>> = repository.observeBusinesses(currentUserId)
        .toUiState("observeBusinesses")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val activeBusiness: StateFlow<Business?> = combine(businessesState, userProfile) { state, profile ->
        val list = (state as? UiState.Success)?.data.orEmpty()
        list.firstOrNull { it.id == profile?.activeBusinessId } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    private val activeBusinessIdFlow: Flow<String?> = activeBusiness
        .map { it?.id?.takeIf { id -> id.isNotBlank() } }
        .distinctUntilChanged()

    val customersState: StateFlow<UiState<List<Customer>>> = activeBusinessIdFlow
        .flatMapLatest { bizId ->
            if (bizId == null) flowOf(UiState.Success(emptyList()))
            else repository.observeCustomers(currentUserId, bizId).toUiState("observeCustomers")
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val ordersState: StateFlow<UiState<List<Order>>> = activeBusinessIdFlow
        .flatMapLatest { bizId ->
            if (bizId == null) flowOf(UiState.Success(emptyList()))
            else repository.observeOrders(currentUserId, bizId).toUiState("observeOrders")
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val transactionsState: StateFlow<UiState<List<FinanceTransaction>>> = activeBusinessIdFlow
        .flatMapLatest { bizId ->
            if (bizId == null) flowOf(UiState.Success(emptyList()))
            else repository.observeTransactions(currentUserId, bizId).toUiState("observeTransactions")
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val remindersState: StateFlow<UiState<List<Reminder>>> = activeBusinessIdFlow
        .flatMapLatest { bizId ->
            if (bizId == null) flowOf(UiState.Success(emptyList()))
            else repository.observeReminders(currentUserId, bizId).toUiState("observeReminders")
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val dashboardMetrics: StateFlow<DashboardMetrics> = combine(
        ordersState,
        transactionsState,
        remindersState
    ) { ordersUi, txUi, remindersUi ->
        val orders = (ordersUi as? UiState.Success)?.data.orEmpty()
        val txs = (txUi as? UiState.Success)?.data.orEmpty()
        val reminders = (remindersUi as? UiState.Success)?.data.orEmpty()
        val now = System.currentTimeMillis()

        val todayIncome = txs
            .filter { it.txType() == TransactionType.INCOME && BizFormatters.isSameDay(it.transactionDateMillis, now) }
            .sumOf { it.amount }
        val todayExpense = txs
            .filter { it.txType() == TransactionType.EXPENSE && BizFormatters.isSameDay(it.transactionDateMillis, now) }
            .sumOf { it.amount }

        val monthIncome = txs
            .filter { it.txType() == TransactionType.INCOME && BizFormatters.isSameMonth(it.transactionDateMillis, now) }
            .sumOf { it.amount }
        val monthExpense = txs
            .filter { it.txType() == TransactionType.EXPENSE && BizFormatters.isSameMonth(it.transactionDateMillis, now) }
            .sumOf { it.amount }

        val totalOrders = orders.size
        val inProgress = orders.count { it.orderStatus() == OrderStatus.IN_PROGRESS }
        val completed = orders.count { it.orderStatus() == OrderStatus.COMPLETED }
        val receivables = orders
            .filter { it.orderStatus() != OrderStatus.CANCELLED && it.remainingAmount > 0.0 }
            .sumOf { it.remainingAmount }
        val activeReminders = reminders.count { !it.completed }

        val combinedActivities = buildList {
            orders.take(6).forEach { add(RecentActivityItem.OrderActivity(it)) }
            txs.take(6).forEach { add(RecentActivityItem.TransactionActivity(it)) }
        }.sortedByDescending { it.timestampMillis }.take(8)

        DashboardMetrics(
            todayIncome = todayIncome,
            todayExpense = todayExpense,
            todayNetCashFlow = todayIncome - todayExpense,
            monthIncome = monthIncome,
            monthExpense = monthExpense,
            monthNetCashFlow = monthIncome - monthExpense,
            totalOrders = totalOrders,
            inProgressOrders = inProgress,
            completedOrders = completed,
            totalReceivables = receivables,
            activeRemindersCount = activeReminders,
            recentActivities = combinedActivities
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DashboardMetrics())

    val adminMetrics: StateFlow<AdminAuditMetrics> = combine(
        ordersState,
        transactionsState,
        customersState,
        remindersState
    ) { ordersUi, txUi, customersUi, remindersUi ->
        val orders = (ordersUi as? UiState.Success)?.data.orEmpty()
        val txs = (txUi as? UiState.Success)?.data.orEmpty()
        val customers = (customersUi as? UiState.Success)?.data.orEmpty()
        val reminders = (remindersUi as? UiState.Success)?.data.orEmpty()
        val now = System.currentTimeMillis()

        val allIncome = txs.filter { it.txType() == TransactionType.INCOME }.sumOf { it.amount }
        val allExpense = txs.filter { it.txType() == TransactionType.EXPENSE }.sumOf { it.amount }
        val receivables = orders
            .filter { it.orderStatus() != OrderStatus.CANCELLED && it.remainingAmount > 0.0 }
            .sumOf { it.remainingAmount }

        val overdue = orders
            .filter {
                val st = it.orderStatus()
                (st == OrderStatus.NEW || st == OrderStatus.IN_PROGRESS) && it.dueDateMillis < now
            }
            .sortedBy { it.dueDateMillis }

        val unpaid = orders
            .filter { it.orderStatus() != OrderStatus.CANCELLED && it.remainingAmount > 0.0 }
            .sortedByDescending { it.remainingAmount }

        AdminAuditMetrics(
            allTimeIncome = allIncome,
            allTimeExpense = allExpense,
            allTimeNet = allIncome - allExpense,
            totalReceivables = receivables,
            newOrdersCount = orders.count { it.orderStatus() == OrderStatus.NEW },
            inProgressOrdersCount = orders.count { it.orderStatus() == OrderStatus.IN_PROGRESS },
            completedOrdersCount = orders.count { it.orderStatus() == OrderStatus.COMPLETED },
            cancelledOrdersCount = orders.count { it.orderStatus() == OrderStatus.CANCELLED },
            totalCustomersCount = customers.size,
            activeRemindersCount = reminders.count { !it.completed },
            overdueOrders = overdue,
            unpaidOrders = unpaid
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AdminAuditMetrics())

    init {
        viewModelScope.launch {
            val firebaseUser = Firebase.auth.currentUser
            if (firebaseUser != null && firebaseUser.uid == currentUserId) {
                repository.ensureUserProfile(
                    displayName = firebaseUser.displayName ?: "Owner",
                    email = firebaseUser.email,
                    photoUrl = firebaseUser.photoUrl?.toString(),
                    preferredLanguage = currentLanguage.value
                )
            }
        }
    }

    fun changeLanguage(language: AppLanguage) {
        viewModelScope.launch {
            languagePrefs.setLanguage(language)
            repository.updatePreferredLanguage(language)
            val biz = activeBusiness.value
            if (biz != null) {
                repository.updateBusinessProfile(
                    businessId = biz.id,
                    name = biz.name,
                    businessType = BusinessType.fromWire(biz.businessType),
                    phone = biz.phone,
                    currency = CurrencyCode.fromWire(biz.currency),
                    language = language
                )
            }
        }
    }

    fun createBusiness(
        name: String,
        businessType: BusinessType,
        phone: String,
        currency: CurrencyCode,
        language: AppLanguage,
        onSuccess: () -> Unit = {}
    ) {
        runMutation(FeedbackType.SAVED, onSuccess) {
            languagePrefs.setLanguage(language)
            repository.createBusinessProfile(name, businessType, phone, currency, language)
        }
    }

    fun switchActiveBusiness(businessId: String) {
        runMutation(FeedbackType.SAVED) {
            repository.switchActiveBusiness(businessId)
        }
    }

    fun updateBusiness(
        name: String,
        businessType: BusinessType,
        phone: String,
        currency: CurrencyCode
    ) {
        val biz = activeBusiness.value ?: return
        runMutation(FeedbackType.SAVED) {
            repository.updateBusinessProfile(
                businessId = biz.id,
                name = name,
                businessType = businessType,
                phone = phone,
                currency = currency,
                language = currentLanguage.value
            )
        }
    }

    fun saveCustomer(
        customerId: String?,
        name: String,
        phone: String,
        notes: String?,
        onSuccess: () -> Unit = {}
    ) {
        val biz = activeBusiness.value ?: return
        runMutation(FeedbackType.SAVED, onSuccess) {
            repository.saveCustomer(biz.id, customerId, name, phone, notes)
        }
    }

    fun createOrder(
        existingCustomer: Customer?,
        newCustomerName: String?,
        newCustomerPhone: String?,
        serviceName: String,
        unitPrice: Double,
        quantity: Long,
        paidAmount: Double,
        paymentMethod: PaymentMethod,
        orderDateMillis: Long,
        dueDateMillis: Long,
        notes: String?,
        onSuccess: () -> Unit = {}
    ) {
        val biz = activeBusiness.value ?: return
        runMutation(FeedbackType.SAVED, onSuccess) {
            repository.createOrderWithOptionalCustomerAndPayment(
                businessId = biz.id,
                existingCustomer = existingCustomer,
                newCustomerName = newCustomerName,
                newCustomerPhone = newCustomerPhone,
                serviceName = serviceName,
                unitPrice = unitPrice,
                quantity = quantity,
                paidAmount = paidAmount,
                paymentMethod = paymentMethod,
                orderDateMillis = orderDateMillis,
                dueDateMillis = dueDateMillis,
                notes = notes
            )
        }
    }

    fun updateOrderStatus(order: Order, status: OrderStatus) {
        runMutation(FeedbackType.STATUS_UPDATED) {
            repository.updateOrderStatus(order, status)
        }
    }

    fun updateOrderDetails(
        order: Order,
        serviceName: String,
        unitPrice: Double,
        quantity: Long,
        dueDateMillis: Long,
        notes: String?,
        onSuccess: () -> Unit = {}
    ) {
        runMutation(FeedbackType.SAVED, onSuccess) {
            repository.updateOrderDetails(order, serviceName, unitPrice, quantity, dueDateMillis, notes)
        }
    }

    fun recordOrderPayment(
        order: Order,
        amount: Double,
        paymentMethod: PaymentMethod,
        dateMillis: Long,
        notes: String?,
        onSuccess: () -> Unit = {}
    ) {
        val biz = activeBusiness.value ?: return
        runMutation(FeedbackType.PAYMENT_RECORDED, onSuccess) {
            repository.recordOrderPayment(biz.id, order, amount, paymentMethod, dateMillis, notes)
        }
    }

    fun addManualTransaction(
        type: TransactionType,
        amount: Double,
        paymentMethod: PaymentMethod,
        dateMillis: Long,
        category: String?,
        notes: String?,
        onSuccess: () -> Unit = {}
    ) {
        val biz = activeBusiness.value ?: return
        runMutation(FeedbackType.SAVED, onSuccess) {
            repository.addManualTransaction(biz.id, type, amount, paymentMethod, dateMillis, category, notes)
        }
    }

    fun createReminder(
        type: ReminderType,
        title: String,
        notes: String?,
        remindAtMillis: Long,
        orderId: String? = null,
        customerId: String? = null,
        customerName: String? = null,
        onSuccess: () -> Unit = {}
    ) {
        val biz = activeBusiness.value ?: return
        runMutation(FeedbackType.SAVED, onSuccess) {
            repository.createReminder(biz.id, type, title, notes, remindAtMillis, orderId, customerId, customerName)
        }
    }

    fun toggleReminder(reminder: Reminder) {
        runMutation(FeedbackType.STATUS_UPDATED) {
            repository.toggleReminderCompleted(reminder.id, !reminder.completed)
        }
    }

    fun deleteReminder(reminder: Reminder) {
        runMutation(FeedbackType.REMINDER_DELETED) {
            repository.deleteReminder(reminder.id)
        }
    }

    private fun <T> runMutation(
        successType: FeedbackType,
        onSuccess: () -> Unit = {},
        block: suspend () -> Result<T>
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            try {
                val result = block()
                result.onSuccess {
                    onSuccess()
                    _feedback.tryEmit(UiFeedback(successType))
                }.onFailure { err ->
                    _feedback.tryEmit(UiFeedback(FeedbackType.ERROR, err.localizedMessage))
                }
            } finally {
                _isMutating.value = false
            }
        }
    }

    private fun <T> Flow<T>.toUiState(tagLabel: String): Flow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapAndLog(error, tagLabel)
                emit(UiState.Error(root.localizedMessage ?: "Failed to load data"))
            }

    private fun unwrapAndLog(error: Throwable, tagLabel: String): Throwable {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error in $tagLabel", rootError)
        return rootError
    }

    override fun onCleared() {
        networkMonitor?.unregister()
        super.onCleared()
    }

    private companion object {
        const val TAG = "BizFlowVM"
    }
}

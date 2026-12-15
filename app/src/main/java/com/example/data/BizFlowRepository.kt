package com.example.data

import android.content.Context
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
import com.example.model.UserProfile
import com.example.util.BizFormatters
import com.google.android.gms.tasks.Task
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

class BizFlowRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val isOnline: () -> Boolean = { true }
) {
    constructor(context: Context, isOnline: () -> Boolean = { true }) : this(
        db = BizFlowFirestoreProvider.getInstance(context),
        isOnline = isOnline
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    /**
     * When online, awaits the Firestore write (with a short fallback guard so flaky networks
     * still leave the write safely queued in Firestore's persistent disk cache).
     * When offline, attaches a failure listener and returns immediately once queued in cache
     * so the app remains 100% responsive 24/7.
     */
    private suspend fun awaitWriteOrQueue(task: Task<Void>, op: OperationType, path: String) {
        task.addOnFailureListener { e ->
            handleFirestoreError(e, op, path)
        }
        if (isOnline()) {
            withTimeoutOrNull(6000L) {
                task.await()
            }
        }
    }

    private suspend fun getDocOfflineSafe(ref: DocumentReference): DocumentSnapshot? {
        return if (isOnline()) {
            withTimeoutOrNull(4000L) {
                ref.get().await()
            } ?: runCatching { ref.get(Source.CACHE).await() }.getOrNull()
        } else {
            runCatching { ref.get(Source.CACHE).await() }.getOrNull()
        }
    }

    private fun handleStreamError(error: Throwable, uid: String, op: OperationType, path: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Session mismatch" }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.GET, path)
                    throw error
                }
        )
    }

    fun observeBusinesses(userId: String): Flow<List<Business>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Session mismatch" }
        val path = "businesses"
        emitAll(
            db.collection(path)
                .whereEqualTo("ownerId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Business::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeCustomers(userId: String, businessId: String): Flow<List<Customer>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Session mismatch" }
        require(businessId.isNotBlank())
        val path = "customers"
        emitAll(
            db.collection(path)
                .whereEqualTo("ownerId", uid)
                .whereEqualTo("businessId", businessId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Customer::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.name.lowercase() }
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeOrders(userId: String, businessId: String): Flow<List<Order>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Session mismatch" }
        require(businessId.isNotBlank())
        val path = "orders"
        emitAll(
            db.collection(path)
                .whereEqualTo("ownerId", uid)
                .whereEqualTo("businessId", businessId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Order::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.orderDateMillis }
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeTransactions(userId: String, businessId: String): Flow<List<FinanceTransaction>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Session mismatch" }
        require(businessId.isNotBlank())
        val path = "transactions"
        emitAll(
            db.collection(path)
                .whereEqualTo("ownerId", uid)
                .whereEqualTo("businessId", businessId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FinanceTransaction::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.transactionDateMillis }
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeReminders(userId: String, businessId: String): Flow<List<Reminder>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Session mismatch" }
        require(businessId.isNotBlank())
        val path = "reminders"
        emitAll(
            db.collection(path)
                .whereEqualTo("ownerId", uid)
                .whereEqualTo("businessId", businessId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Reminder::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.remindAtMillis }
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(
        displayName: String,
        email: String?,
        photoUrl: String?,
        preferredLanguage: AppLanguage
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            val snapshot = getDocOfflineSafe(userRef)
            val cleanName = displayName.trim().take(80).ifEmpty { "Business Owner" }
            if (snapshot == null || !snapshot.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "email" to email?.trim()?.take(120)?.takeIf { it.isNotEmpty() },
                    "photoUrl" to photoUrl?.trim()?.take(500)?.takeIf { it.isNotEmpty() },
                    "preferredLanguage" to preferredLanguage.code,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                awaitWriteOrQueue(userRef.set(payload), OperationType.CREATE, docPath)
            } else {
                val updates = mapOf(
                    "displayName" to cleanName,
                    "email" to email?.trim()?.take(120)?.takeIf { it.isNotEmpty() },
                    "photoUrl" to photoUrl?.trim()?.take(500)?.takeIf { it.isNotEmpty() },
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                awaitWriteOrQueue(userRef.update(updates), OperationType.UPDATE, docPath)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePreferredLanguage(language: AppLanguage): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            if (getDocOfflineSafe(userRef)?.exists() == true) {
                awaitWriteOrQueue(
                    userRef.update(
                        mapOf(
                            "preferredLanguage" to language.code,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ),
                    OperationType.UPDATE,
                    docPath
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun switchActiveBusiness(businessId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            require(businessId.isNotBlank())
            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            awaitWriteOrQueue(
                userRef.update(
                    mapOf(
                        "activeBusinessId" to businessId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ),
                OperationType.UPDATE,
                docPath
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createBusinessProfile(
        name: String,
        businessType: BusinessType,
        phone: String,
        currency: CurrencyCode,
        language: AppLanguage
    ): Result<String> {
        var path = "businesses"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(100)
            require(cleanName.length >= 2) { "Business name too short" }
            val cleanPhone = phone.trim().take(30)

            val businessRef = db.collection("businesses").document()
            val bizId = businessRef.id
            path = businessRef.path
            val membershipRef = db.collection("memberships").document("${bizId}_$uid")
            val userRef = db.collection("users").document(uid)

            val userSnap = getDocOfflineSafe(userRef)
            val batch = db.batch()
            batch.set(
                businessRef,
                mapOf(
                    "ownerId" to uid,
                    "name" to cleanName,
                    "businessType" to businessType.wire,
                    "phone" to cleanPhone,
                    "currency" to currency.wire,
                    "language" to language.code,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                membershipRef,
                mapOf(
                    "businessId" to bizId,
                    "userId" to uid,
                    "role" to "OWNER",
                    "status" to "ACTIVE",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (userSnap != null && userSnap.exists()) {
                batch.update(
                    userRef,
                    mapOf(
                        "activeBusinessId" to bizId,
                        "preferredLanguage" to language.code,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                val currentUser = auth.currentUser
                batch.set(
                    userRef,
                    mapOf(
                        "userId" to uid,
                        "displayName" to (currentUser?.displayName?.trim()?.take(80)?.ifEmpty { cleanName } ?: cleanName),
                        "email" to currentUser?.email?.trim()?.take(120)?.takeIf { it.isNotEmpty() },
                        "photoUrl" to currentUser?.photoUrl?.toString()?.take(500)?.takeIf { it.isNotEmpty() },
                        "preferredLanguage" to language.code,
                        "activeBusinessId" to bizId,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).filterValues { it != null }
                )
            }
            awaitWriteOrQueue(batch.commit(), OperationType.CREATE, path)
            Result.success(bizId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateBusinessProfile(
        businessId: String,
        name: String,
        businessType: BusinessType,
        phone: String,
        currency: CurrencyCode,
        language: AppLanguage
    ): Result<Unit> {
        val path = "businesses/$businessId"
        return try {
            requireUserId()
            require(businessId.isNotBlank())
            val cleanName = name.trim().take(100)
            require(cleanName.length >= 2) { "Business name too short" }
            val cleanPhone = phone.trim().take(30)

            awaitWriteOrQueue(
                db.collection("businesses").document(businessId).update(
                    mapOf(
                        "name" to cleanName,
                        "businessType" to businessType.wire,
                        "phone" to cleanPhone,
                        "currency" to currency.wire,
                        "language" to language.code,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ),
                OperationType.UPDATE,
                path
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveCustomer(
        businessId: String,
        customerId: String?,
        name: String,
        phone: String,
        notes: String?
    ): Result<String> {
        var path = "customers"
        return try {
            val uid = requireUserId()
            require(businessId.isNotBlank())
            val cleanName = name.trim().take(100)
            val cleanPhone = phone.trim().take(30)
            val cleanNotes = notes?.trim()?.take(500)
            require(cleanName.isNotEmpty()) { "Customer name required" }
            require(cleanPhone.length >= 3) { "Phone too short" }

            if (customerId.isNullOrBlank()) {
                val ref = db.collection("customers").document()
                path = ref.path
                val payload = mapOf(
                    "businessId" to businessId,
                    "ownerId" to uid,
                    "name" to cleanName,
                    "phone" to cleanPhone,
                    "notes" to cleanNotes?.takeIf { it.isNotEmpty() },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                awaitWriteOrQueue(ref.set(payload), OperationType.CREATE, path)
                Result.success(ref.id)
            } else {
                val ref = db.collection("customers").document(customerId)
                path = ref.path
                val updates = mapOf(
                    "name" to cleanName,
                    "phone" to cleanPhone,
                    "notes" to (cleanNotes ?: ""),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                awaitWriteOrQueue(ref.update(updates), OperationType.UPDATE, path)
                Result.success(customerId)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (customerId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createOrderWithOptionalCustomerAndPayment(
        businessId: String,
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
        notes: String?
    ): Result<String> {
        var path = "orders"
        return try {
            val uid = requireUserId()
            require(businessId.isNotBlank())
            val cleanService = serviceName.trim().take(120)
            require(cleanService.isNotEmpty())
            require(unitPrice >= 0.0)
            require(quantity >= 1L)
            val total = BizFormatters.roundCurrency(unitPrice * quantity)
            val cleanPaid = BizFormatters.roundCurrency(paidAmount)
            require(cleanPaid >= 0.0 && cleanPaid <= total + 0.01)
            val remaining = BizFormatters.roundCurrency((total - cleanPaid).coerceAtLeast(0.0))
            val cleanNotes = notes?.trim()?.take(500)?.takeIf { it.isNotEmpty() }

            val batch = db.batch()
            val resolvedCustomerId: String
            val resolvedCustomerName: String

            if (existingCustomer != null) {
                resolvedCustomerId = existingCustomer.id
                resolvedCustomerName = existingCustomer.name.trim().take(100)
            } else {
                val cName = newCustomerName?.trim()?.take(100).orEmpty()
                val cPhone = newCustomerPhone?.trim()?.take(30).orEmpty()
                require(cName.isNotEmpty() && cPhone.length >= 3)
                val customerRef = db.collection("customers").document()
                resolvedCustomerId = customerRef.id
                resolvedCustomerName = cName
                batch.set(
                    customerRef,
                    mapOf(
                        "businessId" to businessId,
                        "ownerId" to uid,
                        "name" to cName,
                        "phone" to cPhone,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            val orderRef = db.collection("orders").document()
            path = orderRef.path
            batch.set(
                orderRef,
                mapOf(
                    "businessId" to businessId,
                    "ownerId" to uid,
                    "customerId" to resolvedCustomerId,
                    "customerName" to resolvedCustomerName,
                    "serviceName" to cleanService,
                    "unitPrice" to BizFormatters.roundCurrency(unitPrice),
                    "quantity" to quantity,
                    "totalAmount" to total,
                    "paidAmount" to cleanPaid,
                    "remainingAmount" to remaining,
                    "status" to OrderStatus.NEW.wire,
                    "orderDateMillis" to orderDateMillis,
                    "dueDateMillis" to dueDateMillis,
                    "notes" to cleanNotes,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
            )

            // Record actual cash inflow in transactions when initial payment > 0
            if (cleanPaid > 0.0) {
                val txRef = db.collection("transactions").document()
                batch.set(
                    txRef,
                    mapOf(
                        "businessId" to businessId,
                        "ownerId" to uid,
                        "type" to TransactionType.INCOME.wire,
                        "amount" to cleanPaid,
                        "paymentMethod" to paymentMethod.wire,
                        "transactionDateMillis" to orderDateMillis,
                        "orderId" to orderRef.id,
                        "orderTitle" to cleanService,
                        "customerName" to resolvedCustomerName,
                        "notes" to cleanNotes,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).filterValues { it != null }
                )
            }

            awaitWriteOrQueue(batch.commit(), OperationType.CREATE, path)
            Result.success(orderRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatus(order: Order, newStatus: OrderStatus): Result<Unit> {
        val path = "orders/${order.id}"
        return try {
            requireUserId()
            require(order.id.isNotBlank())
            val current = order.orderStatus()
            require(current == OrderStatus.NEW || current == OrderStatus.IN_PROGRESS) {
                "Only New or In-Progress orders can change status"
            }
            awaitWriteOrQueue(
                db.collection("orders").document(order.id).update(
                    mapOf(
                        "status" to newStatus.wire,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ),
                OperationType.UPDATE,
                path
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOrderDetails(
        order: Order,
        serviceName: String,
        unitPrice: Double,
        quantity: Long,
        dueDateMillis: Long,
        notes: String?
    ): Result<Unit> {
        val path = "orders/${order.id}"
        return try {
            requireUserId()
            require(order.id.isNotBlank())
            val current = order.orderStatus()
            require(current == OrderStatus.NEW || current == OrderStatus.IN_PROGRESS)
            val cleanService = serviceName.trim().take(120)
            require(cleanService.isNotEmpty())
            require(unitPrice >= 0.0)
            require(quantity >= 1L)
            val newTotal = BizFormatters.roundCurrency(unitPrice * quantity)
            require(newTotal >= order.paidAmount - 0.01) { "New total cannot be less than already paid amount" }
            val newRemaining = BizFormatters.roundCurrency((newTotal - order.paidAmount).coerceAtLeast(0.0))

            awaitWriteOrQueue(
                db.collection("orders").document(order.id).update(
                    mapOf(
                        "serviceName" to cleanService,
                        "unitPrice" to BizFormatters.roundCurrency(unitPrice),
                        "quantity" to quantity,
                        "totalAmount" to newTotal,
                        "remainingAmount" to newRemaining,
                        "dueDateMillis" to dueDateMillis,
                        "notes" to (notes?.trim()?.take(500) ?: ""),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ),
                OperationType.UPDATE,
                path
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordOrderPayment(
        businessId: String,
        order: Order,
        paymentAmount: Double,
        paymentMethod: PaymentMethod,
        dateMillis: Long,
        notes: String?
    ): Result<Unit> {
        val path = "orders/${order.id}"
        return try {
            val uid = requireUserId()
            require(order.id.isNotBlank())
            require(order.orderStatus() != OrderStatus.CANCELLED)
            val cleanPayment = BizFormatters.roundCurrency(paymentAmount)
            require(cleanPayment > 0.0 && cleanPayment <= order.remainingAmount + 0.01)
            val newPaid = BizFormatters.roundCurrency((order.paidAmount + cleanPayment).coerceAtMost(order.totalAmount))
            val newRemaining = BizFormatters.roundCurrency((order.totalAmount - newPaid).coerceAtLeast(0.0))
            val cleanNotes = notes?.trim()?.take(500)?.takeIf { it.isNotEmpty() }

            val batch = db.batch()
            val txRef = db.collection("transactions").document()
            batch.set(
                txRef,
                mapOf(
                    "businessId" to businessId,
                    "ownerId" to uid,
                    "type" to TransactionType.INCOME.wire,
                    "amount" to cleanPayment,
                    "paymentMethod" to paymentMethod.wire,
                    "transactionDateMillis" to dateMillis,
                    "orderId" to order.id,
                    "orderTitle" to order.serviceName.take(120),
                    "customerName" to order.customerName.take(100),
                    "notes" to cleanNotes,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
            )
            batch.update(
                db.collection("orders").document(order.id),
                mapOf(
                    "paidAmount" to newPaid,
                    "remainingAmount" to newRemaining,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            awaitWriteOrQueue(batch.commit(), OperationType.WRITE, path)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun addManualTransaction(
        businessId: String,
        type: TransactionType,
        amount: Double,
        paymentMethod: PaymentMethod,
        dateMillis: Long,
        category: String?,
        notes: String?
    ): Result<String> {
        var path = "transactions"
        return try {
            val uid = requireUserId()
            require(businessId.isNotBlank())
            val cleanAmount = BizFormatters.roundCurrency(amount)
            require(cleanAmount > 0.0)
            val ref = db.collection("transactions").document()
            path = ref.path
            val payload = mapOf(
                "businessId" to businessId,
                "ownerId" to uid,
                "type" to type.wire,
                "amount" to cleanAmount,
                "paymentMethod" to paymentMethod.wire,
                "transactionDateMillis" to dateMillis,
                "category" to category?.trim()?.take(60)?.takeIf { it.isNotEmpty() },
                "notes" to notes?.trim()?.take(500)?.takeIf { it.isNotEmpty() },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            awaitWriteOrQueue(ref.set(payload), OperationType.CREATE, path)
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun createReminder(
        businessId: String,
        type: ReminderType,
        title: String,
        notes: String?,
        remindAtMillis: Long,
        orderId: String? = null,
        customerId: String? = null,
        customerName: String? = null
    ): Result<String> {
        var path = "reminders"
        return try {
            val uid = requireUserId()
            require(businessId.isNotBlank())
            val cleanTitle = title.trim().take(120)
            require(cleanTitle.isNotEmpty())
            val ref = db.collection("reminders").document()
            path = ref.path
            val payload = mapOf(
                "businessId" to businessId,
                "ownerId" to uid,
                "type" to type.wire,
                "title" to cleanTitle,
                "notes" to notes?.trim()?.take(500)?.takeIf { it.isNotEmpty() },
                "remindAtMillis" to remindAtMillis,
                "completed" to false,
                "orderId" to orderId?.takeIf { it.isNotBlank() },
                "customerId" to customerId?.takeIf { it.isNotBlank() },
                "customerName" to customerName?.trim()?.take(100)?.takeIf { it.isNotEmpty() },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            awaitWriteOrQueue(ref.set(payload), OperationType.CREATE, path)
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleReminderCompleted(reminderId: String, completed: Boolean): Result<Unit> {
        val path = "reminders/$reminderId"
        return try {
            requireUserId()
            require(reminderId.isNotBlank())
            awaitWriteOrQueue(
                db.collection("reminders").document(reminderId).update(
                    mapOf(
                        "completed" to completed,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ),
                OperationType.UPDATE,
                path
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteReminder(reminderId: String): Result<Unit> {
        val path = "reminders/$reminderId"
        return try {
            requireUserId()
            require(reminderId.isNotBlank())
            awaitWriteOrQueue(
                db.collection("reminders").document(reminderId).delete(),
                OperationType.DELETE,
                path
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}

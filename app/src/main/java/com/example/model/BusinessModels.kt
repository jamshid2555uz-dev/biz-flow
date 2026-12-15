package com.example.model

import androidx.annotation.Keep
import com.example.localization.BizStrings
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class BusinessType(val wire: String) {
    RETAIL_SHOP("RETAIL_SHOP"),
    CLEANING("CLEANING"),
    BARBERSHOP("BARBERSHOP"),
    BEAUTY_SALON("BEAUTY_SALON"),
    WORKSHOP("WORKSHOP"),
    TUTORING("TUTORING"),
    FREELANCE("FREELANCE"),
    OTHER("OTHER");

    fun label(s: BizStrings): String = when (this) {
        RETAIL_SHOP -> s.typeRetailShop
        CLEANING -> s.typeCleaning
        BARBERSHOP -> s.typeBarbershop
        BEAUTY_SALON -> s.typeBeautySalon
        WORKSHOP -> s.typeWorkshop
        TUTORING -> s.typeTutoring
        FREELANCE -> s.typeFreelance
        OTHER -> s.typeOther
    }

    companion object {
        fun fromWire(raw: String?): BusinessType =
            entries.firstOrNull { it.wire == raw } ?: OTHER
    }
}

enum class CurrencyCode(val wire: String, val symbol: String) {
    UZS("UZS", "so‘m"),
    USD("USD", "$"),
    RUB("RUB", "₽"),
    EUR("EUR", "€");

    companion object {
        fun fromWire(raw: String?): CurrencyCode =
            entries.firstOrNull { it.wire == raw } ?: UZS
    }
}

enum class OrderStatus(val wire: String) {
    NEW("NEW"),
    IN_PROGRESS("IN_PROGRESS"),
    COMPLETED("COMPLETED"),
    CANCELLED("CANCELLED");

    fun label(s: BizStrings): String = when (this) {
        NEW -> s.statusNew
        IN_PROGRESS -> s.statusInProgress
        COMPLETED -> s.statusCompleted
        CANCELLED -> s.statusCancelled
    }

    companion object {
        fun fromWire(raw: String?): OrderStatus =
            entries.firstOrNull { it.wire == raw } ?: NEW
    }
}

enum class TransactionType(val wire: String) {
    INCOME("INCOME"),
    EXPENSE("EXPENSE");

    fun label(s: BizStrings): String = when (this) {
        INCOME -> s.filterIncome
        EXPENSE -> s.filterExpense
    }

    companion object {
        fun fromWire(raw: String?): TransactionType =
            entries.firstOrNull { it.wire == raw } ?: INCOME
    }
}

enum class PaymentMethod(val wire: String) {
    CASH("CASH"),
    CARD("CARD"),
    TRANSFER("TRANSFER"),
    OTHER("OTHER");

    fun label(s: BizStrings): String = when (this) {
        CASH -> s.methodCash
        CARD -> s.methodCard
        TRANSFER -> s.methodTransfer
        OTHER -> s.methodOther
    }

    companion object {
        fun fromWire(raw: String?): PaymentMethod =
            entries.firstOrNull { it.wire == raw } ?: CASH
    }
}

enum class ReminderType(val wire: String) {
    ORDER_DUE("ORDER_DUE"),
    CUSTOMER_FOLLOW_UP("CUSTOMER_FOLLOW_UP"),
    PAYMENT_DUE("PAYMENT_DUE");

    fun label(s: BizStrings): String = when (this) {
        ORDER_DUE -> s.reminderOrderDue
        CUSTOMER_FOLLOW_UP -> s.reminderCustomerFollowUp
        PAYMENT_DUE -> s.reminderPaymentDue
    }

    companion object {
        fun fromWire(raw: String?): ReminderType =
            entries.firstOrNull { it.wire == raw } ?: ORDER_DUE
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    val photoUrl: String? = null,
    val preferredLanguage: String = "uz",
    val activeBusinessId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Business(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val name: String = "",
    val businessType: String = BusinessType.OTHER.wire,
    val phone: String = "",
    val currency: String = CurrencyCode.UZS.wire,
    val language: String = "uz",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Membership(
    @DocumentId val id: String = "",
    val businessId: String = "",
    val userId: String = "",
    val role: String = "OWNER",
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Customer(
    @DocumentId val id: String = "",
    val businessId: String = "",
    val ownerId: String = "",
    val name: String = "",
    val phone: String = "",
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Order(
    @DocumentId val id: String = "",
    val businessId: String = "",
    val ownerId: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val serviceName: String = "",
    val unitPrice: Double = 0.0,
    val quantity: Long = 1L,
    val totalAmount: Double = 0.0,
    val paidAmount: Double = 0.0,
    val remainingAmount: Double = 0.0,
    val status: String = OrderStatus.NEW.wire,
    val orderDateMillis: Long = 0L,
    val dueDateMillis: Long = 0L,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun orderStatus(): OrderStatus = OrderStatus.fromWire(status)
}

@Keep
@IgnoreExtraProperties
data class FinanceTransaction(
    @DocumentId val id: String = "",
    val businessId: String = "",
    val ownerId: String = "",
    val type: String = TransactionType.INCOME.wire,
    val amount: Double = 0.0,
    val paymentMethod: String = PaymentMethod.CASH.wire,
    val transactionDateMillis: Long = 0L,
    val orderId: String? = null,
    val orderTitle: String? = null,
    val customerName: String? = null,
    val category: String? = null,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun txType(): TransactionType = TransactionType.fromWire(type)
    fun method(): PaymentMethod = PaymentMethod.fromWire(paymentMethod)
}

@Keep
@IgnoreExtraProperties
data class Reminder(
    @DocumentId val id: String = "",
    val businessId: String = "",
    val ownerId: String = "",
    val type: String = ReminderType.ORDER_DUE.wire,
    val title: String = "",
    val notes: String? = null,
    val remindAtMillis: Long = 0L,
    val completed: Boolean = false,
    val orderId: String? = null,
    val customerId: String? = null,
    val customerName: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun reminderType(): ReminderType = ReminderType.fromWire(type)
}

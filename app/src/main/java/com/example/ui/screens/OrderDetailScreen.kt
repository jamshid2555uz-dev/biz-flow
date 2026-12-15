package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.localization.AppLanguage
import com.example.localization.LocalStrings
import com.example.model.FinanceTransaction
import com.example.model.Order
import com.example.model.OrderStatus
import com.example.model.PaymentMethod
import com.example.ui.components.BizCard
import com.example.ui.components.OrderStatusBadge
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.OnAmberContainer
import com.example.ui.theme.OnCrimsonContainer
import com.example.util.BizFormatters

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun OrderDetailScreen(
    order: Order,
    linkedTransactions: List<FinanceTransaction>,
    currency: String,
    language: AppLanguage,
    onBack: () -> Unit,
    onUpdateStatus: (OrderStatus) -> Unit,
    onRecordPayment: (amount: Double, method: PaymentMethod, dateMillis: Long, notes: String?) -> Unit,
    onAddReminder: () -> Unit
) {
    val s = LocalStrings.current
    val currentStatus = order.orderStatus()
    var showPaymentDialog by remember { mutableStateOf(false) }
    var showCancelConfirm by remember { mutableStateOf(false) }

    BackHandler(onBack = onBack)

    if (showPaymentDialog) {
        RecordPaymentDialog(
            order = order,
            currency = currency,
            language = language,
            onDismiss = { showPaymentDialog = false },
            onConfirm = { amt, method, dateMillis, notes ->
                showPaymentDialog = false
                onRecordPayment(amt, method, dateMillis, notes)
            }
        )
    }

    if (showCancelConfirm) {
        AlertDialog(
            onDismissRequest = { showCancelConfirm = false },
            title = { Text(s.cancelOrderConfirmTitle) },
            text = { Text(s.cancelOrderConfirmMessage) },
            confirmButton = {
                Button(
                    onClick = {
                        showCancelConfirm = false
                        onUpdateStatus(OrderStatus.CANCELLED)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonError)
                ) {
                    Text(s.confirmAction)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCancelConfirm = false }) {
                    Text(s.cancelAction)
                }
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(s.orderDetailsTitle) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("order_detail_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = s.backButtonDesc)
                    }
                },
                actions = {
                    IconButton(onClick = onAddReminder, modifier = Modifier.testTag("order_add_reminder")) {
                        Icon(Icons.Filled.NotificationsActive, contentDescription = s.addReminderTitle)
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                BizCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = order.serviceName,
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier.weight(1f)
                            )
                            OrderStatusBadge(status = currentStatus)
                        }
                        Text(
                            text = "${s.selectCustomerLabel}: ${order.customerName}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${s.orderDateLabel}: ${BizFormatters.formatDate(order.orderDateMillis, language)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${s.dueDateLabel}: ${BizFormatters.formatDate(order.dueDateMillis, language)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (!order.notes.isNullOrBlank()) {
                            Text(
                                text = "${s.notesLabel}: ${order.notes}",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }

            // Financial Breakdown
            item {
                BizCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SummaryRow(
                            label = "${s.unitPriceLabel} × ${order.quantity}",
                            value = BizFormatters.formatMoney(order.totalAmount, currency, language)
                        )
                        SummaryRow(
                            label = s.paidAmountLabel,
                            value = BizFormatters.formatMoney(order.paidAmount, currency, language),
                            valueColor = EmeraldSuccess
                        )
                        SummaryRow(
                            label = s.remainingDebtLabel,
                            value = BizFormatters.formatMoney(order.remainingAmount, currency, language),
                            valueColor = if (order.remainingAmount > 0) CrimsonError else EmeraldSuccess
                        )

                        if (order.remainingAmount > 0.0 && currentStatus != OrderStatus.CANCELLED) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Button(
                                onClick = { showPaymentDialog = true },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().testTag("record_order_payment_button")
                            ) {
                                Icon(Icons.Filled.Payments, contentDescription = null)
                                Text("  ${s.recordPaymentButton}")
                            }
                        }
                    }
                }
            }

            // Status Controls
            item {
                when (currentStatus) {
                    OrderStatus.CANCELLED -> {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = CrimsonContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = s.orderLockedCancelledHint,
                                style = MaterialTheme.typography.bodyMedium,
                                color = OnCrimsonContainer,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }

                    OrderStatus.COMPLETED -> {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = AmberContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = s.orderCompletedPaymentOnlyHint,
                                style = MaterialTheme.typography.bodyMedium,
                                color = OnAmberContainer,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }

                    OrderStatus.NEW, OrderStatus.IN_PROGRESS -> {
                        BizCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(s.changeStatusLabel, style = MaterialTheme.typography.titleSmall)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(OrderStatus.NEW, OrderStatus.IN_PROGRESS, OrderStatus.COMPLETED).forEach { target ->
                                        FilterChip(
                                            selected = currentStatus == target,
                                            onClick = {
                                                if (currentStatus != target) onUpdateStatus(target)
                                            },
                                            label = { Text(target.label(s)) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                                selectedLabelColor = Color.White
                                            )
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = { showCancelConfirm = true },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonError),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().testTag("cancel_order_button")
                                ) {
                                    Text(s.cancelOrderButton)
                                }
                            }
                        }
                    }
                }
            }

            // Linked Payments
            item {
                Text(s.linkedPaymentsTitle, style = MaterialTheme.typography.titleMedium)
            }

            if (linkedTransactions.isEmpty()) {
                item {
                    BizCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = s.noLinkedPayments,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(linkedTransactions, key = { it.id }) { tx ->
                    BizCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(tx.method().label(s), style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = BizFormatters.formatDateTime(tx.transactionDateMillis, language),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "+${BizFormatters.formatMoney(tx.amount, currency, language)}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldSuccess
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onBackground
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = valueColor
        )
    }
}

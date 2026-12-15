package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.RemoveCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.localization.AppLanguage
import com.example.localization.LocalStrings
import com.example.model.FinanceTransaction
import com.example.model.Order
import com.example.model.OrderStatus
import com.example.model.PaymentMethod
import com.example.model.TransactionType
import com.example.model.UiState
import com.example.ui.components.BizCard
import com.example.ui.components.BizDatePickerDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingStateView
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.SkyContainer
import com.example.ui.viewmodel.DashboardMetrics
import com.example.util.BizFormatters

@Composable
fun FinanceScreen(
    transactionsState: UiState<List<FinanceTransaction>>,
    orders: List<Order>,
    metrics: DashboardMetrics,
    currency: String,
    language: AppLanguage,
    onAddTransaction: (TransactionType) -> Unit,
    onRecordOrderPayment: (order: Order, amount: Double, method: PaymentMethod, dateMillis: Long, notes: String?) -> Unit
) {
    val s = LocalStrings.current
    var isMonthly by remember { mutableStateOf(false) }
    var filterType by remember { mutableStateOf<TransactionType?>(null) }
    var collectingForOrder by remember { mutableStateOf<Order?>(null) }

    val debtOrders = remember(orders) {
        orders.filter { it.orderStatus() != OrderStatus.CANCELLED && it.remainingAmount > 0.0 }
    }

    collectingForOrder?.let { targetOrder ->
        RecordPaymentDialog(
            order = targetOrder,
            currency = currency,
            language = language,
            onDismiss = { collectingForOrder = null },
            onConfirm = { amt, method, dateMillis, notes ->
                collectingForOrder = null
                onRecordOrderPayment(targetOrder, amt, method, dateMillis, notes)
            }
        )
    }

    val periodIncome = if (isMonthly) metrics.monthIncome else metrics.todayIncome
    val periodExpense = if (isMonthly) metrics.monthExpense else metrics.todayExpense
    val periodNet = if (isMonthly) metrics.monthNetCashFlow else metrics.todayNetCashFlow

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = s.financeTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // Daily vs Monthly Toggle
        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = !isMonthly,
                    onClick = { isMonthly = false },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    modifier = Modifier.testTag("finance_daily_tab")
                ) {
                    Text(s.dailyReportTab)
                }
                SegmentedButton(
                    selected = isMonthly,
                    onClick = { isMonthly = true },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    modifier = Modifier.testTag("finance_monthly_tab")
                ) {
                    Text(s.monthlyReportTab)
                }
            }
        }

        // Report Summary Card
        item {
            BizCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(s.netCashFlow, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = BizFormatters.formatMoney(periodNet, currency, language),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (periodNet >= 0) EmeraldSuccess else CrimsonError
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = EmeraldContainer.copy(alpha = 0.6f),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(s.totalIncomeLabel, style = MaterialTheme.typography.labelSmall)
                                Text(
                                    text = BizFormatters.formatMoney(periodIncome, currency, language),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldSuccess
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CrimsonContainer.copy(alpha = 0.6f),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(s.totalExpenseLabel, style = MaterialTheme.typography.labelSmall)
                                Text(
                                    text = BizFormatters.formatMoney(periodExpense, currency, language),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = CrimsonError
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = s.cashflowAccountingHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Action Buttons
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { onAddTransaction(TransactionType.INCOME) },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).testTag("finance_add_income_button")
                ) {
                    Icon(Icons.Filled.AddCircle, contentDescription = null)
                    Text(" ${s.addIncomeAction}")
                }
                Button(
                    onClick = { onAddTransaction(TransactionType.EXPENSE) },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonError),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).testTag("finance_add_expense_button")
                ) {
                    Icon(Icons.Filled.RemoveCircle, contentDescription = null)
                    Text(" ${s.addExpenseAction}")
                }
            }
        }

        // Receivables Control Section
        item {
            Text(
                text = "${s.receivablesSectionTitle} (${debtOrders.size})",
                style = MaterialTheme.typography.titleMedium
            )
        }

        if (debtOrders.isEmpty()) {
            item {
                BizCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = s.noDebtsMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = EmeraldSuccess,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(debtOrders, key = { "debt_${it.id}" }) { order ->
                BizCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = order.customerName,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = order.serviceName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${s.remainingDebtLabel}: ${BizFormatters.formatMoney(order.remainingAmount, currency, language)}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = CrimsonError
                            )
                        }
                        OutlinedButton(
                            onClick = { collectingForOrder = order },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("collect_debt_button_${order.id}")
                        ) {
                            Icon(Icons.Filled.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(" ${s.recordPaymentButton}")
                        }
                    }
                }
            }
        }

        // Cashflow History Header & Filter
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(s.cashflowHistoryTitle, style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = filterType == null,
                        onClick = { filterType = null },
                        label = { Text(s.filterAll) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = Color.White
                        )
                    )
                    FilterChip(
                        selected = filterType == TransactionType.INCOME,
                        onClick = { filterType = TransactionType.INCOME },
                        label = { Text(s.filterIncome) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldSuccess,
                            selectedLabelColor = Color.White
                        )
                    )
                    FilterChip(
                        selected = filterType == TransactionType.EXPENSE,
                        onClick = { filterType = TransactionType.EXPENSE },
                        label = { Text(s.filterExpense) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CrimsonError,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }

        when (transactionsState) {
            is UiState.Loading -> item { LoadingStateView() }
            is UiState.Error -> item { ErrorStateView(message = transactionsState.message) }
            is UiState.Success -> {
                val list = if (filterType == null) {
                    transactionsState.data
                } else {
                    transactionsState.data.filter { it.txType() == filterType }
                }
                if (list.isEmpty()) {
                    item {
                        EmptyStateView(
                            title = s.noTransactionsTitle,
                            subtitle = s.noTransactionsSubtitle
                        )
                    }
                } else {
                    items(list, key = { it.id }) { tx ->
                        val isIncome = tx.txType() == TransactionType.INCOME
                        BizCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(if (isIncome) EmeraldContainer else CrimsonContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isIncome) Icons.Filled.ArrowDownward else Icons.Filled.ArrowUpward,
                                        contentDescription = null,
                                        tint = if (isIncome) EmeraldSuccess else CrimsonError,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tx.orderTitle ?: tx.category ?: tx.txType().label(s),
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = buildString {
                                            append(tx.method().label(s))
                                            append(" • ")
                                            append(BizFormatters.formatDate(tx.transactionDateMillis, language))
                                            if (!tx.customerName.isNullOrBlank()) {
                                                append(" • ")
                                                append(tx.customerName)
                                            }
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (!tx.notes.isNullOrBlank()) {
                                        Text(
                                            text = tx.notes,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Text(
                                    text = (if (isIncome) "+" else "-") + BizFormatters.formatMoney(tx.amount, currency, language),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isIncome) EmeraldSuccess else CrimsonError
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TransactionEditorDialog(
    initialType: TransactionType,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onConfirm: (type: TransactionType, amount: Double, method: PaymentMethod, dateMillis: Long, category: String?, notes: String?) -> Unit
) {
    val s = LocalStrings.current
    var type by remember { mutableStateOf(initialType) }
    var amountText by remember { mutableStateOf("") }
    var method by remember { mutableStateOf(PaymentMethod.CASH) }
    var dateMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var category by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    if (showDatePicker) {
        BizDatePickerDialog(
            initialMillis = dateMillis,
            onDateSelected = { dateMillis = it },
            onDismiss = { showDatePicker = false }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (type == TransactionType.INCOME) s.addIncomeTitle else s.addExpenseTitle)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = type == TransactionType.INCOME,
                        onClick = { type = TransactionType.INCOME },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                    ) {
                        Text(s.addIncomeAction)
                    }
                    SegmentedButton(
                        selected = type == TransactionType.EXPENSE,
                        onClick = { type = TransactionType.EXPENSE },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                    ) {
                        Text(s.addExpenseAction)
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; errorText = null },
                    label = { Text(s.amountLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("tx_amount_input")
                )

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PaymentMethod.entries.forEach { m ->
                        FilterChip(
                            selected = method == m,
                            onClick = { method = m },
                            label = { Text(m.label(s)) }
                        )
                    }
                }

                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("${s.dateLabel}: ${BizFormatters.formatDate(dateMillis, language)}")
                }

                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text(s.categoryLabel) },
                    placeholder = { Text(s.categoryHint) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(s.notesLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorText != null) {
                    Text(
                        text = errorText.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.replace(',', '.').toDoubleOrNull()
                    if (amt == null || amt <= 0.0) {
                        errorText = s.validationPositiveAmount
                    } else {
                        onConfirm(
                            type,
                            amt,
                            method,
                            dateMillis,
                            category.trim().takeIf { it.isNotEmpty() },
                            notes.trim().takeIf { it.isNotEmpty() }
                        )
                    }
                },
                modifier = Modifier.testTag("save_tx_button")
            ) {
                Text(s.saveAction)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(s.cancelAction)
            }
        }
    )
}

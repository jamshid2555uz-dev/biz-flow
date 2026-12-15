package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.localization.AppLanguage
import com.example.localization.LocalStrings
import com.example.model.Customer
import com.example.model.Order
import com.example.model.PaymentMethod
import com.example.ui.components.BizCard
import com.example.ui.components.BizDatePickerDialog
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.SkyContainer
import com.example.util.BizFormatters

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreateOrderSheet(
    customers: List<Customer>,
    currency: String,
    language: AppLanguage,
    preselectedCustomerId: String? = null,
    onDismiss: () -> Unit,
    onSubmit: (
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
    ) -> Unit
) {
    val s = LocalStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var useNewCustomer by remember { mutableStateOf(customers.isEmpty()) }
    var selectedCustomer by remember {
        mutableStateOf(
            customers.firstOrNull { it.id == preselectedCustomerId } ?: customers.firstOrNull()
        )
    }
    var customerDropdownExpanded by remember { mutableStateOf(false) }

    var newCustomerName by remember { mutableStateOf("") }
    var newCustomerPhone by remember { mutableStateOf("+998") }
    var serviceName by remember { mutableStateOf("") }
    var unitPriceText by remember { mutableStateOf("") }
    var quantityText by remember { mutableStateOf("1") }
    var paidAmountText by remember { mutableStateOf("0") }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var orderDateMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var dueDateMillis by remember { mutableStateOf(BizFormatters.defaultDueDateMillis()) }
    var notes by remember { mutableStateOf("") }

    var showOrderDatePicker by remember { mutableStateOf(false) }
    var showDueDatePicker by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val unitPrice = unitPriceText.replace(',', '.').toDoubleOrNull() ?: 0.0
    val quantity = quantityText.toLongOrNull() ?: 1L
    val totalAmount = BizFormatters.roundCurrency((unitPrice * quantity).coerceAtLeast(0.0))
    val paidAmount = paidAmountText.replace(',', '.').toDoubleOrNull() ?: 0.0
    val remaining = BizFormatters.roundCurrency((totalAmount - paidAmount).coerceAtLeast(0.0))

    if (showOrderDatePicker) {
        BizDatePickerDialog(
            initialMillis = orderDateMillis,
            onDateSelected = { orderDateMillis = it },
            onDismiss = { showOrderDatePicker = false }
        )
    }
    if (showDueDatePicker) {
        BizDatePickerDialog(
            initialMillis = dueDateMillis,
            onDateSelected = { dueDateMillis = it },
            onDismiss = { showDueDatePicker = false }
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = s.createOrder,
                style = MaterialTheme.typography.headlineSmall
            )

            if (customers.isNotEmpty()) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = !useNewCustomer,
                        onClick = { useNewCustomer = false; errorText = null },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                    ) {
                        Text(s.existingCustomerTab)
                    }
                    SegmentedButton(
                        selected = useNewCustomer,
                        onClick = { useNewCustomer = true; errorText = null },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                    ) {
                        Text(s.newCustomerTab)
                    }
                }
            }

            if (!useNewCustomer && customers.isNotEmpty()) {
                ExposedDropdownMenuBox(
                    expanded = customerDropdownExpanded,
                    onExpandedChange = { customerDropdownExpanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedCustomer?.let { "${it.name} (${it.phone})" } ?: "",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(s.selectCustomerLabel) },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = customerDropdownExpanded)
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = customerDropdownExpanded,
                        onDismissRequest = { customerDropdownExpanded = false }
                    ) {
                        customers.forEach { cust ->
                            DropdownMenuItem(
                                text = { Text("${cust.name} • ${cust.phone}") },
                                onClick = {
                                    selectedCustomer = cust
                                    customerDropdownExpanded = false
                                }
                            )
                        }
                    }
                }
            } else {
                OutlinedTextField(
                    value = newCustomerName,
                    onValueChange = { newCustomerName = it; errorText = null },
                    label = { Text(s.customerNameLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("order_new_customer_name")
                )
                OutlinedTextField(
                    value = newCustomerPhone,
                    onValueChange = { newCustomerPhone = it; errorText = null },
                    label = { Text(s.customerPhoneLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("order_new_customer_phone")
                )
            }

            OutlinedTextField(
                value = serviceName,
                onValueChange = { serviceName = it; errorText = null },
                label = { Text(s.serviceNameLabel) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("order_service_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = unitPriceText,
                    onValueChange = { unitPriceText = it; errorText = null },
                    label = { Text(s.unitPriceLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1.4f).testTag("order_price_input")
                )
                OutlinedTextField(
                    value = quantityText,
                    onValueChange = { quantityText = it.filter { ch -> ch.isDigit() }; errorText = null },
                    label = { Text(s.quantityLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(0.8f).testTag("order_quantity_input")
                )
            }

            // Live Total & Remaining Summary
            BizCard(containerColor = SkyContainer.copy(alpha = 0.55f), borderColor = Color.Transparent) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(s.totalAmountLabel, style = MaterialTheme.typography.labelSmall)
                        Text(
                            text = BizFormatters.formatMoney(totalAmount, currency, language),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column(horizontalAlignment = androidx.compose.ui.Alignment.End) {
                        Text(s.remainingDebtLabel, style = MaterialTheme.typography.labelSmall)
                        Text(
                            text = BizFormatters.formatMoney(remaining, currency, language),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (remaining > 0) MaterialTheme.colorScheme.error else EmeraldSuccess
                        )
                    }
                }
            }

            OutlinedTextField(
                value = paidAmountText,
                onValueChange = { paidAmountText = it; errorText = null },
                label = { Text(s.paidAmountLabel) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("order_paid_input")
            )

            if (paidAmount > 0.0) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(s.initialPaymentMethodLabel, style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PaymentMethod.entries.forEach { m ->
                            FilterChip(
                                selected = paymentMethod == m,
                                onClick = { paymentMethod = m },
                                label = { Text(m.label(s)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { showOrderDatePicker = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.CalendarToday, contentDescription = null)
                    Text(
                        text = " ${BizFormatters.formatDate(orderDateMillis, language)}",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                OutlinedButton(
                    onClick = { showDueDatePicker = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.CalendarToday, contentDescription = null)
                    Text(
                        text = " ${BizFormatters.formatDate(dueDateMillis, language)}",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(s.notesLabel) },
                maxLines = 3,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            if (errorText != null) {
                Text(
                    text = errorText.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = {
                    val price = unitPriceText.replace(',', '.').toDoubleOrNull()
                    val qty = quantityText.toLongOrNull()
                    val paid = paidAmountText.replace(',', '.').toDoubleOrNull() ?: 0.0
                    when {
                        !useNewCustomer && selectedCustomer == null -> errorText = s.validationSelectCustomer
                        useNewCustomer && newCustomerName.trim().isEmpty() -> errorText = s.validationCustomerName
                        useNewCustomer && newCustomerPhone.trim().length < 3 -> errorText = s.validationPhone
                        serviceName.trim().isEmpty() -> errorText = s.validationServiceName
                        price == null || price < 0.0 -> errorText = s.validationPrice
                        qty == null || qty < 1L -> errorText = s.validationQuantity
                        paid < 0.0 || paid > (price * qty) + 0.01 -> errorText = s.validationPaidExceedsTotal
                        else -> onSubmit(
                            if (useNewCustomer) null else selectedCustomer,
                            if (useNewCustomer) newCustomerName.trim() else null,
                            if (useNewCustomer) newCustomerPhone.trim() else null,
                            serviceName.trim(),
                            price,
                            qty,
                            paid,
                            paymentMethod,
                            orderDateMillis,
                            dueDateMillis,
                            notes.trim().takeIf { it.isNotEmpty() }
                        )
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_order_button")
            ) {
                Text(s.saveAction)
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecordPaymentDialog(
    order: Order,
    currency: String,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onConfirm: (amount: Double, method: PaymentMethod, dateMillis: Long, notes: String?) -> Unit
) {
    val s = LocalStrings.current
    var amountText by remember { mutableStateOf(order.remainingAmount.toLong().toString()) }
    var method by remember { mutableStateOf(PaymentMethod.CASH) }
    var dateMillis by remember { mutableStateOf(System.currentTimeMillis()) }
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
        title = { Text(s.collectPaymentTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${order.customerName} • ${s.remainingDebtLabel}: ${
                        BizFormatters.formatMoney(order.remainingAmount, currency, language)
                    }",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; errorText = null },
                    label = { Text(s.paymentAmountLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("payment_amount_input")
                )

                TextButton(
                    onClick = {
                        amountText = if (order.remainingAmount % 1.0 == 0.0) {
                            order.remainingAmount.toLong().toString()
                        } else {
                            order.remainingAmount.toString()
                        }
                    }
                ) {
                    Text(s.collectFullButton)
                }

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
                    when {
                        amt == null || amt <= 0.0 -> errorText = s.validationPositiveAmount
                        amt > order.remainingAmount + 0.01 -> errorText = s.validationPaymentExceedsDebt
                        else -> onConfirm(amt, method, dateMillis, notes.trim().takeIf { it.isNotEmpty() })
                    }
                },
                modifier = Modifier.testTag("confirm_payment_button")
            ) {
                Text(s.confirmAction)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(s.cancelAction)
            }
        }
    )
}

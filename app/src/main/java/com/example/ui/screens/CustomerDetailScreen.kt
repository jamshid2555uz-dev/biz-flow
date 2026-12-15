package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.localization.AppLanguage
import com.example.localization.LocalStrings
import com.example.model.Customer
import com.example.model.Order
import com.example.model.OrderStatus
import com.example.ui.components.BizCard
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.util.BizFormatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerDetailScreen(
    customer: Customer,
    customerOrders: List<Order>,
    currency: String,
    language: AppLanguage,
    onBack: () -> Unit,
    onEditCustomer: (name: String, phone: String, notes: String?) -> Unit,
    onOpenOrder: (String) -> Unit,
    onNewOrderForCustomer: () -> Unit,
    onAddReminderForCustomer: () -> Unit
) {
    val s = LocalStrings.current
    var showEditDialog by remember { mutableStateOf(false) }

    val totalSpent = customerOrders
        .filter { it.orderStatus() != OrderStatus.CANCELLED }
        .sumOf { it.totalAmount }
    val totalDebt = customerOrders
        .filter { it.orderStatus() != OrderStatus.CANCELLED }
        .sumOf { it.remainingAmount }

    BackHandler(onBack = onBack)

    if (showEditDialog) {
        CustomerEditorDialog(
            initialCustomer = customer,
            onDismiss = { showEditDialog = false },
            onSave = { name, phone, notes ->
                showEditDialog = false
                onEditCustomer(name, phone, notes)
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(customer.name) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("customer_detail_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = s.backButtonDesc)
                    }
                },
                actions = {
                    IconButton(onClick = { showEditDialog = true }, modifier = Modifier.testTag("edit_customer_button")) {
                        Icon(Icons.Filled.Edit, contentDescription = s.editCustomer)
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
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = customer.phone,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (!customer.notes.isNullOrBlank()) {
                            Text(
                                text = customer.notes,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(s.totalAmountLabel, style = MaterialTheme.typography.labelSmall)
                                Text(
                                    text = BizFormatters.formatMoney(totalSpent, currency, language),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column(horizontalAlignment = androidx.compose.ui.Alignment.End) {
                                Text(s.debtLabel, style = MaterialTheme.typography.labelSmall)
                                Text(
                                    text = BizFormatters.formatMoney(totalDebt, currency, language),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (totalDebt > 0) CrimsonError else EmeraldSuccess
                                )
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onNewOrderForCustomer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).testTag("customer_new_order_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Text(" ${s.createOrder}")
                    }
                    OutlinedButton(
                        onClick = onAddReminderForCustomer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).testTag("customer_add_reminder_button")
                    ) {
                        Icon(Icons.Filled.NotificationsActive, contentDescription = null)
                        Text(" ${s.addReminderAction}")
                    }
                }
            }

            item {
                Text(
                    text = "${s.customerOrderHistory} (${customerOrders.size})",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            if (customerOrders.isEmpty()) {
                item {
                    BizCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = s.noOrdersTitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(customerOrders, key = { it.id }) { order ->
                    OrderListCard(
                        order = order,
                        currency = currency,
                        language = language,
                        onClick = { onOpenOrder(order.id) }
                    )
                }
            }
        }
    }
}

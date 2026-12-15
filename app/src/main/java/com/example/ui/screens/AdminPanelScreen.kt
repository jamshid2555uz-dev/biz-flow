package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.localization.AppLanguage
import com.example.localization.LocalStrings
import com.example.model.Business
import com.example.model.BusinessType
import com.example.model.CurrencyCode
import com.example.model.OrderStatus
import com.example.model.UserProfile
import com.example.ui.components.BizCard
import com.example.ui.components.OrderStatusBadge
import com.example.ui.components.OwnershipSupportCard
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.OnAmberContainer
import com.example.ui.theme.OnCrimsonContainer
import com.example.ui.theme.OnEmeraldContainer
import com.example.ui.theme.OnSkyContainer
import com.example.ui.theme.SkyContainer
import com.example.ui.viewmodel.AdminAuditMetrics
import com.example.util.BizFormatters

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdminPanelScreen(
    activeBusiness: Business,
    allBusinesses: List<Business>,
    userProfile: UserProfile?,
    fallbackName: String?,
    fallbackEmail: String?,
    isOnline: Boolean,
    auditMetrics: AdminAuditMetrics,
    language: AppLanguage,
    onBack: () -> Unit,
    onSwitchBusiness: (String) -> Unit,
    onCreateBusiness: (name: String, type: BusinessType, phone: String, currency: CurrencyCode) -> Unit,
    onOpenOrder: (String) -> Unit
) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val currency = activeBusiness.currency
    var showAddBusinessDialog by remember { mutableStateOf(false) }

    BackHandler(onBack = onBack)

    fun shareBusinessReport() {
        val report = buildString {
            appendLine("=== ${s.appName} — ${activeBusiness.name} ===")
            appendLine("${s.businessTypeLabel}: ${BusinessType.fromWire(activeBusiness.businessType).label(s)}")
            appendLine("${s.totalIncomeLabel}: ${BizFormatters.formatMoney(auditMetrics.allTimeIncome, currency, language)}")
            appendLine("${s.totalExpenseLabel}: ${BizFormatters.formatMoney(auditMetrics.allTimeExpense, currency, language)}")
            appendLine("${s.netCashFlow}: ${BizFormatters.formatMoney(auditMetrics.allTimeNet, currency, language)}")
            appendLine("${s.customerReceivables}: ${BizFormatters.formatMoney(auditMetrics.totalReceivables, currency, language)}")
            appendLine("${s.totalOrders}: ${auditMetrics.newOrdersCount + auditMetrics.inProgressOrdersCount + auditMetrics.completedOrdersCount + auditMetrics.cancelledOrdersCount}")
            appendLine("  - ${s.statusNew}: ${auditMetrics.newOrdersCount}")
            appendLine("  - ${s.statusInProgress}: ${auditMetrics.inProgressOrdersCount}")
            appendLine("  - ${s.statusCompleted}: ${auditMetrics.completedOrdersCount}")
            appendLine("  - ${s.statusCancelled}: ${auditMetrics.cancelledOrdersCount}")
            appendLine("${s.adminCustomersCountLabel}: ${auditMetrics.totalCustomersCount}")
            appendLine("${s.adminOverdueOrdersTitle}: ${auditMetrics.overdueOrders.size}")
            appendLine()
            appendLine("${s.ownershipCreatorLabel}: ${s.ownershipCreatorName}")
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, s.adminExportReportSubject)
            putExtra(Intent.EXTRA_TEXT, report)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, s.adminExportReportButton))
        }
    }

    if (showAddBusinessDialog) {
        AddWorkspaceDialog(
            onDismiss = { showAddBusinessDialog = false },
            onSave = { name, type, phone, cur ->
                showAddBusinessDialog = false
                onCreateBusiness(name, type, phone, cur)
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AdminPanelSettings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(s.adminPanelTitle)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("admin_panel_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = s.backButtonDesc)
                    }
                },
                actions = {
                    IconButton(
                        onClick = { shareBusinessReport() },
                        modifier = Modifier.testTag("admin_share_top_button")
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = s.adminExportReportButton)
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. System & 24/7 Health Card
            item {
                BizCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = s.adminSystemHealthTitle,
                            style = MaterialTheme.typography.titleMedium
                        )

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isOnline) EmeraldContainer else AmberContainer
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (isOnline) Icons.Filled.CloudDone else Icons.Filled.CloudOff,
                                    contentDescription = null,
                                    tint = if (isOnline) EmeraldSuccess else AmberWarning,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (isOnline) s.statusOnline247 else s.statusOffline247,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isOnline) OnEmeraldContainer else OnAmberContainer
                                )
                            }
                        }

                        val adminName = userProfile?.displayName?.ifBlank { null } ?: fallbackName ?: "Owner"
                        val adminEmail = userProfile?.email?.ifBlank { null } ?: fallbackEmail.orEmpty()
                        AdminRow(s.adminActiveSessionLabel, if (adminEmail.isNotBlank()) "$adminName ($adminEmail)" else adminName)
                        AdminRow(s.adminCacheEngineLabel, s.adminCacheEngineValue)
                        AdminRow(s.adminSyncModeLabel, if (isOnline) "Cloud + Local 24/7" else "Offline Cache 24/7")
                    }
                }
            }

            // 2. Multi-Business Workspaces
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Storefront,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = s.adminWorkspacesTitle,
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            TextButton(
                                onClick = { showAddBusinessDialog = true },
                                modifier = Modifier.testTag("admin_add_business_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text(" ${s.adminAddWorkspaceButton}")
                            }
                        }

                        allBusinesses.forEach { biz ->
                            val isActive = biz.id == activeBusiness.id
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isActive) SkyContainer else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(
                                    1.dp,
                                    if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = biz.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${BusinessType.fromWire(biz.businessType).label(s)} • ${biz.currency}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (isActive) {
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = MaterialTheme.colorScheme.primary
                                        ) {
                                            Text(
                                                text = s.adminActiveBadge,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    } else {
                                        OutlinedButton(
                                            onClick = { onSwitchBusiness(biz.id) },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.testTag("switch_business_${biz.id}")
                                        ) {
                                            Text(s.adminSwitchAction)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. All-Time Audit KPIs
            item {
                BizCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Assessment,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = s.adminAllTimeAuditTitle,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }

                        AdminRow(
                            s.totalIncomeLabel,
                            BizFormatters.formatMoney(auditMetrics.allTimeIncome, currency, language),
                            EmeraldSuccess
                        )
                        AdminRow(
                            s.totalExpenseLabel,
                            BizFormatters.formatMoney(auditMetrics.allTimeExpense, currency, language),
                            CrimsonError
                        )
                        AdminRow(
                            s.netCashFlow,
                            BizFormatters.formatMoney(auditMetrics.allTimeNet, currency, language),
                            if (auditMetrics.allTimeNet >= 0) EmeraldSuccess else CrimsonError
                        )
                        AdminRow(
                            s.customerReceivables,
                            BizFormatters.formatMoney(auditMetrics.totalReceivables, currency, language),
                            if (auditMetrics.totalReceivables > 0) CrimsonError else EmeraldSuccess
                        )
                        AdminRow(s.adminCustomersCountLabel, "${auditMetrics.totalCustomersCount}")
                        AdminRow(s.adminActiveRemindersLabel, "${auditMetrics.activeRemindersCount}")

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AuditCountPill(s.statusNew, auditMetrics.newOrdersCount, SkyContainer, OnSkyContainer)
                            AuditCountPill(s.statusInProgress, auditMetrics.inProgressOrdersCount, AmberContainer, OnAmberContainer)
                            AuditCountPill(s.statusCompleted, auditMetrics.completedOrdersCount, EmeraldContainer, OnEmeraldContainer)
                            AuditCountPill(s.statusCancelled, auditMetrics.cancelledOrdersCount, CrimsonContainer, OnCrimsonContainer)
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Button(
                            onClick = { shareBusinessReport() },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_export_report_button")
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(s.adminExportReportButton)
                        }
                    }
                }
            }

            // 4. Overdue Orders Queue
            item {
                BizCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Warning,
                                contentDescription = null,
                                tint = if (auditMetrics.overdueOrders.isNotEmpty()) CrimsonError else EmeraldSuccess
                            )
                            Text(
                                text = "${s.adminOverdueOrdersTitle} (${auditMetrics.overdueOrders.size})",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }

                        if (auditMetrics.overdueOrders.isEmpty()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = EmeraldSuccess,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = s.adminNoOverdueOrders,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            auditMetrics.overdueOrders.take(8).forEach { order ->
                                Surface(
                                    onClick = { onOpenOrder(order.id) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = CrimsonContainer
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${order.customerName} — ${order.serviceName}",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = OnCrimsonContainer,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${s.dueDateLabel}: ${BizFormatters.formatDate(order.dueDateMillis, language)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = OnCrimsonContainer.copy(alpha = 0.85f)
                                            )
                                        }
                                        OrderStatusBadge(status = order.orderStatus())
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. Unpaid Orders Queue
            if (auditMetrics.unpaidOrders.isNotEmpty()) {
                item {
                    BizCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "${s.adminDebtorsQueueTitle} (${auditMetrics.unpaidOrders.size})",
                                style = MaterialTheme.typography.titleMedium
                            )
                            auditMetrics.unpaidOrders.take(8).forEach { order ->
                                Surface(
                                    onClick = { onOpenOrder(order.id) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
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
                                        }
                                        Text(
                                            text = BizFormatters.formatMoney(order.remainingAmount, currency, language),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = CrimsonError
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 6. Ownership & Support Card
            item {
                OwnershipSupportCard()
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun AdminRow(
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
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AuditCountPill(
    label: String,
    count: Int,
    bg: Color,
    fg: Color
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bg
    ) {
        Text(
            text = "$label: $count",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddWorkspaceDialog(
    onDismiss: () -> Unit,
    onSave: (name: String, type: BusinessType, phone: String, currency: CurrencyCode) -> Unit
) {
    val s = LocalStrings.current
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(BusinessType.RETAIL_SHOP) }
    var selectedCurrency by remember { mutableStateOf(CurrencyCode.UZS) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.adminAddWorkspaceButton) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorText = null },
                    label = { Text(s.businessNameLabel) },
                    placeholder = { Text(s.businessNameHint) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it; errorText = null },
                    label = { Text(s.businessPhoneLabel) },
                    placeholder = { Text(s.businessPhoneHint) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(s.businessTypeLabel, style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BusinessType.entries.forEach { t ->
                        FilterChip(
                            selected = selectedType == t,
                            onClick = { selectedType = t },
                            label = { Text(t.label(s)) }
                        )
                    }
                }
                Text(s.currencyLabel, style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CurrencyCode.entries.forEach { cur ->
                        FilterChip(
                            selected = selectedCurrency == cur,
                            onClick = { selectedCurrency = cur },
                            label = { Text(cur.wire) }
                        )
                    }
                }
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
                    if (name.trim().length < 2) {
                        errorText = s.validationBusinessName
                    } else {
                        onSave(name.trim(), selectedType, phone.trim(), selectedCurrency)
                    }
                }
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

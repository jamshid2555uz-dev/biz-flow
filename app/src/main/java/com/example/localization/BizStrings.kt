package com.example.localization

interface BizStrings {
    val appName: String
    val tagline: String

    // Bottom Navigation & Sections
    val navHome: String
    val navOrders: String
    val navCustomers: String
    val navFinance: String
    val navSettings: String
    val remindersTitle: String

    // Auth Screen
    val authWelcomeTitle: String
    val authWelcomeSubtitle: String
    val authFeatureOrders: String
    val authFeatureFinance: String
    val authFeatureSync: String
    val signInWithGoogle: String
    val signingIn: String
    val authCancelledMessage: String
    val authErrorPrefix: String

    // Business Onboarding
    val onboardingTitle: String
    val onboardingSubtitle: String
    val businessNameLabel: String
    val businessNameHint: String
    val businessTypeLabel: String
    val businessPhoneLabel: String
    val businessPhoneHint: String
    val currencyLabel: String
    val languageLabel: String
    val createBusinessButton: String
    val validationBusinessName: String
    val validationPhone: String

    // Business Types
    val typeRetailShop: String
    val typeCleaning: String
    val typeBarbershop: String
    val typeBeautySalon: String
    val typeWorkshop: String
    val typeTutoring: String
    val typeFreelance: String
    val typeOther: String

    // Dashboard
    val todayIncome: String
    val todayExpense: String
    val netCashFlow: String
    val totalOrders: String
    val inProgressOrders: String
    val completedOrders: String
    val customerReceivables: String
    val recentActivities: String
    val upcomingReminders: String
    val seeAll: String
    val quickActions: String
    val newOrderAction: String
    val addIncomeAction: String
    val addExpenseAction: String
    val addReminderAction: String
    val noRecentActivities: String
    val noUpcomingReminders: String

    // Customers
    val customersTitle: String
    val searchCustomersHint: String
    val addCustomer: String
    val editCustomer: String
    val customerNameLabel: String
    val customerPhoneLabel: String
    val notesLabel: String
    val customerOrderHistory: String
    val noCustomersTitle: String
    val noCustomersSubtitle: String
    val validationCustomerName: String
    val debtLabel: String
    val ordersCountLabel: String

    // Orders
    val ordersTitle: String
    val searchOrdersHint: String
    val filterAll: String
    val statusNew: String
    val statusInProgress: String
    val statusCompleted: String
    val statusCancelled: String
    val createOrder: String
    val editOrder: String
    val selectCustomerLabel: String
    val existingCustomerTab: String
    val newCustomerTab: String
    val serviceNameLabel: String
    val unitPriceLabel: String
    val quantityLabel: String
    val totalAmountLabel: String
    val paidAmountLabel: String
    val remainingDebtLabel: String
    val orderDateLabel: String
    val dueDateLabel: String
    val initialPaymentMethodLabel: String
    val noOrdersTitle: String
    val noOrdersSubtitle: String
    val orderDetailsTitle: String
    val changeStatusLabel: String
    val recordPaymentButton: String
    val cancelOrderButton: String
    val cancelOrderConfirmTitle: String
    val cancelOrderConfirmMessage: String
    val confirmAction: String
    val cancelAction: String
    val saveAction: String
    val validationServiceName: String
    val validationPrice: String
    val validationQuantity: String
    val validationPaidExceedsTotal: String
    val validationSelectCustomer: String
    val linkedPaymentsTitle: String
    val noLinkedPayments: String
    val orderLockedCancelledHint: String
    val orderCompletedPaymentOnlyHint: String

    // Finance
    val financeTitle: String
    val dailyReportTab: String
    val monthlyReportTab: String
    val totalIncomeLabel: String
    val totalExpenseLabel: String
    val receivablesSectionTitle: String
    val cashflowHistoryTitle: String
    val cashflowAccountingHint: String
    val filterIncome: String
    val filterExpense: String
    val addIncomeTitle: String
    val addExpenseTitle: String
    val amountLabel: String
    val paymentMethodLabel: String
    val dateLabel: String
    val categoryLabel: String
    val categoryHint: String
    val methodCash: String
    val methodCard: String
    val methodTransfer: String
    val methodOther: String
    val collectPaymentTitle: String
    val collectFullButton: String
    val paymentAmountLabel: String
    val noTransactionsTitle: String
    val noTransactionsSubtitle: String
    val noDebtsMessage: String
    val validationPositiveAmount: String
    val validationPaymentExceedsDebt: String

    // Reminders
    val activeRemindersTab: String
    val completedRemindersTab: String
    val addReminderTitle: String
    val reminderTypeLabel: String
    val reminderTitleLabel: String
    val reminderTimeLabel: String
    val reminderOrderDue: String
    val reminderCustomerFollowUp: String
    val reminderPaymentDue: String
    val deleteReminderConfirmTitle: String
    val deleteReminderConfirmMessage: String
    val deleteAction: String
    val noRemindersTitle: String
    val noRemindersSubtitle: String
    val validationReminderTitle: String

    // Settings & 24/7 Sync
    val settingsTitle: String
    val profileSectionTitle: String
    val businessProfileTitle: String
    val editBusinessButton: String
    val appLanguageTitle: String
    val accountSectionTitle: String
    val signOutButton: String
    val signOutConfirmTitle: String
    val signOutConfirmMessage: String
    val offlineSyncBadge: String
    val statusOnline247: String
    val statusOffline247: String
    val offlineQueuedBanner: String

    // Admin Panel
    val adminPanelTitle: String
    val adminPanelSubtitle: String
    val openAdminPanelButton: String
    val adminSystemHealthTitle: String
    val adminActiveSessionLabel: String
    val adminCacheEngineLabel: String
    val adminCacheEngineValue: String
    val adminSyncModeLabel: String
    val adminWorkspacesTitle: String
    val adminActiveBadge: String
    val adminSwitchAction: String
    val adminAddWorkspaceButton: String
    val adminAllTimeAuditTitle: String
    val adminCustomersCountLabel: String
    val adminActiveRemindersLabel: String
    val adminOverdueOrdersTitle: String
    val adminNoOverdueOrders: String
    val adminDebtorsQueueTitle: String
    val adminExportReportButton: String
    val adminExportReportSubject: String

    // Ownership & Support
    val ownershipSectionTitle: String
    val ownershipCreatorLabel: String
    val ownershipCreatorName: String
    val ownershipNoticeTitle: String
    val ownershipExplanation: String
    val supportSectionSubtitle: String
    val supportEmailLabel: String
    val supportPhoneLabel: String
    val sendEmailAction: String
    val callPhoneAction: String

    // Common States & Feedback
    val loadingText: String
    val retryButton: String
    val errorGeneric: String
    val savedSuccess: String
    val paymentRecordedSuccess: String
    val statusUpdatedSuccess: String
    val reminderDeletedSuccess: String
    val backButtonDesc: String
    val closeButtonDesc: String
}

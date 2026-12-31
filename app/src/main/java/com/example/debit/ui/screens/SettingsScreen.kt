package com.example.debit.ui.screens

import android.Manifest
import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.debit.R
import com.example.debit.data.AppLanguage
import com.example.debit.data.AppThemeColor
import com.example.debit.data.ReminderTime
import com.example.debit.data.SettingsPreferences
import com.example.debit.receiver.DailyReminderReceiver
import com.example.debit.service.PaymentNotificationListenerService
import com.example.debit.ui.dialogs.CustomColorPickerDialog
import com.example.debit.ui.theme.DebitDesign
import com.example.debit.ui.theme.tabular
import com.example.debit.ui.utils.bouncyClickable
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    initialTotalBudget: Double,
    currentThemeColor: AppThemeColor,
    currentDarkMode: Boolean = false,
    currentLanguage: AppLanguage,
    currentBetaTestingEnabled: Boolean,
    currentGooglePayListenerEnabled: Boolean = false,
    currentDailyReminderEnabled: Boolean = false,
    reminderTimes: List<ReminderTime> = emptyList(),
    currentConfirmDeleteEnabled: Boolean = true,
    currentIncomeTrackingEnabled: Boolean = true,
    currentSearchEnabled: Boolean = true,
    currentSubscriptionEnabled: Boolean = true,
    currentMultiAccountEnabled: Boolean = true,
    currentModern3DUiEnabled: Boolean = true,
    currentDragDateReorderEnabled: Boolean = true,
    currentAutoBackupEnabled: Boolean = true,
    lastAutoBackupTime: Long,
    currentThemePaletteEnabled: Boolean = false,
    currentCustomColorHex: String? = null,
    isEmbedded: Boolean = false,
    onDailyReminderMasterChange: (Boolean) -> Unit = {},
    onAddReminderTime: (Int, Int) -> Unit = { _, _ -> },
    onDeleteReminderTime: (ReminderTime) -> Unit = {},
    onToggleReminderTime: (ReminderTime, Boolean) -> Unit = { _, _ -> },
    onConfirmDeleteChange: (Boolean) -> Unit = {},
    onDarkModeChange: (Boolean) -> Unit = {},
    onSaveSettings: (
        budgetLimit: Double,
        themeColor: AppThemeColor,
        language: AppLanguage,
        betaTestingEnabled: Boolean,
        googlePayListenerEnabled: Boolean,
        incomeTrackingEnabled: Boolean,
        searchEnabled: Boolean,
        subscriptionEnabled: Boolean,
        multiAccountEnabled: Boolean,
        modern3DUiEnabled: Boolean,
        dragDateReorderEnabled: Boolean,
        autoBackupEnabled: Boolean,
        themePaletteEnabled: Boolean,
        customColorHex: String?
    ) -> Unit,
    onExportReport: () -> Unit,
    onBackupToGoogleDrive: () -> Unit,
    onRestoreFromGoogleDrive: () -> Unit,
    onReplayOnboarding: () -> Unit = {},
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current

    if (!isEmbedded) {
        BackHandler {
            onDismissRequest()
        }
    }

    var budgetInput by remember {
        mutableStateOf(if (initialTotalBudget > 0) initialTotalBudget.toInt().toString() else "")
    }
    var selectedColor by remember(currentThemeColor) { mutableStateOf(currentThemeColor) }
    var selectedLanguage by remember { mutableStateOf(currentLanguage) }
    var betaTestingState by remember(currentBetaTestingEnabled) { mutableStateOf(currentBetaTestingEnabled) }
    var googlePayListenerState by remember(currentGooglePayListenerEnabled) { mutableStateOf(currentGooglePayListenerEnabled) }
    var dailyReminderState by remember(currentDailyReminderEnabled) { mutableStateOf(currentDailyReminderEnabled) }
    var confirmDeleteState by remember(currentConfirmDeleteEnabled) { mutableStateOf(currentConfirmDeleteEnabled) }
    var incomeTrackingState by remember(currentIncomeTrackingEnabled) { mutableStateOf(currentIncomeTrackingEnabled) }
    var searchState by remember(currentSearchEnabled) { mutableStateOf(currentSearchEnabled) }
    var subscriptionState by remember(currentSubscriptionEnabled) { mutableStateOf(currentSubscriptionEnabled) }
    var multiAccountState by remember(currentMultiAccountEnabled) { mutableStateOf(currentMultiAccountEnabled) }
    var modern3DUiState by remember(currentModern3DUiEnabled) { mutableStateOf(currentModern3DUiEnabled) }
    var dragDateReorderState by remember(currentDragDateReorderEnabled) { mutableStateOf(currentDragDateReorderEnabled) }
    var autoBackupState by remember(currentAutoBackupEnabled) { mutableStateOf(currentAutoBackupEnabled) }
    var isDarkModeState by remember(currentDarkMode) { mutableStateOf(currentDarkMode) }
    var themePaletteState by remember(currentThemePaletteEnabled) { mutableStateOf(currentThemePaletteEnabled) }
    var customColorHexState by remember(currentCustomColorHex) { mutableStateOf(currentCustomColorHex) }
    var showNotificationDisclosureDialog by remember { mutableStateOf(false) }

    val isZh = selectedLanguage == AppLanguage.ZH

    val postNotificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            DailyReminderReceiver.showReminderNotification(
                context,
                SettingsPreferences(context)
            )
            Toast.makeText(
                context,
                if (isZh) "已發送測試通知！" else "Test Notification Sent!",
                Toast.LENGTH_SHORT
            ).show()
        } else {
            Toast.makeText(
                context,
                if (isZh) "請開啟通知權限以接收記帳提醒！" else "Notification permission required!",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    fun triggerAutoSave(
        budget: String = budgetInput,
        color: AppThemeColor = selectedColor,
        lang: AppLanguage = selectedLanguage,
        beta: Boolean = betaTestingState,
        gPay: Boolean = googlePayListenerState,
        income: Boolean = incomeTrackingState,
        search: Boolean = searchState,
        sub: Boolean = subscriptionState,
        multiAcc: Boolean = multiAccountState,
        m3d: Boolean = modern3DUiState,
        dragDate: Boolean = dragDateReorderState,
        autoBackup: Boolean = autoBackupState,
        themePalette: Boolean = themePaletteState,
        customColor: String? = customColorHexState
    ) {
        val limit = budget.toDoubleOrNull() ?: 0.0
        onSaveSettings(
            limit,
            color,
            lang,
            beta,
            gPay,
            income,
            search,
            sub,
            multiAcc,
            m3d,
            dragDate,
            autoBackup,
            themePalette,
            customColor
        )
    }

    val bodyContent: @Composable (Modifier) -> Unit = { modifier ->
        SettingsBodyList(
            modifier = modifier,
            budgetInput = budgetInput,
            onBudgetInputChange = { newInput ->
                budgetInput = newInput
                triggerAutoSave(budget = newInput)
            },
            selectedColor = selectedColor,
            onSelectPresetTheme = { preset ->
                selectedColor = preset
                customColorHexState = null
                themePaletteState = true
                triggerAutoSave(color = preset, customColor = null, themePalette = true)
            },
            isDarkMode = isDarkModeState,
            onDarkModeChange = { newDark ->
                isDarkModeState = newDark
                onDarkModeChange(newDark)
            },
            selectedLanguage = selectedLanguage,
            onLanguageSelect = { newLang ->
                selectedLanguage = newLang
                triggerAutoSave(lang = newLang)
            },
            betaTestingState = betaTestingState,
            onBetaTestingChange = { newBeta ->
                betaTestingState = newBeta
                triggerAutoSave(beta = newBeta)
            },
            themePaletteState = themePaletteState,
            onThemePaletteChange = { newPalette ->
                themePaletteState = newPalette
                triggerAutoSave(themePalette = newPalette)
            },
            customColorHexState = customColorHexState,
            onApplyThemeColor = { newColor, newHex ->
                selectedColor = newColor
                customColorHexState = newHex
                themePaletteState = true
                triggerAutoSave(
                    color = newColor,
                    customColor = newHex,
                    themePalette = true
                )
            },
            googlePayListenerState = googlePayListenerState,
            onGooglePayListenerChange = { newGPay ->
                if (newGPay && !PaymentNotificationListenerService.isPermissionGranted(context)) {
                    showNotificationDisclosureDialog = true
                } else {
                    googlePayListenerState = newGPay
                    triggerAutoSave(gPay = newGPay)
                }
            },
            confirmDeleteState = confirmDeleteState,
            onConfirmDeleteChange = { newConfirm ->
                confirmDeleteState = newConfirm
                onConfirmDeleteChange(newConfirm)
            },
            dailyReminderState = dailyReminderState,
            reminderTimes = reminderTimes,
            onDailyReminderMasterChange = { enabled ->
                dailyReminderState = enabled
                onDailyReminderMasterChange(enabled)
                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                    postNotificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            },
            onAddReminderTime = onAddReminderTime,
            onDeleteReminderTime = onDeleteReminderTime,
            onToggleReminderTime = onToggleReminderTime,
            onTestNotification = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                    postNotificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    DailyReminderReceiver.showReminderNotification(
                        context,
                        SettingsPreferences(context)
                    )
                    Toast.makeText(
                        context,
                        if (isZh) "已發送測試通知！" else "Test Notification Sent!",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            },
            incomeTrackingState = incomeTrackingState,
            onIncomeTrackingChange = { newIncome ->
                incomeTrackingState = newIncome
                triggerAutoSave(income = newIncome)
            },
            searchState = searchState,
            onSearchChange = { newSearch ->
                searchState = newSearch
                triggerAutoSave(search = newSearch)
            },
            multiAccountState = multiAccountState,
            onMultiAccountChange = { newMultiAcc ->
                multiAccountState = newMultiAcc
                triggerAutoSave(multiAcc = newMultiAcc)
            },
            dragDateReorderState = dragDateReorderState,
            onDragDateReorderChange = { newDrag ->
                dragDateReorderState = newDrag
                triggerAutoSave(dragDate = newDrag)
            },
            autoBackupState = autoBackupState,
            onAutoBackupChange = { newAutoBackup ->
                autoBackupState = newAutoBackup
                triggerAutoSave(autoBackup = newAutoBackup)
            },
            lastAutoBackupTime = lastAutoBackupTime,
            onBackupToGoogleDrive = onBackupToGoogleDrive,
            onRestoreFromGoogleDrive = onRestoreFromGoogleDrive,
            onExportReport = onExportReport,
            onReplayOnboarding = onReplayOnboarding
        )
    }

    if (isEmbedded) {
        bodyContent(Modifier)
    } else {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Settings,
                                        contentDescription = "Settings",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Text(
                                text = if (isZh) "設定 (Settings)" else "Settings",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onDismissRequest) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = if (isZh) "返回" else "Back"
                            )
                        }
                    },
                    actions = {
                        TextButton(onClick = onDismissRequest) {
                            Text(
                                text = if (isZh) "完成" else "Done",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            }
        ) { innerPadding ->
            bodyContent(Modifier.padding(innerPadding))
        }
    }

    if (showNotificationDisclosureDialog) {
        val ext = DebitDesign.colors
        AlertDialog(
            onDismissRequest = { showNotificationDisclosureDialog = false },
            shape = RoundedCornerShape(28.dp),
            containerColor = ext.cardSurface,
            title = {
                Text(
                    text = if (isZh) "通知存取權限聲明" else "Notification Access Disclosure",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = if (isZh) {
                        "為提供「Google Pay / LINE Pay 消費自動記帳」功能，Budget Manager 需要申請系統「通知存取權限」：\n\n" +
                            "• 讀取範圍：僅辨識 Google Pay / Wallet 與 LINE Pay 付款扣款通知中的金額與店家名稱，並自動略過電子郵件與一般聊天訊息。\n" +
                            "• 隱私承諾：所有通知解析均 100% 於您的手機本機端離線完成，絕不上傳、儲存或分享至任何外部伺服器或第三方。"
                    } else {
                        "To enable automatic expense logging for Google Pay / Wallet and LINE Pay, Budget Manager requests Notification Access:\n\n" +
                            "• Data Accessed: Reads incoming payment notification amounts and merchant names while ignoring emails and personal messages.\n" +
                            "• Privacy Guarantee: All parsing happens 100% locally on your device. No notification content is ever uploaded, stored externally, or shared with third parties."
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showNotificationDisclosureDialog = false
                        googlePayListenerState = true
                        triggerAutoSave(gPay = true)
                        context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                    },
                    shape = CircleShape
                ) {
                    Text(if (isZh) "同意並前往設定" else "Agree & Open Settings")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showNotificationDisclosureDialog = false
                        googlePayListenerState = false
                        triggerAutoSave(gPay = false)
                    }
                ) {
                    Text(if (isZh) "暫不開啟" else "Not Now")
                }
            }
        )
    }
}

@Composable
private fun SettingsIconSquircle(
    icon: ImageVector,
    tint: Color,
    container: Color
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = container,
        modifier = Modifier.size(40.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsBodyList(
    modifier: Modifier = Modifier,
    budgetInput: String,
    onBudgetInputChange: (String) -> Unit,
    selectedColor: AppThemeColor,
    onSelectPresetTheme: (AppThemeColor) -> Unit,
    isDarkMode: Boolean = false,
    onDarkModeChange: (Boolean) -> Unit = {},
    selectedLanguage: AppLanguage,
    onLanguageSelect: (AppLanguage) -> Unit,
    betaTestingState: Boolean,
    onBetaTestingChange: (Boolean) -> Unit,
    themePaletteState: Boolean = false,
    onThemePaletteChange: (Boolean) -> Unit = {},
    customColorHexState: String? = null,
    onApplyThemeColor: (AppThemeColor, String?) -> Unit = { _, _ -> },
    googlePayListenerState: Boolean,
    onGooglePayListenerChange: (Boolean) -> Unit,
    confirmDeleteState: Boolean,
    onConfirmDeleteChange: (Boolean) -> Unit,
    dailyReminderState: Boolean,
    reminderTimes: List<ReminderTime>,
    onDailyReminderMasterChange: (Boolean) -> Unit,
    onAddReminderTime: (Int, Int) -> Unit,
    onDeleteReminderTime: (ReminderTime) -> Unit,
    onToggleReminderTime: (ReminderTime, Boolean) -> Unit,
    onTestNotification: () -> Unit,
    incomeTrackingState: Boolean,
    onIncomeTrackingChange: (Boolean) -> Unit,
    searchState: Boolean,
    onSearchChange: (Boolean) -> Unit,
    multiAccountState: Boolean,
    onMultiAccountChange: (Boolean) -> Unit,
    dragDateReorderState: Boolean,
    onDragDateReorderChange: (Boolean) -> Unit,
    autoBackupState: Boolean,
    onAutoBackupChange: (Boolean) -> Unit,
    lastAutoBackupTime: Long,
    onBackupToGoogleDrive: () -> Unit,
    onRestoreFromGoogleDrive: () -> Unit,
    onExportReport: () -> Unit,
    onReplayOnboarding: () -> Unit
) {
    val isZh = selectedLanguage == AppLanguage.ZH
    val ext = DebitDesign.colors
    val primary = MaterialTheme.colorScheme.primary
    var showBudgetDialog by remember { mutableStateOf(false) }
    var tempBudgetInput by remember { mutableStateOf(budgetInput) }
    var showCustomColorDialog by remember { mutableStateOf(false) }

    if (showCustomColorDialog) {
        CustomColorPickerDialog(
            language = selectedLanguage,
            initialColorHex = if (themePaletteState && !customColorHexState.isNullOrBlank()) customColorHexState else "#145338",
            onDismissRequest = { showCustomColorDialog = false },
            onConfirmColor = { hex ->
                onApplyThemeColor(AppThemeColor.CUSTOM, hex)
                showCustomColorDialog = false
            }
        )
    }

    if (showBudgetDialog) {
        AlertDialog(
            onDismissRequest = { showBudgetDialog = false },
            shape = RoundedCornerShape(28.dp),
            containerColor = ext.cardSurface,
            title = {
                Text(
                    text = if (isZh) "設定本月目標小金庫" else "Set Target Budget",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                OutlinedTextField(
                    value = tempBudgetInput,
                    onValueChange = { tempBudgetInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    textStyle = MaterialTheme.typography.titleMedium.tabular(),
                    label = { Text(if (isZh) "預算金額 ($)" else "Budget Amount ($)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onBudgetInputChange(tempBudgetInput)
                        showBudgetDialog = false
                    },
                    shape = CircleShape
                ) {
                    Text(if (isZh) "儲存" else "Save", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBudgetDialog = false }) {
                    Text(if (isZh) "取消" else "Cancel")
                }
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // ==========================================
        // Group 1: 預算與金庫設定 (Budget & Vault)
        // ==========================================
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = if (isZh) "預算與金庫設定" else "Budget & Vault Settings",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = ext.cardSurface),
                border = BorderStroke(1.dp, ext.cardBorder)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Item 1: 本月目標小金庫
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                tempBudgetInput = budgetInput
                                showBudgetDialog = true
                            }
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_piggy_bank),
                                        contentDescription = null,
                                        tint = primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Text(
                                text = if (isZh) "本月目標小金庫" else "Target Budget Vault",
                                style = MaterialTheme.typography.titleSmall
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val displayAmount = budgetInput.toDoubleOrNull() ?: 0.0
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "$${String.format(Locale.getDefault(), "%,.0f", displayAmount)} TWD",
                                    style = MaterialTheme.typography.labelSmall.tabular(),
                                    fontWeight = FontWeight.Bold,
                                    color = primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = ext.cardBorder, modifier = Modifier.padding(start = 68.dp))

                    // Item 2: 動態生活費預算池
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            SettingsIconSquircle(
                                icon = Icons.Default.AutoAwesome,
                                tint = ext.income,
                                container = ext.incomeContainer
                            )
                            Text(
                                text = if (isZh) "動態生活費預算池" else "Dynamic Budget Pool",
                                style = MaterialTheme.typography.titleSmall
                            )
                        }

                        Switch(
                            checked = true,
                            onCheckedChange = { },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = primary
                            )
                        )
                    }

                    HorizontalDivider(color = ext.cardBorder, modifier = Modifier.padding(start = 68.dp))

                    // Item 3: Google Pay 自動記帳
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            SettingsIconSquircle(
                                icon = Icons.Default.AccountBalanceWallet,
                                tint = ext.transfer,
                                container = ext.transferContainer
                            )
                            Text(
                                text = if (isZh) "Google Pay 自動記帳" else "Google Pay Auto Capture",
                                style = MaterialTheme.typography.titleSmall
                            )
                        }

                        Switch(
                            checked = googlePayListenerState,
                            onCheckedChange = onGooglePayListenerChange,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = primary
                            )
                        )
                    }

                    HorizontalDivider(color = ext.cardBorder, modifier = Modifier.padding(start = 68.dp))

                    // Item 4: 定時記帳提醒
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            SettingsIconSquircle(
                                icon = Icons.Default.Notifications,
                                tint = ext.warning,
                                container = ext.warningContainer
                            )
                            Text(
                                text = if (isZh) "定時記帳提醒" else "Daily Reminder",
                                style = MaterialTheme.typography.titleSmall
                            )
                        }

                        Switch(
                            checked = dailyReminderState,
                            onCheckedChange = onDailyReminderMasterChange,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = primary
                            )
                        )
                    }

                    AnimatedVisibility(
                        visible = dailyReminderState,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (reminderTimes.isEmpty()) {
                                Text(
                                    text = if (isZh) "尚未設定提醒時間" else "No reminder times set",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    reminderTimes.forEach { reminder ->
                                        Surface(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(14.dp),
                                            color = ext.cardElevated,
                                            border = BorderStroke(1.dp, ext.cardBorder)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "%02d:%02d".format(reminder.hour, reminder.minute),
                                                    style = MaterialTheme.typography.titleMedium.tabular(),
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Switch(
                                                        checked = reminder.enabled,
                                                        onCheckedChange = { onToggleReminderTime(reminder, it) },
                                                        colors = SwitchDefaults.colors(
                                                            checkedThumbColor = Color.White,
                                                            checkedTrackColor = primary
                                                        )
                                                    )
                                                    IconButton(
                                                        onClick = { onDeleteReminderTime(reminder) },
                                                        modifier = Modifier.size(42.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Delete,
                                                            contentDescription = if (isZh) "刪除" else "Delete",
                                                            tint = MaterialTheme.colorScheme.error,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            val currentCtx = LocalContext.current
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        TimePickerDialog(
                                            currentCtx,
                                            { _, hourOfDay, minute ->
                                                onAddReminderTime(hourOfDay, minute)
                                            },
                                            21,
                                            0,
                                            true
                                        ).show()
                                    },
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, ext.cardBorder),
                                    modifier = Modifier.weight(1f).height(44.dp)
                                ) {
                                    Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (isZh) "新增提醒時間" else "Add Time",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }

                                OutlinedButton(
                                    onClick = onTestNotification,
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, ext.cardBorder),
                                    modifier = Modifier.weight(1f).height(44.dp)
                                ) {
                                    Icon(imageVector = Icons.Default.Notifications, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (isZh) "測試通知" else "Test",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = ext.cardBorder, modifier = Modifier.padding(start = 68.dp))

                    // Item 5: 刪除前確認 (防誤觸)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            SettingsIconSquircle(
                                icon = Icons.Default.Delete,
                                tint = ext.expense,
                                container = ext.expenseContainer
                            )
                            Text(
                                text = if (isZh) "刪除前確認 (防誤觸)" else "Confirm Before Delete",
                                style = MaterialTheme.typography.titleSmall
                            )
                        }

                        Switch(
                            checked = confirmDeleteState,
                            onCheckedChange = onConfirmDeleteChange,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = primary
                            )
                        )
                    }
                }
            }
        }

        // ==========================================
        // Group 2: 個人化外觀與語言 (Appearance & Themes)
        // ==========================================
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = if (isZh) "個人化外觀與語言" else "Appearance & Language",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = ext.cardSurface),
                border = BorderStroke(1.dp, ext.cardBorder)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Item 1: 深色外觀模式
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            SettingsIconSquircle(
                                icon = Icons.Default.DarkMode,
                                tint = primary,
                                container = MaterialTheme.colorScheme.primaryContainer
                            )
                            Column {
                                Text(
                                    text = if (isZh) "色彩外觀 (亮色 / 暗色)" else "Appearance (Light / Dark)",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = if (isDarkMode) (if (isZh) "目前：曜石深色" else "Obsidian Dark") else (if (isZh) "目前：溫潤亮色" else "Warm Light"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Switch(
                            checked = isDarkMode,
                            onCheckedChange = { onDarkModeChange(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = primary
                            )
                        )
                    }

                    HorizontalDivider(color = ext.cardBorder, modifier = Modifier.padding(start = 68.dp))

                    // Item 2: 主題調色盤 (1-Tap Curated Fintech Swatches + Custom Color Wheel)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showCustomColorDialog = true },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                SettingsIconSquircle(
                                    icon = Icons.Default.Palette,
                                    tint = primary,
                                    container = MaterialTheme.colorScheme.primaryContainer
                                )
                                Column {
                                    Text(
                                        text = if (isZh) "主題調色盤" else "Theme Color Palette",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = if (isZh) "點選預設理財色票，或開啟自訂色輪" else "Tap a preset swatch or open color wheel",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(primary)
                                        .border(1.5.dp, ext.cardBorder, CircleShape)
                                )
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        // Inline 1-Tap Fintech Preset Swatches
                        val curatedPresets = remember {
                            AppThemeColor.entries.filter { it != AppThemeColor.CUSTOM }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            curatedPresets.forEach { preset ->
                                val isPresetActive = customColorHexState.isNullOrBlank() && selectedColor == preset
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(preset.primaryColor)
                                        .border(
                                            width = if (isPresetActive) 2.5.dp else 1.dp,
                                            color = if (isPresetActive) MaterialTheme.colorScheme.onSurface else ext.cardBorder,
                                            shape = CircleShape
                                        )
                                        .bouncyClickable { onSelectPresetTheme(preset) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isPresetActive) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = preset.name,
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = ext.cardBorder, modifier = Modifier.padding(start = 68.dp))

                    // Item 3: 系統語言
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val nextLang = if (selectedLanguage == AppLanguage.ZH) AppLanguage.EN else AppLanguage.ZH
                                onLanguageSelect(nextLang)
                            }
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            SettingsIconSquircle(
                                icon = Icons.Default.Language,
                                tint = ext.transfer,
                                container = ext.transferContainer
                            )
                            Text(
                                text = if (isZh) "系統語言" else "Language",
                                style = MaterialTheme.typography.titleSmall
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = ext.cardElevated,
                                border = BorderStroke(1.dp, ext.cardBorder)
                            ) {
                                Text(
                                    text = if (selectedLanguage == AppLanguage.ZH) "繁體中文 (台灣)" else "English",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // ==========================================
        // Group 3: BETA 實驗性功能 (Beta Lab)
        // ==========================================
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isZh) "BETA 實驗性功能" else "BETA Features",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = if (isZh) "實驗性實驗室" else "Experimental Lab",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = ext.cardSurface),
                border = BorderStroke(1.dp, ext.cardBorder)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Master Switch: 加入 Beta 實驗性測試
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            SettingsIconSquircle(
                                icon = Icons.Default.Science,
                                tint = primary,
                                container = MaterialTheme.colorScheme.primaryContainer
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (isZh) "加入 Beta 實驗性測試" else "Join Beta Testing",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = primary
                                ) {
                                    Text(
                                        text = "BETA",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }

                        Switch(
                            checked = betaTestingState,
                            onCheckedChange = onBetaTestingChange,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = primary
                            )
                        )
                    }

                    AnimatedVisibility(
                        visible = betaTestingState,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            HorizontalDivider(color = ext.cardBorder, modifier = Modifier.padding(start = 68.dp))

                            // Feature 1: 收入記帳與收支概覽
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    SettingsIconSquircle(
                                        icon = Icons.Default.AccountBalance,
                                        tint = ext.income,
                                        container = ext.incomeContainer
                                    )
                                    Text(
                                        text = if (isZh) "收入記帳與收支概覽" else "Income & Balance Overview",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                }

                                Switch(
                                    checked = incomeTrackingState,
                                    onCheckedChange = onIncomeTrackingChange,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = primary
                                    )
                                )
                            }

                            HorizontalDivider(color = ext.cardBorder, modifier = Modifier.padding(start = 68.dp))

                            // Feature 2: 關鍵字搜尋
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    SettingsIconSquircle(
                                        icon = Icons.Default.Search,
                                        tint = ext.transfer,
                                        container = ext.transferContainer
                                    )
                                    Text(
                                        text = if (isZh) "關鍵字搜尋" else "Keyword Search",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                }

                                Switch(
                                    checked = searchState,
                                    onCheckedChange = onSearchChange,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = primary
                                    )
                                )
                            }

                            HorizontalDivider(color = ext.cardBorder, modifier = Modifier.padding(start = 68.dp))

                            // Feature 3: 支付方式分類
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    SettingsIconSquircle(
                                        icon = Icons.Default.CreditCard,
                                        tint = primary,
                                        container = MaterialTheme.colorScheme.primaryContainer
                                    )
                                    Text(
                                        text = if (isZh) "支付方式分類" else "Payment Methods",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                }

                                Switch(
                                    checked = multiAccountState,
                                    onCheckedChange = onMultiAccountChange,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = primary
                                    )
                                )
                            }

                            HorizontalDivider(color = ext.cardBorder, modifier = Modifier.padding(start = 68.dp))

                            // Feature 4: 長按移動紀錄
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    SettingsIconSquircle(
                                        icon = Icons.Default.TouchApp,
                                        tint = ext.warning,
                                        container = ext.warningContainer
                                    )
                                    Text(
                                        text = if (isZh) "長按移動紀錄 (不建議開啟)" else "Long Press to Move (Beta)",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                }

                                Switch(
                                    checked = dragDateReorderState,
                                    onCheckedChange = onDragDateReorderChange,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = primary
                                    )
                                )
                            }

                            HorizontalDivider(color = ext.cardBorder, modifier = Modifier.padding(start = 68.dp))

                            // Feature 5: 自訂色輪開關
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        SettingsIconSquircle(
                                            icon = Icons.Default.Palette,
                                            tint = primary,
                                            container = MaterialTheme.colorScheme.primaryContainer
                                        )
                                        Text(
                                            text = if (isZh) "進階自訂色輪" else "Custom HSV Color Wheel",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                    }

                                    Switch(
                                        checked = themePaletteState,
                                        onCheckedChange = onThemePaletteChange,
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color.White,
                                            checkedTrackColor = primary
                                        )
                                    )
                                }

                                AnimatedVisibility(
                                    visible = themePaletteState,
                                    enter = expandVertically() + fadeIn(),
                                    exit = shrinkVertically() + fadeOut()
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = ext.cardElevated,
                                        border = BorderStroke(1.dp, ext.cardBorder),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 10.dp)
                                            .clickable { showCustomColorDialog = true }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(18.dp)
                                                        .clip(CircleShape)
                                                        .background(primary)
                                                        .border(1.5.dp, ext.cardBorder, CircleShape)
                                                )
                                                Text(
                                                    text = if (isZh) "開啟色輪調色盤" else "Open Color Wheel",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            Icon(
                                                imageVector = Icons.Default.ChevronRight,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // ==========================================
        // Group 4: 雲端同步與資料管理 (Sync & Data)
        // ==========================================
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = if (isZh) "雲端同步與資料管理" else "Cloud Sync & Data Management",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = ext.cardSurface),
                border = BorderStroke(1.dp, ext.cardBorder)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Item 1: 自動雲端備份
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            SettingsIconSquircle(
                                icon = Icons.Default.Sync,
                                tint = ext.income,
                                container = ext.incomeContainer
                            )
                            Column {
                                Text(
                                    text = if (isZh) "自動雲端備份" else "Auto Cloud Backup",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                if (lastAutoBackupTime > 0L) {
                                    val timeStr = remember(lastAutoBackupTime) {
                                        SimpleDateFormat("MM/dd HH:mm", Locale.getDefault()).format(Date(lastAutoBackupTime))
                                    }
                                    Text(
                                        text = if (isZh) "最近備份：$timeStr" else "Last backup: $timeStr",
                                        style = MaterialTheme.typography.labelSmall.tabular(),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Switch(
                            checked = autoBackupState,
                            onCheckedChange = onAutoBackupChange,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = primary
                            )
                        )
                    }

                    HorizontalDivider(color = ext.cardBorder, modifier = Modifier.padding(start = 68.dp))

                    // Item 2: Google Drive 備份與還原
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SettingsIconSquircle(
                                icon = Icons.Default.CloudUpload,
                                tint = ext.transfer,
                                container = ext.transferContainer
                            )
                            Text(
                                text = if (isZh) "Google Drive 備份與還原" else "Google Drive Sync",
                                style = MaterialTheme.typography.titleSmall
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onBackupToGoogleDrive,
                                modifier = Modifier.weight(1f).height(44.dp),
                                shape = CircleShape,
                                border = BorderStroke(1.dp, ext.cardBorder),
                                colors = ButtonDefaults.outlinedButtonColors(containerColor = ext.cardElevated)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CloudUpload,
                                    contentDescription = null,
                                    tint = ext.income,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isZh) "備份至 Drive" else "Backup to Drive",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            OutlinedButton(
                                onClick = onRestoreFromGoogleDrive,
                                modifier = Modifier.weight(1f).height(44.dp),
                                shape = CircleShape,
                                border = BorderStroke(1.dp, ext.cardBorder),
                                colors = ButtonDefaults.outlinedButtonColors(containerColor = ext.cardElevated)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CloudDownload,
                                    contentDescription = null,
                                    tint = ext.transfer,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isZh) "還原雲端備份" else "Restore Cloud",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = ext.cardBorder, modifier = Modifier.padding(start = 68.dp))

                    // Item 3: 匯出 CSV 財務報表
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            SettingsIconSquircle(
                                icon = Icons.Default.FileDownload,
                                tint = ext.transfer,
                                container = ext.transferContainer
                            )
                            Text(
                                text = if (isZh) "匯出 CSV 財務報表" else "Export CSV Report",
                                style = MaterialTheme.typography.titleSmall
                            )
                        }

                        Surface(
                            shape = CircleShape,
                            color = primary,
                            modifier = Modifier.bouncyClickable { onExportReport() }
                        ) {
                            Text(
                                text = if (isZh) "匯出" else "Export",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = ext.cardBorder, modifier = Modifier.padding(start = 68.dp))

                    // Item 4: 重新播放新手導覽
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onReplayOnboarding() }
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            SettingsIconSquircle(
                                icon = Icons.Default.RestartAlt,
                                tint = primary,
                                container = MaterialTheme.colorScheme.primaryContainer
                            )
                            Text(
                                text = if (isZh) "重新觀看功能導覽" else "Replay Welcome Tour",
                                style = MaterialTheme.typography.titleSmall
                            )
                        }

                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Version & Footer Info
        val footerContext = LocalContext.current
        val appVersionName = remember(footerContext) {
            runCatching {
                footerContext.packageManager.getPackageInfo(footerContext.packageName, 0).versionName ?: "1.2.3"
            }.getOrDefault("1.2.3")
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "Budget Manager v$appVersionName",
                style = MaterialTheme.typography.titleSmall.tabular(),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = if (isZh) "版本 $appVersionName・記帳與預算管家" else "Version $appVersionName • Budget Manager",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.outline
            )
        }
    }
}

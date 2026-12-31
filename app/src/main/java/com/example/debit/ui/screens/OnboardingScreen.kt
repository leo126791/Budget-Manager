package com.example.debit.ui.screens

import android.Manifest
import android.app.Activity
import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import com.example.debit.data.AppLanguage
import com.example.debit.data.AppThemeColor
import com.example.debit.data.SettingsPreferences
import com.example.debit.receiver.DailyReminderReceiver
import com.example.debit.service.PaymentNotificationListenerService
import com.example.debit.ui.DebitViewModel
import com.example.debit.ui.theme.DebitDesign
import com.example.debit.ui.theme.DebitTheme
import com.example.debit.ui.theme.tabular
import com.example.debit.ui.utils.DebitSprings
import com.example.debit.ui.utils.bouncyClickable
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun OnboardingScreen(
    viewModel: DebitViewModel
) {
    val context = LocalContext.current
    val view = LocalView.current
    val coroutineScope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsState()

    var selectedLanguage by remember { mutableStateOf(uiState.appLanguage) }
    var isDarkMode by remember { mutableStateOf(uiState.isDarkMode) }
    val selectedTheme = AppThemeColor.EMERALD
    var budgetInput by remember { mutableStateOf("15000") }

    var dailyReminderState by remember { mutableStateOf(uiState.isDailyReminderEnabled) }
    var reminderHourState by remember { mutableIntStateOf(21) }
    var reminderMinuteState by remember { mutableIntStateOf(0) }

    var googlePayListenerState by remember { mutableStateOf(uiState.isGooglePayListenerEnabled) }
    var confirmDeleteState by remember { mutableStateOf(uiState.isConfirmDeleteEnabled) }

    val isZh = selectedLanguage == AppLanguage.ZH
    val pagerState = rememberPagerState(pageCount = { 4 })

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !isDarkMode
                controller.isAppearanceLightNavigationBars = !isDarkMode
            }
        }
    }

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
                if (isZh) "已發送測試提醒通知！" else "Test reminder notification sent!",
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

    DebitTheme(darkTheme = isDarkMode, themeColor = selectedTheme) {
        val ext = DebitDesign.colors
        val primary = MaterialTheme.colorScheme.primary

        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // Top Navigation Bar (Back, M3E Morphing Pill Indicator, Skip)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (pagerState.currentPage > 0) {
                        IconButton(
                            onClick = {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                }
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Previous Page",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.size(48.dp))
                    }

                    // M3E Spring-Morphing Pill Indicator
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(4) { index ->
                            val isSelected = pagerState.currentPage == index
                            val width by animateDpAsState(
                                targetValue = if (isSelected) 28.dp else 8.dp,
                                animationSpec = DebitSprings.expressiveSpatial(),
                                label = "dotWidth"
                            )
                            val color by animateColorAsState(
                                targetValue = if (isSelected) primary else ext.cardBorder,
                                animationSpec = DebitSprings.smoothUtility(),
                                label = "dotColor"
                            )
                            Box(
                                modifier = Modifier
                                    .height(8.dp)
                                    .width(width)
                                    .clip(CircleShape)
                                    .background(color)
                                    .clickable {
                                        coroutineScope.launch {
                                            pagerState.animateScrollToPage(index)
                                        }
                                    }
                            )
                        }
                    }

                    if (pagerState.currentPage < 3) {
                        TextButton(
                            onClick = {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(3)
                                }
                            }
                        ) {
                            Text(
                                text = if (isZh) "跳過" else "Skip",
                                color = primary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.size(48.dp))
                    }
                }

                // Horizontal Pager for the 4 Onboarding Steps
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) { page ->
                    when (page) {
                        0 -> OnboardingWelcomePage(
                            selectedLanguage = selectedLanguage,
                            onLanguageSelected = { selectedLanguage = it },
                            isDarkMode = isDarkMode,
                            onDarkModeSelected = { isDarkMode = it }
                        )
                        1 -> OnboardingAutoTrackingPage(
                            selectedLanguage = selectedLanguage,
                            enabled = googlePayListenerState,
                            onToggle = { enabled ->
                                googlePayListenerState = enabled
                                if (enabled && !PaymentNotificationListenerService.isPermissionGranted(context)) {
                                    val promptMsg = if (isZh)
                                        "請在系統設定中開啟「通知存取」權限，以自動捕捉交易！"
                                    else
                                        "Please enable Notification Access permission!"
                                    Toast.makeText(context, promptMsg, Toast.LENGTH_LONG).show()
                                    context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                                }
                            }
                        )
                        2 -> OnboardingBudgetAndReminderPage(
                            selectedLanguage = selectedLanguage,
                            budget = budgetInput,
                            onBudgetChange = { budgetInput = it },
                            reminderEnabled = dailyReminderState,
                            onReminderToggle = { enabled ->
                                dailyReminderState = enabled
                                if (enabled && (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) &&
                                    (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)) {
                                    postNotificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            reminderHour = reminderHourState,
                            reminderMinute = reminderMinuteState,
                            onTimeClick = {
                                TimePickerDialog(
                                    context,
                                    { _, hourOfDay, minute ->
                                        reminderHourState = hourOfDay
                                        reminderMinuteState = minute
                                    },
                                    reminderHourState,
                                    reminderMinuteState,
                                    true
                                ).show()
                            }
                        )
                        3 -> OnboardingSummaryPage(
                            selectedLanguage = selectedLanguage,
                            isDarkMode = isDarkMode,
                            budget = budgetInput,
                            autoTrackingEnabled = googlePayListenerState,
                            dailyReminderEnabled = dailyReminderState,
                            reminderHour = reminderHourState,
                            reminderMinute = reminderMinuteState,
                            confirmDeleteEnabled = confirmDeleteState,
                            onConfirmDeleteToggle = { confirmDeleteState = it }
                        )
                    }
                }

                // Bottom Action Button Area (M3E 56dp Pill CTA)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 16.dp)
                ) {
                    val parsedBudget = budgetInput.toDoubleOrNull() ?: 0.0

                    if (pagerState.currentPage < 3) {
                        Button(
                            onClick = {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp),
                            shape = RoundedCornerShape(28.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = if (isZh) "下一步" else "Next Step",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    } else {
                        Button(
                            onClick = {
                                viewModel.completeOnboarding(
                                    budgetLimit = parsedBudget,
                                    color = selectedTheme,
                                    language = selectedLanguage,
                                    googlePayListenerEnabled = googlePayListenerState,
                                    dailyReminderEnabled = dailyReminderState,
                                    reminderHour = reminderHourState,
                                    reminderMinute = reminderMinuteState,
                                    confirmDeleteEnabled = confirmDeleteState,
                                    darkMode = isDarkMode
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp),
                            shape = RoundedCornerShape(28.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.RocketLaunch,
                                    contentDescription = null,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = if (isZh) "開始使用 Budget Manager" else "Get Started with Budget Manager",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingHeroSquircle(icon: ImageVector) {
    val ext = DebitDesign.colors
    Surface(
        modifier = Modifier.size(88.dp),
        shape = RoundedCornerShape(28.dp),
        border = BorderStroke(1.dp, ext.heroCardBorder),
        color = Color.Transparent
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(listOf(ext.heroStart, ext.heroEnd))),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = ext.heroAccent,
                modifier = Modifier.size(44.dp)
            )
        }
    }
}

/**
 * Page 0: Welcome & Personalization (Language & Dark / Light Appearance Selection)
 */
@Composable
private fun OnboardingWelcomePage(
    selectedLanguage: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
    isDarkMode: Boolean,
    onDarkModeSelected: (Boolean) -> Unit
) {
    val isZh = selectedLanguage == AppLanguage.ZH
    val ext = DebitDesign.colors
    val primary = MaterialTheme.colorScheme.primary

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        OnboardingHeroSquircle(Icons.Default.AccountBalanceWallet)

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = if (isZh) "歡迎來到 Budget Manager" else "Welcome to Budget Manager",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = if (isZh) "極致簡約 · 層次工藝 · 智慧省心理財" else "Editorial Clarity · Layered Depth · Smart Finance",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Step 1: Language Selection Card (Solid Stepped Surface)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = ext.cardSurface),
            border = BorderStroke(1.dp, ext.cardBorder)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Translate,
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isZh) "選擇語言 (Language)" else "Select Language",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AppLanguage.entries.forEach { lang ->
                        val isSelected = selectedLanguage == lang
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .bouncyClickable { onLanguageSelected(lang) }
                                .border(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) primary else ext.cardBorder,
                                    shape = RoundedCornerShape(16.dp)
                                ),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else ext.cardElevated
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 13.dp, horizontal = 12.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = lang.displayName,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) primary else MaterialTheme.colorScheme.onSurface
                                )
                                if (isSelected) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Step 2: Appearance Mode (Light / Dark) Selection Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = ext.cardSurface),
            border = BorderStroke(1.dp, ext.cardBorder)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isDarkMode) Icons.Default.DarkMode else Icons.Default.LightMode,
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isZh) "色彩外觀 (Appearance)" else "Appearance",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Light Mode Button
                    val isLightSelected = !isDarkMode
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .bouncyClickable { onDarkModeSelected(false) }
                            .border(
                                width = if (isLightSelected) 2.dp else 1.dp,
                                color = if (isLightSelected) primary else ext.cardBorder,
                                shape = RoundedCornerShape(16.dp)
                            ),
                        color = if (isLightSelected) MaterialTheme.colorScheme.primaryContainer else ext.cardElevated
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 14.dp, horizontal = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.LightMode,
                                contentDescription = null,
                                tint = if (isLightSelected) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (isZh) "亮色外觀" else "Light Mode",
                                fontWeight = if (isLightSelected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 14.sp,
                                color = if (isLightSelected) primary else MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (isZh) "溫潤明亮" else "Warm & Crisp",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Dark Mode Button
                    val isDarkSelected = isDarkMode
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .bouncyClickable { onDarkModeSelected(true) }
                            .border(
                                width = if (isDarkSelected) 2.dp else 1.dp,
                                color = if (isDarkSelected) primary else ext.cardBorder,
                                shape = RoundedCornerShape(16.dp)
                            ),
                        color = if (isDarkSelected) MaterialTheme.colorScheme.primaryContainer else ext.cardElevated
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 14.dp, horizontal = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.DarkMode,
                                contentDescription = null,
                                tint = if (isDarkSelected) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (isZh) "深色外觀" else "Dark Mode",
                                fontWeight = if (isDarkSelected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 14.sp,
                                color = if (isDarkSelected) primary else MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (isZh) "曜石護眼" else "Obsidian Depth",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

/**
 * Page 1: Smart Payment Auto-Tracking (Google Pay & LINE Pay)
 */
@Composable
private fun OnboardingAutoTrackingPage(
    selectedLanguage: AppLanguage,
    enabled: Boolean,
    onToggle: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val isZh = selectedLanguage == AppLanguage.ZH
    val ext = DebitDesign.colors
    val primary = MaterialTheme.colorScheme.primary
    val isPermissionGranted = PaymentNotificationListenerService.isPermissionGranted(context)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        OnboardingHeroSquircle(Icons.Default.CreditCard)

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = if (isZh) "Google Pay & LINE Pay 自動記帳" else "Smart Payment Auto-Tracking",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = if (isZh)
                "感應或條碼付款後，自動讀取通知並瞬間記錄開銷"
            else
                "Automatically capture expenses from Google Pay & LINE Pay notifications in real time.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Feature Highlights Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = ext.cardSurface),
            border = BorderStroke(1.dp, ext.cardBorder)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                FeatureRow(
                    icon = Icons.Default.CheckCircle,
                    tint = ext.transfer,
                    container = ext.transferContainer,
                    title = if (isZh) "Google Pay / Google 錢包" else "Google Pay & Wallet",
                    description = if (isZh) "實體刷卡感應與線上付款通知即時精準捕捉" else "Real-time capture for tap-to-pay and online orders."
                )

                HorizontalDivider(color = ext.cardBorder)

                FeatureRow(
                    icon = Icons.Default.CheckCircle,
                    tint = ext.income,
                    container = ext.incomeContainer,
                    title = if (isZh) "LINE Pay 條碼與線上支付" else "LINE Pay Notifications",
                    description = if (isZh) "自動解析 LINE Pay 扣款資訊，無縫記錄" else "Effortless auto-logging for LINE Pay purchases."
                )

                HorizontalDivider(color = ext.cardBorder)

                FeatureRow(
                    icon = Icons.Default.Security,
                    tint = primary,
                    container = MaterialTheme.colorScheme.primaryContainer,
                    title = if (isZh) "純本機安全分析" else "100% On-Device Privacy",
                    description = if (isZh) "所有通知僅於本機解析，嚴格過濾行銷推播與郵件" else "Strictly processed locally, safely ignoring promotions and emails."
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Switch Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (enabled) MaterialTheme.colorScheme.primaryContainer else ext.cardSurface
            ),
            border = BorderStroke(
                width = if (enabled) 1.5.dp else 1.dp,
                color = if (enabled) primary else ext.cardBorder
            )
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isZh) "啟用自動捕捉記帳" else "Enable Payment Auto-Tracking",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (isZh) "日後可隨時在設定頁面開啟或關閉" else "You can toggle this anytime in Settings.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = enabled,
                        onCheckedChange = onToggle,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = primary
                        )
                    )
                }

                if (enabled) {
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = ext.cardBorder)
                    Spacer(modifier = Modifier.height(12.dp))

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isPermissionGranted) ext.incomeContainer else ext.warningContainer,
                        border = BorderStroke(
                            1.dp,
                            if (isPermissionGranted) ext.income.copy(alpha = 0.35f) else ext.warning.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (isPermissionGranted) Icons.Default.CheckCircle else Icons.Default.Warning,
                                contentDescription = null,
                                tint = if (isPermissionGranted) ext.income else ext.warning,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isPermissionGranted) {
                                        if (isZh) "通知存取權限：已啟用 (運作中)" else "Notification Access: Active"
                                    } else {
                                        if (isZh) "尚未開啟通知存取權限 (點此開啟)" else "Notification Access Required (Tap to open)"
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isPermissionGranted) ext.income else ext.warning
                                )
                                if (!isPermissionGranted) {
                                    Text(
                                        text = if (isZh) "請在系統列表中允許 Budget Manager 存取通知" else "Please allow notification permission in system settings",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ext.warning
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

/**
 * Page 2: Budget Setup & Daily Reminders
 */
@Composable
private fun OnboardingBudgetAndReminderPage(
    selectedLanguage: AppLanguage,
    budget: String,
    onBudgetChange: (String) -> Unit,
    reminderEnabled: Boolean,
    onReminderToggle: (Boolean) -> Unit,
    reminderHour: Int,
    reminderMinute: Int,
    onTimeClick: () -> Unit
) {
    val isZh = selectedLanguage == AppLanguage.ZH
    val ext = DebitDesign.colors
    val primary = MaterialTheme.colorScheme.primary

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        OnboardingHeroSquircle(Icons.Default.Savings)

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = if (isZh) "預算規劃與貼心提醒" else "Budget & Daily Reminders",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = if (isZh)
                "設定每月開銷上限，定時回顧每日收支，培養自律理財習慣"
            else
                "Set monthly budget targets and stay on track with regular daily reminders.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Step 1: Monthly Budget Input Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = ext.cardSurface),
            border = BorderStroke(1.dp, ext.cardBorder)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Savings,
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isZh) "每月支出目標金庫 ($)" else "Monthly Budget Limit ($)",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = budget,
                    onValueChange = { input ->
                        if (input.all { it.isDigit() }) {
                            onBudgetChange(input)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = MaterialTheme.typography.titleMedium.tabular().copy(fontWeight = FontWeight.Bold),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    prefix = { Text("$ ", fontWeight = FontWeight.Bold) },
                    suffix = { Text("TWD", style = MaterialTheme.typography.labelMedium) },
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = primary,
                        unfocusedBorderColor = ext.cardBorder
                    )
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Quick budget presets
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    listOf("10000", "15000", "20000", "30000").forEach { amount ->
                        val isSelected = budget == amount
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .bouncyClickable { onBudgetChange(amount) },
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else ext.cardElevated,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) primary else ext.cardBorder
                            )
                        ) {
                            Text(
                                text = "$$amount",
                                modifier = Modifier.padding(vertical = 10.dp),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelMedium.tabular(),
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Step 2: Daily Reminder Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = ext.cardSurface),
            border = BorderStroke(1.dp, ext.cardBorder)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = null,
                            tint = primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(
                                text = if (isZh) "每日記帳提醒" else "Daily Expense Reminder",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = if (isZh) "固定時間提醒您記錄今天的小開銷" else "Get a friendly daily reminder to log expenses",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = reminderEnabled,
                        onCheckedChange = onReminderToggle,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = primary
                        )
                    )
                }

                if (reminderEnabled) {
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = ext.cardBorder)
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isZh)
                                "提醒時間：%02d:%02d".format(reminderHour, reminderMinute)
                            else
                                "Time: %02d:%02d".format(reminderHour, reminderMinute),
                            style = MaterialTheme.typography.bodyMedium.tabular().copy(fontWeight = FontWeight.Bold)
                        )

                        OutlinedButton(
                            onClick = onTimeClick,
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, primary)
                        ) {
                            Text(
                                text = if (isZh) "變更時間" else "Change Time",
                                color = primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

/**
 * Page 3: Summary & Ready to Go
 */
@Composable
private fun OnboardingSummaryPage(
    selectedLanguage: AppLanguage,
    isDarkMode: Boolean,
    budget: String,
    autoTrackingEnabled: Boolean,
    dailyReminderEnabled: Boolean,
    reminderHour: Int,
    reminderMinute: Int,
    confirmDeleteEnabled: Boolean,
    onConfirmDeleteToggle: (Boolean) -> Unit
) {
    val isZh = selectedLanguage == AppLanguage.ZH
    val ext = DebitDesign.colors
    val primary = MaterialTheme.colorScheme.primary
    val budgetValue = budget.toDoubleOrNull() ?: 0.0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        OnboardingHeroSquircle(Icons.Default.RocketLaunch)

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = if (isZh) "一切準備就緒！" else "All Set & Ready!",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = if (isZh)
                "已為您量身打造專屬理財儀表板，確認後立即展開體驗"
            else
                "Your personalized financial dashboard is configured. Tap below to begin!",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Configuration Overview Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = ext.cardSurface),
            border = BorderStroke(1.dp, ext.cardBorder)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (isZh) "初始設定總覽" else "Configuration Overview",
                    style = MaterialTheme.typography.titleMedium,
                    color = primary
                )

                HorizontalDivider(color = ext.cardBorder)

                SummaryRow(
                    label = if (isZh) "顯示語言" else "Language",
                    value = selectedLanguage.displayName
                )

                SummaryRow(
                    label = if (isZh) "色彩外觀" else "Appearance",
                    value = if (isDarkMode) (if (isZh) "深色外觀" else "Dark Mode") else (if (isZh) "亮色外觀" else "Light Mode")
                )

                SummaryRow(
                    label = if (isZh) "月預算上限" else "Monthly Budget",
                    value = "$${String.format(Locale.getDefault(), "%,.0f", budgetValue)} TWD"
                )

                SummaryRow(
                    label = if (isZh) "自動記帳 (GPay / LinePay)" else "Auto-Tracking",
                    value = if (autoTrackingEnabled) {
                        if (isZh) "已啟用 (Active)" else "Enabled"
                    } else {
                        if (isZh) "未開啟" else "Disabled"
                    }
                )

                SummaryRow(
                    label = if (isZh) "每日記帳提醒" else "Daily Reminder",
                    value = if (dailyReminderEnabled) {
                        "%02d:%02d".format(reminderHour, reminderMinute)
                    } else {
                        if (isZh) "未開啟" else "Disabled"
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Confirm Delete Safety Switch Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = ext.cardSurface),
            border = BorderStroke(1.dp, ext.cardBorder)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isZh) "刪除前確認 (防誤觸)" else "Confirm Before Delete",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = if (isZh) "刪除記錄或訂閱時彈出確認對話框" else "Show confirmation dialog when deleting items",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = confirmDeleteEnabled,
                        onCheckedChange = onConfirmDeleteToggle,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = primary
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun FeatureRow(
    icon: ImageVector,
    tint: Color,
    container: Color,
    title: String,
    description: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            modifier = Modifier.size(40.dp),
            shape = RoundedCornerShape(12.dp),
            color = container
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
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 18.sp
            )
        }
    }
}

@Composable
private fun SummaryRow(
    label: String,
    value: String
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
            style = MaterialTheme.typography.bodyMedium.tabular().copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

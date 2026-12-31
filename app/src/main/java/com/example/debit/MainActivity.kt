package com.example.debit

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.ViewModelProvider
import com.example.debit.data.AppDatabase
import com.example.debit.data.AppThemeColor
import com.example.debit.data.DebitRepository
import com.example.debit.ui.DebitViewModel
import com.example.debit.ui.DebitViewModelFactory
import com.example.debit.ui.screens.DashboardScreen
import com.example.debit.ui.screens.OnboardingScreen
import com.example.debit.ui.theme.DebitTheme
import com.example.debit.ui.utils.requestHighRefreshRate

class MainActivity : ComponentActivity() {
    private lateinit var viewModel: DebitViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestHighRefreshRate(this)

        val database = AppDatabase.getDatabase(applicationContext)
        val repository = DebitRepository(
            transactionDao = database.transactionDao(),
            budgetDao = database.budgetDao(),
            subscriptionDao = database.subscriptionDao(),
            savingsGoalDao = database.savingsGoalDao(),
            database = database
        )
        val viewModelFactory = DebitViewModelFactory(application, repository)
        viewModel = ViewModelProvider(this, viewModelFactory)[DebitViewModel::class.java]

        setContent {
            val uiState by viewModel.uiState.collectAsState()
            val isInitialized by viewModel.isInitialized.collectAsState()

            val activeThemeColor = if (uiState.isThemePaletteEnabled && !uiState.customColorHex.isNullOrBlank()) {
                AppThemeColor.CUSTOM
            } else if (uiState.isThemePaletteEnabled) {
                uiState.themeColor
            } else {
                AppThemeColor.EMERALD
            }
            val activeCustomColorHex = if (uiState.isThemePaletteEnabled) {
                uiState.customColorHex
            } else {
                null
            }

            // Live edge-to-edge status & navigation bar icon contrast sync
            val view = LocalView.current
            if (!view.isInEditMode) {
                SideEffect {
                    val window = (view.context as? Activity)?.window ?: return@SideEffect
                    val insetsController = WindowCompat.getInsetsController(window, view)
                    insetsController.isAppearanceLightStatusBars = !uiState.isDarkMode
                    insetsController.isAppearanceLightNavigationBars = !uiState.isDarkMode
                }
            }

            DebitTheme(
                darkTheme = uiState.isDarkMode,
                themeColor = activeThemeColor,
                customColorHex = activeCustomColorHex
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AnimatedContent(
                        targetState = isInitialized,
                        transitionSpec = {
                            (fadeIn(animationSpec = tween(400)) + slideInVertically { it / 4 }) togetherWith
                                (fadeOut(animationSpec = tween(400)) + slideOutVertically { -it / 4 })
                        },
                        label = "MainScreenTransition"
                    ) { initialized ->
                        if (!initialized) {
                            OnboardingScreen(viewModel = viewModel)
                        } else {
                            DashboardScreen(viewModel = viewModel)
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (::viewModel.isInitialized) {
            viewModel.onAppResumed()
        }
    }
}

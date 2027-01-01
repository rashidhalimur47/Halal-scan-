package com.example.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.ProductAnalysisResult
import com.example.ui.screens.directory.ECodeDirectoryScreen
import com.example.ui.screens.history.HistoryScreen
import com.example.ui.screens.result.ResultDetailScreen
import com.example.ui.screens.scanner.ScannerScreen
import com.example.ui.screens.scanner.DailyQuotaDialog
import com.example.ui.screens.onboarding.OnboardingScreen
import com.example.ui.screens.authorities.HalalAuthoritiesScreen
import com.example.ui.screens.premium.PremiumPaywallScreen
import com.example.ui.screens.profile.DietaryProfileScreen
import com.example.ui.screens.settings.SettingsScreen
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.viewmodel.DirectoryViewModel
import com.example.ui.viewmodel.HistoryViewModel
import com.example.ui.viewmodel.ProfileViewModel
import com.example.ui.viewmodel.ScanViewModel
import android.content.Context
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.platform.LocalContext

enum class MainTab(
    val title: String,
    val icon: ImageVector,
    val testTag: String
) {
    SCANNER("Scan", Icons.Default.QrCodeScanner, "tab_scanner"),
    DIRECTORY("E-Codes", Icons.Default.MenuBook, "tab_directory"),
    HISTORY("History", Icons.Default.History, "tab_history")
}

@Composable
fun HalalNavHost(
    scanViewModel: ScanViewModel,
    directoryViewModel: DirectoryViewModel,
    historyViewModel: HistoryViewModel,
    profileViewModel: ProfileViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val sharedPrefs = remember { context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE) }
    var onboardingCompleted by remember {
        mutableStateOf(sharedPrefs.getBoolean("pref_onboarding_completed", false))
    }

    if (!onboardingCompleted) {
        OnboardingScreen(
            onFinished = {
                sharedPrefs.edit().putBoolean("pref_onboarding_completed", true).apply()
                onboardingCompleted = true
            },
            modifier = modifier
        )
    } else {
        val showPaywall by scanViewModel.showPaywall.collectAsStateWithLifecycle()
        val showSettings by scanViewModel.showSettings.collectAsStateWithLifecycle()
        val showQuotaDialog by scanViewModel.showQuotaDialog.collectAsStateWithLifecycle()

        if (showQuotaDialog) {
            DailyQuotaDialog(
                viewModel = scanViewModel,
                onDismiss = { scanViewModel.closeQuotaDialog() }
            )
        }

        if (showPaywall) {
            BackHandler {
                scanViewModel.closePaywall()
            }
            PremiumPaywallScreen(
                viewModel = scanViewModel,
                onClose = { scanViewModel.closePaywall() }
            )
        } else if (showSettings) {
            var settingsSubScreen by remember { mutableStateOf("NONE") }
            when (settingsSubScreen) {
                "DIETARY_PROFILE" -> {
                    BackHandler { settingsSubScreen = "NONE" }
                    DietaryProfileScreen(
                        viewModel = profileViewModel,
                        onBack = { settingsSubScreen = "NONE" }
                    )
                }
                "AUTHORITIES" -> {
                    BackHandler { settingsSubScreen = "NONE" }
                    HalalAuthoritiesScreen(
                        onBack = { settingsSubScreen = "NONE" }
                    )
                }
                else -> {
                    BackHandler {
                        scanViewModel.closeSettings()
                    }
                    SettingsScreen(
                        viewModel = scanViewModel,
                        onClose = { scanViewModel.closeSettings() },
                        onOpenDietaryProfile = { settingsSubScreen = "DIETARY_PROFILE" },
                        onOpenAuthorities = { settingsSubScreen = "AUTHORITIES" }
                    )
                }
            }
        } else {
            var currentTab by remember { mutableStateOf(MainTab.SCANNER) }
            var activeResult by remember { mutableStateOf<ProductAnalysisResult?>(null) }
            val userProfile by profileViewModel.userProfile.collectAsStateWithLifecycle()

            // Sync user profile to scan engine
            LaunchedEffect(userProfile) {
                scanViewModel.updateUserProfile(userProfile)
            }

            Scaffold(
                modifier = modifier.fillMaxSize(),
                containerColor = Color.Transparent,
                bottomBar = {
                    if (activeResult == null) {
                        val navDockBg = Brush.verticalGradient(
                            listOf(Color(0xFF12212B), Color(0xFF0C161D))
                        )
                        val navDockBorderColor = Color.White.copy(alpha = 0.10f)

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Transparent,
                                            Color(0xFF081016).copy(alpha = 0.72f),
                                            Color(0xFF081016).copy(alpha = 0.94f)
                                        )
                                    )
                                )
                                .navigationBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .shadow(
                                        elevation = 6.dp,
                                        shape = RoundedCornerShape(22.dp),
                                        spotColor = Color.Black.copy(alpha = 0.45f),
                                        ambientColor = Color.Black.copy(alpha = 0.45f)
                                    )
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(navDockBg)
                                    .border(BorderStroke(1.dp, navDockBorderColor), RoundedCornerShape(22.dp))
                            ) {
                                NavigationBar(
                                    containerColor = Color.Transparent,
                                    tonalElevation = 0.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    MainTab.entries.forEach { tab ->
                                        val isSelected = currentTab == tab
                                        NavigationBarItem(
                                            selected = isSelected,
                                            onClick = { currentTab = tab },
                                            icon = {
                                                Icon(
                                                    imageVector = tab.icon,
                                                    contentDescription = tab.title,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = tab.title,
                                                    fontSize = 11.sp,
                                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                                )
                                            },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = EmeraldPrimary,
                                                selectedTextColor = com.example.ui.theme.MintGreenSoft,
                                                indicatorColor = EmeraldPrimary.copy(alpha = 0.16f),
                                                unselectedIconColor = Color(0xFF94A3B8),
                                                unselectedTextColor = Color(0xFF94A3B8)
                                            ),
                                            modifier = Modifier.testTag(tab.testTag)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    val currentResult = activeResult
                    if (currentResult != null) {
                        BackHandler {
                            activeResult = null
                            scanViewModel.resetState()
                        }
                        ResultDetailScreen(
                            result = currentResult,
                            viewModel = scanViewModel,
                            onBackToScan = {
                                activeResult = null
                                scanViewModel.resetState()
                            }
                        )
                    } else {
                        if (currentTab != MainTab.SCANNER) {
                            BackHandler {
                                currentTab = MainTab.SCANNER
                            }
                        }
                        when (currentTab) {
                            MainTab.SCANNER -> {
                                ScannerScreen(
                                    viewModel = scanViewModel,
                                    onNavigateToResult = { result ->
                                        activeResult = result
                                    }
                                )
                            }
                            MainTab.DIRECTORY -> {
                                ECodeDirectoryScreen(
                                    viewModel = directoryViewModel
                                )
                            }
                            MainTab.HISTORY -> {
                                HistoryScreen(
                                    viewModel = historyViewModel,
                                    onSelectProduct = { result ->
                                        activeResult = result
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

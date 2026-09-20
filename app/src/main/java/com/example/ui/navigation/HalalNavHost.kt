package com.example.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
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
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Verified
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.ProductAnalysisResult
import com.example.ui.screens.authorities.HalalAuthoritiesScreen
import com.example.ui.screens.directory.ECodeDirectoryScreen
import com.example.ui.screens.history.HistoryScreen
import com.example.ui.screens.profile.DietaryProfileScreen
import com.example.ui.screens.result.ResultDetailScreen
import com.example.ui.screens.scanner.ScannerScreen
import com.example.ui.screens.onboarding.OnboardingScreen
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.viewmodel.DirectoryViewModel
import com.example.ui.viewmodel.HistoryViewModel
import com.example.ui.viewmodel.ProfileViewModel
import com.example.ui.viewmodel.ScanViewModel
import android.content.Context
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
        var currentTab by remember { mutableStateOf(MainTab.SCANNER) }
        var activeResult by remember { mutableStateOf<ProductAnalysisResult?>(null) }

        val userProfile by profileViewModel.userProfile.collectAsStateWithLifecycle()

        // Sync user profile to scan engine
        LaunchedEffect(userProfile) {
            scanViewModel.updateUserProfile(userProfile)
        }

        Scaffold(
            modifier = modifier.fillMaxSize(),
            bottomBar = {
                if (activeResult == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                    ) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                            tonalElevation = 0.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .border(
                                    width = 1.5.dp,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                                    shape = RoundedCornerShape(24.dp)
                                )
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
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = EmeraldPrimary,
                                        selectedTextColor = EmeraldPrimary,
                                        indicatorColor = EmeraldPrimary.copy(alpha = 0.15f),
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag(tab.testTag)
                                )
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
                if (activeResult != null) {
                    ResultDetailScreen(
                        result = activeResult!!,
                        viewModel = scanViewModel,
                        onBackToScan = {
                            activeResult = null
                            scanViewModel.resetState()
                        }
                    )
                } else {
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

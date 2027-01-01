package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.HalalDatabase
import com.example.data.repository.HalalRepository
import com.example.data.repository.BillingRepository
import com.example.ui.navigation.HalalNavHost
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.DirectoryViewModel
import com.example.ui.viewmodel.HistoryViewModel
import com.example.ui.viewmodel.ProfileViewModel
import com.example.ui.viewmodel.ScanViewModel
import com.example.util.InAppUpdateManager

class MainActivity : ComponentActivity() {

    private val database by lazy { HalalDatabase.getInstance(applicationContext) }
    private val repository by lazy { HalalRepository(applicationContext, database) }
    private val billingRepository by lazy { BillingRepository(applicationContext) }
    private val profileRepository by lazy { com.example.data.local.ProfilePreferencesRepository(applicationContext) }
    private val inAppUpdateManager by lazy { InAppUpdateManager(applicationContext) }

    private val scanViewModel: ScanViewModel by viewModels {
        ScanViewModel.Factory(repository, billingRepository, profileRepository)
    }

    private val directoryViewModel: DirectoryViewModel by viewModels {
        DirectoryViewModel.Factory(repository)
    }

    private val historyViewModel: HistoryViewModel by viewModels {
        HistoryViewModel.Factory(repository)
    }

    private val profileViewModel: ProfileViewModel by viewModels {
        ProfileViewModel.Factory(profileRepository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.example.util.configureAppCheck(this, intent)
        enableEdgeToEdge(
            statusBarStyle = androidx.activity.SystemBarStyle.dark(android.graphics.Color.parseColor("#07111E")),
            navigationBarStyle = androidx.activity.SystemBarStyle.dark(android.graphics.Color.parseColor("#07111E"))
        )
        window.statusBarColor = android.graphics.Color.parseColor("#07111E")
        window.navigationBarColor = android.graphics.Color.parseColor("#07111E")

        // Check for Flexible In-App Update (the small/background update flow)
        inAppUpdateManager.checkAndStartFlexibleUpdate(this)

        setContent {
            val userProfile by scanViewModel.userProfile.collectAsStateWithLifecycle()
            val isUpdateDownloaded by inAppUpdateManager.isUpdateDownloaded.collectAsStateWithLifecycle()

            MyApplicationTheme(darkTheme = true) {
                com.example.ui.components.GlassBackground(modifier = Modifier.fillMaxSize()) {
                    HalalNavHost(
                        scanViewModel = scanViewModel,
                        directoryViewModel = directoryViewModel,
                        historyViewModel = historyViewModel,
                        profileViewModel = profileViewModel,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Flexible update completed prompt
                    if (isUpdateDownloaded) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF1E293B),
                            border = BorderStroke(1.dp, Color(0xFF5DDE96)),
                            shadowElevation = 8.dp,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(16.dp)
                                .fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SystemUpdate,
                                        contentDescription = null,
                                        tint = Color(0xFF5DDE96),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "Update downloaded!",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White
                                    )
                                }
                                Button(
                                    onClick = { inAppUpdateManager.completeUpdate() },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5DDE96)),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "Restart Now",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF00391F)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        inAppUpdateManager.checkForDownloadedUpdate()
    }

    override fun onDestroy() {
        super.onDestroy()
        inAppUpdateManager.onDestroy()
        billingRepository.destroy()
    }
}


package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.example.data.local.HalalDatabase
import com.example.data.repository.HalalRepository
import com.example.data.repository.BillingRepository
import com.example.ui.navigation.HalalNavHost
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.DirectoryViewModel
import com.example.ui.viewmodel.HistoryViewModel
import com.example.ui.viewmodel.ProfileViewModel
import com.example.ui.viewmodel.ScanViewModel

class MainActivity : ComponentActivity() {

    private val database by lazy { HalalDatabase.getInstance(applicationContext) }
    private val repository by lazy { HalalRepository(applicationContext, database) }
    private val billingRepository by lazy { BillingRepository(applicationContext) }

    private val scanViewModel: ScanViewModel by viewModels {
        ScanViewModel.Factory(repository, billingRepository)
    }

    private val directoryViewModel: DirectoryViewModel by viewModels {
        DirectoryViewModel.Factory(repository)
    }

    private val historyViewModel: HistoryViewModel by viewModels {
        HistoryViewModel.Factory(repository)
    }

    private val profileViewModel: ProfileViewModel by viewModels {
        ProfileViewModel.Factory()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                HalalNavHost(
                    scanViewModel = scanViewModel,
                    directoryViewModel = directoryViewModel,
                    historyViewModel = historyViewModel,
                    profileViewModel = profileViewModel,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}


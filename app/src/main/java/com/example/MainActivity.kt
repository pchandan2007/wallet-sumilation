package com.example

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.AppDatabase
import com.example.repository.FinTeachRepository
import com.example.repository.UserPreferencesRepository
import com.example.repository.WalletRepository
import com.example.ui.FinPocketApp
import com.example.viewmodel.FinTeachViewModel
import com.example.viewmodel.FinTeachViewModelFactory
import com.example.viewmodel.WalletViewModel
import com.example.viewmodel.WalletViewModelFactory

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val db = AppDatabase.getInstance(applicationContext)
        val walletRepository = WalletRepository(db)
        val prefsRepository = UserPreferencesRepository(applicationContext)
        val finTeachRepository = FinTeachRepository()

        setContent {
            val walletViewModel: WalletViewModel = viewModel(
                factory = WalletViewModelFactory(walletRepository, prefsRepository)
            )
            val finTeachViewModel: FinTeachViewModel = viewModel(
                factory = FinTeachViewModelFactory(finTeachRepository, prefsRepository)
            )
            FinPocketApp(
                walletViewModel = walletViewModel,
                finTeachViewModel = finTeachViewModel
            )
        }
    }
}

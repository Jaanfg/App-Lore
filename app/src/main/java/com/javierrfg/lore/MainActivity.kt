package com.javierrfg.lore

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.ViewModelProvider
import com.javierrfg.lore.data.AppDatabase
import com.javierrfg.lore.navigation.AppNavigation
import com.javierrfg.lore.repository.AppRepository
import com.javierrfg.lore.ui.theme.StudyQuestTheme
import com.javierrfg.lore.viewmodel.AppViewModel
import com.javierrfg.lore.viewmodel.AppViewModelFactory
import com.javierrfg.lore.viewmodel.AuthViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Room -> Repository -> ViewModelFactory -> ViewModel
        val database = AppDatabase.getDatabase(applicationContext)
        val repository = AppRepository(database.itemDao())
        val factory = AppViewModelFactory(repository)

        val appViewModel = ViewModelProvider(this, factory)[AppViewModel::class.java]
        val authViewModel = ViewModelProvider(this)[AuthViewModel::class.java]

        setContent {
            StudyQuestTheme {
                AppNavigation(
                    appViewModel = appViewModel,
                    authViewModel = authViewModel
                )
            }
        }
    }
}
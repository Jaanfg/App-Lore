package com.javierrfg.lore

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelProvider
import com.javierrfg.lore.audio.LocalLoreFeedback
import com.javierrfg.lore.audio.rememberLoreFeedbackManager
import com.javierrfg.lore.data.AppDatabase
import com.javierrfg.lore.data.location.ProveedorUbicacionGps
import com.javierrfg.lore.navigation.AppNavigation
import com.javierrfg.lore.repository.AppRepository
import com.javierrfg.lore.repository.GrimorioRepository
import com.javierrfg.lore.repository.PreferenciasRepository
import com.javierrfg.lore.repository.TableroRepository
import com.javierrfg.lore.ui.theme.StudyQuestTheme
import com.javierrfg.lore.viewmodel.AppViewModel
import com.javierrfg.lore.viewmodel.AppViewModelFactory
import com.javierrfg.lore.viewmodel.AuthViewModel
import com.javierrfg.lore.viewmodel.GrimorioViewModel
import com.javierrfg.lore.viewmodel.GrimorioViewModelFactory
import com.javierrfg.lore.viewmodel.PreferenciasViewModel
import com.javierrfg.lore.viewmodel.PreferenciasViewModelFactory
import com.javierrfg.lore.viewmodel.TableroViewModel
import com.javierrfg.lore.viewmodel.TableroViewModelFactory

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Persistencia local (Room -> AppRepository -> AppViewModel)
        val database = AppDatabase.getDatabase(applicationContext)
        val repository = AppRepository(database.itemDao())
        val factory = AppViewModelFactory(repository)

        // Grimorio (GPS + API Open Library + Cloud Firestore)
        val proveedorUbicacion = ProveedorUbicacionGps(applicationContext)
        val grimorioRepository = GrimorioRepository(proveedorUbicacion)
        val grimorioFactory = GrimorioViewModelFactory(grimorioRepository)

        // Tablero Medieval (Ccasillas + Cloud Firestore)
        val tableroRepository = TableroRepository()
        val tableroFactory = TableroViewModelFactory(tableroRepository)

        // Preferencias de Accesibilidad, Tema, Audio e Idioma
        val preferenciasRepository = PreferenciasRepository(applicationContext)
        val preferenciasFactory = PreferenciasViewModelFactory(preferenciasRepository)

        val appViewModel = ViewModelProvider(this, factory)[AppViewModel::class.java]
        val authViewModel = ViewModelProvider(this)[AuthViewModel::class.java]
        val grimorioViewModel = ViewModelProvider(this, grimorioFactory)[GrimorioViewModel::class.java]
        val tableroViewModel = ViewModelProvider(this, tableroFactory)[TableroViewModel::class.java]
        val preferenciasViewModel = ViewModelProvider(this, preferenciasFactory)[PreferenciasViewModel::class.java]

        setContent {
            val preferencias by preferenciasViewModel.preferencias.collectAsState()
            val feedbackManager = rememberLoreFeedbackManager(preferencias = preferencias)

            StudyQuestTheme(preferencias = preferencias) {
                CompositionLocalProvider(LocalLoreFeedback provides feedbackManager) {
                    AppNavigation(
                        appViewModel = appViewModel,
                        authViewModel = authViewModel,
                        grimorioViewModel = grimorioViewModel,
                        tableroViewModel = tableroViewModel,
                        preferenciasViewModel = preferenciasViewModel
                    )
                }
            }
        }
    }
}
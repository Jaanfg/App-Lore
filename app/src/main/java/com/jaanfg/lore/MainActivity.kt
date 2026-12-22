package com.jaanfg.lore

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.ViewModelProvider
import com.jaanfg.lore.audio.LocalLoreFeedback
import com.jaanfg.lore.audio.rememberLoreFeedbackManager
import com.jaanfg.lore.data.AppDatabase
import com.jaanfg.lore.data.location.ProveedorUbicacionGps
import com.jaanfg.lore.navigation.AppNavigation
import com.jaanfg.lore.notifications.FcmTokenManager
import com.jaanfg.lore.notifications.NotificacionesLoreScheduler
import com.jaanfg.lore.repository.AppRepository
import com.jaanfg.lore.repository.GrimorioRepository
import com.jaanfg.lore.repository.PreferenciasRepository
import com.jaanfg.lore.repository.TableroRepository
import com.jaanfg.lore.screens.LoadingScreen
import com.jaanfg.lore.ui.theme.LoreTheme
import com.jaanfg.lore.viewmodel.AppViewModel
import com.jaanfg.lore.viewmodel.AppViewModelFactory
import com.jaanfg.lore.viewmodel.AuthViewModel
import com.jaanfg.lore.viewmodel.GrimorioViewModel
import com.jaanfg.lore.viewmodel.GrimorioViewModelFactory
import com.jaanfg.lore.viewmodel.PreferenciasViewModel
import com.jaanfg.lore.viewmodel.PreferenciasViewModelFactory
import com.jaanfg.lore.viewmodel.TableroViewModel
import com.jaanfg.lore.viewmodel.TableroViewModelFactory

class MainActivity : ComponentActivity() {

    private val lanzadorPermisoNotificaciones = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { concedido ->
        if (concedido) {
            NotificacionesLoreScheduler.verificarAhoraSiPendiente(applicationContext)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        // Canales de notificaciones locales y push FCM + permiso en Android 13+
        NotificacionesLoreScheduler.crearCanal(applicationContext)
        FcmTokenManager.asegurarCanalesNotificacion(applicationContext)
        solicitarPermisoNotificacionesSiCorresponde()

        // Persistencia local (Room -> AppRepository -> AppViewModel)
        val database = AppDatabase.getDatabase(applicationContext)
        val repository = AppRepository(database.itemDao())
        val factory = AppViewModelFactory(repository)

        // Grimorio (GPS + API Open Library + Cloud Firestore)
        val proveedorUbicacion = ProveedorUbicacionGps(applicationContext)
        val grimorioRepository = GrimorioRepository(proveedorUbicacion)
        val grimorioFactory = GrimorioViewModelFactory(grimorioRepository)

        // Tablero Medieval (Casillas + Cloud Firestore)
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
            var mostrarLoading by rememberSaveable { mutableStateOf(!splashMostradoEnProceso) }

            LoreTheme(preferencias = preferencias) {
                CompositionLocalProvider(LocalLoreFeedback provides feedbackManager) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        AppNavigation(
                            appViewModel = appViewModel,
                            authViewModel = authViewModel,
                            grimorioViewModel = grimorioViewModel,
                            tableroViewModel = tableroViewModel,
                            preferenciasViewModel = preferenciasViewModel
                        )

                        AnimatedVisibility(
                            visible = mostrarLoading,
                            enter = EnterTransition.None,
                            exit = fadeOut(
                                animationSpec = tween(
                                    durationMillis = if (preferencias.reducirAnimaciones) 70 else 240
                                )
                            )
                        ) {
                            LoadingScreen(
                                reducirAnimaciones = preferencias.reducirAnimaciones,
                                onFinalizado = {
                                    splashMostradoEnProceso = true
                                    mostrarLoading = false
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    private fun solicitarPermisoNotificacionesSiCorresponde() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val yaConcedido = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!yaConcedido) {
                lanzadorPermisoNotificaciones.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    companion object {
        @Volatile
        private var splashMostradoEnProceso: Boolean = false
    }
}
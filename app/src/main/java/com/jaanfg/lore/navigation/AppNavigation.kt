package com.jaanfg.lore.navigation

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.jaanfg.lore.audio.EfectoSonidoLore
import com.jaanfg.lore.audio.LocalLoreFeedback
import com.jaanfg.lore.audio.PatronHapticoLore
import com.jaanfg.lore.audio.SonidoAmbientalPlayer
import com.jaanfg.lore.components.CompaneroBodyDoublingUi
import com.jaanfg.lore.components.PaywallProSheet
import com.jaanfg.lore.components.RescateRachaDialog
import com.jaanfg.lore.components.TutorialInteractivoDialog
import com.jaanfg.lore.model.ContextoOraculoUsuario
import com.jaanfg.lore.model.ContextoPaywallPro
import com.jaanfg.lore.model.DatosLoreWrapped
import com.jaanfg.lore.model.DivisionLiga
import com.jaanfg.lore.model.FiltroMapaReino
import com.jaanfg.lore.model.IdiomaLore
import com.jaanfg.lore.model.MapaCampusHelper
import com.jaanfg.lore.model.MarcoAvatarLore
import com.jaanfg.lore.model.TemaVisualLore
import com.jaanfg.lore.model.TipoHazana
import com.jaanfg.lore.model.TrofeoPublico
import com.jaanfg.lore.notifications.AlertaRachaScheduler
import com.jaanfg.lore.notifications.FcmTokenManager
import com.jaanfg.lore.notifications.NotificacionesLoreScheduler
import com.jaanfg.lore.screens.*
import com.jaanfg.lore.ui.theme.*
import com.jaanfg.lore.util.CofreDomingoHelper
import com.jaanfg.lore.util.OcrEscanerHelper.encontrarActivity
import com.jaanfg.lore.util.RescateRachaHelper
import com.jaanfg.lore.util.TemporadaSemanalHelper
import com.jaanfg.lore.viewmodel.AppViewModel
import com.jaanfg.lore.viewmodel.AsignaturasViewModel
import com.jaanfg.lore.viewmodel.AuthViewModel
import com.jaanfg.lore.viewmodel.CooperativoGremioViewModel
import com.jaanfg.lore.viewmodel.EnfoqueAvanzadoViewModel
import com.jaanfg.lore.viewmodel.GremioViewModel
import com.jaanfg.lore.viewmodel.GrimorioViewModel
import com.jaanfg.lore.viewmodel.LogroTrofeo
import com.jaanfg.lore.viewmodel.MapaReinoViewModel
import com.jaanfg.lore.viewmodel.OraculoViewModel
import com.jaanfg.lore.viewmodel.PreferenciasViewModel
import com.jaanfg.lore.viewmodel.RangoTrofeo
import com.jaanfg.lore.viewmodel.ReinoSaberViewModel
import com.jaanfg.lore.viewmodel.SuscripcionViewModel
import com.jaanfg.lore.viewmodel.TableroViewModel
import com.jaanfg.lore.widget.EstadoWidgetLore
import com.jaanfg.lore.widget.LoreWidgetStateStore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val RUTA_VERIFICAR_CORREO = "verificar_correo"
private const val RUTA_GREMIO = "gremio"
private const val RUTA_CHAT_GREMIO = "gremio_chat/{amigoUid}"
private fun crearRutaChatGremio(amigoUid: String): String = "gremio_chat/$amigoUid"
private const val RUTA_LECTOR_GRIMORIO = "grimorio_lector/{cronicaId}"
private fun crearRutaLectorGrimorio(cronicaId: String): String = "grimorio_lector/$cronicaId"
private const val PREFS_RESCATE_RACHA = "lore_rescate_racha_prefs"

private data class PestanaBottomBar(
    val ruta: String,
    val etiquetaEs: String,
    val etiquetaEn: String,
    val icono: ImageVector
)

@Composable
fun AppNavigation(
    appViewModel: AppViewModel,
    authViewModel: AuthViewModel,
    grimorioViewModel: GrimorioViewModel,
    tableroViewModel: TableroViewModel,
    preferenciasViewModel: PreferenciasViewModel,
    gremioViewModel: GremioViewModel = viewModel(),
    cooperativoViewModel: CooperativoGremioViewModel = viewModel(),
    asignaturasViewModel: AsignaturasViewModel = viewModel(),
    oraculoViewModel: OraculoViewModel = viewModel(),
    reinoSaberViewModel: ReinoSaberViewModel = viewModel(),
    enfoqueAvanzadoViewModel: EnfoqueAvanzadoViewModel = viewModel(),
    suscripcionViewModel: SuscripcionViewModel = viewModel(),
    mapaReinoViewModel: MapaReinoViewModel = viewModel()
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val rutaActual = backStackEntry?.destination?.route
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val uiState by appViewModel.uiState.collectAsState()
    val authState by authViewModel.authState.collectAsState()
    val grimorioState by grimorioViewModel.uiState.collectAsState()
    val tableroState by tableroViewModel.uiState.collectAsState()
    val gremioState by gremioViewModel.uiState.collectAsState()
    val cooperativoState by cooperativoViewModel.uiState.collectAsState()
    val asignaturasState by asignaturasViewModel.uiState.collectAsState()
    val oraculoState by oraculoViewModel.uiState.collectAsState()
    val reinoState by reinoSaberViewModel.uiState.collectAsState()
    val enfoqueAvanzadoState by enfoqueAvanzadoViewModel.uiState.collectAsState()
    val suscripcionState by suscripcionViewModel.uiState.collectAsState()
    val mapaState by mapaReinoViewModel.uiState.collectAsState()
    val preferencias by preferenciasViewModel.preferencias.collectAsState()
    val reducirAnimaciones = preferencias.reducirAnimaciones
    val esIngles = LocalLoreIdioma.current == IdiomaLore.INGLES
    val feedback = LocalLoreFeedback.current

    var versionCofreDomingo by remember { mutableIntStateOf(0) }
    var yaRescatoRachaHoy by remember(authState.uid) { mutableStateOf(false) }
    var rescateDescartadoSesion by remember(authState.uid) { mutableStateOf(false) }
    var habiaSidoProEnSesion by remember(authState.uid) { mutableStateOf(false) }
    var abrirReinoEnVivoDesdeWidget by remember { mutableStateOf(false) }
    var abrirOraculoEnCombate by remember { mutableStateOf(false) }
    var filtroInicialMapa by remember { mutableStateOf(FiltroMapaReino.TODOS) }
    var bonoTerritorioSantuarioPendiente by remember(authState.uid) { mutableStateOf<String?>(null) }

    val xpSemanalPropia = remember(uiState.misiones) {
        TemporadaSemanalHelper.calcularXpSemanal(uiState.misiones)
    }

    val estadoCofreDomingo = remember(
        authState.uid,
        uiState.misiones,
        versionCofreDomingo
    ) {
        CofreDomingoHelper.calcularEstadoSemana(
            context = context,
            uid = authState.uid,
            misiones = uiState.misiones
        )
    }

    val estadoRescateRacha = remember(uiState.misiones, yaRescatoRachaHoy) {
        RescateRachaHelper.evaluarVentanaRescate(
            misiones = uiState.misiones,
            yaRescatadaHoy = yaRescatoRachaHoy
        )
    }

    val pestanasBottomBar = remember {
        listOf(
            PestanaBottomBar(Rutas.INICIO, "Inicio", "Home", LoreIcons.Inicio),
            PestanaBottomBar(Rutas.LISTADO, "Misiones", "Quests", LoreIcons.ListadoMisiones),
            PestanaBottomBar(Rutas.TABLERO, "Tablero", "Board", LoreIcons.Tablero),
            PestanaBottomBar(Rutas.GRIMORIO, "Grimorio", "Grimoire", LoreIcons.Grimorio),
            PestanaBottomBar(RUTA_GREMIO, "Gremio", "Guild", LoreIcons.Social)
        )
    }
    val rutasConBottomBar = remember(pestanasBottomBar) {
        pestanasBottomBar.map { it.ruta }.toSet()
    }
    val mostrarBottomBar = authState.estaAutenticado &&
            !authState.requiereCompletarPerfil &&
            !authState.requiereVerificarCorreo &&
            rutaActual in rutasConBottomBar

    val navegarPestanaPrincipal: (String) -> Unit = { destino ->
        if (rutaActual != destino) {
            navController.navigate(destino) {
                popUpTo(Rutas.INICIO) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    val abrirAtlasVivo: (FiltroMapaReino) -> Unit = { filtro ->
        filtroInicialMapa = filtro
        mapaReinoViewModel.aplicarFiltroInicial(filtro)
        navController.navigate(Rutas.MAPA_REINO) {
            launchSingleTop = true
        }
    }

    val lanzadorPermisoNotificaciones = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* el sistema gestiona el permiso */ }

    val cerrarSesionSeguro: () -> Unit = {
        val uidActual = authState.uid
        coroutineScope.launch {
            FcmTokenManager.chatAbiertoConUid = ""
            AlertaRachaScheduler.cancelar(context)
            SonidoAmbientalPlayer.detener()
            bonoTerritorioSantuarioPendiente = null
            abrirOraculoEnCombate = false
            enfoqueAvanzadoViewModel.detenerBloqueVivo(context)
            suscripcionViewModel.cerrarPaywall()
            LoreWidgetStateStore.guardarYActualizarWidget(
                context,
                EstadoWidgetLore(autenticado = false)
            )
            if (uidActual.isNotBlank()) {
                FcmTokenManager.desvincularTokenDispositivo(uidActual)
            }
            authViewModel.cerrarSesion()
        }
    }

    val destinoInicial = when {
        !authState.estaAutenticado -> Rutas.LOGIN
        authState.requiereCompletarPerfil -> Rutas.REGISTRO
        authState.requiereVerificarCorreo -> RUTA_VERIFICAR_CORREO
        else -> Rutas.INICIO
    }

    LaunchedEffect(authState.uid, authState.correoUsuario) {
        appViewModel.establecerUsuario(authState.uid, authState.correoUsuario)
        grimorioViewModel.establecerUsuario(authState.uid)
        tableroViewModel.establecerUsuario(authState.uid)
        asignaturasViewModel.establecerUsuario(authState.uid)
        reinoSaberViewModel.establecerUsuario(context, authState.uid)
        mapaReinoViewModel.establecerUsuario(context, authState.uid)
        suscripcionViewModel.inicializar(
            context = context,
            uid = authState.uid,
            nombreVisible = authState.perfilPublico.etiquetaPrincipal
        )
        authViewModel.cargarFotoLocalGuardada(context, authState.uid)

        if (authState.uid.isNotBlank()) {
            val prefsRescate = context.applicationContext.getSharedPreferences(PREFS_RESCATE_RACHA, Context.MODE_PRIVATE)
            val fechasGuardadas = prefsRescate.getStringSet("fechas_${authState.uid}", emptySet())?.toSet().orEmpty()
            appViewModel.cargarFechasRescatadas(fechasGuardadas)
            yaRescatoRachaHoy = suscripcionViewModel.yaRescatoRachaHoy(context)
        } else {
            yaRescatoRachaHoy = false
        }
    }

    // Acceso directo desde el botón "Enfoque / Salvar" del Widget Glance v2
    LaunchedEffect(
        authState.estaAutenticado,
        authState.requiereCompletarPerfil,
        authState.requiereVerificarCorreo
    ) {
        if (authState.estaAutenticado &&
            !authState.requiereCompletarPerfil &&
            !authState.requiereVerificarCorreo
        ) {
            val destinoWidget = LoreWidgetStateStore.consumirDestinoPendiente(context.encontrarActivity())
            if (destinoWidget == LoreWidgetStateStore.DESTINO_ENFOQUE) {
                abrirReinoEnVivoDesdeWidget = true
                navController.navigate(Rutas.REINO_SABER) {
                    launchSingleTop = true
                }
            }
        }
    }

    LaunchedEffect(suscripcionState.esPro) {
        oraculoViewModel.actualizarEstadoPro(suscripcionState.esPro)
        appViewModel.actualizarEstadoPro(suscripcionState.esPro)
        mapaReinoViewModel.desactivarCalorSiNoEsPro(suscripcionState.esPro)
        if (suscripcionState.esPro) {
            habiaSidoProEnSesion = true
        }
    }

    // Reversión automática de cosméticos Pro si la suscripción vence o se desactiva en Debug
    LaunchedEffect(
        authState.estaAutenticado,
        authState.uid,
        suscripcionState.esPro,
        preferencias.temaVisual,
        preferencias.marcoAvatar
    ) {
        if (!authState.estaAutenticado || authState.uid.isBlank() || suscripcionState.esPro) {
            return@LaunchedEffect
        }
        val tieneCosmeticoPro = preferencias.temaVisual.soloPro || preferencias.marcoAvatar.soloPro
        if (!tieneCosmeticoPro) return@LaunchedEffect

        if (!habiaSidoProEnSesion) {
            delay(850L)
        }

        if (!suscripcionState.esPro) {
            if (preferencias.temaVisual.soloPro) {
                preferenciasViewModel.cambiarTemaVisual(TemaVisualLore.CLASICO)
            }
            if (preferencias.marcoAvatar.soloPro) {
                preferenciasViewModel.cambiarMarcoAvatar(MarcoAvatarLore.CLASICO)
            }
        }
    }

    // Sincronización pública del marco de avatar Pro en El Gremio
    LaunchedEffect(
        authState.uid,
        authState.estaAutenticado,
        authState.perfilCargado,
        authState.requiereCompletarPerfil,
        authState.requiereVerificarCorreo,
        suscripcionState.esPro,
        preferencias.marcoAvatar
    ) {
        if (authState.estaAutenticado &&
            authState.perfilCargado &&
            !authState.requiereCompletarPerfil &&
            !authState.requiereVerificarCorreo &&
            authState.uid.isNotBlank()
        ) {
            val marcoPublico = if (suscripcionState.esPro) {
                preferencias.marcoAvatar.clave
            } else {
                MarcoAvatarLore.CLASICO.clave
            }
            runCatching {
                FirebaseFirestore.getInstance()
                    .collection("usuarios_publicos")
                    .document(authState.uid)
                    .set(mapOf("marcoAvatarClave" to marcoPublico), SetOptions.merge())
            }
        }
    }

    // Sincronización de XP semanal (lunes a domingo) para Liga Semanal
    LaunchedEffect(
        authState.uid,
        authState.estaAutenticado,
        authState.perfilCargado,
        authState.requiereCompletarPerfil,
        authState.requiereVerificarCorreo,
        xpSemanalPropia
    ) {
        if (authState.estaAutenticado &&
            authState.perfilCargado &&
            !authState.requiereCompletarPerfil &&
            !authState.requiereVerificarCorreo &&
            authState.uid.isNotBlank()
        ) {
            val claveSemana = TemporadaSemanalHelper.claveSemanaActual()
            runCatching {
                FirebaseFirestore.getInstance()
                    .collection("usuarios_publicos")
                    .document(authState.uid)
                    .set(
                        mapOf(
                            "xpSemanal" to xpSemanalPropia,
                            "semanaXpClave" to claveSemana
                        ),
                        SetOptions.merge()
                    )
            }
        }
    }

    // Bono mensual automático de +2 Escudos de Racha para miembros Lore Pro
    LaunchedEffect(authState.uid, suscripcionState.esPro, uiState.progresoCargado) {
        if (authState.uid.isNotBlank() && suscripcionState.esPro && uiState.progresoCargado) {
            suscripcionViewModel.verificarBonoMensualEscudosPro(context) { cantidad ->
                appViewModel.acreditarEscudosMensualesPro(cantidad)
            }
        }
    }

    LaunchedEffect(
        authState.uid,
        authState.perfilPublico.etiquetaPrincipal,
        authState.datosPrivados.iniciales
    ) {
        enfoqueAvanzadoViewModel.establecerContextoUsuario(
            context = context,
            uid = authState.uid,
            nombreVisible = authState.perfilPublico.etiquetaPrincipal,
            iniciales = authState.datosPrivados.iniciales
        )
    }

    LaunchedEffect(enfoqueAvanzadoState.servicio.completadoId) {
        if (enfoqueAvanzadoState.servicio.completadoId > 0L) {
            enfoqueAvanzadoViewModel.consumirRecompensaSiCompletado { minutos, fuePartyRaid ->
                feedback.feedbackEvento(EfectoSonidoLore.VICTORIA, PatronHapticoLore.EXITO)
                appViewModel.registrarRecompensaEnfoqueVivo(minutos, fuePartyRaid)
                val santuarioBono = bonoTerritorioSantuarioPendiente
                if (!santuarioBono.isNullOrBlank()) {
                    bonoTerritorioSantuarioPendiente = null
                    val xpExtra = ((minutos * 4) * 0.15f).toInt().coerceAtLeast(15)
                    appViewModel.registrarRecompensaCooperativa(
                        xp = xpExtra,
                        monedas = 0,
                        tituloEvento = "Bono Territorial ($santuarioBono +15% XP)"
                    )
                }
            }
        }
    }

    LaunchedEffect(authState.estaAutenticado, authState.requiereVerificarCorreo, authState.uid) {
        FcmTokenManager.asegurarCanalesNotificacion(context)
        if (authState.estaAutenticado && !authState.requiereVerificarCorreo && authState.uid.isNotBlank()) {
            FcmTokenManager.registrarTokenDispositivo(authState.uid)
            AlertaRachaScheduler.programarSiguienteAlerta(context)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val tienePermiso = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!tienePermiso) {
                    lanzadorPermisoNotificaciones.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        } else {
            AlertaRachaScheduler.cancelar(context)
        }
    }

    LaunchedEffect(
        authState.uid,
        authState.perfilPublico.etiquetaPrincipal,
        authState.perfilPublico.nombreUsuario,
        authState.perfilPublico.fotoUrl,
        authState.datosPrivados.iniciales,
        uiState.nivelActual,
        uiState.xpTotal,
        xpSemanalPropia,
        uiState.rachaDias,
        authState.amigos
    ) {
        if (authState.estaAutenticado && authState.uid.isNotBlank()) {
            reinoSaberViewModel.actualizarLigaSemanal(
                context = context,
                uidPropio = authState.uid,
                nombrePropio = authState.perfilPublico.etiquetaPrincipal,
                usuarioPropio = authState.perfilPublico.nombreUsuario,
                fotoPropia = authState.perfilPublico.fotoUrl,
                inicialesPropias = authState.datosPrivados.iniciales,
                nivelPropio = uiState.nivelActual,
                xpPropia = uiState.xpTotal,
                rachaPropia = uiState.rachaDias,
                amigos = authState.amigos,
                xpSemanalPropia = xpSemanalPropia
            )
        }
    }

    LaunchedEffect(
        authState.estaAutenticado,
        authState.requiereCompletarPerfil,
        authState.requiereVerificarCorreo,
        uiState.rachaDias,
        uiState.rachaAseguradaHoy,
        uiState.nivelActual,
        uiState.xpTotal,
        xpSemanalPropia,
        uiState.totalPendientes,
        uiState.misiones,
        estadoCofreDomingo
    ) {
        val sesionActiva = authState.estaAutenticado &&
                !authState.requiereCompletarPerfil &&
                !authState.requiereVerificarCorreo
        val proximaMision = uiState.misiones.firstOrNull { !it.completada }
        val snapshot = if (sesionActiva) {
            EstadoWidgetLore(
                autenticado = true,
                rachaDias = uiState.rachaDias,
                rachaAseguradaHoy = uiState.rachaAseguradaHoy,
                nivelActual = uiState.nivelActual,
                xpTotal = uiState.xpTotal,
                xpSemanal = xpSemanalPropia,
                pendientes = uiState.totalPendientes,
                proximaMisionTitulo = proximaMision?.titulo.orEmpty(),
                proximaMisionFecha = proximaMision?.fechaEntrega.orEmpty(),
                diasSemanaCumplidos = estadoCofreDomingo.diasCumplidos.coerceAtMost(estadoCofreDomingo.metaDias),
                cofreDomingoListo = estadoCofreDomingo.puedeReclamar
            )
        } else {
            EstadoWidgetLore(autenticado = false)
        }
        LoreWidgetStateStore.guardarYActualizarWidget(context, snapshot)
    }

    LaunchedEffect(authState.estaAutenticado, authState.requiereVerificarCorreo, authState.uid, uiState.misiones) {
        if (authState.estaAutenticado && !authState.requiereVerificarCorreo && authState.uid.isNotBlank()) {
            NotificacionesLoreScheduler.sincronizarRecordatorios(
                context = context,
                uid = authState.uid,
                misiones = uiState.misiones
            )
        } else {
            NotificacionesLoreScheduler.cancelarRecordatorios(context)
        }
    }

    LaunchedEffect(
        authState.uid,
        authState.perfilPublico.etiquetaPrincipal,
        authState.perfilPublico.nombreUsuario,
        authState.perfilPublico.fotoUrl,
        authState.perfilPublico.amigosUids
    ) {
        gremioViewModel.establecerContextoUsuario(
            uid = authState.uid,
            nombreVisible = authState.perfilPublico.etiquetaPrincipal,
            nombreUsuario = authState.perfilPublico.nombreUsuario,
            fotoUrl = authState.perfilPublico.fotoUrl,
            amigosUids = authState.perfilPublico.amigosUids
        )
        cooperativoViewModel.establecerContextoUsuario(
            uid = authState.uid,
            nombreVisible = authState.perfilPublico.etiquetaPrincipal,
            amigosUids = authState.perfilPublico.amigosUids
        )
    }

    LaunchedEffect(uiState.nivelActual) {
        tableroViewModel.actualizarNivelJugador(uiState.nivelActual)
    }

    LaunchedEffect(authState.uid, uiState.monedas, uiState.llaves) {
        tableroViewModel.sincronizarEconomiaCompartida(uiState.monedas, uiState.llaves)
    }

    LaunchedEffect(tableroState.movimientosEconomiaPendientes) {
        tableroState.movimientosEconomiaPendientes.forEach { movimiento ->
            appViewModel.aplicarMovimientoTablero(movimiento.deltaMonedas, movimiento.deltaLlaves)
            tableroViewModel.marcarMovimientoEconomiaAplicado(movimiento.id)
        }
    }

    LaunchedEffect(
        authState.uid, authState.perfilCargado, authState.requiereCompletarPerfil, authState.requiereVerificarCorreo,
        uiState.nivelActual, uiState.xpTotal, uiState.tituloHeroe,
        uiState.rachaDias, uiState.totalCompletadas, uiState.misiones, uiState.logros
    ) {
        if (authState.estaAutenticado && authState.perfilCargado && !authState.requiereCompletarPerfil && !authState.requiereVerificarCorreo) {
            val asignaturas = uiState.misiones.map { it.asignatura }.filter { it.isNotBlank() }
            val trofeos = uiState.logros.filter { it.obtenido }.map { TrofeoPublico(it.id, it.titulo, it.rango.etiqueta) }
            authViewModel.sincronizarResumenPublico(
                nivelActual = uiState.nivelActual,
                xpTotal = uiState.xpTotal,
                tituloHeroe = uiState.tituloHeroe,
                rachaDias = uiState.rachaDias,
                misionesCompletadas = uiState.totalCompletadas,
                totalMisiones = uiState.misiones.size,
                asignaturas = asignaturas,
                trofeosObtenidos = trofeos
            )
        }
    }

    LaunchedEffect(authState.uid, authState.perfilCargado, authState.requiereVerificarCorreo, uiState.monedas, uiState.llaves, uiState.escudosRacha) {
        if (authState.estaAutenticado && authState.perfilCargado && !authState.requiereVerificarCorreo) {
            authViewModel.sincronizarInventarioPrivado(uiState.monedas, uiState.llaves, uiState.escudosRacha)
        }
    }

    LaunchedEffect(
        tableroState.cargando, tableroState.estado.uidUsuario,
        tableroState.estado.biomaMaximoAlcanzado, tableroState.estado.duelosGanados,
        tableroState.estado.puertasSelladasAbiertas, tableroState.estado.campanasCompletadas,
        tableroState.estado.misionesAportadas
    ) {
        if (!tableroState.cargando && tableroState.estado.uidUsuario.isNotBlank()) {
            appViewModel.sincronizarMetricasTablero(
                biomaMaximoAlcanzado = tableroState.estado.biomaMaximoAlcanzado,
                duelosGanados = tableroState.estado.duelosGanados,
                puertasSelladasAbiertas = tableroState.estado.puertasSelladasAbiertas,
                campanasCompletadas = tableroState.estado.campanasCompletadas,
                misionesAportadas = tableroState.estado.misionesAportadas
            )
        }
    }

    LaunchedEffect(
        authState.estaAutenticado,
        authState.requiereCompletarPerfil,
        authState.requiereVerificarCorreo
    ) {
        val destino = when {
            !authState.estaAutenticado -> Rutas.LOGIN
            authState.requiereCompletarPerfil -> Rutas.REGISTRO
            authState.requiereVerificarCorreo -> RUTA_VERIFICAR_CORREO
            else -> Rutas.INICIO
        }
        if (navController.currentDestination?.route != destino) {
            navController.navigate(destino) { popUpTo(0) { inclusive = true } }
        }
    }

    LaunchedEffect(authState.estaAutenticado, authState.requiereVerificarCorreo, uiState.notificacionLogro) {
        val logro = uiState.notificacionLogro
        if (authState.estaAutenticado && !authState.requiereVerificarCorreo && logro != null) {
            feedback.feedbackEvento(EfectoSonidoLore.TROFEO, PatronHapticoLore.EXITO)
            gremioViewModel.publicarHazanaAutomatica(
                claveUnica = "trofeo_${logro.id}",
                tipo = TipoHazana.TROFEO,
                titulo = "Desbloqueó el trofeo \"${logro.titulo}\"",
                detalle = "Trofeo de ${logro.rango.etiqueta} desbloqueado en Lore"
            )
            delay(4500L)
            appViewModel.descartarNotificacionLogro()
        }
    }

    LaunchedEffect(authState.estaAutenticado, authState.requiereVerificarCorreo, uiState.notificacionNivel) {
        val nivel = uiState.notificacionNivel
        if (authState.estaAutenticado && !authState.requiereVerificarCorreo && nivel != null) {
            feedback.feedbackEvento(EfectoSonidoLore.SUBIR_NIVEL, PatronHapticoLore.EXITO)
            gremioViewModel.publicarHazanaAutomatica(
                claveUnica = "nivel_$nivel",
                tipo = TipoHazana.SUBIDA_NIVEL,
                titulo = "Alcanzó el Nivel $nivel",
                detalle = "Rango actual: ${uiState.tituloHeroe}"
            )
            delay(4500L)
            appViewModel.descartarNotificacionNivel()
        }
    }

    CompositionLocalProvider(LocalLorePlan provides suscripcionState) {
        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    if (mostrarBottomBar) {
                        LoreBottomNavigationBar(
                            pestanas = pestanasBottomBar,
                            rutaActual = rutaActual,
                            dadosDisponibles = tableroState.estado.dadosDisponibles,
                            notificacionesGremio = gremioState.totalNotificacionesGremio,
                            onSeleccionar = navegarPestanaPrincipal
                        )
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding)
                ) {
                    NavHost(navController = navController, startDestination = destinoInicial) {
                        composable(Rutas.LOGIN) {
                            LoginScreen(
                                authState = authState,
                                onIniciarSesion = { correoOUsuario, pass -> authViewModel.iniciarSesion(correoOUsuario, pass) },
                                onRecuperarContrasena = { correoOUsuario -> authViewModel.enviarRecuperacionContrasena(correoOUsuario) },
                                onIniciarConGoogle = { idToken -> authViewModel.iniciarSesionConGoogle(idToken) },
                                onErrorGoogle = { msg -> authViewModel.mostrarErrorGoogle(msg) },
                                onIrARegistro = {
                                    authViewModel.limpiarError()
                                    authViewModel.limpiarMensajeInfo()
                                    navController.navigate(Rutas.REGISTRO)
                                },
                                onLimpiarError = { authViewModel.limpiarError() },
                                onLimpiarInfo = { authViewModel.limpiarMensajeInfo() }
                            )
                        }

                        composable(Rutas.REGISTRO) {
                            RegistroScreen(
                                authState = authState,
                                esCompletarPerfilGoogle = authState.estaAutenticado && authState.requiereCompletarPerfil,
                                onVerificarUsuario = { authViewModel.verificarDisponibilidadUsuario(it) },
                                onResetearDisponibilidad = { authViewModel.resetearDisponibilidadUsuario() },
                                onRegistrarLore = { correo, datos, pass, confirmar, fotoUri ->
                                    authViewModel.registrarCuentaLore(context, correo, datos, pass, confirmar, fotoUri)
                                },
                                onCompletarPerfilGoogle = { datos, fotoUri ->
                                    authViewModel.completarPerfilGoogle(context, datos, fotoUri)
                                },
                                onIniciarConGoogle = { authViewModel.iniciarSesionConGoogle(it) },
                                onErrorGoogle = { authViewModel.mostrarErrorGoogle(it) },
                                onVolverALogin = {
                                    authViewModel.limpiarError()
                                    navController.popBackStack()
                                },
                                onCerrarSesionGoogle = cerrarSesionSeguro,
                                onLimpiarError = { authViewModel.limpiarError() }
                            )
                        }

                        composable(RUTA_VERIFICAR_CORREO) {
                            VerificarCorreoScreen(
                                authState = authState,
                                onComprobarVerificacion = { authViewModel.comprobarVerificacionCorreo() },
                                onReenviarCorreo = { authViewModel.reenviarCorreoVerificacion() },
                                onCerrarSesion = cerrarSesionSeguro
                            )
                        }

                        composable(Rutas.INICIO) {
                            val ultimaLectura = remember(grimorioState.cronicas) {
                                grimorioState.cronicas
                                    .filter { it.tieneDocumentoAdjunto }
                                    .maxByOrNull { maxOf(it.fechaActualizacion, it.fechaCreacion) }
                            }
                            val sedeConfigurada = mapaState.estadoCatedra.sede != null
                            val selloPendiente = sedeConfigurada &&
                                    mapaState.estadoCatedra.diasCumplidosSemana < mapaState.estadoCatedra.metaSemanal

                            InicioScreen(
                                uiState = uiState,
                                nombreSaludo = authState.nombreSaludo,
                                inicialesUsuario = authState.datosPrivados.iniciales,
                                avatarUsuario = authState.avatarParaMostrar,
                                totalCronicasGuardadas = grimorioState.cronicas.size,
                                dadosDisponiblesTablero = tableroState.estado.dadosDisponibles,
                                ultimaLectura = ultimaLectura,
                                totalAsignaturasCursando = asignaturasState.cursando.size,
                                estadoCofreDomingo = estadoCofreDomingo,
                                onReclamarCofreDomingo = {
                                    if (CofreDomingoHelper.marcarReclamadoEstaSemana(context, authState.uid)) {
                                        versionCofreDomingo++
                                        appViewModel.reclamarCofreDomingo()
                                    }
                                },
                                onIrATablero = { navegarPestanaPrincipal(Rutas.TABLERO) },
                                onIrAGrimorio = { navegarPestanaPrincipal(Rutas.GRIMORIO) },
                                onIrAListado = { navegarPestanaPrincipal(Rutas.LISTADO) },
                                onIrACalendario = { navController.navigate(Rutas.CALENDARIO) },
                                onIrAPerfil = { navController.navigate(Rutas.PERFIL) },
                                onIrARecompensas = { navController.navigate(Rutas.RECOMPENSAS) },
                                onIrAAsignaturas = { navController.navigate(Rutas.ASIGNATURAS) },
                                onIrAOraculo = {
                                    abrirOraculoEnCombate = false
                                    navController.navigate(Rutas.ORACULO)
                                },
                                onIrAReinoSaber = {
                                    abrirReinoEnVivoDesdeWidget = false
                                    navController.navigate(Rutas.REINO_SABER)
                                },
                                onAbrirMision = { navController.navigate(Rutas.crearRutaDetalle(it)) },
                                onAbrirLectura = { navController.navigate(crearRutaLectorGrimorio(it)) },
                                onCrearMision = { navController.navigate(Rutas.FORMULARIO_NUEVO) },
                                companerosEnVivoCount = enfoqueAvanzadoState.companerosEnVivo.size,
                                sedeCatedraConfigurada = sedeConfigurada,
                                selloCatedraHoyPendiente = selloPendiente,
                                onIrAAtlas = { abrirAtlasVivo(FiltroMapaReino.TODOS) },
                                onIrAEnVivo = {
                                    abrirReinoEnVivoDesdeWidget = true
                                    navController.navigate(Rutas.REINO_SABER) {
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }

                        composable(Rutas.MAPA_REINO) {
                            LaunchedEffect(filtroInicialMapa) {
                                mapaReinoViewModel.aplicarFiltroInicial(filtroInicialMapa)
                                mapaReinoViewModel.refrescarEstadoCatedra(context)
                            }

                            val esMapaOscuro = LocalLoreColors.current.superficie.luminance() < 0.4f

                            val santuariosMapa = remember(
                                grimorioState.cronicas,
                                mapaState.latUsuario,
                                mapaState.lonUsuario,
                                mapaState.estadoCatedra.sede
                            ) {
                                MapaCampusHelper.construirPinesSantuarios(
                                    cronicas = grimorioState.cronicas,
                                    latUsuario = mapaState.latUsuario,
                                    lonUsuario = mapaState.lonUsuario,
                                    sedeClases = mapaState.estadoCatedra.sede
                                )
                            }

                            val paresCercanos = remember(gremioState.usuariosCercanos) {
                                gremioState.usuariosCercanos.map { it.perfil to it.distanciaMetros }
                            }
                            val mapaEstudiandoAhora = remember(enfoqueAvanzadoState.companerosEnVivo) {
                                enfoqueAvanzadoState.companerosEnVivo.associate {
                                    it.nombreVisible.trim().lowercase() to it.asignatura
                                }
                            }
                            val aventurerosMapa = remember(paresCercanos, mapaEstudiandoAhora) {
                                MapaCampusHelper.construirAurasCercanos(
                                    cercanos = paresCercanos,
                                    nombresEstudiandoAhora = mapaEstudiandoAhora
                                )
                            }

                            MapaReinoScreen(
                                uiState = mapaState,
                                santuarios = santuariosMapa,
                                aventureros = aventurerosMapa,
                                raidsActivas = cooperativoState.raids,
                                amigosUids = authState.perfilPublico.amigosUids,
                                compartirProximidadRadar = authState.datosPrivados.privacidad.compartirProximidadCampus,
                                escaneandoRadar = gremioState.escaneandoCercanos,
                                esModoOscuro = esMapaOscuro,
                                onCambiarFiltro = { mapaReinoViewModel.cambiarFiltro(it) },
                                onAlternarCalorPro = {
                                    mapaReinoViewModel.alternarMapaCalorPro(
                                        esPro = suscripcionState.esPro,
                                        onAbrirPaywall = { suscripcionViewModel.abrirPaywall(ContextoPaywallPro.ATLAS_PRO) }
                                    )
                                },
                                onSeleccionarElemento = { mapaReinoViewModel.seleccionarElemento(it) },
                                onCerrarSeleccion = { mapaReinoViewModel.cerrarSeleccion() },
                                onSolicitarUbicacion = {
                                    mapaReinoViewModel.actualizarUbicacionActual(
                                        context = context,
                                        centrarCamara = true
                                    ) { lat, lon ->
                                        if (authState.datosPrivados.privacidad.compartirProximidadCampus) {
                                            authViewModel.actualizarUbicacionAproximada(lat, lon)
                                        }
                                    }
                                },
                                onPermisoUbicacionDenegado = {
                                    mapaReinoViewModel.registrarPermisoUbicacionDenegado()
                                },
                                onCambiarVisibilidadRadar = { activo ->
                                    authViewModel.actualizarPrivacidad(
                                        authState.datosPrivados.privacidad.copy(compartirProximidadCampus = activo)
                                    )
                                    if (activo) {
                                        gremioViewModel.escanearAventurerosCercanos(
                                            context = context,
                                            compartirUbicacionPropia = true,
                                            onUbicacionPropiaCapturada = { lat, lon ->
                                                authViewModel.actualizarUbicacionAproximada(lat, lon)
                                            }
                                        )
                                    }
                                },
                                onEscanearRadar = { compartirAhora ->
                                    gremioViewModel.escanearAventurerosCercanos(
                                        context = context,
                                        compartirUbicacionPropia = compartirAhora,
                                        onUbicacionPropiaCapturada = { lat, lon ->
                                            authViewModel.actualizarUbicacionAproximada(lat, lon)
                                        }
                                    )
                                },
                                onGuardarSedeClases = { nombre, lat, lon, metaDias ->
                                    mapaReinoViewModel.guardarSedeClases(
                                        context = context,
                                        nombre = nombre,
                                        latitud = lat,
                                        longitud = lon,
                                        metaDiasSemana = metaDias
                                    )
                                },
                                onSellarAsistenciaHoy = { permitirDebug ->
                                    mapaReinoViewModel.sellarAsistenciaHoy(
                                        context = context,
                                        permitirModoDebug = permitirDebug
                                    ) { res ->
                                        feedback.feedbackEvento(EfectoSonidoLore.VICTORIA, PatronHapticoLore.EXITO)
                                        if (res.xpGanada > 0 || res.monedasGanadas > 0) {
                                            appViewModel.registrarRecompensaCooperativa(
                                                xp = res.xpGanada,
                                                monedas = res.monedasGanadas,
                                                tituloEvento = if (res.activoFuegoTresDias) "Sello + Fuego 3 días" else "Sello de Cátedra"
                                            )
                                        }
                                        if (res.dadosGanados > 0) {
                                            tableroViewModel.otorgarDadosSelloCatedra(
                                                cantidad = res.dadosGanados,
                                                motivo = "Sello de Cátedra"
                                            )
                                        }
                                    }
                                },
                                onReclamarBotinSemanal = {
                                    mapaReinoViewModel.reclamarBotinSemanal(context) { res ->
                                        feedback.feedbackEvento(EfectoSonidoLore.COFRE_ABRIR, PatronHapticoLore.EXITO)
                                        if (res.xpGanada > 0 || res.monedasGanadas > 0) {
                                            appViewModel.registrarRecompensaCooperativa(
                                                xp = res.xpGanada,
                                                monedas = res.monedasGanadas,
                                                tituloEvento = "Semana Invicta en Campus"
                                            )
                                        }
                                        if (res.llavesGanadas > 0) {
                                            coroutineScope.launch {
                                                appViewModel.aplicarMovimientoTablero(0, res.llavesGanadas)
                                            }
                                        }
                                        if (res.dadosGanados > 0) {
                                            tableroViewModel.otorgarDadosSelloCatedra(
                                                cantidad = res.dadosGanados,
                                                motivo = "Semana Invicta en Campus"
                                            )
                                        }
                                    }
                                },
                                onUsarJustificativoPro = {
                                    mapaReinoViewModel.usarJustificativoPro(
                                        context = context,
                                        esPro = suscripcionState.esPro,
                                        onAbrirPaywall = { suscripcionViewModel.abrirPaywall(ContextoPaywallPro.ATLAS_PRO) }
                                    )
                                },
                                onIniciarBloqueTerritorio = { pin ->
                                    bonoTerritorioSantuarioPendiente = if (pin.usuarioEnTerritorio) pin.nombre else null
                                    val titulo = if (pin.usuarioEnTerritorio) {
                                        "Enfoque en ${pin.nombre} (+15% XP)"
                                    } else {
                                        "Enfoque en ${pin.nombre}"
                                    }
                                    enfoqueAvanzadoViewModel.iniciarBloqueVivo(
                                        context = context,
                                        titulo = titulo,
                                        asignatura = pin.asignaturas.firstOrNull().orEmpty(),
                                        duracionSegundos = 25 * 60
                                    )
                                    abrirReinoEnVivoDesdeWidget = true
                                    navController.navigate(Rutas.REINO_SABER) {
                                        launchSingleTop = true
                                    }
                                },
                                onAtacarRaidTerritorio = { raid, santuario ->
                                    val multiplicador = if (santuario.usuarioEnTerritorio) 1.25f else 1f
                                    cooperativoViewModel.atacarRaid(
                                        raid = raid,
                                        nivelJugador = uiState.nivelActual,
                                        rachaDias = uiState.rachaDias,
                                        bonoMultiplicador = multiplicador
                                    )
                                    navegarPestanaPrincipal(RUTA_GREMIO)
                                },
                                onCrearRaidTerritorio = { titulo, asignatura, _ ->
                                    cooperativoViewModel.crearRaid(titulo, asignatura)
                                    navegarPestanaPrincipal(RUTA_GREMIO)
                                },
                                onAbrirUltimaCronica = { cronicaId ->
                                    val cronica = grimorioState.cronicas.find { it.id == cronicaId }
                                    if (cronica != null) {
                                        if (cronica.tieneDocumentoAdjunto) {
                                            navController.navigate(crearRutaLectorGrimorio(cronica.id))
                                        } else {
                                            navController.navigate(Rutas.crearRutaEditarGrimorio(cronica.id))
                                        }
                                    }
                                },
                                onUnirmeBloqueAventurero = { aura ->
                                    bonoTerritorioSantuarioPendiente = null
                                    enfoqueAvanzadoViewModel.iniciarBloqueVivo(
                                        context = context,
                                        titulo = "Enfoque junto a ${aura.perfil.etiquetaPrincipal}",
                                        asignatura = aura.asignaturaEnVivo,
                                        duracionSegundos = 25 * 60
                                    )
                                    abrirReinoEnVivoDesdeWidget = true
                                    navController.navigate(Rutas.REINO_SABER) {
                                        launchSingleTop = true
                                    }
                                },
                                onAbrirPerfilAventurero = { uid ->
                                    authViewModel.abrirPerfilAmigo(uid)
                                    navegarPestanaPrincipal(RUTA_GREMIO)
                                },
                                onAbrirChatAventurero = { uid ->
                                    gremioViewModel.abrirChatConAmigo(uid)
                                    navController.navigate(crearRutaChatGremio(uid))
                                },
                                onPresumirSemanaInvicta = {
                                    gremioViewModel.publicarHazanaAutomatica(
                                        claveUnica = "catedra_${mapaState.estadoCatedra.claveSemana}",
                                        tipo = TipoHazana.TROFEO,
                                        titulo = "¡Semana Invicta en Campus (${mapaState.estadoCatedra.diasCumplidosSemana}/${mapaState.estadoCatedra.metaSemanal} días)!",
                                        detalle = "Asistencia cumplida en ${mapaState.estadoCatedra.sede?.nombre ?: "Sede de Clases"}"
                                    )
                                },
                                onLimpiarMensajes = { mapaReinoViewModel.limpiarMensajes() },
                                onVolver = { navController.popBackStack() }
                            )
                        }

                        composable(Rutas.LORE_PRO) {
                            LoreProScreen(
                                estado = suscripcionState,
                                misionesCompletadas = uiState.totalCompletadas,
                                onSuscribirse = { activity, plan ->
                                    suscripcionViewModel.iniciarCompra(activity, plan)
                                },
                                onRestaurarCompras = {
                                    suscripcionViewModel.restaurarCompras()
                                },
                                onCanjearCodigoReferido = { codigo ->
                                    suscripcionViewModel.canjearCodigoReferido(
                                        context = context,
                                        codigoIngresado = codigo,
                                        misionesCompletadas = uiState.totalCompletadas
                                    )
                                },
                                onCompartirCodigoReferido = {
                                    val texto = suscripcionViewModel.construirTextoInvitacion(esIngles)
                                    if (texto.isNotBlank()) {
                                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, texto)
                                        }
                                        val chooser = Intent.createChooser(
                                            sendIntent,
                                            if (esIngles) "Share Lore invite code" else "Compartir código de invitación Lore"
                                        )
                                        runCatching { context.startActivity(chooser) }
                                    }
                                },
                                onAlternarSimulacionDebug = { activar ->
                                    suscripcionViewModel.alternarSimulacionProDebug(context, activar)
                                },
                                onLimpiarMensajes = {
                                    suscripcionViewModel.limpiarMensajes()
                                },
                                onVolver = { navController.popBackStack() }
                            )
                        }

                        composable(Rutas.REINO_SABER) {
                            val ramoDestacado = remember(uiState.misiones) {
                                uiState.misiones
                                    .filter { it.completada && it.asignatura.isNotBlank() }
                                    .groupingBy { it.asignatura.trim() }
                                    .eachCount()
                                    .maxByOrNull { it.value }
                                    ?.key
                                    ?: asignaturasState.nombresCursando.firstOrNull()
                                    ?: authState.datosPrivados.carrera
                            }
                            val datosWrapped = remember(
                                authState.nombreSaludo,
                                authState.datosPrivados.nombreUsuario,
                                uiState.tituloHeroe,
                                uiState.nivelActual,
                                uiState.xpTotal,
                                uiState.rachaDias,
                                uiState.totalCompletadas,
                                uiState.misiones,
                                uiState.logros,
                                ramoDestacado,
                                estadoCofreDomingo.claveSemana
                            ) {
                                DatosLoreWrapped(
                                    nombreHeroe = authState.nombreSaludo.ifBlank { "Aventurero" },
                                    nombreUsuario = authState.datosPrivados.nombreUsuario,
                                    tituloHeroe = uiState.tituloHeroe,
                                    division = DivisionLiga.desdeXp(uiState.xpTotal),
                                    nivelActual = uiState.nivelActual,
                                    xpTotal = uiState.xpTotal,
                                    rachaDias = uiState.rachaDias,
                                    misionesCompletadas = uiState.totalCompletadas,
                                    totalMisiones = uiState.misiones.size,
                                    jefesDerrotados = uiState.misiones.count { it.jefeDerrotado },
                                    logrosObtenidos = uiState.logros.count { it.obtenido },
                                    totalLogros = uiState.logros.size,
                                    ramoDestacado = ramoDestacado,
                                    periodoTexto = estadoCofreDomingo.claveSemana.ifBlank { "Temporada 2026" }
                                )
                            }

                            ReinoSaberScreen(
                                uiState = reinoState,
                                enfoqueState = enfoqueAvanzadoState,
                                asignaturasCursando = asignaturasState.nombresCursando,
                                uidPropio = authState.uid,
                                datosWrapped = datosWrapped,
                                pestanaInicialEnVivo = abrirReinoEnVivoDesdeWidget,
                                onEnviarToqueRacha = { amigo ->
                                    reinoSaberViewModel.enviarToqueRacha(
                                        context = context,
                                        amigo = amigo,
                                        nombreEmisor = authState.perfilPublico.etiquetaPrincipal
                                    )
                                },
                                onAtacarJefeMundial = {
                                    reinoSaberViewModel.atacarJefeMundial(
                                        context = context,
                                        nombreVisible = authState.perfilPublico.etiquetaPrincipal,
                                        nivelJugador = uiState.nivelActual,
                                        rachaDias = uiState.rachaDias
                                    )
                                },
                                onReclamarBotinJefe = {
                                    val tituloTemporada = reinoState.ventanaJefe.tituloTemporadaEs
                                    reinoSaberViewModel.reclamarBotinJefeMundial {
                                        appViewModel.reclamarBotinJefeMundial(tituloTemporada)
                                    }
                                },
                                onCompartirWrapped = {
                                    reinoSaberViewModel.compartirLoreWrapped(
                                        context = context,
                                        datos = datosWrapped,
                                        esPro = suscripcionState.esPro
                                    )
                                },
                                onSeleccionarPaletaWrapped = { paleta ->
                                    reinoSaberViewModel.seleccionarPaletaWrapped(paleta)
                                },
                                onAbrirPaywall = { contextoPaywall ->
                                    suscripcionViewModel.abrirPaywall(contextoPaywall)
                                },
                                onRefrescarCapacidades = {
                                    enfoqueAvanzadoViewModel.refrescarCapacidadesDispositivo(context)
                                },
                                onCambiarCompartirPresencia = {
                                    enfoqueAvanzadoViewModel.cambiarCompartirPresencia(it)
                                },
                                onCambiarEscudoReal = {
                                    enfoqueAvanzadoViewModel.cambiarUsarEscudoReal(context, it)
                                },
                                onIniciarBloqueVivo = { titulo, asignatura, duracionSeg ->
                                    enfoqueAvanzadoViewModel.iniciarBloqueVivo(
                                        context = context,
                                        titulo = titulo,
                                        asignatura = asignatura,
                                        duracionSegundos = duracionSeg
                                    )
                                },
                                onDetenerBloqueVivo = {
                                    bonoTerritorioSantuarioPendiente = null
                                    enfoqueAvanzadoViewModel.detenerBloqueVivo(context)
                                },
                                onIniciarVincularLlaveNfc = {
                                    enfoqueAvanzadoViewModel.iniciarVinculacionLlaveMazmorra()
                                },
                                onActivarEscuchaNfc = {
                                    enfoqueAvanzadoViewModel.activarEscuchaNfcParaIniciar()
                                },
                                onAlternarAnfitrionPartyRaid = {
                                    enfoqueAvanzadoViewModel.alternarModoAnfitrionPartyRaid(it)
                                },
                                onDesvincularLlaveNfc = {
                                    enfoqueAvanzadoViewModel.desvincularLlaveMazmorra(context)
                                },
                                onCancelarEscuchaNfc = {
                                    enfoqueAvanzadoViewModel.cancelarEscuchaNfc()
                                },
                                onEventoNfcDetectado = { evento, asignatura ->
                                    enfoqueAvanzadoViewModel.procesarEventoNfc(context, evento, asignatura)
                                },
                                onLimpiarMensajes = {
                                    reinoSaberViewModel.limpiarMensajes()
                                    enfoqueAvanzadoViewModel.limpiarMensajes()
                                },
                                onVolver = {
                                    abrirReinoEnVivoDesdeWidget = false
                                    navController.popBackStack()
                                }
                            )
                        }

                        composable(Rutas.ASIGNATURAS) {
                            LaunchedEffect(Unit) {
                                suscripcionViewModel.refrescarCuotaOcr(context)
                            }
                            AsignaturasScreen(
                                uiState = asignaturasState,
                                misionesUsuario = uiState.misiones,
                                onGuardarAsignatura = { id, nombre, codigo, semestre, profesor, colorHex, estado, nota ->
                                    asignaturasViewModel.guardarAsignatura(
                                        idExistente = id,
                                        nombre = nombre,
                                        codigo = codigo,
                                        semestre = semestre,
                                        profesor = profesor,
                                        colorHex = colorHex,
                                        estado = estado,
                                        notaFinal = nota
                                    )
                                },
                                onCambiarEstado = { ramo, nuevoEstado, nota ->
                                    asignaturasViewModel.cambiarEstadoAsignatura(ramo, nuevoEstado, nota)
                                },
                                onEliminarAsignatura = { asignaturasViewModel.eliminarAsignatura(it) },
                                onProcesarSyllabusPdf = { ramo, uri ->
                                    asignaturasViewModel.procesarSyllabusPdf(context, ramo, uri)
                                },
                                onProcesarSyllabusEscaneado = { ramo, paginasUris, pdfUri ->
                                    asignaturasViewModel.procesarSyllabusEscaneado(context, ramo, paginasUris, pdfUri)
                                },
                                onRegistrarEscaneoOcr = {
                                    suscripcionViewModel.registrarEscaneoOcr(context)
                                },
                                onAbrirPaywall = { contextoPaywall ->
                                    suscripcionViewModel.abrirPaywall(contextoPaywall)
                                },
                                onErrorEscaner = { msg ->
                                    asignaturasViewModel.registrarErrorExterno(msg)
                                },
                                onAlternarPropuesta = { asignaturasViewModel.alternarSeleccionPropuesta(it) },
                                onActualizarPropuesta = { asignaturasViewModel.actualizarPropuesta(it) },
                                onAgregarPropuestaManual = { asignaturasViewModel.agregarPropuestaManual() },
                                onEliminarPropuesta = { asignaturasViewModel.eliminarPropuesta(it) },
                                onConfirmarPropuestas = { ramo, propuestas ->
                                    appViewModel.guardarMisionesDesdeSyllabus(ramo.nombre, propuestas)
                                    asignaturasViewModel.registrarMisionesGeneradasExito(propuestas.size, ramo.nombre)
                                },
                                onCerrarHojaPropuestas = { asignaturasViewModel.cerrarHojaPropuestas() },
                                onLimpiarMensajes = { asignaturasViewModel.limpiarMensajes() },
                                onReintentarCarga = { asignaturasViewModel.reintentarCarga() },
                                onVolver = { navController.popBackStack() }
                            )
                        }

                        composable(Rutas.ORACULO) {
                            LaunchedEffect(Unit) {
                                oraculoViewModel.cargarPreferenciasSiFalta(context)
                            }

                            val contextoUsuario = remember(
                                authState.datosPrivados.carrera,
                                uiState.nivelActual,
                                asignaturasState.nombresCursando,
                                uiState.misiones,
                                grimorioState.lugarActualDetectado,
                                oraculoState.enfoquePrompt
                            ) {
                                val ramosDetectados = asignaturasState.nombresCursando.ifEmpty {
                                    uiState.misiones.map { it.asignatura }.filter { it.isNotBlank() }.distinct()
                                }
                                val entregas = uiState.misiones
                                    .filter { !it.completada }
                                    .take(5)
                                    .map { "${it.titulo} (${it.asignatura}, ${it.fechaEntrega})" }
                                ContextoOraculoUsuario(
                                    carrera = authState.datosPrivados.carrera,
                                    nivelActual = uiState.nivelActual,
                                    asignaturasCursando = ramosDetectados,
                                    entregasProximas = entregas,
                                    lugarActual = grimorioState.lugarActualDetectado,
                                    enfoquePrompt = oraculoState.enfoquePrompt
                                )
                            }

                            OraculoScreen(
                                uiState = oraculoState,
                                contextoUsuario = contextoUsuario,
                                cronicasDisponibles = grimorioState.cronicas,
                                onGuardarConfiguracion = { oraculoViewModel.guardarConfiguracion(context, it) },
                                onGenerarMisiones = {
                                    oraculoViewModel.generarMisionesProgresivas(context, contextoUsuario)
                                },
                                onAlternarMisionSugerida = { oraculoViewModel.alternarSeleccionMision(it) },
                                onAgregarMisionesAlTablero = { seleccionadas ->
                                    appViewModel.guardarMisionesDesdeOraculo(seleccionadas)
                                    oraculoViewModel.registrarMisionesAgregadas(seleccionadas.size)
                                },
                                onIniciarCombate = { cronica ->
                                    oraculoViewModel.iniciarCombatePreguntas(context, cronica)
                                },
                                onResponderPregunta = { oraculoViewModel.responderPregunta(it) },
                                onAvanzarPregunta = {
                                    oraculoViewModel.avanzarPregunta { aciertos, _, _ ->
                                        appViewModel.registrarRecompensaCombateOraculo(aciertos)
                                    }
                                },
                                onReiniciarCombate = { oraculoViewModel.reiniciarCombate() },
                                onAbrirPaywall = { contextoPaywall ->
                                    suscripcionViewModel.abrirPaywall(contextoPaywall)
                                },
                                onIrALorePro = { navController.navigate(Rutas.LORE_PRO) },
                                onLimpiarMensajes = { oraculoViewModel.limpiarMensajes() },
                                onVolver = {
                                    abrirOraculoEnCombate = false
                                    navController.popBackStack()
                                },
                                onActualizarEnfoque = { oraculoViewModel.actualizarEnfoquePrompt(it) },
                                onIrAGrimorioNuevo = { navController.navigate(Rutas.GRIMORIO_NUEVO) },
                                pestanaInicialCombate = abrirOraculoEnCombate
                            )
                        }

                        composable(RUTA_GREMIO) {
                            val companerosEnVivoUi = remember(enfoqueAvanzadoState.companerosEnVivo) {
                                enfoqueAvanzadoState.companerosEnVivo.mapIndexed { idx, persona ->
                                    CompaneroBodyDoublingUi(
                                        uid = "live_$idx",
                                        nombreVisible = persona.nombreVisible,
                                        iniciales = persona.iniciales,
                                        asignatura = persona.asignatura,
                                        tituloBloque = persona.tituloBloque
                                    )
                                }
                            }

                            GremioScreen(
                                gremioState = gremioState,
                                authState = authState,
                                onPublicarHazana = { titulo, detalle ->
                                    gremioViewModel.publicarHazanaManual(titulo, detalle)
                                },
                                onAlternarAplauso = { gremioViewModel.alternarAplauso(it) },
                                onEliminarHazana = { gremioViewModel.eliminarHazana(it) },
                                onBuscarAmigos = { authViewModel.buscarUsuariosParaAmistad(it) },
                                onLimpiarBusquedaAmigos = { authViewModel.limpiarBusquedaAmigos() },
                                onEnviarSolicitudAmistad = { perfil ->
                                    gremioViewModel.enviarSolicitudAmistad(
                                        paraUid = perfil.uid,
                                        paraNombre = perfil.etiquetaPrincipal,
                                        paraUsuario = perfil.nombreUsuario,
                                        paraFotoUrl = perfil.fotoUrl
                                    )
                                },
                                onAceptarSolicitudAmistad = { solicitud ->
                                    gremioViewModel.aceptarSolicitudAmistad(solicitud)
                                },
                                onRechazarSolicitudAmistad = { solicitudId ->
                                    gremioViewModel.rechazarOCancelarSolicitud(solicitudId, esCancelacionPropia = false)
                                },
                                onCancelarSolicitudAmistad = { solicitudId ->
                                    gremioViewModel.rechazarOCancelarSolicitud(solicitudId, esCancelacionPropia = true)
                                },
                                onEliminarAmigo = { authViewModel.eliminarAmigo(it) },
                                onCambiarCompartirProximidad = { activo ->
                                    authViewModel.actualizarPrivacidad(
                                        authState.datosPrivados.privacidad.copy(compartirProximidadCampus = activo)
                                    )
                                },
                                onEscanearCercanos = { compartirAhora ->
                                    gremioViewModel.escanearAventurerosCercanos(
                                        context = context,
                                        compartirUbicacionPropia = compartirAhora,
                                        onUbicacionPropiaCapturada = { lat, lon ->
                                            authViewModel.actualizarUbicacionAproximada(lat, lon)
                                        }
                                    )
                                },
                                onPermisoUbicacionRadarDenegado = {
                                    gremioViewModel.registrarErrorPermisoRadarGps()
                                },
                                onLimpiarErrorRadar = {
                                    gremioViewModel.limpiarErrorRadarGps()
                                },
                                onAbrirPerfilAmigo = { authViewModel.abrirPerfilAmigo(it) },
                                onCerrarPerfilAmigo = { authViewModel.limpiarPerfilAmigoSeleccionado() },
                                onAbrirChat = { amigoUid ->
                                    gremioViewModel.abrirChatConAmigo(amigoUid)
                                    navController.navigate(crearRutaChatGremio(amigoUid))
                                },
                                onLimpiarMensajes = {
                                    gremioViewModel.limpiarMensajesEstado()
                                    cooperativoViewModel.limpiarMensajes()
                                    authViewModel.limpiarMensajePerfil()
                                    authViewModel.limpiarError()
                                },
                                onVolver = { navegarPestanaPrincipal(Rutas.INICIO) },
                                marcoPropio = if (suscripcionState.esPro) preferencias.marcoAvatar else MarcoAvatarLore.CLASICO,
                                onEquiparMarcoAvatar = { preferenciasViewModel.cambiarMarcoAvatar(it) },
                                onAbrirPaywall = { contextoPaywall ->
                                    suscripcionViewModel.abrirPaywall(contextoPaywall)
                                },
                                companerosEnVivo = companerosEnVivoUi,
                                raidsCooperativas = cooperativoState.raids,
                                misionesGrupales = cooperativoState.misionesGrupales,
                                asignaturasSugeridas = asignaturasState.nombresCursando,
                                mensajeCooperativoFeedback = cooperativoState.mensajeFeedback,
                                mensajeCooperativoError = cooperativoState.mensajeError,
                                onUnirmeAlBloque = { companero ->
                                    bonoTerritorioSantuarioPendiente = null
                                    enfoqueAvanzadoViewModel.iniciarBloqueVivo(
                                        context = context,
                                        titulo = "Enfoque junto a ${companero.nombreVisible}",
                                        asignatura = companero.asignatura,
                                        duracionSegundos = 25 * 60
                                    )
                                    abrirReinoEnVivoDesdeWidget = true
                                    navController.navigate(Rutas.REINO_SABER) {
                                        launchSingleTop = true
                                    }
                                },
                                onCrearRaid = { titulo, asignatura ->
                                    cooperativoViewModel.crearRaid(titulo, asignatura)
                                },
                                onAtacarRaid = { raid ->
                                    cooperativoViewModel.atacarRaid(
                                        raid = raid,
                                        nivelJugador = uiState.nivelActual,
                                        rachaDias = uiState.rachaDias
                                    )
                                },
                                onReclamarBotinRaid = { raid ->
                                    cooperativoViewModel.reclamarBotinRaid(raid) { xp, monedas, tituloRaid ->
                                        appViewModel.registrarRecompensaCooperativa(
                                            xp = xp,
                                            monedas = monedas,
                                            tituloEvento = "Botín de Raid \"$tituloRaid\""
                                        )
                                    }
                                },
                                onCrearMisionGrupal = { titulo, descripcion, asignatura ->
                                    cooperativoViewModel.crearMisionGrupal(titulo, descripcion, asignatura)
                                },
                                onCompletarMisionGrupal = { mision ->
                                    cooperativoViewModel.completarMisionGrupal(mision) { xp, tituloMision ->
                                        appViewModel.registrarRecompensaCooperativa(
                                            xp = xp,
                                            monedas = 0,
                                            tituloEvento = "Misión grupal \"$tituloMision\""
                                        )
                                    }
                                },
                                onAbrirMapaRadar = {
                                    abrirAtlasVivo(FiltroMapaReino.RADAR)
                                }
                            )
                        }

                        composable(
                            route = RUTA_CHAT_GREMIO,
                            arguments = listOf(navArgument("amigoUid") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val amigoUid = backStackEntry.arguments?.getString("amigoUid").orEmpty()
                            LaunchedEffect(amigoUid) {
                                if (amigoUid.isNotBlank()) gremioViewModel.abrirChatConAmigo(amigoUid)
                            }
                            DisposableEffect(amigoUid) {
                                onDispose { gremioViewModel.cerrarChatActivo() }
                            }
                            val amigo = authState.amigos.find { it.uid == amigoUid }
                                ?: authState.resultadosBusquedaAmigos.find { it.uid == amigoUid }

                            ChatGremioScreen(
                                amigo = amigo,
                                amigoUid = amigoUid,
                                uidPropio = authState.uid,
                                gremioState = gremioState,
                                onEnviarMensaje = { texto -> gremioViewModel.enviarMensajeChat(amigoUid, texto) },
                                onVerPerfilAmigo = {
                                    if (amigoUid.isNotBlank()) {
                                        authViewModel.abrirPerfilAmigo(amigoUid)
                                        navController.popBackStack()
                                    }
                                },
                                onVolver = {
                                    gremioViewModel.cerrarChatActivo()
                                    navController.popBackStack()
                                }
                            )
                        }

                        composable(Rutas.TABLERO) {
                            TableroScreen(
                                uiState = tableroState,
                                onLanzarDado = { tableroViewModel.lanzarDado(it) },
                                onSeleccionarBifurcacion = { tableroViewModel.seleccionarRutaBifurcacion(it) },
                                onResolverMinijuego = { gano, monedas, esEspecial ->
                                    tableroViewModel.resolverResultadoMinijuego(gano, monedas, esEspecial)
                                },
                                onComprarEnTaberna = { tableroViewModel.comprarEnTaberna(it) },
                                onAbrirTaberna = { tableroViewModel.abrirTabernaSiCorresponde() },
                                onUsarPocion = { tableroViewModel.usarPocionLimpiarPantano() },
                                onIniciarBloqueEnfoque = { titulo, seg, dados, mon, escudo, dano ->
                                    tableroViewModel.iniciarBloqueEnfoque(titulo, seg, dados, mon, escudo, dano)
                                },
                                onCancelarEnfoque = { tableroViewModel.cancelarBloqueEnfoque() },
                                onCerrarEvento = { tableroViewModel.cerrarEvento() },
                                onLimpiarBanner = { tableroViewModel.limpiarMensajeBanner() },
                                onReintentarSync = { tableroViewModel.reintentarSincronizacion() },
                                onVolver = { navegarPestanaPrincipal(Rutas.INICIO) }
                            )
                        }

                        composable(Rutas.GRIMORIO) {
                            GrimorioScreen(
                                uiState = grimorioState,
                                uidUsuario = authState.uid,
                                onNuevaCronica = { navController.navigate(Rutas.GRIMORIO_NUEVO) },
                                onEditarCronica = { navController.navigate(Rutas.crearRutaEditarGrimorio(it)) },
                                onAbrirLector = { navController.navigate(crearRutaLectorGrimorio(it)) },
                                onEliminarCronica = { grimorioViewModel.eliminarCronica(it) },
                                onReintentarCarga = { grimorioViewModel.reintentarCargarCronicas() },
                                onLimpiarFeedback = { grimorioViewModel.limpiarMensajeFeedback() },
                                onVolver = { navegarPestanaPrincipal(Rutas.INICIO) },
                                onActualizarUbicacionActual = { grimorioViewModel.actualizarUbicacionActualGrimorio() },
                                onPermisoUbicacionActualDenegado = { grimorioViewModel.registrarPermisoUbicacionGrimorioDenegado() },
                                onLimpiarErrorUbicacionActual = { grimorioViewModel.limpiarErrorUbicacionActual() },
                                onGuardarLecturaLibre = { doc ->
                                    grimorioViewModel.guardarLecturaLibre(doc)
                                },
                                onVincularDocumentoACronica = { cronicaId, doc ->
                                    grimorioViewModel.vincularDocumentoACronica(cronicaId, doc)
                                },
                                onAbrirMapaSantuarios = {
                                    abrirAtlasVivo(FiltroMapaReino.SANTUARIOS)
                                },
                                onPracticarConIa = { cronica ->
                                    oraculoViewModel.cargarPreferenciasSiFalta(context)
                                    val puedeConsultar = suscripcionState.esPro || oraculoState.puedeConsultarHoy
                                    if (puedeConsultar) {
                                        abrirOraculoEnCombate = true
                                        oraculoViewModel.iniciarCombatePreguntas(context, cronica)
                                        navController.navigate(Rutas.ORACULO) {
                                            launchSingleTop = true
                                        }
                                    } else {
                                        suscripcionViewModel.abrirPaywall(ContextoPaywallPro.LIMITE_ORACULO_IA)
                                    }
                                }
                            )
                        }

                        composable(Rutas.GRIMORIO_NUEVO) {
                            LaunchedEffect(Unit) {
                                suscripcionViewModel.refrescarCuotaOcr(context)
                            }
                            GrimorioFormularioScreen(
                                uiState = grimorioState,
                                uidUsuario = authState.uid,
                                cronicaAEditar = null,
                                asignaturasCursando = asignaturasState.nombresCursando,
                                onBuscarLibros = { grimorioViewModel.buscarLibros(it) },
                                onReintentarBusqueda = { grimorioViewModel.reintentarBusquedaLibros() },
                                onCapturarGps = { grimorioViewModel.capturarUbicacionGps() },
                                onPermisoGpsDenegado = { grimorioViewModel.registrarPermisoGpsDenegado() },
                                onPrecargarGps = { lat, lon -> grimorioViewModel.precargarCoordenadas(lat, lon) },
                                onRegistrarEscaneoOcr = {
                                    suscripcionViewModel.registrarEscaneoOcr(context)
                                },
                                onAbrirPaywall = { contextoPaywall ->
                                    suscripcionViewModel.abrirPaywall(contextoPaywall)
                                },
                                onGuardar = { id, titulo, asignatura, notas, santuario, libro, lat, lon, fechaCreacion, docNombre, docTipo, docRuta, progActual, progTotal ->
                                    grimorioViewModel.guardarCronica(
                                        idExistente = id,
                                        titulo = titulo,
                                        asignatura = asignatura,
                                        notas = notas,
                                        nombreSantuario = santuario,
                                        libro = libro,
                                        latitud = lat,
                                        longitud = lon,
                                        fechaCreacionOriginal = fechaCreacion,
                                        documentoNombre = docNombre,
                                        documentoTipo = docTipo,
                                        documentoRutaLocal = docRuta,
                                        progresoLecturaActual = progActual,
                                        progresoLecturaTotal = progTotal
                                    )
                                },
                                onLimpiarEstadoFormulario = { grimorioViewModel.limpiarEstadoFormulario() },
                                onVolver = { navController.popBackStack() },
                                onCambiarSoloLeibles = { grimorioViewModel.cambiarFiltroSoloLeibles(it) },
                                onCambiarFiltroBibliografia = { grimorioViewModel.cambiarFiltroBibliografia(it) },
                                onDescargarRecursoALector = { libro, onProgreso ->
                                    grimorioViewModel.descargarRecursoParaLector(
                                        context = context,
                                        uid = authState.uid,
                                        libro = libro,
                                        onProgreso = onProgreso
                                    )
                                }
                            )
                        }

                        composable(
                            route = Rutas.GRIMORIO_EDITAR,
                            arguments = listOf(navArgument("cronicaId") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val cronicaId = backStackEntry.arguments?.getString("cronicaId").orEmpty()
                            LaunchedEffect(Unit) {
                                suscripcionViewModel.refrescarCuotaOcr(context)
                            }
                            GrimorioFormularioScreen(
                                uiState = grimorioState,
                                uidUsuario = authState.uid,
                                cronicaAEditar = grimorioViewModel.obtenerCronicaPorId(cronicaId),
                                asignaturasCursando = asignaturasState.nombresCursando,
                                onBuscarLibros = { grimorioViewModel.buscarLibros(it) },
                                onReintentarBusqueda = { grimorioViewModel.reintentarBusquedaLibros() },
                                onCapturarGps = { grimorioViewModel.capturarUbicacionGps() },
                                onPermisoGpsDenegado = { grimorioViewModel.registrarPermisoGpsDenegado() },
                                onPrecargarGps = { lat, lon -> grimorioViewModel.precargarCoordenadas(lat, lon) },
                                onRegistrarEscaneoOcr = {
                                    suscripcionViewModel.registrarEscaneoOcr(context)
                                },
                                onAbrirPaywall = { contextoPaywall ->
                                    suscripcionViewModel.abrirPaywall(contextoPaywall)
                                },
                                onGuardar = { id, titulo, asignatura, notas, santuario, libro, lat, lon, fechaCreacion, docNombre, docTipo, docRuta, progActual, progTotal ->
                                    grimorioViewModel.guardarCronica(
                                        idExistente = id,
                                        titulo = titulo,
                                        asignatura = asignatura,
                                        notas = notas,
                                        nombreSantuario = santuario,
                                        libro = libro,
                                        latitud = lat,
                                        longitud = lon,
                                        fechaCreacionOriginal = fechaCreacion,
                                        documentoNombre = docNombre,
                                        documentoTipo = docTipo,
                                        documentoRutaLocal = docRuta,
                                        progresoLecturaActual = progActual,
                                        progresoLecturaTotal = progTotal
                                    )
                                },
                                onLimpiarEstadoFormulario = { grimorioViewModel.limpiarEstadoFormulario() },
                                onVolver = { navController.popBackStack() },
                                onCambiarSoloLeibles = { grimorioViewModel.cambiarFiltroSoloLeibles(it) },
                                onCambiarFiltroBibliografia = { grimorioViewModel.cambiarFiltroBibliografia(it) },
                                onDescargarRecursoALector = { libro, onProgreso ->
                                    grimorioViewModel.descargarRecursoParaLector(
                                        context = context,
                                        uid = authState.uid,
                                        libro = libro,
                                        onProgreso = onProgreso
                                    )
                                }
                            )
                        }

                        composable(
                            route = RUTA_LECTOR_GRIMORIO,
                            arguments = listOf(navArgument("cronicaId") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val cronicaId = backStackEntry.arguments?.getString("cronicaId").orEmpty()
                            val cronica = grimorioState.cronicas.find { it.id == cronicaId }
                            LectorGrimorioScreen(
                                cronica = cronica,
                                onActualizarProgreso = { id, actual, total ->
                                    grimorioViewModel.actualizarProgresoLectura(id, actual, total)
                                },
                                onVolver = { navController.popBackStack() }
                            )
                        }

                        composable(Rutas.LISTADO) {
                            ListadoScreen(
                                uiState = uiState,
                                onBuscarCambio = { appViewModel.actualizarBusqueda(it) },
                                onFiltroSeleccionado = { appViewModel.seleccionarFiltro(it) },
                                onSeleccionarMision = { navController.navigate(Rutas.crearRutaDetalle(it)) },
                                onIrAFormulario = { navController.navigate(Rutas.FORMULARIO_NUEVO) },
                                onIrAAsignaturas = { navController.navigate(Rutas.ASIGNATURAS) },
                                onVolver = { navegarPestanaPrincipal(Rutas.INICIO) }
                            )
                        }

                        composable(Rutas.CALENDARIO) {
                            CalendarioScreen(
                                uiState = uiState,
                                onSeleccionarMision = { navController.navigate(Rutas.crearRutaDetalle(it)) },
                                onCrearMisionEnFecha = { navController.navigate(Rutas.crearRutaFormularioConFecha(it)) },
                                onVolver = { navController.popBackStack() }
                            )
                        }

                        composable(Rutas.FORMULARIO_NUEVO) {
                            FormularioScreen(
                                misionAEditar = null,
                                fechaPreseleccionada = null,
                                asignaturasCursando = asignaturasState.nombresCursando,
                                onGuardarMision = { titulo, asignatura, dificultad, descripcion, fecha ->
                                    appViewModel.guardarMision(null, titulo, asignatura, dificultad, descripcion, fecha)
                                    navController.popBackStack()
                                },
                                onVolver = { navController.popBackStack() }
                            )
                        }

                        composable(
                            route = Rutas.FORMULARIO_CON_FECHA,
                            arguments = listOf(navArgument("fecha") { type = NavType.StringType })
                        ) { backStackEntry ->
                            FormularioScreen(
                                misionAEditar = null,
                                fechaPreseleccionada = backStackEntry.arguments?.getString("fecha"),
                                asignaturasCursando = asignaturasState.nombresCursando,
                                onGuardarMision = { titulo, asignatura, dificultad, descripcion, fecha ->
                                    appViewModel.guardarMision(null, titulo, asignatura, dificultad, descripcion, fecha)
                                    navController.popBackStack()
                                },
                                onVolver = { navController.popBackStack() }
                            )
                        }

                        composable(
                            route = Rutas.FORMULARIO_EDITAR,
                            arguments = listOf(navArgument("itemId") { type = NavType.IntType })
                        ) { backStackEntry ->
                            val itemId = backStackEntry.arguments?.getInt("itemId") ?: 0
                            val misionExistente = appViewModel.obtenerMisionLocal(itemId)
                            FormularioScreen(
                                misionAEditar = misionExistente,
                                fechaPreseleccionada = null,
                                asignaturasCursando = asignaturasState.nombresCursando,
                                onGuardarMision = { titulo, asignatura, dificultad, descripcion, fecha ->
                                    appViewModel.guardarMision(
                                        misionExistente?.id, titulo, asignatura, dificultad, descripcion, fecha,
                                        misionExistente?.completada ?: false
                                    )
                                    navController.popBackStack()
                                },
                                onVolver = { navController.popBackStack() }
                            )
                        }

                        composable(
                            route = Rutas.DETALLE,
                            arguments = listOf(navArgument("itemId") { type = NavType.IntType })
                        ) { backStackEntry ->
                            val itemId = backStackEntry.arguments?.getInt("itemId") ?: 0
                            val mision = uiState.misiones.find { it.id == itemId }

                            LaunchedEffect(Unit) {
                                oraculoViewModel.cargarPreferenciasSiFalta(context)
                            }

                            LaunchedEffect(uiState.animacionLlaveActiva) {
                                if (uiState.animacionLlaveActiva) {
                                    appViewModel.cerrarAnimacionLlave()
                                }
                            }

                            val preguntasBatalla = remember(oraculoState.preguntasCombate) {
                                oraculoState.preguntasCombate.take(3).map { p ->
                                    PreguntaBatallaUi(
                                        enunciado = p.pregunta,
                                        opciones = p.opciones,
                                        indiceCorrecto = p.indiceCorrecto,
                                        explicacion = p.explicacion
                                    )
                                }
                            }

                            DetalleScreen(
                                itemId = itemId,
                                mision = mision,
                                xpDisponibleUsuario = uiState.xpTotal,
                                onVictoriaJefe = { misionGanada, apuesta ->
                                    if (!misionGanada.completada) {
                                        tableroViewModel.registrarRecompensaMision(misionGanada.dificultad, misionGanada.titulo)
                                    }
                                    appViewModel.registrarVictoriaJefe(misionGanada, apuesta)
                                },
                                onPresumirEnGremio = { misionGanada ->
                                    gremioViewModel.publicarHazanaAutomatica(
                                        claveUnica = "mision_jefe_${misionGanada.id}",
                                        tipo = TipoHazana.JEFE_MISION,
                                        titulo = "Derrotó al jefe de \"${misionGanada.titulo}\"",
                                        detalle = "${misionGanada.asignatura} · Dificultad ${misionGanada.dificultad}"
                                    )
                                },
                                onApuestaPerdida = { appViewModel.penalizarApuestaPerdida(it) },
                                onCompletarSinBatalla = { misionCompletada ->
                                    if (!misionCompletada.completada) {
                                        tableroViewModel.registrarRecompensaMision(misionCompletada.dificultad, misionCompletada.titulo)
                                    }
                                    appViewModel.completarSinBatalla(misionCompletada)
                                },
                                onReabrirMision = { appViewModel.reabrirMision(it) },
                                onEditarMision = { navController.navigate(Rutas.crearRutaEditar(it)) },
                                onEliminarMision = {
                                    appViewModel.eliminarMision(it)
                                    navController.popBackStack()
                                },
                                cronicasDisponibles = grimorioState.cronicas,
                                preguntasIa = preguntasBatalla,
                                generandoPreguntasIa = oraculoState.generandoPreguntas,
                                puedeConsultarOraculo = oraculoState.puedeConsultarHoy,
                                consultasOraculoRestantes = oraculoState.consultasRestantesHoy,
                                avisoOraculo = oraculoState.avisoFuente,
                                errorOraculo = oraculoState.mensajeError,
                                onSolicitarPreguntasIa = { cronica ->
                                    oraculoViewModel.iniciarCombatePreguntas(context, cronica)
                                },
                                onFinalizarQuizJefe = { aciertos, _ ->
                                    appViewModel.registrarRecompensaCombateOraculo(aciertos)
                                },
                                onLimpiarQuizJefe = {
                                    oraculoViewModel.reiniciarCombate()
                                    oraculoViewModel.limpiarMensajes()
                                },
                                onAbrirPaywall = { contextoPaywall ->
                                    suscripcionViewModel.abrirPaywall(contextoPaywall)
                                },
                                onVolver = { navController.popBackStack() }
                            )
                        }

                        composable(Rutas.PERFIL) {
                            PerfilScreen(
                                uiState = uiState,
                                authState = authState,
                                preferencias = preferencias,
                                estadoSuscripcion = suscripcionState,
                                cronicasGrimorio = grimorioState.cronicas,
                                onIrALorePro = { navController.navigate(Rutas.LORE_PRO) },
                                onCambiarModoNocturno = { preferenciasViewModel.cambiarModoNocturno(it) },
                                onCambiarAltoContraste = { preferenciasViewModel.cambiarAltoContraste(it) },
                                onCambiarReducirAnimaciones = { preferenciasViewModel.cambiarReducirAnimaciones(it) },
                                onCambiarSonidosActivos = preferenciasViewModel::cambiarSonidosActivos,
                                onCambiarVibracionActiva = preferenciasViewModel::cambiarVibracionActiva,
                                onCambiarEscalaTexto = { preferenciasViewModel.cambiarEscalaTexto(it) },
                                onCambiarIdioma = { preferenciasViewModel.cambiarIdioma(it) },
                                onCambiarTemaVisual = { preferenciasViewModel.cambiarTemaVisual(it) },
                                onCambiarMarcoAvatar = { preferenciasViewModel.cambiarMarcoAvatar(it) },
                                onAbrirPaywall = { contextoPaywall ->
                                    suscripcionViewModel.abrirPaywall(contextoPaywall)
                                },
                                onRestablecerPreferencias = { preferenciasViewModel.restablecerTodo() },
                                onActualizarFotoPerfil = { authViewModel.actualizarFotoPerfil(context, it, eliminarFoto = false) },
                                onEliminarFotoPerfil = { authViewModel.actualizarFotoPerfil(context, null, eliminarFoto = true) },
                                onActualizarDatosPerfil = { datos, foto, eliminarFoto ->
                                    authViewModel.actualizarPerfilExistente(context, datos, foto, eliminarFoto)
                                },
                                onActualizarPrivacidad = { authViewModel.actualizarPrivacidad(it) },
                                onAbrirCofre = { appViewModel.abrirCofre() },
                                onComprarOfertaTienda = { oferta ->
                                    val sonido = if (oferta.tituloDesbloqueado != null) EfectoSonidoLore.VICTORIA else EfectoSonidoLore.CLIC_BOTON
                                    feedback.feedbackEvento(sonido, PatronHapticoLore.EXITO)
                                    appViewModel.comprarOfertaTienda(oferta)
                                },
                                onIrAGremio = { navegarPestanaPrincipal(RUTA_GREMIO) },
                                onAbrirTutorial = { appViewModel.abrirTutorialManual() },
                                onEliminarCuenta = { contrasena, googleIdToken ->
                                    FcmTokenManager.chatAbiertoConUid = ""
                                    AlertaRachaScheduler.cancelar(context)
                                    SonidoAmbientalPlayer.detener()
                                    bonoTerritorioSantuarioPendiente = null
                                    abrirOraculoEnCombate = false
                                    enfoqueAvanzadoViewModel.detenerBloqueVivo(context)
                                    suscripcionViewModel.cerrarPaywall()
                                    authViewModel.eliminarCuenta(
                                        context = context,
                                        contrasena = contrasena,
                                        googleIdToken = googleIdToken,
                                        onLimpiarDatosLocales = { uidEliminado ->
                                            NotificacionesLoreScheduler.cancelarRecordatorios(context)
                                            LoreWidgetStateStore.guardarYActualizarWidget(
                                                context,
                                                EstadoWidgetLore(autenticado = false)
                                            )
                                            appViewModel.eliminarDatosLocalesUsuario(uidEliminado)
                                        }
                                    )
                                },
                                onErrorGoogleEliminar = { authViewModel.mostrarErrorGoogle(it) },
                                onLimpiarErrorAuth = { authViewModel.limpiarError() },
                                onLimpiarMensaje = {
                                    appViewModel.limpiarMensajeRecompensa()
                                    authViewModel.limpiarMensajePerfil()
                                },
                                onCambiarNombreUsuario = { authViewModel.cambiarNombreUsuario(it) },
                                onVerificarUsuario = { authViewModel.verificarDisponibilidadUsuario(it) },
                                onResetearDisponibilidad = { authViewModel.resetearDisponibilidadUsuario() },
                                onIrARecompensas = { navController.navigate(Rutas.RECOMPENSAS) },
                                onCerrarSesion = cerrarSesionSeguro,
                                onVolver = { navController.popBackStack() }
                            )
                        }

                        composable(Rutas.RECOMPENSAS) {
                            RecompensasScreen(uiState = uiState, onVolver = { navController.popBackStack() })
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AnimatedVisibility(
                    visible = authState.estaAutenticado && !authState.requiereVerificarCorreo && uiState.notificacionNivel != null,
                    enter = if (reducirAnimaciones) EnterTransition.None else slideInVertically { -it } + fadeIn(),
                    exit = if (reducirAnimaciones) ExitTransition.None else slideOutVertically { -it } + fadeOut()
                ) {
                    uiState.notificacionNivel?.let { nivelAlcanzado ->
                        NotificacionNivelBanner(nivel = nivelAlcanzado, onCerrar = { appViewModel.descartarNotificacionNivel() })
                    }
                }

                AnimatedVisibility(
                    visible = authState.estaAutenticado && !authState.requiereVerificarCorreo && uiState.notificacionLogro != null,
                    enter = if (reducirAnimaciones) EnterTransition.None else slideInVertically { -it } + fadeIn(),
                    exit = if (reducirAnimaciones) ExitTransition.None else slideOutVertically { -it } + fadeOut()
                ) {
                    uiState.notificacionLogro?.let { logro ->
                        NotificacionTrofeoBanner(
                            logro = logro,
                            onAbrirRecompensas = {
                                appViewModel.descartarNotificacionLogro()
                                navController.navigate(Rutas.RECOMPENSAS)
                            },
                            onCerrar = { appViewModel.descartarNotificacionLogro() }
                        )
                    }
                }
            }

            val mostrarTutorialAuto = authState.estaAutenticado &&
                    !authState.requiereCompletarPerfil &&
                    !authState.requiereVerificarCorreo &&
                    rutaActual == Rutas.INICIO &&
                    uiState.progresoCargado &&
                    !uiState.tutorialVisto

            if (mostrarTutorialAuto || uiState.tutorialAbiertoManualmente) {
                TutorialInteractivoDialog(
                    yaCompletado = uiState.tutorialCompletado,
                    reducirAnimaciones = reducirAnimaciones,
                    onSaltar = { appViewModel.saltarTutorial() },
                    onCompletar = {
                        appViewModel.completarTutorial {
                            tableroViewModel.otorgarDadoBienvenidaTutorial()
                        }
                    }
                )
            }

            val mostrarRescateRacha = authState.estaAutenticado &&
                    !authState.requiereCompletarPerfil &&
                    !authState.requiereVerificarCorreo &&
                    rutaActual == Rutas.INICIO &&
                    uiState.progresoCargado &&
                    uiState.tutorialVisto &&
                    !uiState.tutorialAbiertoManualmente &&
                    !rescateDescartadoSesion &&
                    estadoRescateRacha.elegible &&
                    suscripcionState.contextoPaywallActivo == null

            if (mostrarRescateRacha) {
                RescateRachaDialog(
                    estadoRescate = estadoRescateRacha,
                    esPro = suscripcionState.esPro,
                    escudosDisponibles = uiState.escudosRacha,
                    onRescatarAhora = {
                        appViewModel.rescatarRacha24h(
                            fechaAyerFaltante = estadoRescateRacha.fechaAyerFaltante,
                            esPro = suscripcionState.esPro
                        ) { fechaRescatada ->
                            val uid = authState.uid
                            if (uid.isNotBlank()) {
                                val prefsRescate = context.applicationContext.getSharedPreferences(
                                    PREFS_RESCATE_RACHA,
                                    Context.MODE_PRIVATE
                                )
                                val actual = prefsRescate.getStringSet("fechas_$uid", emptySet())
                                    ?.toMutableSet() ?: mutableSetOf()
                                actual.add(fechaRescatada)
                                prefsRescate.edit().putStringSet("fechas_$uid", actual).apply()
                            }
                            suscripcionViewModel.marcarRescateRachaHoy(context)
                            yaRescatoRachaHoy = true
                        }
                    },
                    onAbrirPaywallRescate = { contextoPaywall ->
                        suscripcionViewModel.abrirPaywall(contextoPaywall)
                    },
                    onDescartar = { rescateDescartadoSesion = true }
                )
            }

            if (uiState.animacionLlaveActiva && rutaActual != Rutas.DETALLE) {
                DialogoAnimacionLlave(reducirAnimaciones = reducirAnimaciones, onCerrar = { appViewModel.cerrarAnimacionLlave() })
            }

            if (uiState.resultadoCofreAnimado != null) {
                DialogoAnimacionCofre(
                    mensajeRecompensa = uiState.resultadoCofreAnimado ?: "",
                    reducirAnimaciones = reducirAnimaciones,
                    onCerrar = { appViewModel.cerrarAnimacionCofre() }
                )
            }

            suscripcionState.contextoPaywallActivo?.let { contextoPaywall ->
                PaywallProSheet(
                    contexto = contextoPaywall,
                    estado = suscripcionState,
                    onSuscribirse = { activity, plan ->
                        suscripcionViewModel.iniciarCompra(activity, plan)
                    },
                    onRestaurarCompras = {
                        suscripcionViewModel.restaurarCompras()
                    },
                    onVerPantallaCompleta = {
                        navController.navigate(Rutas.LORE_PRO)
                    },
                    onAlternarSimulacionDebug = { activar ->
                        suscripcionViewModel.alternarSimulacionProDebug(context, activar)
                    },
                    onCerrar = {
                        suscripcionViewModel.cerrarPaywall()
                    }
                )
            }
        }
    }
}

@Composable
private fun LoreBottomNavigationBar(
    pestanas: List<PestanaBottomBar>,
    rutaActual: String?,
    dadosDisponibles: Int,
    notificacionesGremio: Int,
    onSeleccionar: (String) -> Unit
) {
    val colores = LocalLoreColors.current
    val feedback = LocalLoreFeedback.current
    val reducir = LocalLorePreferencias.current.reducirAnimaciones

    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(
            thickness = colores.bordeSutilDp.dp,
            color = colores.borde.copy(alpha = 0.7f)
        )
        NavigationBar(
            containerColor = colores.superficie,
            contentColor = colores.textoPrincipal,
            tonalElevation = 0.dp
        ) {
            pestanas.forEach { pestana ->
                val seleccionada = rutaActual == pestana.ruta
                val escalaIcono by animateFloatAsState(
                    targetValue = if (seleccionada && !reducir) 1.10f else 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "escalaNav_${pestana.ruta}"
                )

                val colorIndicador = when (pestana.ruta) {
                    Rutas.GRIMORIO -> colores.grimorioSuave
                    Rutas.TABLERO -> colores.acentoOroSuave
                    else -> colores.primarioSuave
                }
                val colorSeleccionado = when (pestana.ruta) {
                    Rutas.GRIMORIO -> colores.grimorio
                    Rutas.TABLERO -> if (colores.esModoNocturno) colores.acentoOro else colores.primario
                    else -> colores.primario
                }

                NavigationBarItem(
                    selected = seleccionada,
                    onClick = {
                        if (!seleccionada) {
                            feedback.vibrar(PatronHapticoLore.LIGERO)
                            onSeleccionar(pestana.ruta)
                        }
                    },
                    alwaysShowLabel = true,
                    icon = {
                        BadgedBox(
                            badge = {
                                when {
                                    pestana.ruta == RUTA_GREMIO && notificacionesGremio > 0 -> {
                                        Badge(
                                            containerColor = colores.insigniaAlerta,
                                            contentColor = colores.sobreInsigniaAlerta
                                        ) {
                                            Text(
                                                text = if (notificacionesGremio > 99) "99+" else "$notificacionesGremio",
                                                style = MaterialTheme.typography.labelSmall.conNumerosTabulares()
                                            )
                                        }
                                    }
                                    pestana.ruta == Rutas.TABLERO && dadosDisponibles > 0 -> {
                                        Badge(
                                            containerColor = colores.rachaLlama,
                                            contentColor = colores.sobreRachaLlama
                                        ) {
                                            Text(
                                                text = if (dadosDisponibles > 9) "9+" else "$dadosDisponibles",
                                                style = MaterialTheme.typography.labelSmall.conNumerosTabulares()
                                            )
                                        }
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = pestana.icono,
                                contentDescription = loreTexto(pestana.etiquetaEs, pestana.etiquetaEn),
                                modifier = Modifier
                                    .size(22.dp)
                                    .scale(escalaIcono)
                            )
                        }
                    },
                    label = {
                        Text(
                            text = loreTexto(pestana.etiquetaEs, pestana.etiquetaEn),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (seleccionada) FontWeight.ExtraBold else FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = colorSeleccionado,
                        selectedTextColor = colorSeleccionado,
                        indicatorColor = colorIndicador,
                        unselectedIconColor = colores.textoSecundario,
                        unselectedTextColor = colores.textoSecundario
                    )
                )
            }
        }
    }
}

@Composable
private fun NotificacionNivelBanner(nivel: Int, onCerrar: () -> Unit) {
    val colores = LocalLoreColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(LoreRadios.Tarjeta))
            .background(Brush.horizontalGradient(listOf(colores.primarioHero, colores.primarioHeroFin)))
            .border(1.8.dp, colores.acentoOro, RoundedCornerShape(LoreRadios.Tarjeta))
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(colores.acentoOro.copy(alpha = 0.24f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(LoreIcons.Estrellas, loreTexto("Nivel alcanzado", "Level reached"), tint = colores.acentoOro, modifier = Modifier.size(26.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(loreTexto("ASCENSO DE NIVEL", "LEVEL UP"), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, color = colores.acentoOro)
                Text(loreTexto("Has alcanzado el Nivel $nivel", "You reached Level $nivel"), style = MaterialTheme.typography.titleSmall, color = Color.White)
                Text(loreTexto("Tu poder también sube frente a los Jefes de la Ciudadela", "Your strength against Citadel Bosses also grows"), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
            }
            IconButton(onClick = onCerrar) {
                Icon(LoreIcons.Cerrar, loreTexto("Cerrar notificación", "Close notification"), tint = Color.White.copy(alpha = 0.85f))
            }
        }
    }
}

@Composable
private fun NotificacionTrofeoBanner(logro: LogroTrofeo, onAbrirRecompensas: () -> Unit, onCerrar: () -> Unit) {
    val colorTrofeo = when (logro.rango) {
        RangoTrofeo.BRONCE -> RankBronze
        RangoTrofeo.PLATA -> RankSilver
        RangoTrofeo.ORO -> LoreOroElectrico
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(LoreRadios.Tarjeta))
            .background(LoreTintaNoche)
            .border(1.8.dp, colorTrofeo, RoundedCornerShape(LoreRadios.Tarjeta))
            .clickable { onAbrirRecompensas() }
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(colorTrofeo.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(LoreIcons.Trofeo, loreTexto("Trofeo desbloqueado", "Trophy unlocked"), tint = colorTrofeo, modifier = Modifier.size(26.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = loreTexto("LOGRO CUMPLIDO • ${logro.rango.etiqueta.uppercase()}", "ACHIEVEMENT • ${logro.rango.etiqueta.uppercase()}"),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = colorTrofeo
                )
                Text(logro.titulo, style = MaterialTheme.typography.titleSmall, color = Color.White)
                Text(loreTexto("Toca para ver tu vitrina de trofeos", "Tap to open your trophy showcase"), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.78f))
            }
            IconButton(onClick = onCerrar) {
                Icon(LoreIcons.Cerrar, loreTexto("Cerrar notificación", "Close notification"), tint = Color.White.copy(alpha = 0.85f))
            }
        }
    }
}

@Composable
private fun DialogoAnimacionLlave(reducirAnimaciones: Boolean, onCerrar: () -> Unit) {
    val colores = LocalLoreColors.current
    val feedback = LocalLoreFeedback.current
    val escala = remember { Animatable(if (reducirAnimaciones) 1f else 0.3f) }
    val rotacion = remember { Animatable(if (reducirAnimaciones) 0f else -25f) }

    LaunchedEffect(Unit) { feedback.feedbackEvento(EfectoSonidoLore.VICTORIA, PatronHapticoLore.EXITO) }

    LaunchedEffect(reducirAnimaciones) {
        if (!reducirAnimaciones) {
            escala.animateTo(1.15f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow))
            escala.animateTo(1f, tween(200))
        }
    }

    LaunchedEffect(reducirAnimaciones) {
        if (!reducirAnimaciones) {
            rotacion.animateTo(22f, tween(260))
            rotacion.animateTo(-16f, tween(220))
            rotacion.animateTo(10f, tween(180))
            rotacion.animateTo(0f, tween(160))
        }
    }

    Dialog(onDismissRequest = onCerrar) {
        Card(
            shape = RoundedCornerShape(LoreRadios.Hero),
            colors = CardDefaults.cardColors(containerColor = colores.superficieElevada),
            border = BorderStroke(colores.bordeDestacadoDp.dp, colores.acentoOro),
            elevation = CardDefaults.cardElevation(defaultElevation = 12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(92.dp)
                        .scale(escala.value)
                        .clip(CircleShape)
                        .background(colores.acentoOroSuave),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(LoreIcons.Llave, loreTexto("Llave obtenida", "Key obtained"), tint = colores.acentoOro, modifier = Modifier.size(54.dp).rotate(rotacion.value))
                }
                Text(loreTexto("Botín de Misión Obtenido", "Quest Loot Earned"), style = MaterialTheme.typography.titleLarge, color = colores.textoPrincipal, textAlign = TextAlign.Center)
                Text(
                    text = loreTexto(
                        "Derrotaste al jefe y sumaste +1 Llave, monedas y Dados a tu inventario compartido con el Tablero Medieval.",
                        "You defeated the boss and earned +1 Key, coins, and Dice for your shared inventory and Medieval Board."
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colores.textoSecundario,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                LoreExpressivePrimaryButton(
                    texto = loreTexto("Guardar en Inventario", "Store in Inventory"),
                    altura = 48.dp,
                    onClick = {
                        feedback.feedbackEvento(EfectoSonidoLore.CLIC_BOTON, PatronHapticoLore.LIGERO, 0.6f)
                        onCerrar()
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun DialogoAnimacionCofre(mensajeRecompensa: String, reducirAnimaciones: Boolean, onCerrar: () -> Unit) {
    val colores = LocalLoreColors.current
    val feedback = LocalLoreFeedback.current
    var cofreAbierto by remember { mutableStateOf(reducirAnimaciones) }
    val sacudidaX = remember { Animatable(0f) }

    val escalaCofre by animateFloatAsState(
        targetValue = if (cofreAbierto && !reducirAnimaciones) 1.15f else 1f,
        animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium),
        label = "escalaCofre"
    )

    LaunchedEffect(reducirAnimaciones) {
        if (!reducirAnimaciones) {
            repeat(4) {
                feedback.vibrar(PatronHapticoLore.LIGERO)
                sacudidaX.animateTo(12f, tween(75))
                sacudidaX.animateTo(-12f, tween(75))
            }
            sacudidaX.animateTo(0f, tween(60))
            cofreAbierto = true
        }
    }

    LaunchedEffect(cofreAbierto) {
        if (cofreAbierto) feedback.feedbackEvento(EfectoSonidoLore.COFRE_ABRIR, PatronHapticoLore.EXITO)
    }

    Dialog(onDismissRequest = { if (cofreAbierto) onCerrar() }) {
        Card(
            shape = RoundedCornerShape(LoreRadios.Hero),
            colors = CardDefaults.cardColors(containerColor = colores.superficieElevada),
            border = BorderStroke(colores.bordeDestacadoDp.dp, if (cofreAbierto) colores.acentoOro else colores.primario),
            elevation = CardDefaults.cardElevation(defaultElevation = 12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .offset(x = sacudidaX.value.dp)
                        .scale(escalaCofre)
                        .clip(CircleShape)
                        .background(if (cofreAbierto) colores.acentoOroSuave else colores.primarioSuave),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (cofreAbierto) LoreIcons.CandadoAbierto else LoreIcons.Cofre,
                        contentDescription = loreTexto("Cofre del Gremio", "Guild Chest"),
                        tint = if (cofreAbierto) colores.acentoOro else colores.primario,
                        modifier = Modifier.size(54.dp)
                    )
                    if (cofreAbierto) {
                        Icon(LoreIcons.MagiaIa, null, tint = colores.primario, modifier = Modifier.size(24.dp).align(Alignment.TopEnd).padding(4.dp))
                    }
                }
                Text(
                    text = if (cofreAbierto) loreTexto("Cofre Desbloqueado", "Chest Unlocked") else loreTexto("Abriendo Cofre...", "Opening Chest..."),
                    style = MaterialTheme.typography.titleLarge,
                    color = colores.textoPrincipal,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (cofreAbierto) mensajeRecompensa else loreTexto("Usando tu llave del gremio para abrir el botín...", "Using your guild key to open the loot..."),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colores.textoSecundario,
                    textAlign = TextAlign.Center
                )
                if (cofreAbierto) {
                    Spacer(modifier = Modifier.height(4.dp))
                    LoreExpressivePrimaryButton(
                        texto = loreTexto("Reclamar Recompensa", "Claim Reward"),
                        colorInicio = colores.acentoOro,
                        colorFin = LoreOroElectrico,
                        colorContenido = colores.sobreAcentoOro,
                        colorBordeDestacado = null,
                        altura = 48.dp,
                        onClick = {
                            feedback.feedbackEvento(EfectoSonidoLore.CLIC_BOTON, PatronHapticoLore.LIGERO, 0.6f)
                            onCerrar()
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
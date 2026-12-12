package com.javierrfg.lore.navigation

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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.javierrfg.lore.audio.EfectoSonidoLore
import com.javierrfg.lore.audio.LocalLoreFeedback
import com.javierrfg.lore.audio.PatronHapticoLore
import com.javierrfg.lore.screens.*
import com.javierrfg.lore.ui.theme.*
import com.javierrfg.lore.viewmodel.AppViewModel
import com.javierrfg.lore.viewmodel.AuthViewModel
import com.javierrfg.lore.viewmodel.GrimorioViewModel
import com.javierrfg.lore.viewmodel.LogroTrofeo
import com.javierrfg.lore.viewmodel.PreferenciasViewModel
import com.javierrfg.lore.viewmodel.RangoTrofeo
import com.javierrfg.lore.viewmodel.TableroViewModel
import kotlinx.coroutines.delay

@Composable
fun AppNavigation(
    appViewModel: AppViewModel,
    authViewModel: AuthViewModel,
    grimorioViewModel: GrimorioViewModel,
    tableroViewModel: TableroViewModel,
    preferenciasViewModel: PreferenciasViewModel
) {
    val navController = rememberNavController()
    val uiState by appViewModel.uiState.collectAsState()
    val authState by authViewModel.authState.collectAsState()
    val grimorioState by grimorioViewModel.uiState.collectAsState()
    val tableroState by tableroViewModel.uiState.collectAsState()
    val preferencias by preferenciasViewModel.preferencias.collectAsState()
    val reducirAnimaciones = preferencias.reducirAnimaciones
    val feedback = LocalLoreFeedback.current

    val destinoInicial = if (authState.estaAutenticado) Rutas.INICIO else Rutas.LOGIN

    LaunchedEffect(authState.uid, authState.correoUsuario) {
        appViewModel.establecerUsuario(authState.uid, authState.correoUsuario)
        grimorioViewModel.establecerUsuario(authState.uid)
        tableroViewModel.establecerUsuario(authState.uid)
    }

    LaunchedEffect(uiState.nivelActual) {
        tableroViewModel.actualizarNivelJugador(uiState.nivelActual)
    }

    LaunchedEffect(
        tableroState.cargando,
        tableroState.estado.uidUsuario,
        tableroState.estado.biomaMaximoAlcanzado,
        tableroState.estado.duelosGanados,
        tableroState.estado.puertasSelladasAbiertas,
        tableroState.estado.campanasCompletadas,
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

    LaunchedEffect(authState.estaAutenticado) {
        if (authState.estaAutenticado) {
            navController.navigate(Rutas.INICIO) {
                popUpTo(0) { inclusive = true }
            }
        } else {
            navController.navigate(Rutas.LOGIN) {
                popUpTo(0) { inclusive = true }
            }
        }
    }

    LaunchedEffect(authState.estaAutenticado, uiState.notificacionLogro) {
        if (authState.estaAutenticado && uiState.notificacionLogro != null) {
            feedback.feedbackEvento(EfectoSonidoLore.TROFEO, PatronHapticoLore.EXITO)
            delay(4500L)
            appViewModel.descartarNotificacionLogro()
        }
    }

    LaunchedEffect(authState.estaAutenticado, uiState.notificacionNivel) {
        if (authState.estaAutenticado && uiState.notificacionNivel != null) {
            feedback.feedbackEvento(EfectoSonidoLore.SUBIR_NIVEL, PatronHapticoLore.EXITO)
            delay(4500L)
            appViewModel.descartarNotificacionNivel()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = destinoInicial
        ) {
            composable(Rutas.LOGIN) {
                LoginScreen(
                    authState = authState,
                    onIniciarSesion = { correo, pass ->
                        authViewModel.iniciarSesion(correo, pass)
                    },
                    onIrARegistro = {
                        authViewModel.limpiarError()
                        navController.navigate(Rutas.REGISTRO)
                    },
                    onLimpiarError = { authViewModel.limpiarError() }
                )
            }

            composable(Rutas.REGISTRO) {
                RegistroScreen(
                    authState = authState,
                    onRegistrar = { correo, pass, confirmar ->
                        authViewModel.registrarUsuario(correo, pass, confirmar)
                    },
                    onVolverALogin = {
                        authViewModel.limpiarError()
                        navController.popBackStack()
                    },
                    onLimpiarError = { authViewModel.limpiarError() }
                )
            }

            composable(Rutas.INICIO) {
                InicioScreen(
                    uiState = uiState,
                    correoUsuario = authState.correoUsuario,
                    totalCronicasNube = grimorioState.cronicas.size,
                    dadosDisponiblesTablero = tableroState.estado.dadosDisponibles,
                    onIrATablero = { navController.navigate(Rutas.TABLERO) },
                    onIrAGrimorio = { navController.navigate(Rutas.GRIMORIO) },
                    onIrAListado = { navController.navigate(Rutas.LISTADO) },
                    onIrAFormulario = { navController.navigate(Rutas.FORMULARIO_NUEVO) },
                    onIrACalendario = { navController.navigate(Rutas.CALENDARIO) },
                    onIrAPerfil = { navController.navigate(Rutas.PERFIL) },
                    onIrARecompensas = { navController.navigate(Rutas.RECOMPENSAS) },
                    onCerrarSesion = { authViewModel.cerrarSesion() }
                )
            }

            composable(Rutas.TABLERO) {
                TableroScreen(
                    uiState = tableroState,
                    onLanzarDado = { usarCargado -> tableroViewModel.lanzarDado(usarCargado) },
                    onSeleccionarBifurcacion = { destinoId ->
                        tableroViewModel.seleccionarRutaBifurcacion(destinoId)
                    },
                    onResolverMinijuego = { gano, monedas, esEspecial ->
                        tableroViewModel.resolverResultadoMinijuego(gano, monedas, esEspecial)
                    },
                    onComprarEnTaberna = { item -> tableroViewModel.comprarEnTaberna(item) },
                    onAbrirTaberna = { tableroViewModel.abrirTabernaSiCorresponde() },
                    onUsarPocion = { tableroViewModel.usarPocionLimpiarPantano() },
                    onIniciarBloqueEnfoque = { titulo, seg, dados, mon, escudo, dano ->
                        tableroViewModel.iniciarBloqueEnfoque(titulo, seg, dados, mon, escudo, dano)
                    },
                    onCancelarEnfoque = { tableroViewModel.cancelarBloqueEnfoque() },
                    onCerrarEvento = { tableroViewModel.cerrarEvento() },
                    onLimpiarBanner = { tableroViewModel.limpiarMensajeBanner() },
                    onReintentarSync = { tableroViewModel.reintentarSincronizacion() },
                    onVolver = { navController.popBackStack() }
                )
            }

            composable(Rutas.GRIMORIO) {
                GrimorioScreen(
                    uiState = grimorioState,
                    onNuevaCronica = { navController.navigate(Rutas.GRIMORIO_NUEVO) },
                    onEditarCronica = { cronicaId ->
                        navController.navigate(Rutas.crearRutaEditarGrimorio(cronicaId))
                    },
                    onEliminarCronica = { cronicaId ->
                        grimorioViewModel.eliminarCronica(cronicaId)
                    },
                    onReintentarCarga = { grimorioViewModel.reintentarCargarCronicas() },
                    onLimpiarFeedback = { grimorioViewModel.limpiarMensajeFeedback() },
                    onVolver = { navController.popBackStack() }
                )
            }

            composable(Rutas.GRIMORIO_NUEVO) {
                GrimorioFormularioScreen(
                    uiState = grimorioState,
                    cronicaAEditar = null,
                    onBuscarLibros = { consulta -> grimorioViewModel.buscarLibros(consulta) },
                    onReintentarBusqueda = { grimorioViewModel.reintentarBusquedaLibros() },
                    onCapturarGps = { grimorioViewModel.capturarUbicacionGps() },
                    onPermisoGpsDenegado = { grimorioViewModel.registrarPermisoGpsDenegado() },
                    onPrecargarGps = { lat, lon -> grimorioViewModel.precargarCoordenadas(lat, lon) },
                    onGuardar = { id, titulo, asignatura, notas, santuario, libro, lat, lon, fechaCreacion ->
                        grimorioViewModel.guardarCronica(
                            idExistente = id,
                            titulo = titulo,
                            asignatura = asignatura,
                            notas = notas,
                            nombreSantuario = santuario,
                            libro = libro,
                            latitud = lat,
                            longitud = lon,
                            fechaCreacionOriginal = fechaCreacion
                        )
                    },
                    onLimpiarEstadoFormulario = { grimorioViewModel.limpiarEstadoFormulario() },
                    onVolver = { navController.popBackStack() }
                )
            }

            composable(
                route = Rutas.GRIMORIO_EDITAR,
                arguments = listOf(navArgument("cronicaId") { type = NavType.StringType })
            ) { backStackEntry ->
                val cronicaId = backStackEntry.arguments?.getString("cronicaId").orEmpty()
                val cronicaExistente = grimorioViewModel.obtenerCronicaPorId(cronicaId)
                GrimorioFormularioScreen(
                    uiState = grimorioState,
                    cronicaAEditar = cronicaExistente,
                    onBuscarLibros = { consulta -> grimorioViewModel.buscarLibros(consulta) },
                    onReintentarBusqueda = { grimorioViewModel.reintentarBusquedaLibros() },
                    onCapturarGps = { grimorioViewModel.capturarUbicacionGps() },
                    onPermisoGpsDenegado = { grimorioViewModel.registrarPermisoGpsDenegado() },
                    onPrecargarGps = { lat, lon -> grimorioViewModel.precargarCoordenadas(lat, lon) },
                    onGuardar = { id, titulo, asignatura, notas, santuario, libro, lat, lon, fechaCreacion ->
                        grimorioViewModel.guardarCronica(
                            idExistente = id,
                            titulo = titulo,
                            asignatura = asignatura,
                            notas = notas,
                            nombreSantuario = santuario,
                            libro = libro,
                            latitud = lat,
                            longitud = lon,
                            fechaCreacionOriginal = fechaCreacion
                        )
                    },
                    onLimpiarEstadoFormulario = { grimorioViewModel.limpiarEstadoFormulario() },
                    onVolver = { navController.popBackStack() }
                )
            }

            composable(Rutas.LISTADO) {
                ListadoScreen(
                    uiState = uiState,
                    onBuscarCambio = { appViewModel.actualizarBusqueda(it) },
                    onFiltroSeleccionado = { appViewModel.seleccionarFiltro(it) },
                    onSeleccionarMision = { idMision ->
                        navController.navigate(Rutas.crearRutaDetalle(idMision))
                    },
                    onIrAFormulario = { navController.navigate(Rutas.FORMULARIO_NUEVO) },
                    onVolver = { navController.popBackStack() }
                )
            }

            composable(Rutas.CALENDARIO) {
                CalendarioScreen(
                    uiState = uiState,
                    onSeleccionarMision = { idMision ->
                        navController.navigate(Rutas.crearRutaDetalle(idMision))
                    },
                    onCrearMisionEnFecha = { fecha ->
                        navController.navigate(Rutas.crearRutaFormularioConFecha(fecha))
                    },
                    onVolver = { navController.popBackStack() }
                )
            }

            composable(Rutas.FORMULARIO_NUEVO) {
                FormularioScreen(
                    misionAEditar = null,
                    fechaPreseleccionada = null,
                    onGuardarMision = { titulo, asignatura, dificultad, descripcion, fecha ->
                        appViewModel.guardarMision(
                            idExistente = null,
                            titulo = titulo,
                            asignatura = asignatura,
                            dificultad = dificultad,
                            descripcion = descripcion,
                            fechaEntrega = fecha
                        )
                        navController.popBackStack()
                    },
                    onVolver = { navController.popBackStack() }
                )
            }

            composable(
                route = Rutas.FORMULARIO_CON_FECHA,
                arguments = listOf(navArgument("fecha") { type = NavType.StringType })
            ) { backStackEntry ->
                val fechaElegida = backStackEntry.arguments?.getString("fecha")
                FormularioScreen(
                    misionAEditar = null,
                    fechaPreseleccionada = fechaElegida,
                    onGuardarMision = { titulo, asignatura, dificultad, descripcion, fecha ->
                        appViewModel.guardarMision(
                            idExistente = null,
                            titulo = titulo,
                            asignatura = asignatura,
                            dificultad = dificultad,
                            descripcion = descripcion,
                            fechaEntrega = fecha
                        )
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
                    onGuardarMision = { titulo, asignatura, dificultad, descripcion, fecha ->
                        appViewModel.guardarMision(
                            idExistente = misionExistente?.id,
                            titulo = titulo,
                            asignatura = asignatura,
                            dificultad = dificultad,
                            descripcion = descripcion,
                            fechaEntrega = fecha,
                            completadaActual = misionExistente?.completada ?: false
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
                DetalleScreen(
                    itemId = itemId,
                    mision = mision,
                    xpDisponibleUsuario = uiState.xpTotal,
                    onVictoriaJefe = { misionGanada, apuesta ->
                        if (!misionGanada.completada) {
                            tableroViewModel.registrarRecompensaMision(
                                dificultad = misionGanada.dificultad,
                                tituloMision = misionGanada.titulo
                            )
                        }
                        appViewModel.registrarVictoriaJefe(misionGanada, apuesta)
                    },
                    onApuestaPerdida = { montoPerdido ->
                        appViewModel.penalizarApuestaPerdida(montoPerdido)
                    },
                    onCompletarSinBatalla = { misionCompletada ->
                        if (!misionCompletada.completada) {
                            tableroViewModel.registrarRecompensaMision(
                                dificultad = misionCompletada.dificultad,
                                tituloMision = misionCompletada.titulo
                            )
                        }
                        appViewModel.completarSinBatalla(misionCompletada)
                    },
                    onReabrirMision = { appViewModel.reabrirMision(it) },
                    onEditarMision = { id ->
                        navController.navigate(Rutas.crearRutaEditar(id))
                    },
                    onEliminarMision = { misionAEliminar ->
                        appViewModel.eliminarMision(misionAEliminar)
                        navController.popBackStack()
                    },
                    onVolver = { navController.popBackStack() }
                )
            }

            composable(Rutas.PERFIL) {
                PerfilScreen(
                    uiState = uiState,
                    correoUsuario = authState.correoUsuario,
                    preferencias = preferencias,
                    onCambiarModoNocturno = { preferenciasViewModel.cambiarModoNocturno(it) },
                    onCambiarAltoContraste = { preferenciasViewModel.cambiarAltoContraste(it) },
                    onCambiarReducirAnimaciones = { preferenciasViewModel.cambiarReducirAnimaciones(it) },
                    onCambiarSonidosActivos = preferenciasViewModel::cambiarSonidosActivos,
                    onCambiarVibracionActiva = preferenciasViewModel::cambiarVibracionActiva,
                    onCambiarEscalaTexto = { preferenciasViewModel.cambiarEscalaTexto(it) },
                    onCambiarIdioma = { preferenciasViewModel.cambiarIdioma(it) },
                    onRestablecerPreferencias = { preferenciasViewModel.restablecerTodo() },
                    onAbrirCofre = { appViewModel.abrirCofre() },
                    onComprarEscudo = {
                        feedback.feedbackEvento(EfectoSonidoLore.CLIC_BOTON, PatronHapticoLore.EXITO)
                        appViewModel.comprarEscudoRacha()
                    },
                    onComprarTitulo = {
                        feedback.feedbackEvento(EfectoSonidoLore.VICTORIA, PatronHapticoLore.EXITO)
                        appViewModel.comprarTituloMaestro()
                    },
                    onLimpiarMensaje = { appViewModel.limpiarMensajeRecompensa() },
                    onCerrarSesion = { authViewModel.cerrarSesion() },
                    onVolver = { navController.popBackStack() }
                )
            }

            composable(Rutas.RECOMPENSAS) {
                RecompensasScreen(
                    uiState = uiState,
                    onVolver = { navController.popBackStack() }
                )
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
                visible = authState.estaAutenticado && uiState.notificacionNivel != null,
                enter = if (reducirAnimaciones) EnterTransition.None else slideInVertically(initialOffsetY = { -it }) + fadeIn(),
                exit = if (reducirAnimaciones) ExitTransition.None else slideOutVertically(targetOffsetY = { -it }) + fadeOut()
            ) {
                uiState.notificacionNivel?.let { nivelAlcanzado ->
                    NotificacionNivelBanner(
                        nivel = nivelAlcanzado,
                        onCerrar = { appViewModel.descartarNotificacionNivel() }
                    )
                }
            }

            AnimatedVisibility(
                visible = authState.estaAutenticado && uiState.notificacionLogro != null,
                enter = if (reducirAnimaciones) EnterTransition.None else slideInVertically(initialOffsetY = { -it }) + fadeIn(),
                exit = if (reducirAnimaciones) ExitTransition.None else slideOutVertically(targetOffsetY = { -it }) + fadeOut()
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

        if (uiState.animacionLlaveActiva) {
            DialogoAnimacionLlave(
                reducirAnimaciones = reducirAnimaciones,
                onCerrar = { appViewModel.cerrarAnimacionLlave() }
            )
        }

        if (uiState.resultadoCofreAnimado != null) {
            DialogoAnimacionCofre(
                mensajeRecompensa = uiState.resultadoCofreAnimado ?: "",
                reducirAnimaciones = reducirAnimaciones,
                onCerrar = { appViewModel.cerrarAnimacionCofre() }
            )
        }
    }
}

@Composable
private fun NotificacionNivelBanner(
    nivel: Int,
    onCerrar: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = LorePurpuraReal),
        border = BorderStroke(2.dp, LoreOroMedieval),
        elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(LoreOroMedieval.copy(alpha = 0.25f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Stars,
                    contentDescription = loreTexto("Nivel alcanzado", "Level reached"),
                    tint = LoreOroMedieval,
                    modifier = Modifier.size(28.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = loreTexto("ASCENSO DE NIVEL", "LEVEL UP"),
                    style = MaterialTheme.typography.labelSmall,
                    color = StudyAmberSoft,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = loreTexto("Has alcanzado el Nivel $nivel", "You reached Level $nivel"),
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = loreTexto(
                        "Tu poder también sube frente a los Jefes de la Ciudadela",
                        "Your strength against Citadel Bosses also grows"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }

            IconButton(onClick = onCerrar) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = loreTexto("Cerrar notificación", "Close notification"),
                    tint = Color.White.copy(alpha = 0.8f)
                )
            }
        }
    }
}

@Composable
private fun NotificacionTrofeoBanner(
    logro: LogroTrofeo,
    onAbrirRecompensas: () -> Unit,
    onCerrar: () -> Unit
) {
    val colorTrofeo = when (logro.rango) {
        RangoTrofeo.BRONCE -> RankBronze
        RangoTrofeo.PLATA -> RankSilver
        RangoTrofeo.ORO -> RankGold
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onAbrirRecompensas() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = LoreTintaNoche),
        border = BorderStroke(2.dp, colorTrofeo),
        elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colorTrofeo.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = loreTexto("Trofeo desbloqueado", "Trophy unlocked"),
                    tint = colorTrofeo,
                    modifier = Modifier.size(28.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = loreTexto(
                        "LOGRO CUMPLIDO • TROFEO DE ${logro.rango.etiqueta.uppercase()}",
                        "ACHIEVEMENT UNLOCKED • ${logro.rango.etiqueta.uppercase()} TROPHY"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = colorTrofeo,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = logro.titulo,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = loreTexto(
                        "Toca para ver tu vitrina de trofeos",
                        "Tap to open your trophy showcase"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.75f)
                )
            }

            IconButton(onClick = onCerrar) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = loreTexto("Cerrar notificación", "Close notification"),
                    tint = Color.White.copy(alpha = 0.8f)
                )
            }
        }
    }
}

@Composable
private fun DialogoAnimacionLlave(
    reducirAnimaciones: Boolean,
    onCerrar: () -> Unit
) {
    val colores = LocalLoreColors.current
    val feedback = LocalLoreFeedback.current
    val escala = remember { Animatable(if (reducirAnimaciones) 1f else 0.3f) }
    val rotacion = remember { Animatable(if (reducirAnimaciones) 0f else -25f) }

    LaunchedEffect(Unit) {
        feedback.feedbackEvento(EfectoSonidoLore.VICTORIA, PatronHapticoLore.EXITO)
    }

    LaunchedEffect(reducirAnimaciones) {
        if (!reducirAnimaciones) {
            escala.animateTo(
                targetValue = 1.15f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
            escala.animateTo(1f, animationSpec = tween(200))
        }
    }

    LaunchedEffect(reducirAnimaciones) {
        if (!reducirAnimaciones) {
            rotacion.animateTo(22f, animationSpec = tween(260))
            rotacion.animateTo(-16f, animationSpec = tween(220))
            rotacion.animateTo(10f, animationSpec = tween(180))
            rotacion.animateTo(0f, animationSpec = tween(160))
        }
    }

    Dialog(onDismissRequest = onCerrar) {
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = colores.superficie),
            border = BorderStroke(2.dp, colores.acentoOro),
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
                    Icon(
                        imageVector = Icons.Default.Key,
                        contentDescription = loreTexto("Llave obtenida", "Key obtained"),
                        tint = colores.acentoOro,
                        modifier = Modifier
                            .size(54.dp)
                            .rotate(rotacion.value)
                    )
                }

                Text(
                    text = loreTexto("Botín de Misión Obtenido", "Quest Loot Earned"),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = colores.textoPrincipal,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = loreTexto(
                        "Derrotaste al jefe y sumaste +1 Llave para el Santuario del Héroe, además de Dados y monedas para avanzar en tu Tablero Medieval.",
                        "You defeated the boss and earned +1 Key for the Hero's Sanctuary, plus Dice and coins for your Medieval Board."
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colores.textoSecundario,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = {
                        feedback.feedbackEvento(EfectoSonidoLore.CLIC_BOTON, PatronHapticoLore.LIGERO, 0.6f)
                        onCerrar()
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colores.primario,
                        contentColor = colores.sobrePrimario
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = loreTexto("Guardar en Inventario", "Store in Inventory"),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun DialogoAnimacionCofre(
    mensajeRecompensa: String,
    reducirAnimaciones: Boolean,
    onCerrar: () -> Unit
) {
    val colores = LocalLoreColors.current
    val feedback = LocalLoreFeedback.current
    var cofreAbierto by remember { mutableStateOf(reducirAnimaciones) }
    val sacudidaX = remember { Animatable(0f) }

    val escalaCofre by animateFloatAsState(
        targetValue = if (cofreAbierto && !reducirAnimaciones) 1.15f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "escalaCofre"
    )

    LaunchedEffect(reducirAnimaciones) {
        if (!reducirAnimaciones) {
            repeat(4) {
                feedback.vibrar(PatronHapticoLore.LIGERO)
                sacudidaX.animateTo(12f, animationSpec = tween(75))
                sacudidaX.animateTo(-12f, animationSpec = tween(75))
            }
            sacudidaX.animateTo(0f, animationSpec = tween(60))
            cofreAbierto = true
        }
    }

    LaunchedEffect(cofreAbierto) {
        if (cofreAbierto) {
            feedback.feedbackEvento(EfectoSonidoLore.COFRE_ABRIR, PatronHapticoLore.EXITO)
        }
    }

    Dialog(onDismissRequest = { if (cofreAbierto) onCerrar() }) {
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = colores.superficie),
            border = BorderStroke(
                width = 2.dp,
                color = if (cofreAbierto) colores.acentoOro else colores.primario
            ),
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
                        imageVector = if (cofreAbierto) Icons.Default.LockOpen else Icons.Default.CardGiftcard,
                        contentDescription = loreTexto("Cofre del Gremio", "Guild Chest"),
                        tint = if (cofreAbierto) colores.acentoOro else colores.primario,
                        modifier = Modifier.size(54.dp)
                    )
                    if (cofreAbierto) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = colores.primario,
                            modifier = Modifier
                                .size(24.dp)
                                .align(Alignment.TopEnd)
                                .padding(4.dp)
                        )
                    }
                }

                Text(
                    text = if (cofreAbierto) {
                        loreTexto("Cofre Desbloqueado", "Chest Unlocked")
                    } else {
                        loreTexto("Abriendo Cofre...", "Opening Chest...")
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = colores.textoPrincipal,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = if (cofreAbierto) {
                        mensajeRecompensa
                    } else {
                        loreTexto(
                            "Usando tu llave del gremio para abrir el botín...",
                            "Using your guild key to open the loot..."
                        )
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = colores.textoSecundario,
                    textAlign = TextAlign.Center
                )

                if (cofreAbierto) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = {
                            feedback.feedbackEvento(EfectoSonidoLore.CLIC_BOTON, PatronHapticoLore.LIGERO, 0.6f)
                            onCerrar()
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colores.acentoOro,
                            contentColor = colores.sobreAcentoOro
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = loreTexto("Reclamar Recompensa", "Claim Reward"),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
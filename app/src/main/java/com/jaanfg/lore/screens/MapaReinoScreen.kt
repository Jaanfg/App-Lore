package com.jaanfg.lore.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.jaanfg.lore.audio.EfectoSonidoLore
import com.jaanfg.lore.audio.LocalLoreFeedback
import com.jaanfg.lore.audio.PatronHapticoLore
import com.jaanfg.lore.components.MapaCartograficoOsm
import com.jaanfg.lore.components.MarcoAvatarPro
import com.jaanfg.lore.model.AventureroMapaAura
import com.jaanfg.lore.model.EstadoSelloCatedra
import com.jaanfg.lore.model.FiltroMapaReino
import com.jaanfg.lore.model.IdiomaLore
import com.jaanfg.lore.model.MapaCampusHelper
import com.jaanfg.lore.model.RaidCooperativaGremio
import com.jaanfg.lore.model.SantuarioMapaPin
import com.jaanfg.lore.model.SedeClasesConfig
import com.jaanfg.lore.model.SeleccionMapaReino
import com.jaanfg.lore.ui.theme.*
import com.jaanfg.lore.viewmodel.MapaReinoUiState

private enum class AccionTrasPermisoGps {
    NINGUNA,
    CENTRAR_UBICACION,
    ESCANEAR_RADAR,
    FIJAR_SEDE_AQUI
}

@Composable
fun MapaReinoScreen(
    uiState: MapaReinoUiState,
    santuarios: List<SantuarioMapaPin>,
    aventureros: List<AventureroMapaAura>,
    raidsActivas: List<RaidCooperativaGremio>,
    amigosUids: List<String>,
    compartirProximidadRadar: Boolean,
    escaneandoRadar: Boolean,
    esModoOscuro: Boolean,
    onCambiarFiltro: (FiltroMapaReino) -> Unit,
    onAlternarCalorPro: () -> Unit,
    onSeleccionarElemento: (SeleccionMapaReino) -> Unit,
    onCerrarSeleccion: () -> Unit,
    onSolicitarUbicacion: () -> Unit,
    onPermisoUbicacionDenegado: () -> Unit,
    onCambiarVisibilidadRadar: (Boolean) -> Unit,
    onEscanearRadar: (Boolean) -> Unit,
    onGuardarSedeClases: (nombre: String, lat: Double, lon: Double, metaDias: Int) -> Unit,
    onSellarAsistenciaHoy: (permitirDebug: Boolean) -> Unit,
    onReclamarBotinSemanal: () -> Unit,
    onUsarJustificativoPro: () -> Unit,
    onIniciarBloqueTerritorio: (SantuarioMapaPin) -> Unit,
    onAtacarRaidTerritorio: (RaidCooperativaGremio, SantuarioMapaPin) -> Unit,
    onCrearRaidTerritorio: (titulo: String, asignatura: String, santuario: SantuarioMapaPin) -> Unit,
    onAbrirUltimaCronica: (String) -> Unit,
    onUnirmeBloqueAventurero: (AventureroMapaAura) -> Unit,
    onAbrirPerfilAventurero: (String) -> Unit,
    onAbrirChatAventurero: (String) -> Unit,
    onPresumirSemanaInvicta: () -> Unit,
    onLimpiarMensajes: () -> Unit,
    onVolver: () -> Unit
) {
    val colores = LocalLoreColors.current
    val esPro = LocalLorePlan.current.esPro
    val esIngles = LocalLoreIdioma.current == IdiomaLore.INGLES
    val bordeSutil = colores.bordeSutilDp.dp
    val bordeDestacado = colores.bordeDestacadoDp.dp
    val feedback = LocalLoreFeedback.current
    val context = LocalContext.current

    val esCompilacionDebug = remember(context) {
        (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
    }

    var accionPendienteGps by remember { mutableStateOf(AccionTrasPermisoGps.NINGUNA) }
    var mostrarDialogoSede by remember { mutableStateOf(false) }
    var santuarioPreseleccionadoSede by remember { mutableStateOf<SantuarioMapaPin?>(null) }
    var santuarioParaRaid by remember { mutableStateOf<SantuarioMapaPin?>(null) }
    var semanaInvictaPresumida by remember(uiState.estadoCatedra.claveSemana) { mutableStateOf(false) }

    val lanzadorPermisoUbicacion = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permisos ->
        val concedido = permisos[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permisos[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        val accion = accionPendienteGps
        accionPendienteGps = AccionTrasPermisoGps.NINGUNA

        if (concedido) {
            when (accion) {
                AccionTrasPermisoGps.CENTRAR_UBICACION -> onSolicitarUbicacion()
                AccionTrasPermisoGps.ESCANEAR_RADAR -> {
                    onSolicitarUbicacion()
                    onEscanearRadar(compartirProximidadRadar)
                }
                AccionTrasPermisoGps.FIJAR_SEDE_AQUI -> {
                    onSolicitarUbicacion()
                    santuarioPreseleccionadoSede = null
                    mostrarDialogoSede = true
                }
                AccionTrasPermisoGps.NINGUNA -> onSolicitarUbicacion()
            }
        } else {
            onPermisoUbicacionDenegado()
        }
    }

    fun ejecutarConPermisoGps(accion: AccionTrasPermisoGps) {
        if (tienePermisoUbicacionLocal(context)) {
            when (accion) {
                AccionTrasPermisoGps.CENTRAR_UBICACION -> onSolicitarUbicacion()
                AccionTrasPermisoGps.ESCANEAR_RADAR -> {
                    onSolicitarUbicacion()
                    onEscanearRadar(compartirProximidadRadar)
                }
                AccionTrasPermisoGps.FIJAR_SEDE_AQUI -> {
                    onSolicitarUbicacion()
                    santuarioPreseleccionadoSede = null
                    mostrarDialogoSede = true
                }
                AccionTrasPermisoGps.NINGUNA -> Unit
            }
        } else {
            accionPendienteGps = accion
            lanzadorPermisoUbicacion.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    // Si ya tiene permiso concedido, captura ubicación silenciosa al entrar
    LaunchedEffect(Unit) {
        if (tienePermisoUbicacionLocal(context)) {
            onSolicitarUbicacion()
        }
    }

    val mostrarSantuarios = uiState.filtroActivo == FiltroMapaReino.TODOS ||
            uiState.filtroActivo == FiltroMapaReino.SANTUARIOS
    val mostrarRadar = uiState.filtroActivo == FiltroMapaReino.TODOS ||
            uiState.filtroActivo == FiltroMapaReino.RADAR

    val santuarioActivo = remember(santuarios) {
        santuarios.firstOrNull { it.usuarioEnTerritorio }
    }
    val estudiandoAhoraCount = remember(aventureros) {
        aventureros.count { it.estudiandoAhora }
    }
    val raidsAbiertas = remember(raidsActivas) {
        raidsActivas.filter { !it.derrotada && !it.expirada }
    }

    // Diálogo para configurar o actualizar Sede de Clases
    if (mostrarDialogoSede) {
        DialogoConfigurarSedeClases(
            sedeActual = uiState.estadoCatedra.sede,
            santuarioInicial = santuarioPreseleccionadoSede,
            santuariosDisponibles = santuarios,
            latUsuario = uiState.latUsuario,
            lonUsuario = uiState.lonUsuario,
            onGuardar = { nombre, lat, lon, meta ->
                feedback.feedbackEvento(EfectoSonidoLore.CLIC_BOTON, PatronHapticoLore.EXITO, 0.7f)
                onGuardarSedeClases(nombre, lat, lon, meta)
                mostrarDialogoSede = false
                santuarioPreseleccionadoSede = null
            },
            onCerrar = {
                mostrarDialogoSede = false
                santuarioPreseleccionadoSede = null
            }
        )
    }

    // Diálogo para Golpe de Territorio (+25% daño) o creación de Raid desde Santuario Activo
    santuarioParaRaid?.let { santuario ->
        DialogoRaidTerritorio(
            santuario = santuario,
            raidsAbiertas = raidsAbiertas,
            onAtacarRaid = { raid ->
                feedback.feedbackEvento(EfectoSonidoLore.GOLPE_JEFE, PatronHapticoLore.IMPACTO)
                onAtacarRaidTerritorio(raid, santuario)
                santuarioParaRaid = null
            },
            onCrearRaid = { titulo, asignatura ->
                feedback.feedbackEvento(EfectoSonidoLore.CLIC_BOTON, PatronHapticoLore.EXITO, 0.75f)
                onCrearRaidTerritorio(titulo, asignatura, santuario)
                santuarioParaRaid = null
            },
            onCerrar = { santuarioParaRaid = null }
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. Mapa cartográfico a pantalla completa
        MapaCartograficoOsm(
            santuarios = santuarios,
            aventureros = aventureros,
            sedeClases = uiState.estadoCatedra.sede,
            latUsuario = uiState.latUsuario,
            lonUsuario = uiState.lonUsuario,
            mostrarSantuarios = mostrarSantuarios,
            mostrarRadar = mostrarRadar,
            mostrarCalorPro = esPro && uiState.mostrarCalorPro,
            seleccionActual = uiState.seleccionActual,
            esModoOscuro = esModoOscuro,
            objetivoCamara = uiState.objetivoCamara,
            zoomObjetivo = uiState.zoomObjetivo,
            versionCamara = uiState.versionCamara,
            onSeleccionarSantuario = { pin ->
                feedback.vibrar(PatronHapticoLore.LIGERO)
                onSeleccionarElemento(SeleccionMapaReino.Santuario(pin))
            },
            onSeleccionarAventurero = { aura ->
                feedback.vibrar(PatronHapticoLore.LIGERO)
                onSeleccionarElemento(SeleccionMapaReino.Aventurero(aura))
            },
            onSeleccionarSede = { sede ->
                feedback.vibrar(PatronHapticoLore.LIGERO)
                onSeleccionarElemento(SeleccionMapaReino.Sede(sede))
            },
            modifier = Modifier.fillMaxSize()
        )

        // 2. HUD Superior Flotante (Volver + Filtros + Calor Pro + Pulso FOMO + Avisos)
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable {
                            onLimpiarMensajes()
                            onVolver()
                        },
                    shape = CircleShape,
                    color = colores.superficie,
                    border = BorderStroke(bordeDestacado, colores.borde),
                    shadowElevation = 4.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = LoreIcons.Volver,
                            contentDescription = loreTexto("Volver", "Back"),
                            tint = colores.primario,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // Selector de filtros en píldoras
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(999.dp),
                    color = colores.superficie,
                    border = BorderStroke(bordeSutil, colores.borde),
                    shadowElevation = 4.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        FiltroMapaReino.entries.forEach { filtro ->
                            val activo = uiState.filtroActivo == filtro
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (activo) colores.primarioHero else Color.Transparent)
                                    .clickable {
                                        feedback.vibrar(PatronHapticoLore.LIGERO)
                                        onCambiarFiltro(filtro)
                                    }
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = loreTexto(filtro.etiquetaEs, filtro.etiquetaEn),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (activo) FontWeight.Bold else FontWeight.Medium,
                                    color = if (activo) colores.sobrePrimarioHero else colores.textoPrincipal,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Botón Capa Mapa de Calor Pro
                val calorActivo = esPro && uiState.mostrarCalorPro
                Surface(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable {
                            feedback.vibrar(PatronHapticoLore.LIGERO)
                            onAlternarCalorPro()
                        },
                    shape = CircleShape,
                    color = if (calorActivo) colores.acentoOro else colores.superficie,
                    border = BorderStroke(
                        width = if (calorActivo || !esPro) bordeDestacado else bordeSutil,
                        color = if (calorActivo || !esPro) colores.acentoOro else colores.borde
                    ),
                    shadowElevation = 4.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (esPro) Icons.Rounded.AutoAwesome else Icons.Rounded.Lock,
                            contentDescription = loreTexto("Mapa de Calor Pro", "Pro Heatmap"),
                            tint = if (calorActivo) colores.sobreAcentoOro else colores.acentoOro,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Píldora FOMO de pulso vivo del Reino
            val textoPulso = when {
                santuarioActivo != null -> loreTexto(
                    "En ${santuarioActivo.nombre} · Bono territorial activo",
                    "Inside ${santuarioActivo.nombre} · Territory boost active"
                )
                estudiandoAhoraCount > 0 -> loreTexto(
                    "${aventureros.size} cerca · $estudiandoAhoraCount estudiando ahora",
                    "${aventureros.size} nearby · $estudiandoAhoraCount studying now"
                )
                aventureros.isNotEmpty() -> loreTexto(
                    "${aventureros.size} aventureros activos en tu zona",
                    "${aventureros.size} active adventurers nearby"
                )
                santuarios.isNotEmpty() -> loreTexto(
                    "${santuarios.size} Santuarios conquistados en tu Atlas",
                    "${santuarios.size} Sanctuaries conquered in your Atlas"
                )
                else -> loreTexto(
                    "Guarda crónicas con GPS o fija tu Sede de Clases",
                    "Save GPS notes or pin your Campus HQ"
                )
            }

            Surface(
                modifier = Modifier.align(Alignment.CenterHorizontally),
                shape = RoundedCornerShape(999.dp),
                color = if (santuarioActivo != null) colores.primarioHero else colores.superficie.copy(alpha = 0.96f),
                border = BorderStroke(
                    width = 1.dp,
                    color = when {
                        santuarioActivo != null -> colores.acentoOro
                        estudiandoAhoraCount > 0 -> colores.exito
                        else -> colores.borde
                    }
                ),
                shadowElevation = 3.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    santuarioActivo != null -> colores.acentoOro
                                    estudiandoAhoraCount > 0 -> colores.exito
                                    else -> colores.primario
                                }
                            )
                    )
                    Text(
                        text = textoPulso,
                        style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                        fontWeight = FontWeight.Bold,
                        color = if (santuarioActivo != null) colores.sobrePrimarioHero else colores.textoPrincipal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (uiState.mensajeFeedback != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = colores.exitoSuave,
                    border = BorderStroke(bordeDestacado, colores.exito),
                    shadowElevation = 4.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(LoreIcons.Completado, null, tint = colores.exito, modifier = Modifier.size(18.dp))
                        Text(
                            text = uiState.mensajeFeedback,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colores.exito,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onLimpiarMensajes, modifier = Modifier.size(22.dp)) {
                            Icon(LoreIcons.Cerrar, null, tint = colores.exito, modifier = Modifier.size(15.dp))
                        }
                    }
                }
            }

            if (uiState.mensajeError != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = colores.errorSuave,
                    border = BorderStroke(bordeDestacado, colores.error),
                    shadowElevation = 4.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = uiState.mensajeError,
                            style = MaterialTheme.typography.labelSmall,
                            color = colores.error,
                            modifier = Modifier.weight(1f)
                        )
                        if (uiState.gpsDesactivado) {
                            TextButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                            ) {
                                Text(loreTexto("GPS", "GPS"), style = MaterialTheme.typography.labelSmall, color = colores.error)
                            }
                        }
                        IconButton(onClick = onLimpiarMensajes, modifier = Modifier.size(22.dp)) {
                            Icon(LoreIcons.Cerrar, null, tint = colores.error, modifier = Modifier.size(15.dp))
                        }
                    }
                }
            }
        }

        // 3. Controles Laterales Derechos (Mi ubicación · Escanear Radar · Visibilidad · Sede)
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BotonFlotanteMapa(
                cargando = uiState.obteniendoUbicacion,
                activo = uiState.latUsuario != null,
                onClick = {
                    feedback.vibrar(PatronHapticoLore.LIGERO)
                    ejecutarConPermisoGps(AccionTrasPermisoGps.CENTRAR_UBICACION)
                }
            ) {
                Icon(
                    imageVector = Icons.Rounded.MyLocation,
                    contentDescription = loreTexto("Centrar en mi ubicación", "Center on my location"),
                    tint = colores.primario,
                    modifier = Modifier.size(22.dp)
                )
            }

            BotonFlotanteMapa(
                cargando = escaneandoRadar,
                activo = aventureros.isNotEmpty(),
                onClick = {
                    feedback.vibrar(PatronHapticoLore.LIGERO)
                    ejecutarConPermisoGps(AccionTrasPermisoGps.ESCANEAR_RADAR)
                }
            ) {
                Icon(
                    imageVector = LoreIcons.Buscar,
                    contentDescription = loreTexto("Escanear Radar cercano", "Scan nearby Radar"),
                    tint = colores.exito,
                    modifier = Modifier.size(22.dp)
                )
            }

            BotonFlotanteMapa(
                cargando = false,
                activo = compartirProximidadRadar,
                colorBordeActivo = colores.exito,
                onClick = {
                    feedback.vibrar(PatronHapticoLore.LIGERO)
                    onCambiarVisibilidadRadar(!compartirProximidadRadar)
                }
            ) {
                Icon(
                    imageVector = Icons.Rounded.Groups,
                    contentDescription = loreTexto("Visibilidad en Radar", "Radar visibility"),
                    tint = if (compartirProximidadRadar) colores.exito else colores.textoSecundario,
                    modifier = Modifier.size(21.dp)
                )
            }

            BotonFlotanteMapa(
                cargando = false,
                activo = uiState.estadoCatedra.sede != null,
                colorBordeActivo = colores.acentoOro,
                onClick = {
                    feedback.vibrar(PatronHapticoLore.LIGERO)
                    val sede = uiState.estadoCatedra.sede
                    if (sede != null) {
                        onSeleccionarElemento(SeleccionMapaReino.Sede(sede))
                    } else {
                        ejecutarConPermisoGps(AccionTrasPermisoGps.FIJAR_SEDE_AQUI)
                    }
                }
            ) {
                Icon(
                    imageVector = LoreIcons.Trofeo,
                    contentDescription = loreTexto("Sede de Clases", "Campus HQ"),
                    tint = colores.acentoOro,
                    modifier = Modifier.size(21.dp)
                )
            }
        }

        // 4. Dock Inferior Contextual (Detalle de selección o Panel Sello de Cátedra + Territorio Activo)
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            AnimatedContent(
                targetState = uiState.seleccionActual,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "dockInferiorMapa"
            ) { seleccion ->
                when (seleccion) {
                    is SeleccionMapaReino.Santuario -> {
                        TarjetaDetalleSantuarioMapa(
                            pin = seleccion.pin,
                            esIngles = esIngles,
                            onIniciarBloque = { onIniciarBloqueTerritorio(seleccion.pin) },
                            onAbrirRaid = { santuarioParaRaid = seleccion.pin },
                            onAbrirCronica = { onAbrirUltimaCronica(seleccion.pin.ultimaCronicaId) },
                            onUsarComoSede = {
                                santuarioPreseleccionadoSede = seleccion.pin
                                mostrarDialogoSede = true
                            },
                            onCerrar = onCerrarSeleccion
                        )
                    }

                    is SeleccionMapaReino.Aventurero -> {
                        val esAmigo = seleccion.aura.uid in amigosUids
                        TarjetaDetalleAventureroMapa(
                            aura = seleccion.aura,
                            esAmigo = esAmigo,
                            esIngles = esIngles,
                            onUnirmeBloque = { onUnirmeBloqueAventurero(seleccion.aura) },
                            onAbrirPerfil = { onAbrirPerfilAventurero(seleccion.aura.uid) },
                            onAbrirChat = { onAbrirChatAventurero(seleccion.aura.uid) },
                            onCerrar = onCerrarSeleccion
                        )
                    }

                    is SeleccionMapaReino.Sede -> {
                        TarjetaSelloCatedraCompleta(
                            estado = uiState.estadoCatedra,
                            esPro = esPro,
                            esIngles = esIngles,
                            esDebug = esCompilacionDebug,
                            semanaPresumida = semanaInvictaPresumida,
                            onSellarHoy = { onSellarAsistenciaHoy(esCompilacionDebug) },
                            onReclamarBotin = onReclamarBotinSemanal,
                            onUsarJustificativo = onUsarJustificativoPro,
                            onPresumirSemana = {
                                semanaInvictaPresumida = true
                                onPresumirSemanaInvicta()
                            },
                            onEditarSede = {
                                santuarioPreseleccionadoSede = null
                                mostrarDialogoSede = true
                            },
                            onCerrar = onCerrarSeleccion
                        )
                    }

                    null -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            // Si estás físicamente dentro de un Santuario (< 250 m), doble acción Bloque / Raid
                            if (santuarioActivo != null) {
                                TarjetaTerritorioActivoCompacta(
                                    pin = santuarioActivo,
                                    onIniciarBloque = { onIniciarBloqueTerritorio(santuarioActivo) },
                                    onAbrirRaid = { santuarioParaRaid = santuarioActivo }
                                )
                            }

                            DockSelloCatedraResumen(
                                estado = uiState.estadoCatedra,
                                esIngles = esIngles,
                                esDebug = esCompilacionDebug,
                                onFijarSede = { ejecutarConPermisoGps(AccionTrasPermisoGps.FIJAR_SEDE_AQUI) },
                                onSellarHoy = { onSellarAsistenciaHoy(esCompilacionDebug) },
                                onReclamarBotin = onReclamarBotinSemanal,
                                onAbrirDetalleSede = {
                                    uiState.estadoCatedra.sede?.let { sede ->
                                        onSeleccionarElemento(SeleccionMapaReino.Sede(sede))
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BotonFlotanteMapa(
    cargando: Boolean,
    activo: Boolean,
    colorBordeActivo: Color? = null,
    onClick: () -> Unit,
    contenido: @Composable () -> Unit
) {
    val colores = LocalLoreColors.current
    Surface(
        modifier = Modifier
            .size(46.dp)
            .clip(CircleShape)
            .clickable(enabled = !cargando, onClick = onClick),
        shape = CircleShape,
        color = colores.superficie,
        border = BorderStroke(
            width = if (activo) colores.bordeDestacadoDp.dp else colores.bordeSutilDp.dp,
            color = if (activo) (colorBordeActivo ?: colores.primario) else colores.borde
        ),
        shadowElevation = 5.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (cargando) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.2.dp,
                    color = colores.primario
                )
            } else {
                contenido()
            }
        }
    }
}

@Composable
private fun TarjetaTerritorioActivoCompacta(
    pin: SantuarioMapaPin,
    onIniciarBloque: () -> Unit,
    onAbrirRaid: () -> Unit
) {
    val colores = LocalLoreColors.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colores.primarioHero),
        border = BorderStroke(colores.bordeDestacadoDp.dp, colores.acentoOro),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = loreTexto("SANTUARIO ACTIVO · < 250 M", "ACTIVE SANCTUARY · < 250 M"),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = colores.acentoOro
                    )
                    Text(
                        text = "${pin.nombre} · Nv. ${pin.nivelBastion}",
                        style = MaterialTheme.typography.titleSmall,
                        color = colores.sobrePrimarioHero,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onIniciarBloque,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colores.acentoOro,
                        contentColor = colores.sobreAcentoOro
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = loreTexto("Bloque +15% XP", "Focus +15% XP"),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
                OutlinedButton(
                    onClick = onAbrirRaid,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.2.dp, colores.acentoOro),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(LoreIcons.EspadaRaid, null, tint = colores.acentoOro, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = loreTexto("Raid +25% daño", "Raid +25% dmg"),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = colores.sobrePrimarioHero,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun DockSelloCatedraResumen(
    estado: EstadoSelloCatedra,
    esIngles: Boolean,
    esDebug: Boolean,
    onFijarSede: () -> Unit,
    onSellarHoy: () -> Unit,
    onReclamarBotin: () -> Unit,
    onAbrirDetalleSede: () -> Unit
) {
    val colores = LocalLoreColors.current
    val sede = estado.sede

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (sede != null) Modifier.clickable(onClick = onAbrirDetalleSede) else Modifier),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colores.superficie),
        border = BorderStroke(
            width = if (estado.puedeSellarHoy || estado.puedeReclamarBotinSemanal) colores.bordeDestacadoDp.dp else colores.bordeSutilDp.dp,
            color = if (estado.puedeSellarHoy || estado.puedeReclamarBotinSemanal) colores.acentoOro else colores.borde
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        if (sede == null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(shape = CircleShape, color = colores.acentoOroSuave) {
                    Icon(
                        imageVector = LoreIcons.Trofeo,
                        contentDescription = null,
                        tint = colores.acentoOro,
                        modifier = Modifier.padding(10.dp).size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = loreTexto("Sello de Cátedra Diario", "Daily Campus Stamp"),
                        style = MaterialTheme.typography.titleSmall,
                        color = colores.textoPrincipal
                    )
                    Text(
                        text = loreTexto(
                            "Fija tu Sede de Clases y gana +1 Dado, +40 XP y +25 monedas por asistir.",
                            "Pin your Campus HQ and earn +1 Die, +40 XP & +25 coins daily."
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = colores.textoSecundario
                    )
                }
                Button(
                    onClick = onFijarSede,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colores.primarioHero,
                        contentColor = colores.sobrePrimarioHero
                    ),
                    border = BorderStroke(1.dp, colores.acentoOro),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(loreTexto("Fijar", "Pin"), style = MaterialTheme.typography.labelMedium)
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = sede.nombre,
                                style = MaterialTheme.typography.titleSmall,
                                color = colores.textoPrincipal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (estado.fuegoTresDiasActivo) {
                                Surface(shape = RoundedCornerShape(6.dp), color = colores.acentoOroSuave) {
                                    Text(
                                        text = "🔥 ${estado.rachaDiasSeguidos}d",
                                        style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                                        fontWeight = FontWeight.Bold,
                                        color = colores.acentoOro,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        val subTexto = when {
                            estado.estaEnSede -> loreTexto("Estás dentro de tu Sede · Radio ${sede.radioMetros} m", "Inside your Campus HQ")
                            estado.distanciaASedeMetros != null -> loreTexto(
                                "A ${MapaCampusHelper.formatearDistanciaCorta(estado.distanciaASedeMetros, esIngles)} · Toca para detalles",
                                "${MapaCampusHelper.formatearDistanciaCorta(estado.distanciaASedeMetros, esIngles)} away · Tap for details"
                            )
                            else -> loreTexto("Semana ${estado.diasCumplidosSemana}/${estado.metaSemanal} días · Toca para abrir", "Week ${estado.diasCumplidosSemana}/${estado.metaSemanal} days · Tap to open")
                        }
                        Text(
                            text = subTexto,
                            style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                            color = if (estado.estaEnSede) colores.exito else colores.textoSecundario,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Text(
                        text = "${estado.diasCumplidosSemana}/${estado.metaSemanal}",
                        style = MaterialTheme.typography.titleMedium.conNumerosTabulares(),
                        fontWeight = FontWeight.ExtraBold,
                        color = colores.primario
                    )
                }

                BarraProgresoLore(
                    progreso = estado.progresoSemanal,
                    alto = 7.dp,
                    colorIndicador = if (estado.diasCumplidosSemana >= estado.metaSemanal) colores.exito else colores.acentoOro,
                    colorRiel = colores.primarioSuave
                )

                when {
                    estado.puedeReclamarBotinSemanal -> {
                        Button(
                            onClick = onReclamarBotin,
                            shape = RoundedCornerShape(11.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colores.acentoOro,
                                contentColor = colores.sobreAcentoOro
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(LoreIcons.Llave, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = loreTexto("Reclamar Semana Invicta (+1 Llave · +2 Dados · +150 XP)", "Claim Weekly Loot (+1 Key · +2 Dice · +150 XP)"),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    estado.puedeSellarHoy || (!estado.selloHoyRealizado && esDebug) -> {
                        Button(
                            onClick = onSellarHoy,
                            shape = RoundedCornerShape(11.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colores.primarioHero,
                                contentColor = colores.sobrePrimarioHero
                            ),
                            border = BorderStroke(1.2.dp, colores.acentoOro),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(LoreIcons.Dados, null, tint = colores.acentoOro, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (estado.estaEnSede) {
                                    loreTexto("Sellar Asistencia Hoy (+1 Dado · +40 XP)", "Stamp Today (+1 Die · +40 XP)")
                                } else {
                                    loreTexto("Sellar Asistencia (Prueba Debug)", "Stamp Attendance (Debug Test)")
                                },
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    estado.selloHoyRealizado -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(Icons.Rounded.CheckCircle, null, tint = colores.exito, modifier = Modifier.size(16.dp))
                                Text(
                                    text = loreTexto("Asistencia de hoy sellada", "Today's attendance stamped"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colores.exito
                                )
                            }
                            Text(
                                text = loreTexto("Ver detalles →", "Details →"),
                                style = MaterialTheme.typography.labelSmall,
                                color = colores.primario
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TarjetaDetalleSantuarioMapa(
    pin: SantuarioMapaPin,
    esIngles: Boolean,
    onIniciarBloque: () -> Unit,
    onAbrirRaid: () -> Unit,
    onAbrirCronica: () -> Unit,
    onUsarComoSede: () -> Unit,
    onCerrar: () -> Unit
) {
    val colores = LocalLoreColors.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colores.superficie),
        border = BorderStroke(
            width = colores.bordeDestacadoDp.dp,
            color = if (pin.usuarioEnTerritorio || pin.esLiderProductividad) colores.acentoOro else colores.primario
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (pin.esLiderProductividad) colores.acentoOro else colores.primarioSuave
                        ) {
                            Text(
                                text = if (pin.esLiderProductividad) {
                                    loreTexto("★ LÍDER · NV. ${pin.nivelBastion}", "★ TOP · LV. ${pin.nivelBastion}")
                                } else {
                                    loreTexto("BASTIÓN NV. ${pin.nivelBastion}", "BASTION LV. ${pin.nivelBastion}")
                                },
                                style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                                fontWeight = FontWeight.ExtraBold,
                                color = if (pin.esLiderProductividad) colores.sobreAcentoOro else colores.primario,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                        if (pin.distanciaAlUsuarioMetros != null) {
                            Text(
                                text = MapaCampusHelper.formatearDistanciaCorta(pin.distanciaAlUsuarioMetros, esIngles),
                                style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                                color = if (pin.usuarioEnTerritorio) colores.exito else colores.textoSecundario
                            )
                        }
                    }

                    Text(
                        text = pin.nombre,
                        style = MaterialTheme.typography.titleMedium,
                        color = colores.textoPrincipal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = loreTexto(
                            "${pin.totalCronicas} crónicas · ${pin.documentosAdjuntos} PDFs · " +
                                    if (pin.puntosParaSiguienteNivel > 0) "Faltan ${pin.puntosParaSiguienteNivel} pts para Nv. ${pin.nivelBastion + 1}" else "Nivel máximo",
                            "${pin.totalCronicas} notes · ${pin.documentosAdjuntos} PDFs · " +
                                    if (pin.puntosParaSiguienteNivel > 0) "${pin.puntosParaSiguienteNivel} pts to Lv. ${pin.nivelBastion + 1}" else "Max level"
                        ),
                        style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                        color = colores.textoSecundario
                    )
                }

                IconButton(onClick = onCerrar, modifier = Modifier.size(30.dp)) {
                    Icon(LoreIcons.Cerrar, loreTexto("Cerrar", "Close"), tint = colores.textoSecundario, modifier = Modifier.size(18.dp))
                }
            }

            if (pin.asignaturas.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(pin.asignaturas.take(5), key = { it }) { ramo ->
                        Surface(shape = RoundedCornerShape(7.dp), color = colores.superficieSutil) {
                            Text(
                                text = ramo,
                                style = MaterialTheme.typography.labelSmall,
                                color = colores.primario,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            // Doble acción territorial (con bono al estar < 250 m)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onIniciarBloque,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (pin.usuarioEnTerritorio) colores.acentoOro else colores.primarioHero,
                        contentColor = if (pin.usuarioEnTerritorio) colores.sobreAcentoOro else colores.sobrePrimarioHero
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (pin.usuarioEnTerritorio) loreTexto("Bloque +15%", "Focus +15%") else loreTexto("Enfoque", "Focus"),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1
                    )
                }
                OutlinedButton(
                    onClick = onAbrirRaid,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.2.dp, if (pin.usuarioEnTerritorio) colores.acentoOro else colores.error),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(LoreIcons.EspadaRaid, null, tint = if (pin.usuarioEnTerritorio) colores.acentoOro else colores.error, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (pin.usuarioEnTerritorio) loreTexto("Raid +25%", "Raid +25%") else loreTexto("Raid", "Raid"),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (pin.usuarioEnTerritorio) colores.acentoOro else colores.error,
                        maxLines = 1
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onAbrirCronica,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Icon(LoreIcons.Grimorio, null, tint = colores.primario, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(loreTexto("Abrir crónica", "Open note"), style = MaterialTheme.typography.labelSmall, color = colores.primario)
                }
                if (!pin.esSedeClases) {
                    TextButton(
                        onClick = onUsarComoSede,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Icon(LoreIcons.Trofeo, null, tint = colores.acentoOro, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(loreTexto("Fijar como Sede", "Set as Campus HQ"), style = MaterialTheme.typography.labelSmall, color = colores.acentoOro)
                    }
                }
            }
        }
    }
}

@Composable
private fun TarjetaDetalleAventureroMapa(
    aura: AventureroMapaAura,
    esAmigo: Boolean,
    esIngles: Boolean,
    onUnirmeBloque: () -> Unit,
    onAbrirPerfil: () -> Unit,
    onAbrirChat: () -> Unit,
    onCerrar: () -> Unit
) {
    val colores = LocalLoreColors.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colores.superficie),
        border = BorderStroke(
            width = colores.bordeDestacadoDp.dp,
            color = if (aura.esProVisual) colores.acentoOro else colores.exito
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MarcoAvatarPro(
                    avatarModel = aura.perfil.fotoUrl.takeIf { it.isNotBlank() },
                    iniciales = aura.perfil.iniciales,
                    tamano = 46.dp,
                    marco = aura.perfil.marcoAvatar,
                    colorBordeClasico = colores.exito,
                    fondoIniciales = colores.primarioSuave,
                    colorIniciales = colores.primario
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = aura.perfil.etiquetaPrincipal,
                            style = MaterialTheme.typography.titleSmall,
                            color = colores.textoPrincipal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (aura.esProVisual) {
                            Icon(Icons.Rounded.WorkspacePremium, null, tint = colores.acentoOro, modifier = Modifier.size(15.dp))
                        }
                    }
                    Text(
                        text = loreTexto(
                            "Zona aprox. · ${MapaCampusHelper.formatearDistanciaCorta(aura.distanciaMetros, esIngles)} · Nv. ${aura.perfil.nivelActual}",
                            "Approx. area · ${MapaCampusHelper.formatearDistanciaCorta(aura.distanciaMetros, esIngles)} · Lv. ${aura.perfil.nivelActual}"
                        ),
                        style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                        color = colores.textoSecundario
                    )
                    if (aura.estudiandoAhora) {
                        Text(
                            text = loreTexto(
                                "● Estudiando ahora${if (aura.asignaturaEnVivo.isNotBlank()) " · ${aura.asignaturaEnVivo}" else ""}",
                                "● Studying live${if (aura.asignaturaEnVivo.isNotBlank()) " · ${aura.asignaturaEnVivo}" else ""}"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = colores.exito
                        )
                    }
                }
                IconButton(onClick = onCerrar, modifier = Modifier.size(30.dp)) {
                    Icon(LoreIcons.Cerrar, null, tint = colores.textoSecundario, modifier = Modifier.size(18.dp))
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (aura.estudiandoAhora) {
                    Button(
                        onClick = onUnirmeBloque,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colores.exito, contentColor = Color.White),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(loreTexto("Unirme al bloque", "Join block"), style = MaterialTheme.typography.labelMedium)
                    }
                }

                if (esAmigo) {
                    OutlinedButton(
                        onClick = onAbrirChat,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.2.dp, colores.primario),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(LoreIcons.Chat, null, tint = colores.primario, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(loreTexto("Mensaje", "Chat"), style = MaterialTheme.typography.labelMedium, color = colores.primario)
                    }
                } else {
                    Button(
                        onClick = onAbrirPerfil,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colores.primarioHero,
                            contentColor = colores.sobrePrimarioHero
                        ),
                        border = BorderStroke(1.dp, colores.acentoOro),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(LoreIcons.Social, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(loreTexto("Ver en El Gremio", "View in Guild"), style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun TarjetaSelloCatedraCompleta(
    estado: EstadoSelloCatedra,
    esPro: Boolean,
    esIngles: Boolean,
    esDebug: Boolean,
    semanaPresumida: Boolean,
    onSellarHoy: () -> Unit,
    onReclamarBotin: () -> Unit,
    onUsarJustificativo: () -> Unit,
    onPresumirSemana: () -> Unit,
    onEditarSede: () -> Unit,
    onCerrar: () -> Unit
) {
    val colores = LocalLoreColors.current
    val sede = estado.sede ?: return

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colores.superficie),
        border = BorderStroke(colores.bordeDestacadoDp.dp, colores.acentoOro),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = loreTexto("SEDE DE CLASES · SELLO DE CÁTEDRA", "CAMPUS HQ · ATTENDANCE STAMP"),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = colores.acentoOro
                    )
                    Text(
                        text = sede.nombre,
                        style = MaterialTheme.typography.titleMedium,
                        color = colores.textoPrincipal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = loreTexto(
                            "Meta: ${estado.diasCumplidosSemana}/${estado.metaSemanal} días · Racha: ${estado.rachaDiasSeguidos}d · Mes: ${estado.totalSellosMesActual}",
                            "Goal: ${estado.diasCumplidosSemana}/${estado.metaSemanal} days · Streak: ${estado.rachaDiasSeguidos}d · Month: ${estado.totalSellosMesActual}"
                        ),
                        style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                        color = colores.textoSecundario
                    )
                }
                IconButton(onClick = onCerrar, modifier = Modifier.size(30.dp)) {
                    Icon(LoreIcons.Cerrar, null, tint = colores.textoSecundario, modifier = Modifier.size(18.dp))
                }
            }

            BarraProgresoLore(
                progreso = estado.progresoSemanal,
                alto = 9.dp,
                colorIndicador = if (estado.diasCumplidosSemana >= estado.metaSemanal) colores.exito else colores.acentoOro,
                colorRiel = colores.primarioSuave
            )

            // Recompensas de referencia rápida
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(9.dp),
                    color = colores.superficieSutil
                ) {
                    Text(
                        text = loreTexto("Diario: +1 Dado · +40 XP", "Daily: +1 Die · +40 XP"),
                        style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                        color = colores.textoPrincipal,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(9.dp),
                    color = colores.acentoOroSuave
                ) {
                    Text(
                        text = loreTexto("Semana: +1 Llave · +2 Dados", "Week: +1 Key · +2 Dice"),
                        style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                        color = colores.textoPrincipal,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }
            }

            // Acción principal de asistencia
            when {
                estado.puedeReclamarBotinSemanal -> {
                    Button(
                        onClick = onReclamarBotin,
                        shape = RoundedCornerShape(11.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colores.acentoOro, contentColor = colores.sobreAcentoOro),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(LoreIcons.Llave, null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(loreTexto("Reclamar Botín Semana Invicta", "Claim Weekly Attendance Loot"), style = MaterialTheme.typography.labelLarge)
                    }
                }

                estado.botinSemanalReclamado -> {
                    OutlinedButton(
                        onClick = onPresumirSemana,
                        enabled = !semanaPresumida,
                        shape = RoundedCornerShape(11.dp),
                        border = BorderStroke(1.2.dp, if (semanaPresumida) colores.exito else colores.primario),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(if (semanaPresumida) LoreIcons.Completado else LoreIcons.Trofeo, null, tint = if (semanaPresumida) colores.exito else colores.primario, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (semanaPresumida) {
                                loreTexto("Publicado en El Gremio", "Shared in The Guild")
                            } else {
                                loreTexto("Presumir \"Semana Invicta\" en El Gremio", "Brag \"Undefeated Week\" in Guild")
                            },
                            color = if (semanaPresumida) colores.exito else colores.primario,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }

                !estado.selloHoyRealizado -> {
                    Button(
                        onClick = onSellarHoy,
                        enabled = estado.estaEnSede || esDebug,
                        shape = RoundedCornerShape(11.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colores.primarioHero,
                            contentColor = colores.sobrePrimarioHero
                        ),
                        border = BorderStroke(1.dp, colores.acentoOro),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(LoreIcons.Dados, null, tint = colores.acentoOro, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        val textoBoton = when {
                            estado.estaEnSede -> loreTexto("Sellar Asistencia de Hoy", "Stamp Today's Attendance")
                            esDebug -> loreTexto("Sellar Asistencia (Prueba Debug)", "Stamp Attendance (Debug)")
                            estado.distanciaASedeMetros != null -> loreTexto(
                                "Acércate a tu Sede (estás a ${MapaCampusHelper.formatearDistanciaCorta(estado.distanciaASedeMetros, esIngles)})",
                                "Move closer (${MapaCampusHelper.formatearDistanciaCorta(estado.distanciaASedeMetros, esIngles)} away)"
                            )
                            else -> loreTexto("Activa GPS para sellar en Sede", "Enable GPS to stamp")
                        }
                        Text(textoBoton, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            // Justificativo de Cátedra Pro (1/mes) + Editar Sede
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (estado.puedeUsarJustificativoPro || !esPro) {
                    TextButton(
                        onClick = onUsarJustificativo,
                        enabled = !esPro || estado.puedeUsarJustificativoPro,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Icon(
                            imageVector = if (esPro) Icons.Rounded.WorkspacePremium else Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = colores.acentoOro,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = loreTexto("Justificativo Pro (1/mes)", "Pro Pass (1/mo)"),
                            style = MaterialTheme.typography.labelSmall,
                            color = colores.acentoOro
                        )
                    }
                } else {
                    Text(
                        text = loreTexto("Justificativo del mes usado", "Monthly pass used"),
                        style = MaterialTheme.typography.labelSmall,
                        color = colores.textoSecundario
                    )
                }

                TextButton(
                    onClick = onEditarSede,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Icon(Icons.Rounded.Settings, null, tint = colores.primario, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(loreTexto("Editar Sede", "Edit HQ"), style = MaterialTheme.typography.labelSmall, color = colores.primario)
                }
            }
        }
    }
}

@Composable
private fun DialogoConfigurarSedeClases(
    sedeActual: SedeClasesConfig?,
    santuarioInicial: SantuarioMapaPin?,
    santuariosDisponibles: List<SantuarioMapaPin>,
    latUsuario: Double?,
    lonUsuario: Double?,
    onGuardar: (nombre: String, lat: Double, lon: Double, metaDias: Int) -> Unit,
    onCerrar: () -> Unit
) {
    val colores = LocalLoreColors.current
    var nombre by remember {
        mutableStateOf(
            santuarioInicial?.nombre
                ?: sedeActual?.nombre
                ?: "Mi Sede de Clases"
        )
    }
    var metaDias by remember { mutableIntStateOf(sedeActual?.metaDiasSemana ?: 4) }
    var latElegida by remember(santuarioInicial, latUsuario, sedeActual) {
        mutableStateOf(
            santuarioInicial?.latitud
                ?: latUsuario
                ?: sedeActual?.latitud
                ?: santuariosDisponibles.firstOrNull()?.latitud
        )
    }
    var lonElegida by remember(santuarioInicial, lonUsuario, sedeActual) {
        mutableStateOf(
            santuarioInicial?.longitud
                ?: lonUsuario
                ?: sedeActual?.longitud
                ?: santuariosDisponibles.firstOrNull()?.longitud
        )
    }

    Dialog(onDismissRequest = onCerrar) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = colores.superficieElevada),
            border = BorderStroke(colores.bordeDestacadoDp.dp, colores.acentoOro)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = loreTexto("Configurar Sede de Clases", "Set Campus HQ"),
                    style = MaterialTheme.typography.titleLarge,
                    color = colores.textoPrincipal
                )

                OutlinedTextField(
                    value = nombre,
                    onValueChange = { if (it.length <= 60) nombre = it },
                    label = { Text(loreTexto("Nombre de tu universidad o sede", "University or campus name")) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = loreTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = loreTexto("¿Cuántos días a la semana tienes clases?", "How many days a week do you attend?"),
                        style = MaterialTheme.typography.labelMedium,
                        color = colores.textoPrincipal
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(3, 4, 5).forEach { dias ->
                            val activo = metaDias == dias
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { metaDias = dias },
                                shape = RoundedCornerShape(10.dp),
                                color = if (activo) colores.primarioHero else colores.superficieSutil,
                                border = BorderStroke(1.2.dp, if (activo) colores.acentoOro else colores.borde)
                            ) {
                                Text(
                                    text = loreTexto("$dias días", "$dias days"),
                                    style = MaterialTheme.typography.labelLarge.conNumerosTabulares(),
                                    color = if (activo) colores.sobrePrimarioHero else colores.textoPrincipal,
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }
                    }
                }

                // Selector rápido de ubicación (Mi GPS o algún Santuario guardado)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = loreTexto("Ubicación de la Sede (radio 350 m):", "Campus location (350 m radius):"),
                        style = MaterialTheme.typography.labelMedium,
                        color = colores.textoPrincipal
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (latUsuario != null && lonUsuario != null) {
                            item(key = "mi_gps") {
                                val esGps = latElegida == latUsuario && lonElegida == lonUsuario
                                FilterChip(
                                    selected = esGps,
                                    onClick = {
                                        latElegida = latUsuario
                                        lonElegida = lonUsuario
                                    },
                                    label = { Text(loreTexto("Mi GPS actual", "My current GPS"), style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                        items(santuariosDisponibles.take(6), key = { it.id }) { s ->
                            val elegido = latElegida == s.latitud && lonElegida == s.longitud
                            FilterChip(
                                selected = elegido,
                                onClick = {
                                    latElegida = s.latitud
                                    lonElegida = s.longitud
                                    nombre = s.nombre
                                },
                                label = { Text(s.nombre.take(18), style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    if (latElegida == null || lonElegida == null) {
                        Text(
                            text = loreTexto(
                                "Activa el GPS en el mapa o guarda primero un Santuario en tu Grimorio.",
                                "Enable GPS on the map or save a Sanctuary in your Grimoire first."
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = colores.error
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onCerrar) {
                        Text(loreTexto("Cancelar", "Cancel"), color = colores.textoSecundario)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val lat = latElegida ?: return@Button
                            val lon = lonElegida ?: return@Button
                            onGuardar(nombre, lat, lon, metaDias)
                        },
                        enabled = nombre.trim().length >= 2 && latElegida != null && lonElegida != null,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colores.primarioHero,
                            contentColor = colores.sobrePrimarioHero
                        ),
                        border = BorderStroke(1.dp, colores.acentoOro)
                    ) {
                        Text(loreTexto("Guardar Sede", "Save HQ"), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun DialogoRaidTerritorio(
    santuario: SantuarioMapaPin,
    raidsAbiertas: List<RaidCooperativaGremio>,
    onAtacarRaid: (RaidCooperativaGremio) -> Unit,
    onCrearRaid: (titulo: String, asignatura: String) -> Unit,
    onCerrar: () -> Unit
) {
    val colores = LocalLoreColors.current
    var tituloNueva by remember { mutableStateOf("Asedio desde ${santuario.nombre}".take(65)) }
    var asignaturaNueva by remember { mutableStateOf(santuario.asignaturas.firstOrNull().orEmpty()) }

    Dialog(onDismissRequest = onCerrar) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = colores.superficieElevada),
            border = BorderStroke(colores.bordeDestacadoDp.dp, colores.acentoOro)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(LoreIcons.EspadaRaid, null, tint = colores.error)
                    Column {
                        Text(
                            text = if (santuario.usuarioEnTerritorio) {
                                loreTexto("Golpe de Territorio (+25% daño)", "Territory Strike (+25% dmg)")
                            } else {
                                loreTexto("Raids del Santuario", "Sanctuary Raids")
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = colores.textoPrincipal
                        )
                        Text(
                            text = santuario.nombre,
                            style = MaterialTheme.typography.labelSmall,
                            color = colores.textoSecundario
                        )
                    }
                }

                if (raidsAbiertas.isNotEmpty()) {
                    Text(
                        text = loreTexto("Raids activas de tu Gremio:", "Active Guild Raids:"),
                        style = MaterialTheme.typography.labelMedium,
                        color = colores.textoPrincipal
                    )
                    raidsAbiertas.take(4).forEach { raid ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = colores.superficieSutil,
                            border = BorderStroke(1.dp, colores.error.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(raid.titulo, style = MaterialTheme.typography.labelLarge, color = colores.textoPrincipal, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${raid.vidaActual}/${raid.vidaMaxima} HP", style = MaterialTheme.typography.labelSmall.conNumerosTabulares(), color = colores.error)
                                }
                                Button(
                                    onClick = { onAtacarRaid(raid) },
                                    shape = RoundedCornerShape(9.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = colores.error, contentColor = Color.White),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = if (santuario.usuarioEnTerritorio) loreTexto("Atacar +25%", "Strike +25%") else loreTexto("Atacar", "Strike"),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = colores.borde)
                }

                Text(
                    text = loreTexto("O inicia una nueva Raid cooperativa:", "Or launch a new Co-op Raid:"),
                    style = MaterialTheme.typography.labelMedium,
                    color = colores.textoPrincipal
                )

                OutlinedTextField(
                    value = tituloNueva,
                    onValueChange = { if (it.length <= 70) tituloNueva = it },
                    label = { Text(loreTexto("Nombre de la Raid", "Raid title")) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = loreTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = asignaturaNueva,
                    onValueChange = { if (it.length <= 50) asignaturaNueva = it },
                    label = { Text(loreTexto("Asignatura", "Subject")) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = loreTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onCerrar) {
                        Text(loreTexto("Cerrar", "Close"), color = colores.textoSecundario)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onCrearRaid(tituloNueva, asignaturaNueva) },
                        enabled = tituloNueva.trim().length >= 3,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colores.primarioHero,
                            contentColor = colores.sobrePrimarioHero
                        ),
                        border = BorderStroke(1.dp, colores.acentoOro)
                    ) {
                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(loreTexto("Crear Raid", "Create Raid"), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

private fun tienePermisoUbicacionLocal(context: Context): Boolean {
    val fino = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    val aproximado = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_COARSE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    return fino || aproximado
}
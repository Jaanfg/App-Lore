package com.jaanfg.lore.screens

import android.Manifest
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.google.firebase.firestore.FirebaseFirestore
import com.jaanfg.lore.audio.EfectoSonidoLore
import com.jaanfg.lore.audio.LocalLoreFeedback
import com.jaanfg.lore.audio.PatronHapticoLore
import com.jaanfg.lore.components.CompaneroBodyDoublingUi
import com.jaanfg.lore.components.DialogoPreviaMarcoPro
import com.jaanfg.lore.components.MarcoAvatarPro
import com.jaanfg.lore.components.SeccionCooperativoGremio
import com.jaanfg.lore.model.ContextoPaywallPro
import com.jaanfg.lore.model.HazanaGremio
import com.jaanfg.lore.model.IdiomaLore
import com.jaanfg.lore.model.MarcoAvatarLore
import com.jaanfg.lore.model.MensajeChatGremio
import com.jaanfg.lore.model.MisionGrupalIaGremio
import com.jaanfg.lore.model.PerfilPublicoUsuario
import com.jaanfg.lore.model.RaidCooperativaGremio
import com.jaanfg.lore.model.ResumenChatGremio
import com.jaanfg.lore.model.SolicitudAmistad
import com.jaanfg.lore.model.TipoHazana
import com.jaanfg.lore.ui.theme.*
import com.jaanfg.lore.util.ProximidadGpsHelper
import com.jaanfg.lore.viewmodel.AuthUiState
import com.jaanfg.lore.viewmodel.GremioUiState
import kotlinx.coroutines.tasks.await
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class PestanaGremio {
    TABLON,
    COOPERATIVO,
    CHATS,
    AMIGOS
}

private val RojoNotificacionLore = Color(0xFFE53935)
private val ZonaChileGremio: ZoneId = ZoneId.of("America/Santiago")
private val FormatoHoraGremio: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
private val FormatoFechaHoraEs: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd MMM · HH:mm", Locale.forLanguageTag("es-CL"))
private val FormatoFechaHoraEn: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMM dd · HH:mm", Locale.US)

private fun formatearMarcaTiempo(ms: Long, esIngles: Boolean): String {
    if (ms <= 0L) return ""
    val fechaZona = Instant.ofEpochMilli(ms).atZone(ZonaChileGremio)
    val hoy = LocalDate.now(ZonaChileGremio)
    return if (fechaZona.toLocalDate() == hoy) {
        fechaZona.format(FormatoHoraGremio)
    } else {
        fechaZona.format(if (esIngles) FormatoFechaHoraEn else FormatoFechaHoraEs)
    }
}

@Composable
private fun CirculoContadorRojo(
    cantidad: Int,
    modifier: Modifier = Modifier
) {
    if (cantidad <= 0) return
    val texto = if (cantidad > 99) "99+" else cantidad.toString()
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 20.dp, minHeight = 20.dp)
            .clip(CircleShape)
            .background(RojoNotificacionLore)
            .padding(horizontal = 5.dp, vertical = 1.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = texto,
            style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GremioScreen(
    gremioState: GremioUiState,
    authState: AuthUiState,
    onPublicarHazana: (titulo: String, detalle: String) -> Unit,
    onAlternarAplauso: (HazanaGremio) -> Unit,
    onEliminarHazana: (String) -> Unit,
    onBuscarAmigos: (String) -> Unit,
    onLimpiarBusquedaAmigos: () -> Unit,
    onEnviarSolicitudAmistad: (PerfilPublicoUsuario) -> Unit,
    onAceptarSolicitudAmistad: (SolicitudAmistad) -> Unit,
    onRechazarSolicitudAmistad: (String) -> Unit,
    onCancelarSolicitudAmistad: (String) -> Unit,
    onEliminarAmigo: (String) -> Unit,
    onCambiarCompartirProximidad: (Boolean) -> Unit,
    onEscanearCercanos: (Boolean) -> Unit,
    onPermisoUbicacionRadarDenegado: () -> Unit,
    onLimpiarErrorRadar: () -> Unit,
    onAbrirPerfilAmigo: (String) -> Unit,
    onCerrarPerfilAmigo: () -> Unit,
    onAbrirChat: (String) -> Unit,
    onLimpiarMensajes: () -> Unit,
    onVolver: () -> Unit,
    marcoPropio: MarcoAvatarLore = MarcoAvatarLore.CLASICO,
    onEquiparMarcoAvatar: (MarcoAvatarLore) -> Unit = {},
    onAbrirPaywall: (ContextoPaywallPro) -> Unit = {},
    companerosEnVivo: List<CompaneroBodyDoublingUi> = emptyList(),
    raidsCooperativas: List<RaidCooperativaGremio> = emptyList(),
    misionesGrupales: List<MisionGrupalIaGremio> = emptyList(),
    asignaturasSugeridas: List<String> = emptyList(),
    mensajeCooperativoFeedback: String? = null,
    mensajeCooperativoError: String? = null,
    onUnirmeAlBloque: (CompaneroBodyDoublingUi) -> Unit = {},
    onCrearRaid: (titulo: String, asignatura: String) -> Unit = { _, _ -> },
    onAtacarRaid: (RaidCooperativaGremio) -> Unit = {},
    onReclamarBotinRaid: (RaidCooperativaGremio) -> Unit = {},
    onCrearMisionGrupal: (titulo: String, descripcion: String, asignatura: String) -> Unit = { _, _, _ -> },
    onCompletarMisionGrupal: (MisionGrupalIaGremio) -> Unit = {},
    onAbrirMapaRadar: () -> Unit = {}

) {
    val colores = LocalLoreColors.current
    val esPro = LocalLorePlan.current.esPro
    val marcoEfectivoPropio = if (esPro) marcoPropio else MarcoAvatarLore.CLASICO
    val bordeSutil = colores.bordeSutilDp.dp
    val bordeDestacado = colores.bordeDestacadoDp.dp
    val esIngles = LocalLoreIdioma.current == IdiomaLore.INGLES
    val feedback = LocalLoreFeedback.current

    var pestanaActiva by remember { mutableStateOf(PestanaGremio.TABLON) }
    var mostrarDialogoPublicar by remember { mutableStateOf(false) }
    var consultaAmigo by remember { mutableStateOf("") }
    var hazanaAEliminar by remember { mutableStateOf<HazanaGremio?>(null) }
    var amigoAEliminar by remember { mutableStateOf<Pair<String, String>?>(null) }
    var previaMarcoAmigo by remember { mutableStateOf<Pair<MarcoAvatarLore, String>?>(null) }

    val marcosPorUid = remember { mutableStateMapOf<String, MarcoAvatarLore>() }
    val uidsParaConsultar = remember(
        authState.amigos,
        gremioState.hazanasVisibles,
        authState.resultadosBusquedaAmigos,
        gremioState.usuariosCercanos,
        authState.perfilAmigoSeleccionado
    ) {
        buildSet {
            authState.amigos.forEach { add(it.uid) }
            gremioState.hazanasVisibles.forEach { add(it.autorUid) }
            authState.resultadosBusquedaAmigos.forEach { add(it.uid) }
            gremioState.usuariosCercanos.forEach { add(it.perfil.uid) }
            authState.perfilAmigoSeleccionado?.let { add(it.uid) }
        }.filter { it.isNotBlank() && it != authState.uid }
    }

    LaunchedEffect(uidsParaConsultar) {
        val db = FirebaseFirestore.getInstance()
        val faltantes = uidsParaConsultar.filter { !marcosPorUid.containsKey(it) }
        faltantes.forEach { uid ->
            val clave = runCatching {
                db.collection("usuarios_publicos")
                    .document(uid)
                    .get()
                    .await()
                    .getString("marcoAvatarClave")
            }.getOrNull()
            marcosPorUid[uid] = MarcoAvatarLore.desdeClave(clave)
        }
    }

    fun resolverMarcoUsuario(uid: String, marcoModelo: MarcoAvatarLore = MarcoAvatarLore.CLASICO): MarcoAvatarLore {
        if (uid == authState.uid) return marcoEfectivoPropio
        if (marcoModelo != MarcoAvatarLore.CLASICO) return marcoModelo
        return marcosPorUid[uid] ?: MarcoAvatarLore.CLASICO
    }

    val mensajeInfo = mensajeCooperativoFeedback ?: gremioState.mensajeFeedback ?: authState.mensajePerfil
    val mensajeError = mensajeCooperativoError ?: gremioState.mensajeError ?: authState.mensajeError

    previaMarcoAmigo?.let { (marcoAmigo, nombreAmigo) ->
        DialogoPreviaMarcoPro(
            marco = marcoAmigo,
            miAvatarModel = authState.avatarParaMostrar,
            misIniciales = authState.datosPrivados.iniciales,
            esPro = esPro,
            nombreAmigoPropietario = nombreAmigo,
            onEquiparMarco = onEquiparMarcoAvatar,
            onAbrirPaywall = onAbrirPaywall,
            onCerrar = { previaMarcoAmigo = null }
        )
    }

    if (mostrarDialogoPublicar) {
        DialogoPublicarHazana(
            publicando = gremioState.publicandoHazana,
            onPublicar = { titulo, detalle ->
                onPublicarHazana(titulo, detalle)
                mostrarDialogoPublicar = false
            },
            onCerrar = { mostrarDialogoPublicar = false }
        )
    }

    authState.perfilAmigoSeleccionado?.let { amigo ->
        val yaEsAmigo = authState.perfilPublico.amigosUids.contains(amigo.uid)
        val solicitudRecibida = gremioState.obtenerSolicitudRecibidaDe(amigo.uid)
        val solicitudEnviada = gremioState.obtenerSolicitudEnviadaA(amigo.uid)
        val marcoAmigo = resolverMarcoUsuario(amigo.uid, amigo.marcoAvatar)

        DialogoPerfilAmigoGremio(
            amigo = amigo,
            marcoAmigo = marcoAmigo,
            esAmigo = yaEsAmigo,
            solicitudRecibida = solicitudRecibida,
            solicitudEnviada = solicitudEnviada,
            onProbarMarcoAmigo = {
                if (marcoAmigo.soloPro) {
                    onCerrarPerfilAmigo()
                    previaMarcoAmigo = marcoAmigo to amigo.etiquetaPrincipal
                }
            },
            onChatear = {
                onCerrarPerfilAmigo()
                onAbrirChat(amigo.uid)
            },
            onEnviarSolicitud = { onEnviarSolicitudAmistad(amigo) },
            onAceptarSolicitud = {
                solicitudRecibida?.let { onAceptarSolicitudAmistad(it) }
            },
            onRechazarSolicitud = {
                solicitudRecibida?.let { onRechazarSolicitudAmistad(it.id) }
            },
            onCancelarSolicitud = {
                solicitudEnviada?.let { onCancelarSolicitudAmistad(it.id) }
            },
            onSolicitarEliminar = {
                amigoAEliminar = amigo.uid to amigo.etiquetaPrincipal
            },
            onCerrar = onCerrarPerfilAmigo
        )
    }

    hazanaAEliminar?.let { seleccionada ->
        AlertDialog(
            onDismissRequest = { hazanaAEliminar = null },
            containerColor = colores.superficieElevada,
            icon = { Icon(LoreIcons.Eliminar, null, tint = colores.error) },
            title = {
                Text(
                    text = loreTexto("Eliminar publicación", "Delete post"),
                    style = MaterialTheme.typography.titleLarge,
                    color = colores.textoPrincipal
                )
            },
            text = {
                Text(
                    text = textoConNegrita(
                        texto = loreTexto(
                            "¿Seguro que deseas eliminar **\"${seleccionada.titulo}\"** del Tablón del Gremio?",
                            "Are you sure you want to delete **\"${seleccionada.titulo}\"** from the Guild Board?"
                        ),
                        colorDestacado = colores.textoPrincipal
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colores.textoSecundario
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onEliminarHazana(seleccionada.id)
                        hazanaAEliminar = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colores.error,
                        contentColor = Color.White
                    )
                ) {
                    Text(loreTexto("Eliminar", "Delete"), style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { hazanaAEliminar = null },
                    border = BorderStroke(bordeSutil, colores.borde)
                ) {
                    Text(loreTexto("Cancelar", "Cancel"), style = MaterialTheme.typography.labelLarge, color = colores.textoPrincipal)
                }
            }
        )
    }

    amigoAEliminar?.let { (uidAmigo, nombreAmigo) ->
        AlertDialog(
            onDismissRequest = { amigoAEliminar = null },
            containerColor = colores.superficieElevada,
            icon = { Icon(LoreIcons.QuitarAmigo, null, tint = colores.error) },
            title = {
                Text(
                    text = loreTexto("Quitar amigo", "Remove friend"),
                    style = MaterialTheme.typography.titleLarge,
                    color = colores.textoPrincipal
                )
            },
            text = {
                Text(
                    text = textoConNegrita(
                        texto = loreTexto(
                            "¿Deseas quitar a **$nombreAmigo** de tu lista de amigos? Dejarán de ver sus hazañas en el Tablón.",
                            "Remove **$nombreAmigo** from your friends list? You will no longer see each other's Guild Board updates."
                        ),
                        colorDestacado = colores.textoPrincipal
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colores.textoSecundario
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onEliminarAmigo(uidAmigo)
                        if (authState.perfilAmigoSeleccionado?.uid == uidAmigo) {
                            onCerrarPerfilAmigo()
                        }
                        amigoAEliminar = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colores.error,
                        contentColor = Color.White
                    )
                ) {
                    Text(loreTexto("Quitar", "Remove"), style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { amigoAEliminar = null },
                    border = BorderStroke(bordeSutil, colores.borde)
                ) {
                    Text(loreTexto("Cancelar", "Cancel"), style = MaterialTheme.typography.labelLarge, color = colores.textoPrincipal)
                }
            }
        )
    }

    FondoPergaminoLore {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                Column {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = colores.superficie,
                            titleContentColor = colores.textoPrincipal
                        ),
                        navigationIcon = {
                            IconButton(onClick = {
                                onLimpiarMensajes()
                                onVolver()
                            }) {
                                Icon(LoreIcons.Volver, loreTexto("Volver", "Back"), tint = colores.primario)
                            }
                        },
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(LoreIcons.Social, null, tint = colores.primario, modifier = Modifier.size(22.dp))
                                Text(
                                    text = loreTexto("El Gremio", "The Guild"),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = colores.textoPrincipal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    )
                    HorizontalDivider(thickness = bordeSutil, color = colores.borde)
                }
            }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SelectorPestanasGremio(
                    pestanaActiva = pestanaActiva,
                    mensajesNoLeidos = gremioState.totalMensajesNoLeidos,
                    solicitudesPendientes = gremioState.totalSolicitudesPendientes,
                    onSeleccionar = {
                        feedback.vibrar(PatronHapticoLore.LIGERO)
                        pestanaActiva = it
                    }
                )

                if (mensajeInfo != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = colores.exitoSuave,
                        border = BorderStroke(bordeDestacado, colores.exito)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = mensajeInfo,
                                style = MaterialTheme.typography.labelMedium,
                                color = colores.exito,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = onLimpiarMensajes, modifier = Modifier.size(24.dp)) {
                                Icon(LoreIcons.Cerrar, loreTexto("Cerrar aviso", "Close notice"), tint = colores.exito, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                if (mensajeError != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = colores.errorSuave,
                        border = BorderStroke(bordeDestacado, colores.error)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = mensajeError,
                                style = MaterialTheme.typography.labelMedium,
                                color = colores.error,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = onLimpiarMensajes, modifier = Modifier.size(24.dp)) {
                                Icon(LoreIcons.Cerrar, loreTexto("Cerrar error", "Close error"), tint = colores.error, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                when (pestanaActiva) {
                    PestanaGremio.TABLON -> {
                        ContenidoTablonGremio(
                            hazanas = gremioState.hazanasVisibles,
                            uidActual = gremioState.uidActual,
                            cargando = gremioState.cargandoTablon,
                            esIngles = esIngles,
                            resolverMarco = { uid -> resolverMarcoUsuario(uid) },
                            onPublicarClick = { mostrarDialogoPublicar = true },
                            onAlternarAplauso = { hazana ->
                                feedback.feedbackEvento(EfectoSonidoLore.CLIC_BOTON, PatronHapticoLore.LIGERO, 0.7f)
                                onAlternarAplauso(hazana)
                            },
                            onSolicitarEliminarHazana = { hazanaAEliminar = it },
                            onVerPerfilAutor = { autorUid ->
                                if (autorUid != gremioState.uidActual) onAbrirPerfilAmigo(autorUid)
                            },
                            onProbarMarcoAutor = { marco, nombreAutor ->
                                if (marco.soloPro) {
                                    previaMarcoAmigo = marco to nombreAutor
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    PestanaGremio.COOPERATIVO -> {
                        SeccionCooperativoGremio(
                            uidPropio = authState.uid,
                            companerosEnVivo = companerosEnVivo,
                            raids = raidsCooperativas,
                            misionesGrupales = misionesGrupales,
                            asignaturasSugeridas = asignaturasSugeridas,
                            onUnirmeAlBloque = onUnirmeAlBloque,
                            onCrearRaid = onCrearRaid,
                            onAtacarRaid = onAtacarRaid,
                            onReclamarBotinRaid = onReclamarBotinRaid,
                            onCrearMisionGrupal = onCrearMisionGrupal,
                            onCompletarMisionGrupal = onCompletarMisionGrupal,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    PestanaGremio.CHATS -> {
                        ContenidoChatsGremio(
                            uidPropio = authState.uid,
                            chats = gremioState.chats,
                            amigos = authState.amigos,
                            cargando = gremioState.cargandoChats,
                            esIngles = esIngles,
                            resolverMarco = { amigo -> resolverMarcoUsuario(amigo.uid, amigo.marcoAvatar) },
                            onAbrirChat = onAbrirChat,
                            onIrAAmigos = { pestanaActiva = PestanaGremio.AMIGOS },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    PestanaGremio.AMIGOS -> {
                        ContenidoAmigosGremio(
                            authState = authState,
                            gremioState = gremioState,
                            consultaAmigo = consultaAmigo,
                            esIngles = esIngles,
                            resolverMarco = { perfil -> resolverMarcoUsuario(perfil.uid, perfil.marcoAvatar) },
                            onConsultaCambio = {
                                consultaAmigo = it
                                if (it.isBlank()) onLimpiarBusquedaAmigos()
                            },
                            onBuscarAmigos = { onBuscarAmigos(consultaAmigo) },
                            onLimpiarBusqueda = {
                                consultaAmigo = ""
                                onLimpiarBusquedaAmigos()
                            },
                            onVerPerfil = onAbrirPerfilAmigo,
                            onProbarMarcoAmigo = { marco, nombre ->
                                if (marco.soloPro) {
                                    previaMarcoAmigo = marco to nombre
                                }
                            },
                            onChatear = onAbrirChat,
                            onEnviarSolicitud = onEnviarSolicitudAmistad,
                            onAceptarSolicitud = onAceptarSolicitudAmistad,
                            onRechazarSolicitud = onRechazarSolicitudAmistad,
                            onCancelarSolicitud = onCancelarSolicitudAmistad,
                            onSolicitarEliminarAmigo = { uid, nombre ->
                                amigoAEliminar = uid to nombre
                            },
                            onCambiarCompartirProximidad = onCambiarCompartirProximidad,
                            onEscanearCercanos = onEscanearCercanos,
                            onPermisoUbicacionRadarDenegado = onPermisoUbicacionRadarDenegado,
                            onLimpiarErrorRadar = onLimpiarErrorRadar,
                            onAbrirMapaRadar = onAbrirMapaRadar,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectorPestanasGremio(
    pestanaActiva: PestanaGremio,
    mensajesNoLeidos: Int,
    solicitudesPendientes: Int,
    onSeleccionar: (PestanaGremio) -> Unit
) {
    val colores = LocalLoreColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = colores.superficie,
        border = BorderStroke(colores.bordeSutilDp.dp, colores.borde)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            BotonPestanaGremio(
                titulo = loreTexto("Tablón", "Board"),
                icono = LoreIcons.Tablon,
                contadorBadge = 0,
                activa = pestanaActiva == PestanaGremio.TABLON,
                onClick = { onSeleccionar(PestanaGremio.TABLON) },
                modifier = Modifier.weight(1f)
            )
            BotonPestanaGremio(
                titulo = loreTexto("Equipo", "Co-op"),
                icono = Icons.Rounded.Groups,
                contadorBadge = 0,
                activa = pestanaActiva == PestanaGremio.COOPERATIVO,
                onClick = { onSeleccionar(PestanaGremio.COOPERATIVO) },
                modifier = Modifier.weight(1f)
            )
            BotonPestanaGremio(
                titulo = loreTexto("Chats", "Chats"),
                icono = LoreIcons.Chat,
                contadorBadge = mensajesNoLeidos,
                activa = pestanaActiva == PestanaGremio.CHATS,
                onClick = { onSeleccionar(PestanaGremio.CHATS) },
                modifier = Modifier.weight(1f)
            )
            BotonPestanaGremio(
                titulo = loreTexto("Amigos", "Friends"),
                icono = LoreIcons.Social,
                contadorBadge = solicitudesPendientes,
                activa = pestanaActiva == PestanaGremio.AMIGOS,
                onClick = { onSeleccionar(PestanaGremio.AMIGOS) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun BotonPestanaGremio(
    titulo: String,
    icono: ImageVector,
    contadorBadge: Int,
    activa: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colores = LocalLoreColors.current
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (activa) colores.primarioHero else Color.Transparent,
        border = if (activa) BorderStroke(colores.bordeDestacadoDp.dp, colores.acentoOro) else null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icono,
                contentDescription = null,
                tint = if (activa) colores.acentoOro else colores.textoSecundario,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = titulo,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (activa) FontWeight.Bold else FontWeight.Medium,
                color = if (activa) colores.sobrePrimarioHero else colores.textoPrincipal,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            if (contadorBadge > 0) {
                Spacer(modifier = Modifier.width(3.dp))
                CirculoContadorRojo(cantidad = contadorBadge)
            }
        }
    }
}

@Composable
private fun ContenidoTablonGremio(
    hazanas: List<HazanaGremio>,
    uidActual: String,
    cargando: Boolean,
    esIngles: Boolean,
    resolverMarco: (String) -> MarcoAvatarLore,
    onPublicarClick: () -> Unit,
    onAlternarAplauso: (HazanaGremio) -> Unit,
    onSolicitarEliminarHazana: (HazanaGremio) -> Unit,
    onVerPerfilAutor: (String) -> Unit,
    onProbarMarcoAutor: (MarcoAvatarLore, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colores = LocalLoreColors.current
    val bordeSutil = colores.bordeSutilDp.dp
    val bordeDestacado = colores.bordeDestacadoDp.dp

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onPublicarClick),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = colores.superficie),
            border = BorderStroke(bordeDestacado, colores.acentoOro)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(shape = RoundedCornerShape(10.dp), color = colores.primarioSuave) {
                    Icon(LoreIcons.Notas, null, tint = colores.primario, modifier = Modifier.padding(8.dp).size(18.dp))
                }
                Text(
                    text = loreTexto("Compartir un avance...", "Share an update..."),
                    style = MaterialTheme.typography.bodySmall,
                    color = colores.textoSecundario,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colores.primarioHero,
                    border = BorderStroke(1.dp, colores.acentoOro)
                ) {
                    Text(
                        text = loreTexto("Publicar", "Post"),
                        style = MaterialTheme.typography.labelMedium,
                        color = colores.sobrePrimarioHero,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        if (cargando) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = colores.primario)
            }
        } else if (hazanas.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = colores.superficie),
                border = BorderStroke(bordeSutil, colores.borde)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(LoreIcons.Tablon, null, tint = colores.acentoOro, modifier = Modifier.size(40.dp))
                    Text(
                        text = loreTexto("El Tablón de Hazañas está tranquilo", "The Quest Board is quiet"),
                        style = MaterialTheme.typography.titleMedium,
                        color = colores.textoPrincipal,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(hazanas, key = { it.id }) { hazana ->
                    val marcoAutor = resolverMarco(hazana.autorUid)
                    TarjetaHazanaGremio(
                        hazana = hazana,
                        marcoAutor = marcoAutor,
                        esPropia = hazana.autorUid == uidActual,
                        yaAplaudio = hazana.aplausosUids.contains(uidActual),
                        esIngles = esIngles,
                        onAplaudir = { onAlternarAplauso(hazana) },
                        onSolicitarEliminar = { onSolicitarEliminarHazana(hazana) },
                        onVerAutor = { onVerPerfilAutor(hazana.autorUid) },
                        onProbarMarco = { onProbarMarcoAutor(marcoAutor, hazana.autorNombre) }
                    )
                }
            }
        }
    }
}

@Composable
private fun TarjetaHazanaGremio(
    hazana: HazanaGremio,
    marcoAutor: MarcoAvatarLore,
    esPropia: Boolean,
    yaAplaudio: Boolean,
    esIngles: Boolean,
    onAplaudir: () -> Unit,
    onSolicitarEliminar: () -> Unit,
    onVerAutor: () -> Unit,
    onProbarMarco: () -> Unit
) {
    val colores = LocalLoreColors.current
    val bordeSutil = colores.bordeSutilDp.dp

    val (iconoTipo, colorTipo) = when (hazana.tipo) {
        TipoHazana.JEFE_MISION -> LoreIcons.Racha to colores.error
        TipoHazana.SUBIDA_NIVEL -> LoreIcons.Estrellas to colores.primario
        TipoHazana.TROFEO -> LoreIcons.Trofeo to colores.acentoOro
        TipoHazana.NOTA -> LoreIcons.Notas to colores.exito
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colores.superficie),
        border = BorderStroke(bordeSutil, if (hazana.tipo == TipoHazana.NOTA) colores.borde else colorTipo.copy(alpha = 0.55f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(enabled = !esPropia) {
                            if (marcoAutor.soloPro) onProbarMarco() else onVerAutor()
                        }
                ) {
                    MarcoAvatarPro(
                        avatarModel = hazana.autorFotoUrl.takeIf { it.isNotBlank() },
                        iniciales = hazana.inicialesAutor,
                        tamano = 40.dp,
                        marco = marcoAutor,
                        colorBordeClasico = colores.acentoOro,
                        fondoIniciales = colores.primarioSuave,
                        colorIniciales = colores.primario
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(enabled = !esPropia, onClick = onVerAutor)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = if (esPropia) {
                                loreTexto("${hazana.autorNombre} (Tú)", "${hazana.autorNombre} (You)")
                            } else {
                                hazana.autorNombre
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = colores.textoPrincipal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (marcoAutor.soloPro) {
                            Icon(
                                imageVector = Icons.Rounded.WorkspacePremium,
                                contentDescription = "Lore Pro",
                                tint = Color(marcoAutor.colorPrimarioHex),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    Text(
                        text = formatearMarcaTiempo(hazana.creadoEn, esIngles),
                        style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                        color = colores.textoSecundario
                    )
                }
                Surface(shape = RoundedCornerShape(8.dp), color = colorTipo.copy(alpha = 0.14f)) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(iconoTipo, null, tint = colorTipo, modifier = Modifier.size(14.dp))
                        Text(
                            text = loreTexto(hazana.tipo.etiquetaEs, hazana.tipo.etiquetaEn),
                            style = MaterialTheme.typography.labelSmall,
                            color = colorTipo
                        )
                    }
                }
            }

            Text(
                text = hazana.titulo,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = colores.textoPrincipal
            )

            if (hazana.detalle.isNotBlank()) {
                Text(
                    text = hazana.detalle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colores.textoSecundario
                )
            }

            HorizontalDivider(color = colores.borde.copy(alpha = 0.6f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onAplaudir),
                    shape = RoundedCornerShape(10.dp),
                    color = if (yaAplaudio) colores.acentoOroSuave else colores.superficieSutil,
                    border = BorderStroke(1.dp, if (yaAplaudio) colores.acentoOro else colores.borde)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = LoreIcons.Aplauso,
                            contentDescription = null,
                            tint = if (yaAplaudio) colores.acentoOro else colores.textoSecundario,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (hazana.aplausosUids.isEmpty()) {
                                loreTexto("¡Bien hecho!", "Well done!")
                            } else {
                                loreTexto(
                                    "¡Bien hecho! (${hazana.aplausosUids.size})",
                                    "Well done! (${hazana.aplausosUids.size})"
                                )
                            },
                            style = MaterialTheme.typography.labelMedium.conNumerosTabulares(),
                            color = if (yaAplaudio) colores.textoPrincipal else colores.textoSecundario
                        )
                    }
                }

                if (esPropia) {
                    IconButton(onClick = onSolicitarEliminar, modifier = Modifier.size(32.dp)) {
                        Icon(LoreIcons.Eliminar, loreTexto("Eliminar", "Delete"), tint = colores.error, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ContenidoChatsGremio(
    uidPropio: String,
    chats: List<ResumenChatGremio>,
    amigos: List<PerfilPublicoUsuario>,
    cargando: Boolean,
    esIngles: Boolean,
    resolverMarco: (PerfilPublicoUsuario) -> MarcoAvatarLore,
    onAbrirChat: (String) -> Unit,
    onIrAAmigos: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colores = LocalLoreColors.current
    val bordeSutil = colores.bordeSutilDp.dp
    val bordeDestacado = colores.bordeDestacadoDp.dp

    if (cargando) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = colores.primario)
        }
        return
    }

    if (amigos.isEmpty() && chats.isEmpty()) {
        Card(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = colores.superficie),
            border = BorderStroke(bordeSutil, colores.borde)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(LoreIcons.Chat, null, tint = colores.primario, modifier = Modifier.size(40.dp))
                Text(
                    loreTexto("Aún no tienes conversaciones", "No conversations yet"),
                    style = MaterialTheme.typography.titleMedium,
                    color = colores.textoPrincipal,
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = onIrAAmigos,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colores.primarioHero,
                        contentColor = colores.sobrePrimarioHero
                    ),
                    border = BorderStroke(bordeDestacado, colores.acentoOro)
                ) {
                    Icon(LoreIcons.AgregarAmigo, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(loreTexto("Ir a Amigos", "Go to Friends"), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        return
    }

    val chatsPorAmigo = remember(chats, uidPropio) {
        chats.associateBy { it.obtenerUidContraparte(uidPropio) }
    }

    val listaOrdenada = remember(amigos, chatsPorAmigo) {
        amigos.sortedByDescending { chatsPorAmigo[it.uid]?.ultimaActualizacion ?: 0L }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        items(listaOrdenada, key = { it.uid }) { amigo ->
            val resumen = chatsPorAmigo[amigo.uid]
            val noLeidos = resumen?.obtenerNoLeidos(uidPropio) ?: 0
            val marcoAmigo = resolverMarco(amigo)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onAbrirChat(amigo.uid) },
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = colores.superficie),
                border = BorderStroke(
                    width = if (noLeidos > 0) bordeDestacado else bordeSutil,
                    color = when {
                        noLeidos > 0 -> RojoNotificacionLore.copy(alpha = 0.75f)
                        resumen != null -> colores.primario.copy(alpha = 0.45f)
                        else -> colores.borde
                    }
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MarcoAvatarPro(
                        avatarModel = amigo.fotoUrl.takeIf { it.isNotBlank() },
                        iniciales = amigo.iniciales,
                        tamano = 48.dp,
                        marco = marcoAmigo,
                        colorBordeClasico = colores.acentoOro,
                        fondoIniciales = colores.primarioSuave,
                        colorIniciales = colores.primario
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = amigo.etiquetaPrincipal,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (noLeidos > 0) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = colores.textoPrincipal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (resumen != null && resumen.ultimaActualizacion > 0L) {
                                Text(
                                    text = formatearMarcaTiempo(resumen.ultimaActualizacion, esIngles),
                                    style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                                    color = if (noLeidos > 0) RojoNotificacionLore else colores.textoSecundario
                                )
                            }
                        }
                        val vistaPrevia = when {
                            resumen == null -> amigo.nombreUsuario.takeIf { it.isNotBlank() }?.let { "@$it" }.orEmpty()
                            resumen.ultimoAutorUid == uidPropio -> loreTexto("Tú: ${resumen.ultimoMensaje}", "You: ${resumen.ultimoMensaje}")
                            else -> resumen.ultimoMensaje
                        }
                        if (vistaPrevia.isNotBlank()) {
                            Text(
                                text = vistaPrevia,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = if (noLeidos > 0) FontWeight.Bold else FontWeight.Normal,
                                color = if (noLeidos > 0) colores.textoPrincipal else colores.textoSecundario,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (noLeidos > 0) {
                        CirculoContadorRojo(cantidad = noLeidos)
                    } else {
                        Icon(LoreIcons.FlechaDerecha, null, tint = colores.textoSecundario, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ContenidoAmigosGremio(
    authState: AuthUiState,
    gremioState: GremioUiState,
    consultaAmigo: String,
    esIngles: Boolean,
    resolverMarco: (PerfilPublicoUsuario) -> MarcoAvatarLore,
    onConsultaCambio: (String) -> Unit,
    onBuscarAmigos: () -> Unit,
    onLimpiarBusqueda: () -> Unit,
    onVerPerfil: (String) -> Unit,
    onProbarMarcoAmigo: (MarcoAvatarLore, String) -> Unit,
    onChatear: (String) -> Unit,
    onEnviarSolicitud: (PerfilPublicoUsuario) -> Unit,
    onAceptarSolicitud: (SolicitudAmistad) -> Unit,
    onRechazarSolicitud: (String) -> Unit,
    onCancelarSolicitud: (String) -> Unit,
    onSolicitarEliminarAmigo: (String, String) -> Unit,
    onCambiarCompartirProximidad: (Boolean) -> Unit,
    onEscanearCercanos: (Boolean) -> Unit,
    onPermisoUbicacionRadarDenegado: () -> Unit,
    onLimpiarErrorRadar: () -> Unit,
    onAbrirMapaRadar: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colores = LocalLoreColors.current
    val bordeSutil = colores.bordeSutilDp.dp
    val bordeDestacado = colores.bordeDestacadoDp.dp
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current

    val compartirProximidad = authState.datosPrivados.privacidad.compartirProximidadCampus
    var activarVisibilidadAlConceder by remember { mutableStateOf(false) }
    var busquedaEjecutada by remember { mutableStateOf(false) }
    var ultimoTerminoBuscado by remember { mutableStateOf("") }

    val ejecutarBusqueda: () -> Unit = {
        val termino = consultaAmigo.trim()
        if (termino.length >= 2 && !authState.buscandoAmigos) {
            focusManager.clearFocus()
            ultimoTerminoBuscado = termino
            busquedaEjecutada = true
            onBuscarAmigos()
        }
    }

    val lanzadorPermisoUbicacion = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permisos ->
        val concedido = permisos[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permisos[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (concedido) {
            val compartirAhora = activarVisibilidadAlConceder || compartirProximidad
            if (activarVisibilidadAlConceder) {
                onCambiarCompartirProximidad(true)
            }
            activarVisibilidadAlConceder = false
            onEscanearCercanos(compartirAhora)
        } else {
            activarVisibilidadAlConceder = false
            onPermisoUbicacionRadarDenegado()
        }
    }

    val dispararEscaneoRadar: (Boolean) -> Unit = { activarVisibilidad ->
        onLimpiarErrorRadar()
        if (ProximidadGpsHelper.tienePermisoUbicacion(context)) {
            val compartirAhora = activarVisibilidad || compartirProximidad
            if (activarVisibilidad) {
                onCambiarCompartirProximidad(true)
            }
            onEscanearCercanos(compartirAhora)
        } else {
            activarVisibilidadAlConceder = activarVisibilidad
            lanzadorPermisoUbicacion.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Buscador de usuarios
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = colores.superficie),
            border = BorderStroke(bordeSutil, colores.borde)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = consultaAmigo,
                        onValueChange = {
                            busquedaEjecutada = false
                            onConsultaCambio(it)
                        },
                        placeholder = { Text(loreTexto("@usuario, nombre o institución", "@username, name, or institution")) },
                        trailingIcon = if (consultaAmigo.isNotBlank()) {
                            {
                                IconButton(
                                    onClick = {
                                        busquedaEjecutada = false
                                        ultimoTerminoBuscado = ""
                                        onLimpiarBusqueda()
                                    }
                                ) {
                                    Icon(
                                        imageVector = LoreIcons.Cerrar,
                                        contentDescription = loreTexto("Limpiar búsqueda", "Clear search"),
                                        tint = colores.textoSecundario
                                    )
                                }
                            }
                        } else null,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { ejecutarBusqueda() }),
                        shape = RoundedCornerShape(12.dp),
                        colors = loreTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = ejecutarBusqueda,
                        enabled = consultaAmigo.trim().length >= 2 && !authState.buscandoAmigos,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colores.primarioHero,
                            contentColor = colores.sobrePrimarioHero
                        ),
                        border = if (consultaAmigo.trim().length >= 2) BorderStroke(bordeDestacado, colores.acentoOro) else null,
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        modifier = Modifier.height(56.dp)
                    ) {
                        if (authState.buscandoAmigos) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = colores.acentoOro)
                        } else {
                            Icon(LoreIcons.Buscar, loreTexto("Buscar", "Search"))
                        }
                    }
                }

                if (authState.resultadosBusquedaAmigos.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        authState.resultadosBusquedaAmigos.forEach { candidato ->
                            val yaEsAmigo = authState.perfilPublico.amigosUids.contains(candidato.uid)
                            val solicitudRecibida = gremioState.obtenerSolicitudRecibidaDe(candidato.uid)
                            val solicitudEnviada = gremioState.obtenerSolicitudEnviadaA(candidato.uid)
                            val marcoCandidato = resolverMarco(candidato)

                            FilaResultadoBusquedaAmigo(
                                usuario = candidato,
                                marcoUsuario = marcoCandidato,
                                esAmigo = yaEsAmigo,
                                solicitudRecibida = solicitudRecibida,
                                solicitudEnviada = solicitudEnviada,
                                procesando = gremioState.procesandoSolicitudId == candidato.uid ||
                                        gremioState.procesandoSolicitudId == solicitudRecibida?.id ||
                                        gremioState.procesandoSolicitudId == solicitudEnviada?.id,
                                onVerPerfil = { onVerPerfil(candidato.uid) },
                                onProbarMarco = { onProbarMarcoAmigo(marcoCandidato, candidato.etiquetaPrincipal) },
                                onChatear = { onChatear(candidato.uid) },
                                onEnviarSolicitud = { onEnviarSolicitud(candidato) },
                                onAceptarSolicitud = { solicitudRecibida?.let(onAceptarSolicitud) },
                                onRechazarSolicitud = { solicitudRecibida?.let { onRechazarSolicitud(it.id) } },
                                onCancelarSolicitud = { solicitudEnviada?.let { onCancelarSolicitud(it.id) } },
                                onSolicitarEliminarAmigo = {
                                    onSolicitarEliminarAmigo(candidato.uid, candidato.etiquetaPrincipal)
                                }
                            )
                        }
                    }
                } else if (busquedaEjecutada && !authState.buscandoAmigos && ultimoTerminoBuscado.isNotBlank()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = colores.superficieSutil,
                        border = BorderStroke(bordeSutil, colores.borde)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = LoreIcons.SinResultados,
                                contentDescription = null,
                                tint = colores.textoSecundario,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = loreTexto(
                                    "No se encontraron aventureros para \"$ultimoTerminoBuscado\".",
                                    "No adventurers found for \"$ultimoTerminoBuscado\"."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = colores.textoSecundario
                            )
                        }
                    }
                }
            }
        }

        // Solicitudes recibidas
        if (gremioState.solicitudesRecibidas.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = colores.superficie),
                border = BorderStroke(bordeDestacado, RojoNotificacionLore.copy(alpha = 0.65f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            loreTexto("Solicitudes recibidas", "Friend requests"),
                            style = MaterialTheme.typography.titleMedium,
                            color = colores.textoPrincipal
                        )
                        CirculoContadorRojo(cantidad = gremioState.solicitudesRecibidas.size)
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        gremioState.solicitudesRecibidas.forEach { solicitud ->
                            val procesando = gremioState.procesandoSolicitudId == solicitud.id
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onVerPerfil(solicitud.deUid) },
                                shape = RoundedCornerShape(12.dp),
                                color = colores.superficieSutil,
                                border = BorderStroke(bordeSutil, colores.borde)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    AvatarCircularLore(
                                        avatarModel = solicitud.deFotoUrl.takeIf { it.isNotBlank() },
                                        iniciales = solicitud.inicialesEmisor,
                                        tamano = 42.dp,
                                        colorBorde = colores.acentoOro,
                                        fondoIniciales = colores.primarioSuave,
                                        colorIniciales = colores.primario
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = solicitud.deNombre.ifBlank { "@${solicitud.deUsuario}" },
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colores.textoPrincipal,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (solicitud.deUsuario.isNotBlank()) {
                                            Text(
                                                text = "@${solicitud.deUsuario}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colores.textoSecundario,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    if (procesando) {
                                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = colores.primario)
                                    } else {
                                        Button(
                                            onClick = { onAceptarSolicitud(solicitud) },
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = colores.exito, contentColor = Color.White),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Text(loreTexto("Aceptar", "Accept"), style = MaterialTheme.typography.labelMedium)
                                        }
                                        IconButton(
                                            onClick = { onRechazarSolicitud(solicitud.id) },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(LoreIcons.Cerrar, loreTexto("Rechazar", "Decline"), tint = colores.error, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Radar de Campus por Proximidad GPS
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = colores.superficie),
            border = BorderStroke(if (compartirProximidad) bordeDestacado else bordeSutil, if (compartirProximidad) colores.acentoOro else colores.borde)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(shape = RoundedCornerShape(10.dp), color = colores.primarioSuave) {
                        Icon(
                            imageVector = Icons.Rounded.MyLocation,
                            contentDescription = null,
                            tint = colores.primario,
                            modifier = Modifier.padding(7.dp).size(18.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = loreTexto("Radar de Campus", "Campus Radar"),
                            style = MaterialTheme.typography.titleMedium,
                            color = colores.textoPrincipal
                        )
                        Text(
                            text = loreTexto("Descubre compañeros cercanos.", "Discover nearby peers."),
                            style = MaterialTheme.typography.labelSmall,
                            color = colores.textoSecundario
                        )
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = colores.superficieSutil,
                    border = BorderStroke(bordeSutil, colores.borde)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = loreTexto("Visible en el radar", "Visible on radar"),
                                style = MaterialTheme.typography.titleSmall,
                                color = colores.textoPrincipal
                            )
                            Text(
                                text = if (compartirProximidad) {
                                    loreTexto("Tu zona aproximada es visible por 24 h.", "Your approximate area is visible for 24h.")
                                } else {
                                    loreTexto("Oculto. Nadie te verá al escanear.", "Hidden. Nobody sees you when scanning.")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = colores.textoSecundario
                            )
                        }
                        Switch(
                            checked = compartirProximidad,
                            onCheckedChange = { activar ->
                                if (activar) {
                                    dispararEscaneoRadar(true)
                                } else {
                                    onCambiarCompartirProximidad(false)
                                }
                            }
                        )
                    }
                }

                Button(
                    onClick = { dispararEscaneoRadar(false) },
                    enabled = !gremioState.escaneandoCercanos,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colores.primarioHero,
                        contentColor = colores.sobrePrimarioHero
                    ),
                    border = BorderStroke(bordeDestacado, colores.acentoOro),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (gremioState.escaneandoCercanos) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = colores.acentoOro)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(loreTexto("Escaneando campus...", "Scanning campus..."), style = MaterialTheme.typography.labelLarge)
                    } else {
                        Icon(LoreIcons.Ubicacion, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(loreTexto("Escanear aventureros cercanos", "Scan nearby adventurers"), style = MaterialTheme.typography.labelLarge)
                    }
                }

                OutlinedButton(
                    onClick = onAbrirMapaRadar,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(bordeDestacado, colores.primario),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Map, null, tint = colores.primario, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = loreTexto("Abrir Radar en el Atlas Vivo", "Open Radar in Live Atlas"),
                        style = MaterialTheme.typography.labelLarge,
                        color = colores.primario
                    )
                }

                if (gremioState.errorRadarGps != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = colores.errorSuave,
                        border = BorderStroke(bordeDestacado, colores.error)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = gremioState.errorRadarGps,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colores.error,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = onLimpiarErrorRadar, modifier = Modifier.size(22.dp)) {
                                    Icon(LoreIcons.Cerrar, loreTexto("Cerrar error", "Close error"), tint = colores.error, modifier = Modifier.size(14.dp))
                                }
                            }

                            if (gremioState.gpsRadarDesactivado) {
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(bordeDestacado, colores.error),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colores.error)
                                ) {
                                    Icon(Icons.Rounded.Settings, null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(loreTexto("Ajustes GPS", "GPS Settings"), style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }

                if (gremioState.usuariosCercanos.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        gremioState.usuariosCercanos.forEach { cercano ->
                            val candidato = cercano.perfil
                            val yaEsAmigo = authState.perfilPublico.amigosUids.contains(candidato.uid)
                            val solicitudRecibida = gremioState.obtenerSolicitudRecibidaDe(candidato.uid)
                            val solicitudEnviada = gremioState.obtenerSolicitudEnviadaA(candidato.uid)
                            val etiquetaDistancia = ProximidadGpsHelper.formatearDistanciaAproximada(
                                distanciaMetros = cercano.distanciaMetros,
                                esIngles = esIngles
                            )
                            val marcoCandidato = resolverMarco(candidato)

                            FilaResultadoBusquedaAmigo(
                                usuario = candidato,
                                marcoUsuario = marcoCandidato,
                                esAmigo = yaEsAmigo,
                                solicitudRecibida = solicitudRecibida,
                                solicitudEnviada = solicitudEnviada,
                                procesando = gremioState.procesandoSolicitudId == candidato.uid ||
                                        gremioState.procesandoSolicitudId == solicitudRecibida?.id ||
                                        gremioState.procesandoSolicitudId == solicitudEnviada?.id,
                                etiquetaDistancia = etiquetaDistancia,
                                onVerPerfil = { onVerPerfil(candidato.uid) },
                                onProbarMarco = { onProbarMarcoAmigo(marcoCandidato, candidato.etiquetaPrincipal) },
                                onChatear = { onChatear(candidato.uid) },
                                onEnviarSolicitud = { onEnviarSolicitud(candidato) },
                                onAceptarSolicitud = { solicitudRecibida?.let(onAceptarSolicitud) },
                                onRechazarSolicitud = { solicitudRecibida?.let { onRechazarSolicitud(it.id) } },
                                onCancelarSolicitud = { solicitudEnviada?.let { onCancelarSolicitud(it.id) } },
                                onSolicitarEliminarAmigo = {
                                    onSolicitarEliminarAmigo(candidato.uid, candidato.etiquetaPrincipal)
                                }
                            )
                        }
                    }
                } else if (gremioState.escaneoCercanosRealizado && !gremioState.escaneandoCercanos && gremioState.errorRadarGps == null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = colores.superficieSutil,
                        border = BorderStroke(bordeSutil, colores.borde)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = LoreIcons.Ubicacion,
                                contentDescription = null,
                                tint = colores.textoSecundario,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = loreTexto(
                                    "No se detectaron otros usuarios con el radar encendido dentro de 5 km.",
                                    "No other users with radar enabled were found within 5 km."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = colores.textoSecundario
                            )
                        }
                    }
                }
            }
        }

        // Solicitudes enviadas pendientes
        if (gremioState.solicitudesEnviadas.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = colores.superficie),
                border = BorderStroke(bordeSutil, colores.borde)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            loreTexto("Solicitudes enviadas", "Sent requests"),
                            style = MaterialTheme.typography.titleSmall,
                            color = colores.textoPrincipal
                        )
                        Surface(shape = RoundedCornerShape(8.dp), color = colores.primarioSuave) {
                            Text(
                                "${gremioState.solicitudesEnviadas.size}",
                                style = MaterialTheme.typography.labelMedium.conNumerosTabulares(),
                                color = colores.primario,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        gremioState.solicitudesEnviadas.forEach { solicitud ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onVerPerfil(solicitud.paraUid) },
                                shape = RoundedCornerShape(12.dp),
                                color = colores.superficieSutil,
                                border = BorderStroke(bordeSutil, colores.borde)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    AvatarCircularLore(
                                        avatarModel = solicitud.paraFotoUrl.takeIf { it.isNotBlank() },
                                        iniciales = solicitud.inicialesReceptor,
                                        tamano = 40.dp,
                                        colorBorde = colores.borde,
                                        fondoIniciales = colores.primarioSuave,
                                        colorIniciales = colores.primario
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = solicitud.paraNombre.ifBlank { "@${solicitud.paraUsuario}" },
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colores.textoPrincipal,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = loreTexto("Pendiente de aceptación", "Pending approval"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colores.textoSecundario
                                        )
                                    }
                                    TextButton(
                                        onClick = { onCancelarSolicitud(solicitud.id) },
                                        colors = ButtonDefaults.textButtonColors(contentColor = colores.error)
                                    ) {
                                        Text(loreTexto("Cancelar", "Cancel"), style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Lista de amigos confirmados
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = colores.superficie),
            border = BorderStroke(bordeSutil, colores.borde)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(loreTexto("Amigos", "Friends"), style = MaterialTheme.typography.titleMedium, color = colores.textoPrincipal)
                    Surface(shape = RoundedCornerShape(8.dp), color = colores.primarioSuave) {
                        Text(
                            "${authState.amigos.size}",
                            style = MaterialTheme.typography.labelMedium.conNumerosTabulares(),
                            color = colores.primario,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                if (authState.amigos.isEmpty()) {
                    Text(
                        loreTexto("Sin amigos aún", "No friends yet"),
                        style = MaterialTheme.typography.bodySmall,
                        color = colores.textoSecundario
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        authState.amigos.forEach { amigo ->
                            val marcoAmigo = resolverMarco(amigo)
                            FilaAmigoGremio(
                                usuario = amigo,
                                marcoUsuario = marcoAmigo,
                                onVerPerfil = { onVerPerfil(amigo.uid) },
                                onProbarMarco = { onProbarMarcoAmigo(marcoAmigo, amigo.etiquetaPrincipal) },
                                onChatear = { onChatear(amigo.uid) },
                                onSolicitarEliminar = {
                                    onSolicitarEliminarAmigo(amigo.uid, amigo.etiquetaPrincipal)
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
private fun FilaResultadoBusquedaAmigo(
    usuario: PerfilPublicoUsuario,
    marcoUsuario: MarcoAvatarLore,
    esAmigo: Boolean,
    solicitudRecibida: SolicitudAmistad?,
    solicitudEnviada: SolicitudAmistad?,
    procesando: Boolean,
    etiquetaDistancia: String? = null,
    onVerPerfil: () -> Unit,
    onProbarMarco: () -> Unit,
    onChatear: () -> Unit,
    onEnviarSolicitud: () -> Unit,
    onAceptarSolicitud: () -> Unit,
    onRechazarSolicitud: () -> Unit,
    onCancelarSolicitud: () -> Unit,
    onSolicitarEliminarAmigo: () -> Unit
) {
    val colores = LocalLoreColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onVerPerfil),
        shape = RoundedCornerShape(12.dp),
        color = colores.superficieSutil,
        border = BorderStroke(colores.bordeSutilDp.dp, colores.borde)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(enabled = marcoUsuario.soloPro, onClick = onProbarMarco)
            ) {
                MarcoAvatarPro(
                    avatarModel = usuario.fotoUrl.takeIf { it.isNotBlank() },
                    iniciales = usuario.iniciales,
                    tamano = 42.dp,
                    marco = marcoUsuario,
                    colorBordeClasico = colores.acentoOro,
                    fondoIniciales = colores.primarioSuave,
                    colorIniciales = colores.primario
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = usuario.etiquetaPrincipal,
                    style = MaterialTheme.typography.titleSmall,
                    color = colores.textoPrincipal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val subdetalle = listOf(
                    if (usuario.nombreUsuario.isNotBlank()) "@${usuario.nombreUsuario}" else "",
                    usuario.institucion
                ).filter { it.isNotBlank() }.joinToString(" · ")
                if (subdetalle.isNotBlank()) {
                    Text(
                        text = subdetalle,
                        style = MaterialTheme.typography.labelSmall,
                        color = colores.textoSecundario,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!etiquetaDistancia.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = LoreIcons.Ubicacion,
                            contentDescription = null,
                            tint = colores.primario,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = etiquetaDistancia,
                            style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                            fontWeight = FontWeight.Bold,
                            color = colores.primario
                        )
                    }
                }
            }

            when {
                procesando -> {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = colores.primario)
                }
                esAmigo -> {
                    IconButton(onClick = onChatear) {
                        Icon(LoreIcons.Chat, loreTexto("Abrir chat", "Open chat"), tint = colores.primario)
                    }
                    IconButton(onClick = onSolicitarEliminarAmigo) {
                        Icon(LoreIcons.QuitarAmigo, loreTexto("Quitar amigo", "Remove friend"), tint = colores.error)
                    }
                }
                solicitudRecibida != null -> {
                    Button(
                        onClick = onAceptarSolicitud,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colores.exito, contentColor = Color.White),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(loreTexto("Aceptar", "Accept"), style = MaterialTheme.typography.labelMedium)
                    }
                    IconButton(onClick = onRechazarSolicitud, modifier = Modifier.size(34.dp)) {
                        Icon(LoreIcons.Cerrar, loreTexto("Rechazar", "Decline"), tint = colores.error, modifier = Modifier.size(18.dp))
                    }
                }
                solicitudEnviada != null -> {
                    OutlinedButton(
                        onClick = onCancelarSolicitud,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, colores.borde),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(loreTexto("Pendiente", "Pending"), style = MaterialTheme.typography.labelSmall, color = colores.textoSecundario)
                    }
                }
                else -> {
                    IconButton(onClick = onEnviarSolicitud) {
                        Icon(LoreIcons.AgregarAmigo, loreTexto("Enviar solicitud", "Send request"), tint = colores.primario)
                    }
                }
            }
        }
    }
}

@Composable
private fun FilaAmigoGremio(
    usuario: PerfilPublicoUsuario,
    marcoUsuario: MarcoAvatarLore,
    onVerPerfil: () -> Unit,
    onProbarMarco: () -> Unit,
    onChatear: () -> Unit,
    onSolicitarEliminar: () -> Unit
) {
    val colores = LocalLoreColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onVerPerfil),
        shape = RoundedCornerShape(12.dp),
        color = colores.superficieSutil,
        border = BorderStroke(colores.bordeSutilDp.dp, colores.borde)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(enabled = marcoUsuario.soloPro, onClick = onProbarMarco)
            ) {
                MarcoAvatarPro(
                    avatarModel = usuario.fotoUrl.takeIf { it.isNotBlank() },
                    iniciales = usuario.iniciales,
                    tamano = 42.dp,
                    marco = marcoUsuario,
                    colorBordeClasico = colores.acentoOro,
                    fondoIniciales = colores.primarioSuave,
                    colorIniciales = colores.primario
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = usuario.etiquetaPrincipal,
                        style = MaterialTheme.typography.titleSmall,
                        color = colores.textoPrincipal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (marcoUsuario.soloPro) {
                        Icon(
                            imageVector = Icons.Rounded.WorkspacePremium,
                            contentDescription = "Lore Pro",
                            tint = Color(marcoUsuario.colorPrimarioHex),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                val subdetalle = listOf(
                    if (usuario.nombreUsuario.isNotBlank()) "@${usuario.nombreUsuario}" else "",
                    usuario.institucion
                ).filter { it.isNotBlank() }.joinToString(" · ")
                if (subdetalle.isNotBlank()) {
                    Text(
                        text = subdetalle,
                        style = MaterialTheme.typography.labelSmall,
                        color = colores.textoSecundario,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(onClick = onChatear) {
                Icon(LoreIcons.Chat, loreTexto("Abrir chat", "Open chat"), tint = colores.primario)
            }
            IconButton(onClick = onSolicitarEliminar) {
                Icon(LoreIcons.QuitarAmigo, loreTexto("Quitar amigo", "Remove friend"), tint = colores.error)
            }
        }
    }
}

@Composable
private fun DialogoPublicarHazana(
    publicando: Boolean,
    onPublicar: (titulo: String, detalle: String) -> Unit,
    onCerrar: () -> Unit
) {
    val colores = LocalLoreColors.current
    val focusManager = LocalFocusManager.current
    var titulo by remember { mutableStateOf("") }
    var detalle by remember { mutableStateOf("") }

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
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(LoreIcons.Tablon, null, tint = colores.primario)
                    Text(loreTexto("Publicar en el Tablón", "Post to Guild Board"), style = MaterialTheme.typography.titleLarge, color = colores.textoPrincipal)
                }

                OutlinedTextField(
                    value = titulo,
                    onValueChange = { if (it.length <= 90) titulo = it },
                    label = { Text(loreTexto("Tu hazaña o avance *", "Your milestone or update *")) },
                    placeholder = { Text(loreTexto("Ej: Terminé el informe de Redes", "E.g. Finished my Networks report")) },
                    supportingText = {
                        Text(
                            text = "${titulo.length}/90",
                            style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.End
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                    ),
                    shape = RoundedCornerShape(12.dp),
                    colors = loreTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = detalle,
                    onValueChange = { if (it.length <= 240) detalle = it },
                    label = { Text(loreTexto("Detalle (opcional)", "Details (optional)")) },
                    supportingText = {
                        Text(
                            text = "${detalle.length}/240",
                            style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.End
                        )
                    },
                    minLines = 2,
                    maxLines = 4,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    shape = RoundedCornerShape(12.dp),
                    colors = loreTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onCerrar) {
                        Text(loreTexto("Cancelar", "Cancel"), color = colores.textoSecundario)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            focusManager.clearFocus()
                            onPublicar(titulo, detalle)
                        },
                        enabled = titulo.trim().length >= 3 && !publicando,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colores.primarioHero,
                            contentColor = colores.sobrePrimarioHero
                        ),
                        border = if (titulo.trim().length >= 3) BorderStroke(1.dp, colores.acentoOro) else null
                    ) {
                        Text(loreTexto("Publicar", "Post"), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun DialogoPerfilAmigoGremio(
    amigo: PerfilPublicoUsuario,
    marcoAmigo: MarcoAvatarLore,
    esAmigo: Boolean,
    solicitudRecibida: SolicitudAmistad?,
    solicitudEnviada: SolicitudAmistad?,
    onProbarMarcoAmigo: () -> Unit,
    onChatear: () -> Unit,
    onEnviarSolicitud: () -> Unit,
    onAceptarSolicitud: () -> Unit,
    onRechazarSolicitud: () -> Unit,
    onCancelarSolicitud: () -> Unit,
    onSolicitarEliminar: () -> Unit,
    onCerrar: () -> Unit
) {
    val colores = LocalLoreColors.current
    val bordeSutil = colores.bordeSutilDp.dp
    val bordeDestacado = colores.bordeDestacadoDp.dp

    Dialog(onDismissRequest = onCerrar) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = colores.superficieElevada),
            border = BorderStroke(bordeDestacado, if (marcoAmigo.soloPro) Color(marcoAmigo.colorPrimarioHex) else colores.acentoOro)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(enabled = marcoAmigo.soloPro, onClick = onProbarMarcoAmigo)
                    ) {
                        MarcoAvatarPro(
                            avatarModel = amigo.fotoUrl.takeIf { it.isNotBlank() },
                            iniciales = amigo.iniciales,
                            tamano = 58.dp,
                            marco = marcoAmigo,
                            colorBordeClasico = colores.acentoOro,
                            fondoIniciales = colores.primarioSuave,
                            colorIniciales = colores.primario
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(amigo.etiquetaPrincipal, style = MaterialTheme.typography.titleLarge, color = colores.textoPrincipal)
                        if (amigo.nombreUsuario.isNotBlank()) {
                            Text("@${amigo.nombreUsuario}", style = MaterialTheme.typography.labelMedium, color = colores.primario)
                        }
                        amigo.edadVisible?.let { edad ->
                            Text(
                                text = loreTexto("$edad años", "$edad years old"),
                                style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                                color = colores.textoSecundario
                            )
                        }
                    }
                    IconButton(onClick = onCerrar) {
                        Icon(LoreIcons.Cerrar, loreTexto("Cerrar", "Close"), tint = colores.textoSecundario)
                    }
                }

                if (marcoAmigo.soloPro) {
                    val colorMarco = Color(marcoAmigo.colorPrimarioHex)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onProbarMarcoAmigo),
                        shape = RoundedCornerShape(12.dp),
                        color = colorMarco.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, colorMarco)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = colorMarco,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = loreTexto(
                                    "Marco Pro \"${marcoAmigo.tituloEs}\" · Toca para probarlo en tu avatar",
                                    "Pro Frame \"${marcoAmigo.tituloEn}\" · Tap to preview on your avatar"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = colores.textoPrincipal,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                val ubicacion = listOf(amigo.ciudad, amigo.pais).filter { it.isNotBlank() }.joinToString(", ")
                val estudios = listOf(amigo.carrera, amigo.institucion).filter { it.isNotBlank() }.joinToString(" · ")
                if (ubicacion.isNotBlank() || estudios.isNotBlank()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = colores.superficieSutil,
                        border = BorderStroke(bordeSutil, colores.borde)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (ubicacion.isNotBlank()) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(LoreIcons.Pais, null, tint = colores.primario, modifier = Modifier.size(16.dp))
                                    Text(ubicacion, style = MaterialTheme.typography.bodySmall, color = colores.textoPrincipal)
                                }
                            }
                            if (estudios.isNotBlank()) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(LoreIcons.Institucion, null, tint = colores.primario, modifier = Modifier.size(16.dp))
                                    Text(estudios, style = MaterialTheme.typography.bodySmall, color = colores.textoPrincipal)
                                }
                            }
                        }
                    }
                }

                if (amigo.mostrarEstadisticas && amigo.nivelActual > 0) {
                    val rachaTexto = lorePlural(amigo.rachaDias, "día", "días", "day", "days")
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = colores.primarioSuave,
                        border = BorderStroke(1.dp, colores.primario.copy(alpha = 0.35f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = loreTexto(
                                    "Nivel ${amigo.nivelActual} · ${amigo.tituloHeroe.ifBlank { "Aventurero" }}",
                                    "Level ${amigo.nivelActual} · ${amigo.tituloHeroe.ifBlank { "Adventurer" }}"
                                ),
                                style = MaterialTheme.typography.titleSmall.conNumerosTabulares(),
                                color = colores.primario
                            )
                            Text(
                                text = loreTexto(
                                    "${amigo.xpTotal} XP · Racha: $rachaTexto · Misiones: ${amigo.misionesCompletadas}/${amigo.totalMisiones}",
                                    "${amigo.xpTotal} XP · Streak: $rachaTexto · Quests: ${amigo.misionesCompletadas}/${amigo.totalMisiones}"
                                ),
                                style = MaterialTheme.typography.bodySmall.conNumerosTabulares(),
                                color = colores.textoPrincipal
                            )
                        }
                    }
                }

                if (amigo.asignaturas.isNotEmpty()) {
                    val asignaturasUnicas = remember(amigo.asignaturas) { amigo.asignaturas.distinct() }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(loreTexto("Asignaturas", "Subjects"), style = MaterialTheme.typography.titleSmall, color = colores.textoPrincipal)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(asignaturasUnicas, key = { it }) { ramo ->
                                Surface(shape = RoundedCornerShape(8.dp), color = colores.primarioSuave) {
                                    Text(
                                        text = ramo,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colores.primario,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (amigo.trofeosObtenidos.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = loreTexto(
                                "Trofeos obtenidos (${amigo.trofeosObtenidos.size})",
                                "Earned trophies (${amigo.trofeosObtenidos.size})"
                            ),
                            style = MaterialTheme.typography.titleSmall.conNumerosTabulares(),
                            color = colores.textoPrincipal
                        )
                        amigo.trofeosObtenidos.take(6).forEach { trofeo ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(LoreIcons.Trofeo, null, tint = colores.acentoOro, modifier = Modifier.size(16.dp))
                                Text("${trofeo.titulo} (${trofeo.rango})", style = MaterialTheme.typography.bodySmall, color = colores.textoPrincipal)
                            }
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    when {
                        esAmigo -> {
                            Button(
                                onClick = onChatear,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colores.primarioHero,
                                    contentColor = colores.sobrePrimarioHero
                                ),
                                border = BorderStroke(1.dp, colores.acentoOro),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(LoreIcons.Chat, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(loreTexto("Mensaje", "Message"), style = MaterialTheme.typography.labelLarge)
                            }
                            OutlinedButton(
                                onClick = onSolicitarEliminar,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(bordeDestacado, colores.error),
                                modifier = Modifier.weight(0.9f)
                            ) {
                                Icon(LoreIcons.QuitarAmigo, null, tint = colores.error, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(loreTexto("Eliminar", "Remove"), color = colores.error, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                        solicitudRecibida != null -> {
                            Button(
                                onClick = onAceptarSolicitud,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = colores.exito, contentColor = Color.White),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(loreTexto("Aceptar solicitud", "Accept request"), style = MaterialTheme.typography.labelLarge)
                            }
                            OutlinedButton(
                                onClick = onRechazarSolicitud,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(bordeDestacado, colores.error),
                                modifier = Modifier.weight(0.8f)
                            ) {
                                Text(loreTexto("Rechazar", "Decline"), color = colores.error, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                        solicitudEnviada != null -> {
                            OutlinedButton(
                                onClick = onCancelarSolicitud,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(bordeDestacado, colores.error),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(loreTexto("Cancelar solicitud enviada", "Cancel sent request"), color = colores.error, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                        else -> {
                            Button(
                                onClick = onEnviarSolicitud,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colores.primarioHero,
                                    contentColor = colores.sobrePrimarioHero
                                ),
                                border = BorderStroke(bordeDestacado, colores.acentoOro),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(LoreIcons.AgregarAmigo, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(loreTexto("Enviar solicitud de amistad", "Send friend request"), style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatGremioScreen(
    amigo: PerfilPublicoUsuario?,
    amigoUid: String,
    uidPropio: String,
    gremioState: GremioUiState,
    onEnviarMensaje: (String) -> Unit,
    onVerPerfilAmigo: () -> Unit,
    onVolver: () -> Unit
) {
    val colores = LocalLoreColors.current
    val bordeSutil = colores.bordeSutilDp.dp
    val bordeDestacado = colores.bordeDestacadoDp.dp
    val esIngles = LocalLoreIdioma.current == IdiomaLore.INGLES
    val reducirAnimaciones = LocalLorePreferencias.current.reducirAnimaciones
    val feedback = LocalLoreFeedback.current
    val listState = rememberLazyListState()

    var textoMensaje by remember { mutableStateOf("") }
    var borradorPendiente by remember { mutableStateOf("") }

    LaunchedEffect(gremioState.enviandoMensaje, gremioState.mensajeError) {
        if (!gremioState.enviandoMensaje && gremioState.mensajeError != null && borradorPendiente.isNotBlank()) {
            if (textoMensaje.isBlank()) {
                textoMensaje = borradorPendiente
            }
            borradorPendiente = ""
        } else if (!gremioState.enviandoMensaje && gremioState.mensajeError == null) {
            borradorPendiente = ""
        }
    }

    LaunchedEffect(gremioState.mensajesChatActivo.size, reducirAnimaciones) {
        if (gremioState.mensajesChatActivo.isNotEmpty()) {
            val ultimoIndice = gremioState.mensajesChatActivo.lastIndex
            if (reducirAnimaciones) {
                listState.scrollToItem(ultimoIndice)
            } else {
                listState.animateScrollToItem(ultimoIndice)
            }
        }
    }

    FondoPergaminoLore {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                Column {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = colores.superficie,
                            titleContentColor = colores.textoPrincipal
                        ),
                        navigationIcon = {
                            IconButton(onClick = onVolver) {
                                Icon(LoreIcons.Volver, loreTexto("Volver", "Back"), tint = colores.primario)
                            }
                        },
                        title = {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(onClick = onVerPerfilAmigo)
                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AvatarCircularLore(
                                    avatarModel = amigo?.fotoUrl?.takeIf { it.isNotBlank() },
                                    iniciales = amigo?.iniciales ?: "L",
                                    tamano = 36.dp,
                                    colorBorde = colores.acentoOro,
                                    fondoIniciales = colores.primarioSuave,
                                    colorIniciales = colores.primario
                                )
                                Column {
                                    Text(
                                        text = amigo?.etiquetaPrincipal ?: loreTexto("Aventurero", "Adventurer"),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colores.textoPrincipal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val sub = amigo?.nombreUsuario?.takeIf { it.isNotBlank() }?.let { "@$it" }
                                    if (sub != null) {
                                        Text(sub, style = MaterialTheme.typography.labelSmall, color = colores.textoSecundario)
                                    }
                                }
                            }
                        }
                    )
                    HorizontalDivider(thickness = bordeSutil, color = colores.borde)
                }
            },
            bottomBar = {
                Surface(color = colores.superficie, shadowElevation = 8.dp) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        HorizontalDivider(thickness = bordeSutil, color = colores.borde)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .imePadding()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = textoMensaje,
                                onValueChange = { if (it.length <= 500) textoMensaje = it },
                                placeholder = { Text(loreTexto("Escribe un mensaje...", "Write a message...")) },
                                maxLines = 3,
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                                shape = RoundedCornerShape(14.dp),
                                colors = loreTextFieldColors(),
                                modifier = Modifier.weight(1f)
                            )
                            val puedeEnviar = textoMensaje.trim().isNotBlank() && !gremioState.enviandoMensaje && amigoUid.isNotBlank()
                            Button(
                                onClick = {
                                    val limpio = textoMensaje.trim()
                                    if (limpio.isNotBlank()) {
                                        feedback.feedbackEvento(EfectoSonidoLore.CLIC_BOTON, PatronHapticoLore.LIGERO, 0.6f)
                                        borradorPendiente = limpio
                                        textoMensaje = ""
                                        onEnviarMensaje(limpio)
                                    }
                                },
                                enabled = puedeEnviar,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colores.primarioHero,
                                    contentColor = colores.sobrePrimarioHero
                                ),
                                border = if (puedeEnviar) BorderStroke(bordeDestacado, colores.acentoOro) else null,
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.size(56.dp)
                            ) {
                                if (gremioState.enviandoMensaje) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = colores.acentoOro
                                    )
                                } else {
                                    Icon(LoreIcons.Enviar, loreTexto("Enviar", "Send"))
                                }
                            }
                        }
                    }
                }
            }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .consumeWindowInsets(paddingValues)
                    .padding(horizontal = 14.dp)
            ) {
                if (gremioState.mensajeError != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    AvisoEstadoLore(mensaje = gremioState.mensajeError, esError = true)
                }

                Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    when {
                        gremioState.cargandoMensajes -> {
                            CircularProgressIndicator(color = colores.primario, modifier = Modifier.align(Alignment.Center))
                        }
                        gremioState.mensajesChatActivo.isEmpty() -> {
                            Column(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(LoreIcons.Chat, null, tint = colores.acentoOro, modifier = Modifier.size(38.dp))
                                Text(
                                    text = loreTexto("Inicia la conversación", "Start the conversation"),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colores.textoPrincipal
                                )
                            }
                        }
                        else -> {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(vertical = 12.dp)
                            ) {
                                items(gremioState.mensajesChatActivo, key = { it.id }) { mensaje ->
                                    BurbujaMensajeChat(
                                        mensaje = mensaje,
                                        esPropio = mensaje.autorUid == uidPropio,
                                        esIngles = esIngles
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BurbujaMensajeChat(
    mensaje: MensajeChatGremio,
    esPropio: Boolean,
    esIngles: Boolean
) {
    val colores = LocalLoreColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (esPropio) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 285.dp),
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (esPropio) 16.dp else 4.dp,
                bottomEnd = if (esPropio) 4.dp else 16.dp
            ),
            color = if (esPropio) colores.primarioHero else colores.superficie,
            border = BorderStroke(
                width = if (esPropio) 1.dp else colores.bordeSutilDp.dp,
                color = if (esPropio) colores.acentoOro else colores.borde
            )
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = mensaje.texto,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (esPropio) colores.sobrePrimarioHero else colores.textoPrincipal
                )
                Text(
                    text = formatearMarcaTiempo(mensaje.enviadoEn, esIngles),
                    style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                    color = if (esPropio) colores.sobrePrimarioHero.copy(alpha = 0.78f) else colores.textoSecundario,
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }
    }
}
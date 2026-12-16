package com.javierrfg.lore.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.javierrfg.lore.audio.EfectoSonidoLore
import com.javierrfg.lore.audio.LocalLoreFeedback
import com.javierrfg.lore.audio.PatronHapticoLore
import com.javierrfg.lore.model.HazanaGremio
import com.javierrfg.lore.model.MensajeChatGremio
import com.javierrfg.lore.model.PerfilPublicoUsuario
import com.javierrfg.lore.model.ResumenChatGremio
import com.javierrfg.lore.model.TipoHazana
import com.javierrfg.lore.ui.theme.*
import com.javierrfg.lore.viewmodel.AuthUiState
import com.javierrfg.lore.viewmodel.GremioUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private enum class PestanaGremio {
    TABLON,
    CHATS,
    AMIGOS
}

private val localeChileGremio: Locale = Locale.Builder().setLanguage("es").setRegion("CL").build()
private val zonaChileGremio: TimeZone = TimeZone.getTimeZone("America/Santiago")

private fun formatearMarcaTiempo(ms: Long): String {
    if (ms <= 0L) return ""
    val fmtDia = SimpleDateFormat("dd-MM-yyyy", localeChileGremio).apply { timeZone = zonaChileGremio }
    val hoy = fmtDia.format(Date())
    val fecha = Date(ms)
    return if (fmtDia.format(fecha) == hoy) {
        SimpleDateFormat("HH:mm", localeChileGremio).apply { timeZone = zonaChileGremio }.format(fecha)
    } else {
        SimpleDateFormat("dd MMM · HH:mm", localeChileGremio).apply { timeZone = zonaChileGremio }.format(fecha)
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
    onAgregarAmigo: (PerfilPublicoUsuario) -> Unit,
    onEliminarAmigo: (String) -> Unit,
    onAbrirPerfilAmigo: (String) -> Unit,
    onCerrarPerfilAmigo: () -> Unit,
    onAbrirChat: (String) -> Unit,
    onLimpiarMensajes: () -> Unit,
    onVolver: () -> Unit
) {
    val colores = LocalLoreColors.current
    val grosorBorde = colores.bordeGrosorDp.dp
    val feedback = LocalLoreFeedback.current

    var pestanaActiva by remember { mutableStateOf(PestanaGremio.TABLON) }
    var mostrarDialogoPublicar by remember { mutableStateOf(false) }
    var consultaAmigo by remember { mutableStateOf("") }

    val mensajeInfo = gremioState.mensajeFeedback ?: authState.mensajePerfil
    val mensajeError = gremioState.mensajeError ?: authState.mensajeError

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
        DialogoPerfilAmigoGremio(
            amigo = amigo,
            esAmigo = yaEsAmigo,
            onChatear = {
                onCerrarPerfilAmigo()
                onAbrirChat(amigo.uid)
            },
            onAgregar = { onAgregarAmigo(amigo) },
            onEliminar = { onEliminarAmigo(amigo.uid) },
            onCerrar = onCerrarPerfilAmigo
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
                        },
                        actions = {
                            if (pestanaActiva == PestanaGremio.TABLON) {
                                IconButton(onClick = { mostrarDialogoPublicar = true }) {
                                    Icon(
                                        imageVector = LoreIcons.CrearMision,
                                        contentDescription = loreTexto("Publicar hazaña", "Post update"),
                                        tint = colores.primario
                                    )
                                }
                            }
                        }
                    )
                    HorizontalDivider(thickness = grosorBorde, color = colores.borde)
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
                    cantidadAmigos = authState.amigos.size,
                    cantidadChats = gremioState.chats.size,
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
                        border = BorderStroke(grosorBorde, colores.exito)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(mensajeInfo, style = MaterialTheme.typography.labelMedium, color = colores.exito, modifier = Modifier.weight(1f))
                            IconButton(onClick = onLimpiarMensajes, modifier = Modifier.size(24.dp)) {
                                Icon(LoreIcons.Cerrar, null, tint = colores.exito, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                if (mensajeError != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = colores.errorSuave,
                        border = BorderStroke(grosorBorde, colores.error)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(mensajeError, style = MaterialTheme.typography.labelMedium, color = colores.error, modifier = Modifier.weight(1f))
                            IconButton(onClick = onLimpiarMensajes, modifier = Modifier.size(24.dp)) {
                                Icon(LoreIcons.Cerrar, null, tint = colores.error, modifier = Modifier.size(16.dp))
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
                            onPublicarClick = { mostrarDialogoPublicar = true },
                            onAlternarAplauso = { hazana ->
                                feedback.feedbackEvento(EfectoSonidoLore.CLIC_BOTON, PatronHapticoLore.LIGERO, 0.7f)
                                onAlternarAplauso(hazana)
                            },
                            onEliminarHazana = onEliminarHazana,
                            onVerPerfilAutor = { autorUid ->
                                if (autorUid != gremioState.uidActual) onAbrirPerfilAmigo(autorUid)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    PestanaGremio.CHATS -> {
                        ContenidoChatsGremio(
                            uidPropio = authState.uid,
                            chats = gremioState.chats,
                            amigos = authState.amigos,
                            cargando = gremioState.cargandoChats,
                            onAbrirChat = onAbrirChat,
                            onIrAAmigos = { pestanaActiva = PestanaGremio.AMIGOS },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    PestanaGremio.AMIGOS -> {
                        ContenidoAmigosGremio(
                            authState = authState,
                            consultaAmigo = consultaAmigo,
                            onConsultaCambio = {
                                consultaAmigo = it
                                if (it.isBlank()) onLimpiarBusquedaAmigos()
                            },
                            onBuscarAmigos = { onBuscarAmigos(consultaAmigo) },
                            onVerPerfil = onAbrirPerfilAmigo,
                            onChatear = onAbrirChat,
                            onAgregarAmigo = onAgregarAmigo,
                            onEliminarAmigo = onEliminarAmigo,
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
    cantidadAmigos: Int,
    cantidadChats: Int,
    onSeleccionar: (PestanaGremio) -> Unit
) {
    val colores = LocalLoreColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = colores.superficie,
        border = BorderStroke(colores.bordeGrosorDp.dp, colores.borde)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            BotonPestanaGremio(
                titulo = loreTexto("Tablón", "Board"),
                icono = LoreIcons.Tablon,
                activa = pestanaActiva == PestanaGremio.TABLON,
                onClick = { onSeleccionar(PestanaGremio.TABLON) },
                modifier = Modifier.weight(1f)
            )
            BotonPestanaGremio(
                titulo = if (cantidadChats > 0) loreTexto("Chats ($cantidadChats)", "Chats ($cantidadChats)") else loreTexto("Chats", "Chats"),
                icono = LoreIcons.Chat,
                activa = pestanaActiva == PestanaGremio.CHATS,
                onClick = { onSeleccionar(PestanaGremio.CHATS) },
                modifier = Modifier.weight(1f)
            )
            BotonPestanaGremio(
                titulo = if (cantidadAmigos > 0) loreTexto("Amigos ($cantidadAmigos)", "Friends ($cantidadAmigos)") else loreTexto("Amigos", "Friends"),
                icono = LoreIcons.Social,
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
    activa: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colores = LocalLoreColors.current
    Surface(
        modifier = modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (activa) colores.primario else Color.Transparent,
        border = if (activa) BorderStroke(1.dp, colores.acentoOro) else null
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icono, null, tint = if (activa) colores.acentoOro else colores.textoSecundario, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = titulo,
                style = MaterialTheme.typography.labelMedium,
                color = if (activa) colores.sobrePrimario else colores.textoPrincipal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ContenidoTablonGremio(
    hazanas: List<HazanaGremio>,
    uidActual: String,
    cargando: Boolean,
    onPublicarClick: () -> Unit,
    onAlternarAplauso: (HazanaGremio) -> Unit,
    onEliminarHazana: (String) -> Unit,
    onVerPerfilAutor: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colores = LocalLoreColors.current
    val grosorBorde = colores.bordeGrosorDp.dp

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Barra rápida para compartir avance
        Card(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClick = onPublicarClick),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = colores.superficie),
            border = BorderStroke(grosorBorde, colores.acentoOro)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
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
                Surface(shape = RoundedCornerShape(8.dp), color = colores.primario) {
                    Text(
                        text = loreTexto("Publicar", "Post"),
                        style = MaterialTheme.typography.labelMedium,
                        color = colores.sobrePrimario,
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
                border = BorderStroke(grosorBorde, colores.borde)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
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
                    TarjetaHazanaGremio(
                        hazana = hazana,
                        esPropia = hazana.autorUid == uidActual,
                        yaAplaudio = hazana.aplausosUids.contains(uidActual),
                        onAplaudir = { onAlternarAplauso(hazana) },
                        onEliminar = { onEliminarHazana(hazana.id) },
                        onVerAutor = { onVerPerfilAutor(hazana.autorUid) }
                    )
                }
            }
        }
    }
}

@Composable
private fun TarjetaHazanaGremio(
    hazana: HazanaGremio,
    esPropia: Boolean,
    yaAplaudio: Boolean,
    onAplaudir: () -> Unit,
    onEliminar: () -> Unit,
    onVerAutor: () -> Unit
) {
    val colores = LocalLoreColors.current
    val grosorBorde = colores.bordeGrosorDp.dp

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
        border = BorderStroke(grosorBorde, if (hazana.tipo == TipoHazana.NOTA) colores.borde else colorTipo.copy(alpha = 0.55f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(modifier = Modifier.clickable(enabled = !esPropia, onClick = onVerAutor)) {
                    AvatarCircularLore(
                        avatarModel = hazana.autorFotoUrl.takeIf { it.isNotBlank() },
                        iniciales = hazana.inicialesAutor,
                        tamano = 40.dp,
                        colorBorde = colores.acentoOro,
                        fondoIniciales = colores.primarioSuave,
                        colorIniciales = colores.primario
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (esPropia) loreTexto("${hazana.autorNombre} (Tú)", "${hazana.autorNombre} (You)") else hazana.autorNombre,
                        style = MaterialTheme.typography.titleSmall,
                        color = colores.textoPrincipal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = formatearMarcaTiempo(hazana.creadoEn),
                        style = MaterialTheme.typography.labelSmall,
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
                    modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onAplaudir),
                    shape = RoundedCornerShape(10.dp),
                    color = if (yaAplaudio) colores.acentoOroSuave else colores.fondo,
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
                                loreTexto("¡Bien hecho! (${hazana.aplausosUids.size})", "Well done! (${hazana.aplausosUids.size})")
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (yaAplaudio) colores.textoPrincipal else colores.textoSecundario
                        )
                    }
                }

                if (esPropia) {
                    IconButton(onClick = onEliminar, modifier = Modifier.size(32.dp)) {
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
    onAbrirChat: (String) -> Unit,
    onIrAAmigos: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colores = LocalLoreColors.current
    val grosorBorde = colores.bordeGrosorDp.dp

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
            border = BorderStroke(grosorBorde, colores.borde)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(24.dp),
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
                    colors = ButtonDefaults.buttonColors(containerColor = colores.primario, contentColor = colores.sobrePrimario)
                ) {
                    Icon(LoreIcons.AgregarAmigo, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(loreTexto("Ir a Amigos", "Go to Friends"))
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
            Card(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { onAbrirChat(amigo.uid) },
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = colores.superficie),
                border = BorderStroke(grosorBorde, if (resumen != null) colores.primario.copy(alpha = 0.45f) else colores.borde)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AvatarCircularLore(
                        avatarModel = amigo.fotoUrl.takeIf { it.isNotBlank() },
                        iniciales = amigo.iniciales,
                        tamano = 48.dp,
                        colorBorde = colores.acentoOro,
                        fondoIniciales = colores.primarioSuave,
                        colorIniciales = colores.primario
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = amigo.etiquetaPrincipal,
                                style = MaterialTheme.typography.titleSmall,
                                color = colores.textoPrincipal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (resumen != null && resumen.ultimaActualizacion > 0L) {
                                Text(
                                    text = formatearMarcaTiempo(resumen.ultimaActualizacion),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colores.textoSecundario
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
                                color = colores.textoSecundario,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Icon(LoreIcons.FlechaDerecha, null, tint = colores.textoSecundario, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun ContenidoAmigosGremio(
    authState: AuthUiState,
    consultaAmigo: String,
    onConsultaCambio: (String) -> Unit,
    onBuscarAmigos: () -> Unit,
    onVerPerfil: (String) -> Unit,
    onChatear: (String) -> Unit,
    onAgregarAmigo: (PerfilPublicoUsuario) -> Unit,
    onEliminarAmigo: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colores = LocalLoreColors.current
    val grosorBorde = colores.bordeGrosorDp.dp

    Column(
        modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = colores.superficie),
            border = BorderStroke(grosorBorde, colores.borde)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = consultaAmigo,
                        onValueChange = onConsultaCambio,
                        placeholder = { Text(loreTexto("@usuario, nombre o institución", "@username, name, or institution")) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = loreTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = onBuscarAmigos,
                        enabled = consultaAmigo.trim().length >= 2 && !authState.buscandoAmigos,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colores.primario, contentColor = colores.sobrePrimario),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 15.dp)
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
                            val yaAgregado = authState.perfilPublico.amigosUids.contains(candidato.uid)
                            FilaAmigoGremio(
                                usuario = candidato,
                                esAmigo = yaAgregado,
                                onVerPerfil = { onVerPerfil(candidato.uid) },
                                onChatear = { onChatear(candidato.uid) },
                                onAccionAmistad = { if (yaAgregado) onEliminarAmigo(candidato.uid) else onAgregarAmigo(candidato) }
                            )
                        }
                    }
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = colores.superficie),
            border = BorderStroke(grosorBorde, colores.borde)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(loreTexto("Amigos", "Friends"), style = MaterialTheme.typography.titleMedium, color = colores.textoPrincipal)
                    Surface(shape = RoundedCornerShape(8.dp), color = colores.primarioSuave) {
                        Text("${authState.amigos.size}", style = MaterialTheme.typography.labelMedium, color = colores.primario, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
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
                            FilaAmigoGremio(
                                usuario = amigo,
                                esAmigo = true,
                                onVerPerfil = { onVerPerfil(amigo.uid) },
                                onChatear = { onChatear(amigo.uid) },
                                onAccionAmistad = { onEliminarAmigo(amigo.uid) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilaAmigoGremio(
    usuario: PerfilPublicoUsuario,
    esAmigo: Boolean,
    onVerPerfil: () -> Unit,
    onChatear: () -> Unit,
    onAccionAmistad: () -> Unit
) {
    val colores = LocalLoreColors.current
    Surface(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = onVerPerfil),
        shape = RoundedCornerShape(12.dp),
        color = colores.fondo,
        border = BorderStroke(1.dp, colores.borde)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AvatarCircularLore(usuario.fotoUrl.takeIf { it.isNotBlank() }, usuario.iniciales, 42.dp, colores.acentoOro, colores.primarioSuave, colores.primario)
            Column(modifier = Modifier.weight(1f)) {
                Text(usuario.etiquetaPrincipal, style = MaterialTheme.typography.titleSmall, color = colores.textoPrincipal, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val subdetalle = listOf(if (usuario.nombreUsuario.isNotBlank()) "@${usuario.nombreUsuario}" else "", usuario.institucion).filter { it.isNotBlank() }.joinToString(" · ")
                if (subdetalle.isNotBlank()) {
                    Text(subdetalle, style = MaterialTheme.typography.labelSmall, color = colores.textoSecundario, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (esAmigo) {
                IconButton(onClick = onChatear) {
                    Icon(LoreIcons.Chat, loreTexto("Abrir chat", "Open chat"), tint = colores.primario)
                }
            }
            IconButton(onClick = onAccionAmistad) {
                Icon(
                    imageVector = if (esAmigo) LoreIcons.QuitarAmigo else LoreIcons.AgregarAmigo,
                    contentDescription = if (esAmigo) loreTexto("Quitar amigo", "Remove friend") else loreTexto("Agregar amigo", "Add friend"),
                    tint = if (esAmigo) colores.error else colores.primario
                )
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
    var titulo by remember { mutableStateOf("") }
    var detalle by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onCerrar) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = colores.superficie),
            border = BorderStroke(colores.bordeGrosorDp.dp + 0.5.dp, colores.acentoOro)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(LoreIcons.Tablon, null, tint = colores.primario)
                    Text(loreTexto("Publicar en el Tablón", "Post to Guild Board"), style = MaterialTheme.typography.titleLarge, color = colores.textoPrincipal)
                }

                OutlinedTextField(
                    value = titulo,
                    onValueChange = { if (it.length <= 90) titulo = it },
                    label = { Text(loreTexto("Tu hazaña o avance *", "Your milestone or update *")) },
                    placeholder = { Text(loreTexto("Ej: Terminé el informe de Redes", "E.g. Finished my Networks report")) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = loreTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = detalle,
                    onValueChange = { if (it.length <= 240) detalle = it },
                    label = { Text(loreTexto("Detalle (opcional)", "Details (optional)")) },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    colors = loreTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onCerrar) { Text(loreTexto("Cancelar", "Cancel")) }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onPublicar(titulo, detalle) },
                        enabled = titulo.trim().length >= 3 && !publicando,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colores.primario, contentColor = colores.sobrePrimario)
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
    esAmigo: Boolean,
    onChatear: () -> Unit,
    onAgregar: () -> Unit,
    onEliminar: () -> Unit,
    onCerrar: () -> Unit
) {
    val colores = LocalLoreColors.current
    val grosorBorde = colores.bordeGrosorDp.dp

    Dialog(onDismissRequest = onCerrar) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = colores.superficie),
            border = BorderStroke(grosorBorde + 0.5.dp, colores.acentoOro)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AvatarCircularLore(amigo.fotoUrl.takeIf { it.isNotBlank() }, amigo.iniciales, 58.dp, colores.acentoOro, colores.primarioSuave, colores.primario)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(amigo.etiquetaPrincipal, style = MaterialTheme.typography.titleLarge, color = colores.textoPrincipal)
                        if (amigo.nombreUsuario.isNotBlank()) Text("@${amigo.nombreUsuario}", style = MaterialTheme.typography.labelMedium, color = colores.primario)
                        amigo.edadVisible?.let { edad -> Text(loreTexto("$edad años", "$edad years old"), style = MaterialTheme.typography.labelSmall, color = colores.textoSecundario) }
                    }
                    IconButton(onClick = onCerrar) { Icon(LoreIcons.Cerrar, loreTexto("Cerrar", "Close")) }
                }

                val ubicacion = listOf(amigo.ciudad, amigo.pais).filter { it.isNotBlank() }.joinToString(", ")
                val estudios = listOf(amigo.carrera, amigo.institucion).filter { it.isNotBlank() }.joinToString(" · ")
                if (ubicacion.isNotBlank() || estudios.isNotBlank()) {
                    Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), color = colores.fondo, border = BorderStroke(1.dp, colores.borde)) {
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
                    Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), color = colores.primarioSuave, border = BorderStroke(1.dp, colores.primario.copy(alpha = 0.35f))) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                loreTexto("Nivel ${amigo.nivelActual} · ${amigo.tituloHeroe.ifBlank { "Aventurero" }}", "Level ${amigo.nivelActual} · ${amigo.tituloHeroe.ifBlank { "Adventurer" }}"),
                                style = MaterialTheme.typography.titleSmall,
                                color = colores.primario
                            )
                            Text(
                                loreTexto("${amigo.xpTotal} XP · Racha: ${amigo.rachaDias} días · Misiones: ${amigo.misionesCompletadas}/${amigo.totalMisiones}", "${amigo.xpTotal} XP · Streak: ${amigo.rachaDias} days · Quests: ${amigo.misionesCompletadas}/${amigo.totalMisiones}"),
                                style = MaterialTheme.typography.bodySmall,
                                color = colores.textoPrincipal
                            )
                        }
                    }
                }

                if (amigo.asignaturas.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(loreTexto("Asignaturas", "Subjects"), style = MaterialTheme.typography.titleSmall, color = colores.textoPrincipal)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(amigo.asignaturas) { ramo ->
                                Surface(shape = RoundedCornerShape(8.dp), color = colores.primarioSuave) {
                                    Text(ramo, style = MaterialTheme.typography.labelSmall, color = colores.primario, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                }
                            }
                        }
                    }
                }

                if (amigo.trofeosObtenidos.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(loreTexto("Trofeos obtenidos (${amigo.trofeosObtenidos.size})", "Earned trophies (${amigo.trofeosObtenidos.size})"), style = MaterialTheme.typography.titleSmall, color = colores.textoPrincipal)
                        amigo.trofeosObtenidos.take(6).forEach { trofeo ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(LoreIcons.Trofeo, null, tint = colores.acentoOro, modifier = Modifier.size(16.dp))
                                Text("${trofeo.titulo} (${trofeo.rango})", style = MaterialTheme.typography.bodySmall, color = colores.textoPrincipal)
                            }
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (esAmigo) {
                        Button(
                            onClick = onChatear,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = colores.primario, contentColor = colores.sobrePrimario),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(LoreIcons.Chat, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(loreTexto("Mensaje", "Message"))
                        }
                        OutlinedButton(onClick = onEliminar, shape = RoundedCornerShape(10.dp), border = BorderStroke(grosorBorde, colores.error), modifier = Modifier.weight(0.9f)) {
                            Icon(LoreIcons.QuitarAmigo, null, tint = colores.error, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(loreTexto("Eliminar", "Remove"), color = colores.error)
                        }
                    } else {
                        Button(onClick = onAgregar, shape = RoundedCornerShape(10.dp), colors = ButtonDefaults.buttonColors(containerColor = colores.primario, contentColor = colores.sobrePrimario), modifier = Modifier.weight(1f)) {
                            Icon(LoreIcons.AgregarAmigo, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(loreTexto("Agregar Amigo", "Add Friend"))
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
    val grosorBorde = colores.bordeGrosorDp.dp
    val feedback = LocalLoreFeedback.current
    val listState = rememberLazyListState()

    var textoMensaje by remember { mutableStateOf("") }

    LaunchedEffect(gremioState.mensajesChatActivo.size) {
        if (gremioState.mensajesChatActivo.isNotEmpty()) {
            listState.animateScrollToItem(gremioState.mensajesChatActivo.lastIndex)
        }
    }

    FondoPergaminoLore {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                Column {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = colores.superficie, titleContentColor = colores.textoPrincipal),
                        navigationIcon = {
                            IconButton(onClick = onVolver) {
                                Icon(LoreIcons.Volver, loreTexto("Volver", "Back"), tint = colores.primario)
                            }
                        },
                        title = {
                            Row(
                                modifier = Modifier.clickable(onClick = onVerPerfilAmigo),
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
                    HorizontalDivider(thickness = grosorBorde, color = colores.borde)
                }
            },
            bottomBar = {
                Surface(color = colores.superficie, shadowElevation = 8.dp) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        HorizontalDivider(thickness = grosorBorde, color = colores.borde)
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
                                shape = RoundedCornerShape(14.dp),
                                colors = loreTextFieldColors(),
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    val limpio = textoMensaje.trim()
                                    if (limpio.isNotBlank()) {
                                        feedback.feedbackEvento(EfectoSonidoLore.CLIC_BOTON, PatronHapticoLore.LIGERO, 0.6f)
                                        onEnviarMensaje(limpio)
                                        textoMensaje = ""
                                    }
                                },
                                enabled = textoMensaje.trim().isNotBlank() && !gremioState.enviandoMensaje && amigoUid.isNotBlank(),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = colores.primario, contentColor = colores.sobrePrimario),
                                contentPadding = PaddingValues(14.dp),
                                modifier = Modifier.size(52.dp)
                            ) {
                                Icon(LoreIcons.Enviar, loreTexto("Enviar", "Send"))
                            }
                        }
                    }
                }
            }
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 14.dp)
            ) {
                when {
                    gremioState.cargandoMensajes -> {
                        CircularProgressIndicator(color = colores.primario, modifier = Modifier.align(Alignment.Center))
                    }
                    gremioState.mensajesChatActivo.isEmpty() -> {
                        Column(
                            modifier = Modifier.align(Alignment.Center).padding(24.dp),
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
                                    esPropio = mensaje.autorUid == uidPropio
                                )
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
    esPropio: Boolean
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
            color = if (esPropio) colores.primario else colores.superficie,
            border = BorderStroke(1.dp, if (esPropio) colores.acentoOro else colores.borde)
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = mensaje.texto,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (esPropio) colores.sobrePrimario else colores.textoPrincipal
                )
                Text(
                    text = formatearMarcaTiempo(mensaje.enviadoEn),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (esPropio) colores.acentoOro else colores.textoSecundario,
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }
    }
}
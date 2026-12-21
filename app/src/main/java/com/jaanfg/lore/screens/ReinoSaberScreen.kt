package com.jaanfg.lore.screens

import android.content.Intent
import android.content.pm.ApplicationInfo
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.LocalLibrary
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.jaanfg.lore.audio.AmbienteEstudioLore
import com.jaanfg.lore.audio.EfectoSonidoLore
import com.jaanfg.lore.audio.LocalLoreFeedback
import com.jaanfg.lore.audio.PatronHapticoLore
import com.jaanfg.lore.audio.SonidoAmbientalPlayer
import com.jaanfg.lore.components.SelectorPaletaWrappedCard
import com.jaanfg.lore.model.ContextoPaywallPro
import com.jaanfg.lore.model.DatosLoreWrapped
import com.jaanfg.lore.model.PaletaLoreWrapped
import com.jaanfg.lore.model.ParticipanteLiga
import com.jaanfg.lore.nfc.EventoLecturaNfc
import com.jaanfg.lore.nfc.NfcLoreHelper
import com.jaanfg.lore.ui.theme.*
import com.jaanfg.lore.util.OcrEscanerHelper.encontrarActivity
import com.jaanfg.lore.viewmodel.EnfoqueAvanzadoUiState
import com.jaanfg.lore.viewmodel.ReinoSaberUiState
import java.util.Locale

private enum class PestanaReinoSaber {
    LIGA,
    JEFE_MUNDIAL,
    EN_VIVO,
    WRAPPED
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReinoSaberScreen(
    uiState: ReinoSaberUiState,
    enfoqueState: EnfoqueAvanzadoUiState = EnfoqueAvanzadoUiState(),
    asignaturasCursando: List<String> = emptyList(),
    uidPropio: String,
    datosWrapped: DatosLoreWrapped,
    pestanaInicialEnVivo: Boolean = false,
    onEnviarToqueRacha: (ParticipanteLiga) -> Unit,
    onAtacarJefeMundial: () -> Unit,
    onReclamarBotinJefe: () -> Unit,
    onCompartirWrapped: () -> Unit,
    onSeleccionarPaletaWrapped: (PaletaLoreWrapped) -> Unit = {},
    onAbrirPaywall: (ContextoPaywallPro) -> Unit = {},
    onRefrescarCapacidades: () -> Unit = {},
    onCambiarCompartirPresencia: (Boolean) -> Unit = {},
    onCambiarEscudoReal: (Boolean) -> Unit = {},
    onIniciarBloqueVivo: (titulo: String, asignatura: String, duracionSeg: Int) -> Unit = { _, _, _ -> },
    onDetenerBloqueVivo: () -> Unit = {},
    onIniciarVincularLlaveNfc: () -> Unit = {},
    onActivarEscuchaNfc: () -> Unit = {},
    onAlternarAnfitrionPartyRaid: (Boolean) -> Unit = {},
    onDesvincularLlaveNfc: () -> Unit = {},
    onCancelarEscuchaNfc: () -> Unit = {},
    onEventoNfcDetectado: (EventoLecturaNfc, String) -> Unit = { _, _ -> },
    onLimpiarMensajes: () -> Unit,
    onVolver: () -> Unit
) {
    val colores = LocalLoreColors.current
    val planLore = LocalLorePlan.current
    val esPro = planLore.esPro
    val bordeSutil = colores.bordeSutilDp.dp
    val bordeDestacado = colores.bordeDestacadoDp.dp
    val feedback = LocalLoreFeedback.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val ambienteActivo by SonidoAmbientalPlayer.ambienteActivo.collectAsState()

    var pestanaActiva by remember(pestanaInicialEnVivo) {
        mutableStateOf(
            if (pestanaInicialEnVivo) PestanaReinoSaber.EN_VIVO else PestanaReinoSaber.LIGA
        )
    }
    var asignaturaSeleccionada by remember(asignaturasCursando) {
        mutableStateOf(asignaturasCursando.firstOrNull().orEmpty())
    }

    LaunchedEffect(esPro) {
        if (!esPro && ambienteActivo != AmbienteEstudioLore.SILENCIO) {
            SonidoAmbientalPlayer.detener()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onRefrescarCapacidades()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val onEventoNfcActual by rememberUpdatedState(onEventoNfcDetectado)
    val asignaturaActual by rememberUpdatedState(asignaturaSeleccionada)
    DisposableEffect(enfoqueState.lectorNfcActivo, context) {
        val activity = context.encontrarActivity()
        if (enfoqueState.lectorNfcActivo && activity != null) {
            NfcLoreHelper.activarModoLector(activity) { evento ->
                activity.runOnUiThread {
                    onEventoNfcActual(evento, asignaturaActual)
                }
            }
        }
        onDispose {
            if (activity != null) {
                NfcLoreHelper.desactivarModoLector(activity)
            }
        }
    }

    val mensajeFeedback = uiState.mensajeFeedback ?: enfoqueState.mensajeFeedback
    val mensajeError = uiState.mensajeError ?: enfoqueState.mensajeError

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
                                Icon(LoreIcons.Trofeo, null, tint = colores.acentoOro, modifier = Modifier.size(22.dp))
                                Text(
                                    text = loreTexto("El Reino del Saber", "Realm of Lore"),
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
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(13.dp),
                    color = colores.superficieSutil,
                    border = BorderStroke(bordeSutil, colores.borde)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        listOf(
                            PestanaReinoSaber.LIGA to loreTexto("Liga", "League"),
                            PestanaReinoSaber.JEFE_MUNDIAL to loreTexto("Jefe", "Boss"),
                            PestanaReinoSaber.EN_VIVO to loreTexto("En Vivo", "Live"),
                            PestanaReinoSaber.WRAPPED to loreTexto("Wrapped", "Wrapped")
                        ).forEach { (tab, etiqueta) ->
                            val seleccionada = pestanaActiva == tab
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (seleccionada) colores.primarioHero else Color.Transparent)
                                    .then(
                                        if (seleccionada) Modifier.border(1.dp, colores.acentoOro, RoundedCornerShape(10.dp))
                                        else Modifier
                                    )
                                    .clickable {
                                        feedback.vibrar(PatronHapticoLore.LIGERO)
                                        pestanaActiva = tab
                                    }
                                    .padding(vertical = 9.dp, horizontal = 3.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = etiqueta,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (seleccionada) FontWeight.Bold else FontWeight.Medium,
                                    color = if (seleccionada) colores.sobrePrimarioHero else colores.textoSecundario,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                if (mensajeFeedback != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = colores.exitoSuave,
                        border = BorderStroke(bordeDestacado, colores.exito)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(LoreIcons.Completado, null, tint = colores.exito, modifier = Modifier.size(18.dp))
                            Text(
                                text = mensajeFeedback,
                                style = MaterialTheme.typography.labelMedium,
                                color = colores.exito,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = onLimpiarMensajes, modifier = Modifier.size(24.dp)) {
                                Icon(LoreIcons.Cerrar, null, tint = colores.exito, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                if (mensajeError != null) {
                    AvisoEstadoLore(mensaje = mensajeError, esError = true)
                }

                when (pestanaActiva) {
                    PestanaReinoSaber.LIGA -> {
                        SeccionLigaSemanal(
                            uiState = uiState,
                            onEnviarToque = { amigo ->
                                feedback.feedbackEvento(EfectoSonidoLore.CLIC_BOTON, PatronHapticoLore.EXITO, 0.7f)
                                onEnviarToqueRacha(amigo)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    PestanaReinoSaber.JEFE_MUNDIAL -> {
                        SeccionJefeMundial(
                            uiState = uiState,
                            uidPropio = uidPropio,
                            onAtacar = {
                                feedback.feedbackEvento(EfectoSonidoLore.GOLPE_JEFE, PatronHapticoLore.IMPACTO)
                                onAtacarJefeMundial()
                            },
                            onReclamarBotin = {
                                feedback.feedbackEvento(EfectoSonidoLore.COFRE_ABRIR, PatronHapticoLore.EXITO)
                                onReclamarBotinJefe()
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    PestanaReinoSaber.EN_VIVO -> {
                        SeccionEnfoqueVivoYNfc(
                            enfoqueState = enfoqueState,
                            esPro = esPro,
                            ambienteActivo = ambienteActivo,
                            asignaturasCursando = asignaturasCursando,
                            asignaturaSeleccionada = asignaturaSeleccionada,
                            onSeleccionarAsignatura = { asignaturaSeleccionada = it },
                            onSeleccionarAmbiente = { ambiente ->
                                feedback.vibrar(PatronHapticoLore.LIGERO)
                                if (ambiente != AmbienteEstudioLore.SILENCIO && !esPro) {
                                    onAbrirPaywall(ContextoPaywallPro.MODO_ESCUDO)
                                } else {
                                    SonidoAmbientalPlayer.seleccionarAmbiente(ambiente)
                                }
                            },
                            onCambiarCompartirPresencia = onCambiarCompartirPresencia,
                            onCambiarEscudoReal = { activar ->
                                if (activar && !esPro) {
                                    onAbrirPaywall(ContextoPaywallPro.MODO_ESCUDO)
                                } else {
                                    onCambiarEscudoReal(activar)
                                }
                            },
                            onIniciarBloque = { titulo, duracionSeg ->
                                feedback.feedbackEvento(EfectoSonidoLore.CLIC_BOTON, PatronHapticoLore.IMPACTO, 0.7f)
                                onIniciarBloqueVivo(titulo, asignaturaSeleccionada, duracionSeg)
                            },
                            onDetenerBloque = {
                                feedback.vibrar(PatronHapticoLore.ERROR)
                                SonidoAmbientalPlayer.detener()
                                onDetenerBloqueVivo()
                            },
                            onIniciarVincularLlaveNfc = onIniciarVincularLlaveNfc,
                            onActivarEscuchaNfc = onActivarEscuchaNfc,
                            onAlternarAnfitrionPartyRaid = onAlternarAnfitrionPartyRaid,
                            onDesvincularLlaveNfc = onDesvincularLlaveNfc,
                            onCancelarEscuchaNfc = onCancelarEscuchaNfc,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    PestanaReinoSaber.WRAPPED -> {
                        SeccionLoreWrapped(
                            datos = datosWrapped,
                            paletaSeleccionada = uiState.paletaWrappedSeleccionada,
                            esPro = esPro,
                            generando = uiState.generandoWrapped,
                            onSeleccionarPaleta = onSeleccionarPaletaWrapped,
                            onAbrirPaywall = onAbrirPaywall,
                            onCompartir = {
                                feedback.feedbackEvento(EfectoSonidoLore.TROFEO, PatronHapticoLore.EXITO, 0.75f)
                                onCompartirWrapped()
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SeccionEnfoqueVivoYNfc(
    enfoqueState: EnfoqueAvanzadoUiState,
    esPro: Boolean,
    ambienteActivo: AmbienteEstudioLore,
    asignaturasCursando: List<String>,
    asignaturaSeleccionada: String,
    onSeleccionarAsignatura: (String) -> Unit,
    onSeleccionarAmbiente: (AmbienteEstudioLore) -> Unit,
    onCambiarCompartirPresencia: (Boolean) -> Unit,
    onCambiarEscudoReal: (Boolean) -> Unit,
    onIniciarBloque: (titulo: String, duracionSeg: Int) -> Unit,
    onDetenerBloque: () -> Unit,
    onIniciarVincularLlaveNfc: () -> Unit,
    onActivarEscuchaNfc: () -> Unit,
    onAlternarAnfitrionPartyRaid: (Boolean) -> Unit,
    onDesvincularLlaveNfc: () -> Unit,
    onCancelarEscuchaNfc: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colores = LocalLoreColors.current
    val bordeSutil = colores.bordeSutilDp.dp
    val bordeDestacado = colores.bordeDestacadoDp.dp
    val context = LocalContext.current
    val esDebug = remember(context) {
        (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
    }
    val srv = enfoqueState.servicio

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (srv.activo) colores.primarioHero else colores.superficie
            ),
            border = BorderStroke(
                width = if (srv.activo) bordeDestacado else bordeSutil,
                color = if (srv.activo) colores.acentoOro else colores.borde
            )
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = LoreIcons.Temporizador,
                            contentDescription = null,
                            tint = if (srv.activo) colores.acentoOro else colores.primario
                        )
                        Text(
                            text = loreTexto("Enfoque en Vivo", "Live Lockscreen Focus"),
                            style = MaterialTheme.typography.titleMedium,
                            color = if (srv.activo) colores.sobrePrimarioHero else colores.textoPrincipal
                        )
                    }
                    if (srv.activo && srv.escudoRealActivo) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = colores.acentoOro.copy(alpha = 0.24f),
                            border = BorderStroke(1.dp, colores.acentoOro)
                        ) {
                            Text(
                                text = loreTexto("Escudo Real", "DND Shield"),
                                style = MaterialTheme.typography.labelSmall,
                                color = colores.acentoOro,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                if (srv.activo) {
                    val tiempo = String.format(
                        Locale.US,
                        "%02d:%02d",
                        srv.segundosRestantes / 60,
                        srv.segundosRestantes % 60
                    )
                    Text(
                        text = tiempo,
                        style = MaterialTheme.typography.displaySmall.conNumerosTabulares(),
                        fontWeight = FontWeight.ExtraBold,
                        color = colores.acentoOro,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = if (srv.esPartyRaid && srv.companeroRaid.isNotBlank()) {
                            loreTexto("Party Raid activa con ${srv.companeroRaid}", "Party Raid active with ${srv.companeroRaid}")
                        } else {
                            listOf(srv.titulo, srv.asignatura.takeIf { it.isNotBlank() })
                                .filterNotNull()
                                .joinToString(" · ")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colores.sobrePrimarioHero.copy(alpha = 0.88f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    BarraProgresoLore(
                        progreso = srv.progreso,
                        alto = 9.dp,
                        colorIndicador = colores.acentoOro,
                        colorRiel = colores.sobrePrimarioHero.copy(alpha = 0.22f)
                    )
                    Text(
                        text = loreTexto(
                            "Visible en tu pantalla de bloqueo aunque salgas de Lore.",
                            "Visible on your lock screen even if you leave Lore."
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = colores.sobrePrimarioHero.copy(alpha = 0.80f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = onDetenerBloque,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.5.dp, colores.acentoOro),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Stop, null, tint = colores.acentoOro, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(loreTexto("Detener sesión", "Stop session"), color = colores.sobrePrimarioHero)
                    }
                } else {
                    Text(
                        text = loreTexto(
                            "Corre en segundo plano con barra en tiempo real en la pantalla de bloqueo y silencia distracciones con Escudo Real.",
                            "Runs in the background with a live lockscreen bar and silences distractions with Royal Shield."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = colores.textoSecundario
                    )

                    if (asignaturasCursando.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(asignaturasCursando, key = { it }) { ramo ->
                                val activo = asignaturaSeleccionada == ramo
                                FilterChip(
                                    selected = activo,
                                    onClick = { onSeleccionarAsignatura(ramo) },
                                    label = {
                                        Text(
                                            text = ramo,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = colores.superficieSutil,
                                        labelColor = colores.textoPrincipal,
                                        selectedContainerColor = colores.primarioHero,
                                        selectedLabelColor = colores.sobrePrimarioHero
                                    )
                                )
                            }
                        }
                    }

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = colores.superficieSutil,
                        border = BorderStroke(
                            width = if (!esPro) 1.dp else bordeSutil,
                            color = if (!esPro) colores.acentoOro.copy(alpha = 0.7f) else colores.borde
                        )
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (esPro) Icons.Rounded.DoNotDisturbOn else Icons.Rounded.WorkspacePremium,
                                contentDescription = null,
                                tint = if (esPro) colores.primario else colores.acentoOro,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = loreTexto("Modo Escudo Real", "Royal Shield (DND)"),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colores.textoPrincipal
                                    )
                                    if (!esPro) {
                                        Surface(
                                            shape = RoundedCornerShape(5.dp),
                                            color = colores.acentoOro
                                        ) {
                                            Text(
                                                text = "PRO",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = colores.sobreAcentoOro,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = when {
                                        !esPro -> loreTexto(
                                            "Exclusivo Lore Pro: silencia alertas automáticamente al estudiar.",
                                            "Lore Pro feature: auto-silence alerts while studying."
                                        )
                                        enfoqueState.permisoEscudoRealConcedido -> loreTexto(
                                            "Silencia notificaciones al estudiar y restaura al terminar.",
                                            "Silences alerts while studying and restores afterward."
                                        )
                                        else -> loreTexto(
                                            "Requiere permiso de No Molestar en Ajustes.",
                                            "Requires Do Not Disturb access in Settings."
                                        )
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colores.textoSecundario
                                )
                            }
                            Switch(
                                checked = esPro && enfoqueState.usarEscudoRealDnd,
                                onCheckedChange = onCambiarEscudoReal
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
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Groups, null, tint = colores.exito, modifier = Modifier.size(20.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = loreTexto("Presencia en vivo (Body Doubling)", "Live Study Presence"),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colores.textoPrincipal
                                )
                                Text(
                                    text = loreTexto("Muestra a otros que estás estudiando en este momento.", "Show others that you are studying right now."),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colores.textoSecundario
                                )
                            }
                            Switch(
                                checked = enfoqueState.compartirPresenciaVivo,
                                onCheckedChange = onCambiarCompartirPresencia
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onIniciarBloque("Enfoque Estándar (25 min)", 25 * 60) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colores.primarioHero,
                                contentColor = colores.sobrePrimarioHero
                            ),
                            border = BorderStroke(1.dp, colores.acentoOro),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("25 min", style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = { onIniciarBloque("Enfoque Profundo (50 min)", 50 * 60) },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(bordeDestacado, colores.primario),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("50 min", style = MaterialTheme.typography.labelLarge, color = colores.primario)
                        }
                    }

                    if (esDebug) {
                        TextButton(
                            onClick = { onIniciarBloque("Bloque Prueba (15 seg)", 15) },
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Text(
                                text = loreTexto("Prueba rápida (15 seg · Debug)", "Quick test (15 sec · Debug)"),
                                style = MaterialTheme.typography.labelSmall,
                                color = colores.primario
                            )
                        }
                    }
                }
            }
        }

        // Sonidos Ambientales de Estudio (Lluvia / Biblioteca · Exclusivo Lore Pro)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = colores.superficie),
            border = BorderStroke(
                width = if (ambienteActivo != AmbienteEstudioLore.SILENCIO) bordeDestacado else bordeSutil,
                color = if (ambienteActivo != AmbienteEstudioLore.SILENCIO) colores.acentoOro else colores.borde
            )
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Headphones,
                            contentDescription = null,
                            tint = if (esPro) colores.primario else colores.acentoOro,
                            modifier = Modifier.size(19.dp)
                        )
                        Text(
                            text = loreTexto("Ambiente de estudio", "Study Ambience"),
                            style = MaterialTheme.typography.titleSmall,
                            color = colores.textoPrincipal
                        )
                    }
                    if (!esPro) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = colores.acentoOro
                        ) {
                            Text(
                                text = "LORE PRO",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = colores.sobreAcentoOro,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AmbienteEstudioLore.entries.forEach { ambiente ->
                        val bloqueado = ambiente != AmbienteEstudioLore.SILENCIO && !esPro
                        val seleccionado = ambienteActivo == ambiente && !bloqueado
                        val icono = when (ambiente) {
                            AmbienteEstudioLore.SILENCIO -> Icons.Rounded.VolumeOff
                            AmbienteEstudioLore.LLUVIA -> Icons.Rounded.WaterDrop
                            AmbienteEstudioLore.BIBLIOTECA -> Icons.Rounded.LocalLibrary
                        }

                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(11.dp))
                                .clickable { onSeleccionarAmbiente(ambiente) },
                            shape = RoundedCornerShape(11.dp),
                            color = if (seleccionado) colores.primarioHero else colores.superficieSutil,
                            border = BorderStroke(
                                width = if (seleccionado) 1.5.dp else bordeSutil,
                                color = if (seleccionado) colores.acentoOro else colores.borde
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 9.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (bloqueado) Icons.Rounded.Lock else icono,
                                    contentDescription = null,
                                    tint = when {
                                        seleccionado -> colores.acentoOro
                                        bloqueado -> colores.acentoOro
                                        else -> colores.primario
                                    },
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = loreTexto(ambiente.tituloEs, ambiente.tituloEn),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (seleccionado) FontWeight.Bold else FontWeight.Medium,
                                    color = if (seleccionado) colores.sobrePrimarioHero else colores.textoPrincipal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }

        // Presencia en Vivo (Body Doubling)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = colores.superficie),
            border = BorderStroke(bordeSutil, colores.borde)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(if (enfoqueState.companerosEnVivo.isNotEmpty()) colores.exito else colores.textoSecundario)
                        )
                        Text(
                            text = loreTexto("Estudiando ahora mismo", "Studying right now"),
                            style = MaterialTheme.typography.titleSmall,
                            color = colores.textoPrincipal
                        )
                    }
                    Text(
                        text = "${enfoqueState.companerosEnVivo.size}",
                        style = MaterialTheme.typography.labelLarge.conNumerosTabulares(),
                        color = colores.exito
                    )
                }

                if (enfoqueState.companerosEnVivo.isEmpty()) {
                    Text(
                        text = loreTexto(
                            "Nadie está en sesión en este momento. Inicia un bloque para encender la sala.",
                            "Nobody is in a live session right now. Start a block to light up the room."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = colores.textoSecundario
                    )
                } else {
                    enfoqueState.companerosEnVivo.take(6).forEach { persona ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AvatarCircularLore(
                                avatarModel = null,
                                iniciales = persona.iniciales,
                                tamano = 34.dp,
                                colorBorde = colores.exito,
                                fondoIniciales = colores.exitoSuave,
                                colorIniciales = colores.exito
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = persona.nombreVisible,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colores.textoPrincipal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${persona.asignatura} · ${persona.tituloBloque}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colores.textoSecundario,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Capa NFC Opcional
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = colores.superficie),
            border = BorderStroke(
                width = if (enfoqueState.lectorNfcActivo || enfoqueState.modoAnfitrionPartyRaid) bordeDestacado else bordeSutil,
                color = if (enfoqueState.lectorNfcActivo || enfoqueState.modoAnfitrionPartyRaid) colores.acentoOro else colores.borde
            )
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Nfc, null, tint = colores.primario)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = loreTexto("Rituales", "Rituals"),
                            style = MaterialTheme.typography.titleSmall,
                            color = colores.textoPrincipal
                        )
                        Text(
                            text = loreTexto("Llave de Mazmorra y Party Raid por contacto", "Dungeon Key & HCE Party Raid"),
                            style = MaterialTheme.typography.labelSmall,
                            color = colores.textoSecundario
                        )
                    }
                }

                when {
                    !enfoqueState.soportaNfc -> {
                        Text(
                            text = loreTexto(
                                "Este dispositivo no cuenta con chip NFC. Todas las funciones de enfoque y raids siguen disponibles sin NFC.",
                                "This device does not have NFC hardware. All focus and raid features remain available without NFC."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = colores.textoSecundario
                        )
                    }

                    !enfoqueState.nfcEncendido -> {
                        Text(
                            text = loreTexto("Activa el NFC del teléfono para usar etiquetas físicas o Party Raid.", "Turn on phone NFC to use tags or Party Raid."),
                            style = MaterialTheme.typography.bodySmall,
                            color = colores.textoSecundario
                        )
                        OutlinedButton(
                            onClick = {
                                runCatching { context.startActivity(Intent(Settings.ACTION_NFC_SETTINGS)) }
                            },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(bordeDestacado, colores.primario)
                        ) {
                            Icon(Icons.Rounded.Settings, null, tint = colores.primario, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(loreTexto("Abrir ajustes NFC", "Open NFC Settings"), color = colores.primario)
                        }
                    }

                    else -> {
                        if (enfoqueState.tagLlaveMazmorra.isNotBlank()) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                color = colores.acentoOroSuave,
                                border = BorderStroke(1.dp, colores.acentoOro)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(LoreIcons.Llave, null, tint = colores.acentoOro, modifier = Modifier.size(16.dp))
                                        Text(
                                            text = loreTexto(
                                                "Llave vinculada (${enfoqueState.tagLlaveMazmorra.take(11)})",
                                                "Key linked (${enfoqueState.tagLlaveMazmorra.take(11)})"
                                            ),
                                            style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                                            color = colores.textoPrincipal
                                        )
                                    }
                                    TextButton(onClick = onDesvincularLlaveNfc, contentPadding = PaddingValues(horizontal = 6.dp)) {
                                        Text(loreTexto("Quitar", "Unlink"), style = MaterialTheme.typography.labelSmall, color = colores.error)
                                    }
                                }
                            }
                        }

                        if (enfoqueState.lectorNfcActivo) {
                            AvisoEstadoLore(
                                mensaje = if (enfoqueState.esperandoVincularLlave) {
                                    loreTexto("Escuchando NFC... acerca tu sticker o tarjeta para guardarla.", "Listening for NFC... tap your tag to link it.")
                                } else {
                                    loreTexto("Escuchando NFC... acerca tu Llave de Mazmorra o el celular de tu amigo.", "Listening for NFC... tap your Dungeon Key or friend's phone.")
                                },
                                esError = false
                            )
                            TextButton(
                                onClick = onCancelarEscuchaNfc,
                                modifier = Modifier.align(Alignment.End)
                            ) {
                                Text(loreTexto("Cancelar escucha", "Stop listening"), color = colores.textoSecundario)
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onIniciarVincularLlaveNfc,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.2.dp, colores.primario),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(LoreIcons.Llave, null, tint = colores.primario, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (enfoqueState.tagLlaveMazmorra.isBlank()) loreTexto("Vincular Llave", "Link Key") else loreTexto("Cambiar Llave", "Change Key"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colores.primario,
                                        maxLines = 1
                                    )
                                }
                                Button(
                                    onClick = onActivarEscuchaNfc,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colores.primarioHero,
                                        contentColor = colores.sobrePrimarioHero
                                    ),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Nfc, null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(loreTexto("Leer NFC", "Scan NFC"), style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                }
                            }
                        }

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = colores.superficieSutil,
                            border = BorderStroke(bordeSutil, colores.borde)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = loreTexto("Anfitrión Party Raid (HCE)", "Host Party Raid (HCE)"),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colores.textoPrincipal
                                    )
                                    Text(
                                        text = loreTexto(
                                            "Emite tu invitación por NFC para que un amigo toque tu teléfono y estudien juntos.",
                                            "Broadcasts your NFC invite so a friend can tap your phone to start a co-op session."
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colores.textoSecundario
                                    )
                                }
                                Switch(
                                    checked = enfoqueState.modoAnfitrionPartyRaid,
                                    onCheckedChange = onAlternarAnfitrionPartyRaid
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
private fun SeccionLigaSemanal(
    uiState: ReinoSaberUiState,
    onEnviarToque: (ParticipanteLiga) -> Unit,
    modifier: Modifier = Modifier
) {
    val colores = LocalLoreColors.current
    val bordeSutil = colores.bordeSutilDp.dp
    val bordeDestacado = colores.bordeDestacadoDp.dp
    val colorDivision = Color(uiState.divisionActual.colorHex)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = colores.primarioHero),
            border = BorderStroke(bordeDestacado, colorDivision)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = colorDivision.copy(alpha = 0.22f),
                    border = BorderStroke(1.5.dp, colorDivision)
                ) {
                    Icon(
                        imageVector = LoreIcons.Trofeo,
                        contentDescription = null,
                        tint = colorDivision,
                        modifier = Modifier.padding(10.dp).size(24.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = loreTexto(uiState.divisionActual.tituloEs, uiState.divisionActual.tituloEn),
                            style = MaterialTheme.typography.titleMedium,
                            color = colores.sobrePrimarioHero
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = colorDivision.copy(alpha = 0.22f)
                        ) {
                            Text(
                                text = uiState.claveSemanaLiga,
                                style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                                color = colorDivision,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = loreTexto(
                            "Ranking estricto por XP ganada de lunes a domingo. Cada lunes reinicia el marcador.",
                            "Strict ranking by XP earned Monday to Sunday. Resets every Monday."
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = colores.sobrePrimarioHero.copy(alpha = 0.85f)
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            itemsIndexed(uiState.participantesLiga, key = { _, p -> p.uid }) { indice, participante ->
                val puesto = indice + 1
                val colorPuesto = when (puesto) {
                    1 -> colores.rangoOro
                    2 -> colores.rangoPlata
                    3 -> colores.rangoBronce
                    else -> colores.textoSecundario
                }
                val enviandoEste = uiState.enviandoToqueUid == participante.uid

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (participante.esUsuarioPropio) colores.primarioSuave else colores.superficie
                    ),
                    border = BorderStroke(
                        width = if (participante.esUsuarioPropio) bordeDestacado else bordeSutil,
                        color = if (participante.esUsuarioPropio) colores.acentoOro else colores.borde
                    )
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "#$puesto",
                            style = MaterialTheme.typography.titleMedium.conNumerosTabulares(),
                            fontWeight = FontWeight.ExtraBold,
                            color = colorPuesto,
                            modifier = Modifier.width(30.dp),
                            textAlign = TextAlign.Center
                        )

                        AvatarCircularLore(
                            avatarModel = participante.fotoUrl.takeIf { it.isNotBlank() },
                            iniciales = participante.iniciales,
                            tamano = 40.dp,
                            colorBorde = colorPuesto,
                            fondoIniciales = colores.primarioSuave,
                            colorIniciales = colores.primario
                        )

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (participante.esUsuarioPropio) {
                                    loreTexto("${participante.nombreVisible} (Tú)", "${participante.nombreVisible} (You)")
                                } else {
                                    participante.nombreVisible
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = colores.textoPrincipal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = loreTexto(
                                    "${participante.xpSemanal} XP sem · Nv. ${participante.nivel} · 🔥 ${participante.rachaDias}d",
                                    "${participante.xpSemanal} wk XP · Lv. ${participante.nivel} · 🔥 ${participante.rachaDias}d"
                                ),
                                style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                                fontWeight = FontWeight.SemiBold,
                                color = colores.primario
                            )
                        }

                        if (!participante.esUsuarioPropio) {
                            OutlinedButton(
                                onClick = { onEnviarToque(participante) },
                                enabled = !participante.toqueEnviadoHoy && !enviandoEste,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (participante.toqueEnviadoHoy) colores.borde else colores.acentoOro
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                if (enviandoEste) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp,
                                        color = colores.acentoOro
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.NotificationsActive,
                                        contentDescription = null,
                                        tint = if (participante.toqueEnviadoHoy) colores.textoSecundario else colores.acentoOro,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (participante.toqueEnviadoHoy) {
                                            loreTexto("Enviado", "Sent")
                                        } else {
                                            loreTexto("Toque", "Nudge")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (participante.toqueEnviadoHoy) colores.textoSecundario else colores.textoPrincipal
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
private fun SeccionJefeMundial(
    uiState: ReinoSaberUiState,
    uidPropio: String,
    onAtacar: () -> Unit,
    onReclamarBotin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colores = LocalLoreColors.current
    val bordeSutil = colores.bordeSutilDp.dp
    val bordeDestacado = colores.bordeDestacadoDp.dp
    val context = LocalContext.current
    val esDebug = remember(context) {
        (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
    }
    val jefe = uiState.jefeMundial
    val ventana = uiState.ventanaJefe
    val puedeAtacarPorHorario = ventana.activo || esDebug
    val miDano = jefe.danoPorUsuario[uidPropio] ?: 0
    val yaReclamo = uidPropio in jefe.recompensasReclamadasUids

    val topAtacantes = remember(jefe.danoPorUsuario, jefe.nombresParticipantes) {
        jefe.danoPorUsuario.entries
            .sortedByDescending { it.value }
            .take(8)
            .map { (uid, dano) -> (jefe.nombresParticipantes[uid] ?: "Aventurero") to dano }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = colores.primarioHero),
            border = BorderStroke(bordeDestacado, if (jefe.derrotado) colores.exito else colores.error)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = (if (jefe.derrotado) colores.exito else if (ventana.activo) colores.error else colores.acentoOro).copy(alpha = 0.25f),
                        border = BorderStroke(1.dp, if (jefe.derrotado) colores.exito else if (ventana.activo) colores.error else colores.acentoOro)
                    ) {
                        Text(
                            text = when {
                                jefe.derrotado -> loreTexto("DERROTADO", "DEFEATED")
                                ventana.activo -> loreTexto("ACTIVO · VIE–DOM", "LIVE · FRI–SUN")
                                else -> loreTexto("VIERNES A DOMINGO", "FRIDAY TO SUNDAY")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }

                    Text(
                        text = loreTexto("Ataques hoy: ${uiState.ataquesRestantesHoy}/${uiState.limiteAtaquesDiarios}", "Attacks left: ${uiState.ataquesRestantesHoy}/${uiState.limiteAtaquesDiarios}"),
                        style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                        color = colores.acentoOro
                    )
                }

                Text(
                    text = jefe.nombre,
                    style = MaterialTheme.typography.headlineSmall,
                    color = colores.sobrePrimarioHero
                )
                Text(
                    text = loreTexto(ventana.mensajeEstadoEs, ventana.mensajeEstadoEn),
                    style = MaterialTheme.typography.bodySmall,
                    color = colores.sobrePrimarioHero.copy(alpha = 0.88f)
                )

                // Título irrepetible de temporada
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = colores.acentoOro.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, colores.acentoOro.copy(alpha = 0.7f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WorkspacePremium,
                            contentDescription = null,
                            tint = colores.acentoOro,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = loreTexto("TÍTULO IRREPETIBLE DE TEMPORADA", "EXCLUSIVE SEASON TITLE"),
                                style = MaterialTheme.typography.labelSmall,
                                color = colores.acentoOro,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = loreTexto(ventana.tituloTemporadaEs, ventana.tituloTemporadaEn),
                                style = MaterialTheme.typography.labelLarge,
                                color = colores.sobrePrimarioHero
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = loreTexto("Vida del Jefe", "Boss HP"),
                        style = MaterialTheme.typography.labelMedium,
                        color = colores.acentoOro
                    )
                    Text(
                        text = "${jefe.vidaActual} / ${jefe.vidaMaxima} HP",
                        style = MaterialTheme.typography.labelLarge.conNumerosTabulares(),
                        color = colores.sobrePrimarioHero
                    )
                }

                BarraProgresoLore(
                    progreso = jefe.progresoVida,
                    alto = 12.dp,
                    colorIndicador = if (jefe.derrotado) colores.exito else colores.error,
                    colorRiel = colores.sobrePrimarioHero.copy(alpha = 0.22f)
                )

                Text(
                    text = loreTexto(
                        "Tu daño total esta semana: $miDano HP · Golpes del reino: ${jefe.ataquesTotales}",
                        "Your total damage this week: $miDano HP · Realm hits: ${jefe.ataquesTotales}"
                    ),
                    style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                    color = colores.sobrePrimarioHero.copy(alpha = 0.88f)
                )

                when {
                    jefe.derrotado && !yaReclamo && miDano > 0 -> {
                        Button(
                            onClick = onReclamarBotin,
                            enabled = !uiState.reclamandoBotinJefe,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colores.acentoOro,
                                contentColor = colores.sobreAcentoOro
                            ),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(LoreIcons.Cofre, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = loreTexto("Reclamar botín + Título exclusivo", "Claim loot + Exclusive Title"),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    jefe.derrotado && yaReclamo -> {
                        AvisoEstadoLore(
                            mensaje = loreTexto("Botín y título de temporada reclamados. ¡Gran trabajo en equipo!", "Season loot & title claimed. Great teamwork!"),
                            esError = false
                        )
                    }

                    !jefe.derrotado -> {
                        Button(
                            onClick = onAtacar,
                            enabled = !uiState.atacandoJefe && uiState.ataquesRestantesHoy > 0 && puedeAtacarPorHorario,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colores.error,
                                contentColor = Color.White
                            ),
                            border = BorderStroke(1.dp, colores.acentoOro),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            if (uiState.atacandoJefe) {
                                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(loreTexto("Atacando...", "Attacking..."), style = MaterialTheme.typography.labelLarge)
                            } else {
                                Icon(
                                    imageVector = if (puedeAtacarPorHorario) LoreIcons.EspadaRaid else Icons.Rounded.Lock,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = when {
                                        !ventana.activo && !esDebug -> loreTexto(
                                            "Abre el viernes (en ${ventana.horasRestantes}h)",
                                            "Opens Friday (in ${ventana.horasRestantes}h)"
                                        )
                                        uiState.ataquesRestantesHoy <= 0 -> loreTexto("Ataques diarios agotados", "No daily attacks left")
                                        !ventana.activo && esDebug -> loreTexto("Atacar Jefe (Prueba Debug)", "Attack Boss (Debug Test)")
                                        else -> loreTexto("Lanzar ataque cooperativo", "Launch co-op attack")
                                    },
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = colores.superficie),
            border = BorderStroke(bordeSutil, colores.borde)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = loreTexto("Héroes destacados del asedio", "Top Raid Heroes"),
                    style = MaterialTheme.typography.titleSmall,
                    color = colores.textoPrincipal
                )
                if (topAtacantes.isEmpty()) {
                    Text(
                        text = loreTexto("Sé el primero en golpear al Jefe Mundial esta semana.", "Be the first to strike the World Boss this week."),
                        style = MaterialTheme.typography.bodySmall,
                        color = colores.textoSecundario
                    )
                } else {
                    topAtacantes.forEachIndexed { idx, (nombre, dano) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${idx + 1}. $nombre",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colores.textoPrincipal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "$dano HP",
                                style = MaterialTheme.typography.labelLarge.conNumerosTabulares(),
                                color = colores.error
                            )
                        }
                        if (idx < topAtacantes.lastIndex) {
                            HorizontalDivider(color = colores.borde.copy(alpha = 0.5f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SeccionLoreWrapped(
    datos: DatosLoreWrapped,
    paletaSeleccionada: PaletaLoreWrapped,
    esPro: Boolean,
    generando: Boolean,
    onSeleccionarPaleta: (PaletaLoreWrapped) -> Unit,
    onAbrirPaywall: (ContextoPaywallPro) -> Unit,
    onCompartir: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colores = LocalLoreColors.current
    val bordeDestacado = colores.bordeDestacadoDp.dp
    val paletaEfectiva = if (esPro || !paletaSeleccionada.soloPro) {
        paletaSeleccionada
    } else {
        PaletaLoreWrapped.PERGAMINO_CLASICO
    }
    val fondoSup = Color(paletaEfectiva.fondoSuperiorHex)
    val fondoInf = Color(paletaEfectiva.fondoInferiorHex)
    val acentoPaleta = Color(paletaEfectiva.acentoHex)
    val textoPaleta = Color(paletaEfectiva.textoPrincipalHex)
    val textoSecPaleta = Color(paletaEfectiva.textoSecundarioHex)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Brush.verticalGradient(listOf(fondoSup, fondoInf)))
                .border(bordeDestacado, acentoPaleta, RoundedCornerShape(20.dp))
                .padding(20.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "LORE WRAPPED",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = acentoPaleta
                )
                Text(
                    text = if (esPro) {
                        "${datos.periodoTexto} · ${loreTexto(paletaEfectiva.tituloEs, paletaEfectiva.tituloEn)}"
                    } else {
                        datos.periodoTexto
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = textoSecPaleta
                )
                Text(
                    text = datos.nombreHeroe,
                    style = MaterialTheme.typography.headlineSmall,
                    color = textoPaleta,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "${loreTexto(datos.division.tituloEs, datos.division.tituloEn)} · Nivel ${datos.nivelActual}",
                    style = MaterialTheme.typography.labelLarge.conNumerosTabulares(),
                    color = Color(datos.division.colorHex)
                )

                HorizontalDivider(color = textoPaleta.copy(alpha = 0.16f))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    MetricaWrappedMini("${datos.xpTotal}", "XP", acentoPaleta, textoSecPaleta)
                    MetricaWrappedMini("${datos.rachaDias}d", loreTexto("Racha", "Streak"), Color(0xFFFF7043), textoSecPaleta)
                    MetricaWrappedMini("${datos.misionesCompletadas}", loreTexto("Misiones", "Quests"), colores.exito, textoSecPaleta)
                    MetricaWrappedMini("${datos.jefesDerrotados}", loreTexto("Jefes", "Bosses"), Color(0xFF6BA8E8), textoSecPaleta)
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(paletaEfectiva.tarjetaHex),
                    border = BorderStroke(1.dp, acentoPaleta.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = loreTexto("ASIGNATURA DESTACADA", "TOP SUBJECT"),
                            style = MaterialTheme.typography.labelSmall,
                            color = acentoPaleta
                        )
                        Text(
                            text = datos.ramoDestacado.ifBlank { loreTexto("Estudio Constante", "Steady Study") },
                            style = MaterialTheme.typography.titleSmall,
                            color = textoPaleta,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                if (!esPro) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = acentoPaleta.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, acentoPaleta.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = loreTexto("Hecho con Lore · Plan Gratis", "Made with Lore · Free Plan"),
                            style = MaterialTheme.typography.labelSmall,
                            color = acentoPaleta,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }

        SelectorPaletaWrappedCard(
            paletaSeleccionada = paletaSeleccionada,
            onSeleccionarPaleta = onSeleccionarPaleta,
            onAbrirPaywallWrapped = onAbrirPaywall
        )

        Button(
            onClick = onCompartir,
            enabled = !generando,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = colores.acentoOro,
                contentColor = colores.sobreAcentoOro
            ),
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) {
            if (generando) {
                CircularProgressIndicator(color = colores.sobreAcentoOro, strokeWidth = 2.5.dp, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(loreTexto("Generando imagen...", "Generating card..."), style = MaterialTheme.typography.labelLarge)
            } else {
                Icon(Icons.Rounded.Share, null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (esPro) {
                        loreTexto("Compartir Wrapped Pro (Sin marca)", "Share Wrapped Pro (Clean)")
                    } else {
                        loreTexto("Compartir tarjeta (Stories / TikTok)", "Share Card (Stories / TikTok)")
                    },
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun MetricaWrappedMini(valor: String, etiqueta: String, color: Color, colorEtiqueta: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = valor,
            style = MaterialTheme.typography.titleLarge.conNumerosTabulares(),
            fontWeight = FontWeight.ExtraBold,
            color = color
        )
        Text(
            text = etiqueta,
            style = MaterialTheme.typography.labelSmall,
            color = colorEtiqueta
        )
    }
}
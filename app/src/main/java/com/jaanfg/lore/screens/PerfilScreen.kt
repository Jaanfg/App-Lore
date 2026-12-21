package com.jaanfg.lore.screens

import android.net.Uri
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.jaanfg.lore.audio.EfectoSonidoLore
import com.jaanfg.lore.audio.LocalLoreFeedback
import com.jaanfg.lore.audio.PatronHapticoLore
import com.jaanfg.lore.components.MarcoAvatarPro
import com.jaanfg.lore.components.PanelAnaliticaProCard
import com.jaanfg.lore.components.SelectorCosmeticosProCard
import com.jaanfg.lore.model.CatalogoTiendaGremio
import com.jaanfg.lore.model.ContextoPaywallPro
import com.jaanfg.lore.model.CronicaGrimorio
import com.jaanfg.lore.model.DatosPrivadosUsuario
import com.jaanfg.lore.model.DatosRegistroLore
import com.jaanfg.lore.model.EscalaTextoLore
import com.jaanfg.lore.model.EstadoSuscripcionLore
import com.jaanfg.lore.model.IdiomaLore
import com.jaanfg.lore.model.MarcoAvatarLore
import com.jaanfg.lore.model.OfertaTiendaGremio
import com.jaanfg.lore.model.PreferenciasLore
import com.jaanfg.lore.model.PrivacidadPerfil
import com.jaanfg.lore.model.TemaVisualLore
import com.jaanfg.lore.ui.theme.*
import com.jaanfg.lore.viewmodel.AppUiState
import com.jaanfg.lore.viewmodel.AuthUiState
import com.jaanfg.lore.viewmodel.AuthViewModel
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

private data class AtributoAcademico(
    val nombre: String,
    val nivel: Int,
    val progreso: Float
)

private enum class PestanaSantuario {
    BOTIN_TIENDA,
    MI_FICHA
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PerfilScreen(
    uiState: AppUiState,
    authState: AuthUiState,
    preferencias: PreferenciasLore,
    estadoSuscripcion: EstadoSuscripcionLore = EstadoSuscripcionLore(),
    cronicasGrimorio: List<CronicaGrimorio> = emptyList(),
    onIrALorePro: () -> Unit = {},
    onCambiarModoNocturno: (Boolean) -> Unit,
    onCambiarAltoContraste: (Boolean) -> Unit,
    onCambiarReducirAnimaciones: (Boolean) -> Unit,
    onCambiarSonidosActivos: (Boolean) -> Unit,
    onCambiarVibracionActiva: (Boolean) -> Unit,
    onCambiarEscalaTexto: (EscalaTextoLore) -> Unit,
    onCambiarIdioma: (IdiomaLore) -> Unit,
    onCambiarTemaVisual: (TemaVisualLore) -> Unit = {},
    onCambiarMarcoAvatar: (MarcoAvatarLore) -> Unit = {},
    onAbrirPaywall: (ContextoPaywallPro) -> Unit = {},
    onRestablecerPreferencias: () -> Unit,
    onActualizarFotoPerfil: (Uri) -> Unit,
    onEliminarFotoPerfil: () -> Unit,
    onActualizarDatosPerfil: (DatosRegistroLore, Uri?, Boolean) -> Unit,
    onActualizarPrivacidad: (PrivacidadPerfil) -> Unit,
    onAbrirCofre: () -> Unit,
    onComprarOfertaTienda: (OfertaTiendaGremio) -> Unit,
    onIrAGremio: () -> Unit = {},
    onAbrirTutorial: () -> Unit,
    onEliminarCuenta: (String?, String?) -> Unit,
    onErrorGoogleEliminar: (String) -> Unit,
    onLimpiarErrorAuth: () -> Unit,
    onLimpiarMensaje: () -> Unit,
    onCerrarSesion: () -> Unit,
    onVolver: () -> Unit,
    onCambiarNombreUsuario: (String) -> Unit = {},
    onVerificarUsuario: (String) -> Unit = {},
    onResetearDisponibilidad: () -> Unit = {}
) {
    val colores = LocalLoreColors.current
    val bordeSutil = colores.bordeSutilDp.dp
    val bordeDestacado = colores.bordeDestacadoDp.dp
    val esIngles = preferencias.idioma == IdiomaLore.INGLES
    val reducirAnimaciones = preferencias.reducirAnimaciones
    val privados = authState.datosPrivados
    val marcoEfectivo = if (estadoSuscripcion.esPro) preferencias.marcoAvatar else MarcoAvatarLore.CLASICO

    val ofertasTienda = remember { CatalogoTiendaGremio.obtenerOfertasActuales() }
    val textoRenovacionTienda = remember(esIngles) { CatalogoTiendaGremio.textoRenovacion(esIngles) }

    var pestanaActiva by remember { mutableStateOf(PestanaSantuario.BOTIN_TIENDA) }
    var mostrarEditarPerfil by remember { mutableStateOf(false) }
    var mostrarCambiarUsuario by remember { mutableStateOf(false) }
    var mostrarConfirmacionCerrarSesion by remember { mutableStateOf(false) }
    var mostrarSheetAjustes by remember { mutableStateOf(false) }
    var mostrarPanelPrivacidad by remember { mutableStateOf(false) }
    var mostrarDialogoEliminarCuenta by remember { mutableStateOf(false) }
    var mostrarOpcionesFoto by remember { mutableStateOf(false) }

    // Protección anti-doble toque para economía (Cofre y Tienda)
    var ultimoToqueEconomiaMs by remember { mutableLongStateOf(0L) }
    fun ejecutarConCooldown(accion: () -> Unit) {
        val ahora = SystemClock.elapsedRealtime()
        if (ahora - ultimoToqueEconomiaMs >= 450L) {
            ultimoToqueEconomiaMs = ahora
            accion()
        }
    }

    val selectorFotoRapida = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onActualizarFotoPerfil(uri)
    }

    var contenidoVisible by remember { mutableStateOf(reducirAnimaciones) }
    LaunchedEffect(Unit) { contenidoVisible = true }

    var ultimoMensajeRecompensa by remember { mutableStateOf("") }
    val mensajeAvisoActual = uiState.mensajeRecompensa ?: authState.mensajePerfil
    LaunchedEffect(mensajeAvisoActual) {
        if (mensajeAvisoActual != null) ultimoMensajeRecompensa = mensajeAvisoActual
    }

    val alfaEntrada by animateFloatAsState(
        targetValue = if (contenidoVisible || reducirAnimaciones) 1f else 0f,
        animationSpec = if (reducirAnimaciones) snap() else tween(320, easing = FastOutSlowInEasing),
        label = "alfaEntradaPerfil"
    )
    val desplazamientoEntrada by animateFloatAsState(
        targetValue = if (contenidoVisible || reducirAnimaciones) 0f else 16f,
        animationSpec = if (reducirAnimaciones) snap() else tween(340, easing = FastOutSlowInEasing),
        label = "desplazamientoEntradaPerfil"
    )

    val interaccionCofre = remember { MutableInteractionSource() }
    val cofrePresionado by interaccionCofre.collectIsPressedAsState()
    val escalaBtnCofre by animateFloatAsState(
        targetValue = if (cofrePresionado && uiState.llaves > 0 && !reducirAnimaciones) 0.96f else 1f,
        animationSpec = if (reducirAnimaciones) snap() else spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium),
        label = "escalaBtnCofre"
    )

    val progresoNivelAnimado by animateFloatAsState(
        targetValue = uiState.progresoNivel.coerceIn(0f, 1f),
        animationSpec = if (reducirAnimaciones) snap() else tween(550, easing = FastOutSlowInEasing),
        label = "progresoNivelSantuario"
    )

    val etiquetaConcentracion = loreTexto("Concentración y Enfoque", "Focus & Concentration")
    val listaAtributos = remember(
        uiState.misiones,
        uiState.rachaDias,
        uiState.cofresAbiertos,
        etiquetaConcentracion
    ) {
        val jefesDerrotados = uiState.misiones.count { it.jefeDerrotado }
        val mapaAtributos = linkedMapOf<String, Pair<String, Int>>()

        uiState.misiones
            .filter { it.completada && it.asignatura.isNotBlank() }
            .groupBy { it.asignatura.trim().lowercase() }
            .forEach { (clave, misionesDeAsignatura) ->
                val nombreVisible = misionesDeAsignatura.first().asignatura.trim()
                val xpAsignatura = misionesDeAsignatura.sumOf { if (it.xpOtorgada > 0) it.xpOtorgada else it.recompensaXp }
                val nivelesGanados = (xpAsignatura / 300) + 1
                mapaAtributos[clave] = nombreVisible to nivelesGanados
            }

        val puntosConcentracion = uiState.rachaDias + uiState.cofresAbiertos + jefesDerrotados

        buildList {
            mapaAtributos.values.forEach { (nombre, nivel) ->
                add(AtributoAcademico(nombre, nivel, (nivel / 10f).coerceIn(0.1f, 1f)))
            }
            if (puntosConcentracion > 0) {
                add(
                    AtributoAcademico(
                        etiquetaConcentracion,
                        puntosConcentracion,
                        (puntosConcentracion / 10f).coerceIn(0.1f, 1f)
                    )
                )
            }
        }
    }

    if (mostrarConfirmacionCerrarSesion) {
        AlertDialog(
            onDismissRequest = { mostrarConfirmacionCerrarSesion = false },
            containerColor = colores.superficieElevada,
            icon = { Icon(LoreIcons.CerrarSesion, null, tint = colores.primario) },
            title = {
                Text(
                    text = loreTexto("Cerrar sesión", "Sign out"),
                    style = MaterialTheme.typography.titleLarge,
                    color = colores.textoPrincipal
                )
            },
            text = {
                Text(
                    text = loreTexto(
                        "¿Seguro que quieres cerrar sesión? Tendrás que volver a ingresar para acceder a tu progreso.",
                        "Are you sure you want to sign out? You will need to sign in again to access your progress."
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colores.textoSecundario
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        mostrarConfirmacionCerrarSesion = false
                        onCerrarSesion()
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colores.primarioHero,
                        contentColor = colores.sobrePrimarioHero
                    ),
                    border = BorderStroke(1.dp, colores.acentoOro)
                ) {
                    Text(loreTexto("Cerrar sesión", "Sign out"), style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { mostrarConfirmacionCerrarSesion = false },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(bordeSutil, colores.borde)
                ) {
                    Text(loreTexto("Cancelar", "Cancel"), color = colores.textoPrincipal)
                }
            }
        )
    }

    if (mostrarCambiarUsuario) {
        DialogoCambiarUsuario(
            usuarioActual = privados.nombreUsuario,
            authState = authState,
            esIngles = esIngles,
            onVerificarUsuario = onVerificarUsuario,
            onResetearDisponibilidad = onResetearDisponibilidad,
            onLimpiarError = onLimpiarErrorAuth,
            onConfirmar = onCambiarNombreUsuario,
            onCerrar = {
                if (!authState.cargando) {
                    onLimpiarErrorAuth()
                    onResetearDisponibilidad()
                    mostrarCambiarUsuario = false
                }
            }
        )
    }

    if (mostrarOpcionesFoto) {
        AlertDialog(
            onDismissRequest = { mostrarOpcionesFoto = false },
            containerColor = colores.superficieElevada,
            icon = { Icon(LoreIcons.AgregarFoto, null, tint = colores.primario) },
            title = {
                Text(
                    text = loreTexto("Foto de perfil", "Profile photo"),
                    style = MaterialTheme.typography.titleLarge,
                    color = colores.textoPrincipal
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = loreTexto(
                            "Tu foto será visible para tus amigos en El Gremio.",
                            "Your photo will be visible to your friends in The Guild."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = colores.textoSecundario
                    )
                    Button(
                        onClick = {
                            mostrarOpcionesFoto = false
                            selectorFotoRapida.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colores.primarioHero,
                            contentColor = colores.sobrePrimarioHero
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(LoreIcons.AgregarFoto, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(loreTexto("Elegir otra foto", "Choose another photo"), style = MaterialTheme.typography.labelLarge)
                    }
                    OutlinedButton(
                        onClick = {
                            mostrarOpcionesFoto = false
                            onEliminarFotoPerfil()
                        },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(bordeDestacado, colores.error),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(LoreIcons.Eliminar, null, tint = colores.error, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(loreTexto("Quitar foto", "Remove photo"), style = MaterialTheme.typography.labelLarge, color = colores.error)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { mostrarOpcionesFoto = false }) {
                    Text(loreTexto("Cancelar", "Cancel"))
                }
            }
        )
    }

    if (mostrarEditarPerfil) {
        DialogoEditarPerfil(
            datosActuales = privados,
            avatarActual = authState.avatarParaMostrar,
            onGuardar = { nuevosDatos, nuevaFoto, eliminarFoto ->
                onActualizarDatosPerfil(nuevosDatos, nuevaFoto, eliminarFoto)
                mostrarEditarPerfil = false
            },
            onCerrar = { mostrarEditarPerfil = false }
        )
    }

    if (mostrarDialogoEliminarCuenta) {
        DialogoEliminarCuenta(
            authState = authState,
            esIngles = esIngles,
            onConfirmar = onEliminarCuenta,
            onErrorGoogle = onErrorGoogleEliminar,
            onLimpiarError = onLimpiarErrorAuth,
            onCerrar = {
                if (!authState.eliminandoCuenta) {
                    onLimpiarErrorAuth()
                    mostrarDialogoEliminarCuenta = false
                }
            }
        )
    }

    if (mostrarSheetAjustes) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { mostrarSheetAjustes = false },
            sheetState = sheetState,
            containerColor = colores.fondo,
            contentColor = colores.textoPrincipal
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(LoreIcons.Preferencias, null, tint = colores.primario)
                        Text(loreTexto("Ajustes y Privacidad", "Settings & Privacy"), style = MaterialTheme.typography.titleLarge, color = colores.textoPrincipal)
                    }
                    IconButton(onClick = { mostrarSheetAjustes = false }) {
                        Icon(LoreIcons.Cerrar, loreTexto("Cerrar", "Close"), tint = colores.textoSecundario)
                    }
                }

                // Bloque 1: Privacidad
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = colores.superficie),
                    border = BorderStroke(bordeSutil, colores.borde)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { mostrarPanelPrivacidad = !mostrarPanelPrivacidad }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(LoreIcons.Seguridad, null, tint = colores.primario)
                                Column {
                                    Text(loreTexto("Privacidad del Perfil", "Profile Privacy"), style = MaterialTheme.typography.titleMedium, color = colores.textoPrincipal)
                                    Text(loreTexto("Elige qué datos pueden ver otros usuarios", "Choose what other users can see"), style = MaterialTheme.typography.bodySmall, color = colores.textoSecundario)
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = colores.primarioSuave
                            ) {
                                Text(
                                    text = if (mostrarPanelPrivacidad) loreTexto("Ocultar", "Hide") else loreTexto("Configurar", "Manage"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colores.primario,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                        AnimatedVisibility(visible = mostrarPanelPrivacidad) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                HorizontalDivider(color = colores.borde)
                                SelectorPrivacidadCompacto(privacidad = privados.privacidad, onCambio = onActualizarPrivacidad)
                            }
                        }
                    }
                }

                // Bloque 1B: Temas Exclusivos y Marcos Animados Pro
                SelectorCosmeticosProCard(
                    temaActivo = preferencias.temaVisual,
                    marcoActivo = marcoEfectivo,
                    miAvatarModel = authState.avatarParaMostrar,
                    misIniciales = privados.iniciales,
                    onSeleccionarTema = onCambiarTemaVisual,
                    onSeleccionarMarco = onCambiarMarcoAvatar,
                    onAbrirPaywall = { contexto ->
                        mostrarSheetAjustes = false
                        onAbrirPaywall(contexto)
                    }
                )

                // Bloque 2: Accesibilidad y Preferencias
                PanelAccesibilidadLore(
                    preferencias = preferencias,
                    onCambiarModoNocturno = onCambiarModoNocturno,
                    onCambiarAltoContraste = onCambiarAltoContraste,
                    onCambiarReducirAnimaciones = onCambiarReducirAnimaciones,
                    onCambiarSonidosActivos = onCambiarSonidosActivos,
                    onCambiarVibracionActiva = onCambiarVibracionActiva,
                    onCambiarEscalaTexto = onCambiarEscalaTexto,
                    onCambiarIdioma = onCambiarIdioma,
                    onRestablecerPreferencias = onRestablecerPreferencias
                )

                // Bloque 3: Cuenta y Ayuda
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = colores.superficie),
                    border = BorderStroke(bordeSutil, colores.borde)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = loreTexto("Cuenta y Ayuda", "Account & Help"),
                            style = MaterialTheme.typography.titleMedium,
                            color = colores.textoPrincipal
                        )

                        FilaAccionAjuste(
                            icono = Icons.Rounded.WorkspacePremium,
                            titulo = loreTexto("Suscripción Lore Pro", "Lore Pro Subscription"),
                            colorIcono = colores.acentoOro,
                            badge = if (estadoSuscripcion.esPro) "PRO" else loreTexto("Ver planes", "Plans"),
                            onClick = {
                                mostrarSheetAjustes = false
                                onIrALorePro()
                            }
                        )

                        HorizontalDivider(color = colores.borde)

                        FilaAccionAjuste(
                            icono = LoreIcons.Perfil,
                            titulo = loreTexto("Cambiar @usuario", "Change @username"),
                            colorIcono = colores.primario,
                            badge = privados.nombreUsuario.takeIf { it.isNotBlank() }?.let { "@$it" },
                            onClick = {
                                onLimpiarErrorAuth()
                                onResetearDisponibilidad()
                                mostrarSheetAjustes = false
                                mostrarCambiarUsuario = true
                            }
                        )

                        HorizontalDivider(color = colores.borde)

                        FilaAccionAjuste(
                            icono = LoreIcons.Explorar,
                            titulo = loreTexto("Ver tutorial interactivo", "View Interactive Tutorial"),
                            colorIcono = colores.primario,
                            badge = if (!uiState.tutorialCompletado) loreTexto("Premio", "Reward") else null,
                            onClick = {
                                mostrarSheetAjustes = false
                                onAbrirTutorial()
                            }
                        )

                        HorizontalDivider(color = colores.borde)

                        FilaAccionAjuste(
                            icono = LoreIcons.CerrarSesion,
                            titulo = loreTexto("Cerrar sesión", "Sign out"),
                            colorIcono = colores.textoSecundario,
                            colorTitulo = colores.textoPrincipal,
                            onClick = {
                                mostrarSheetAjustes = false
                                mostrarConfirmacionCerrarSesion = true
                            }
                        )
                    }
                }

                // Bloque 4: Zona de peligro
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = colores.errorSuave),
                    border = BorderStroke(bordeSutil, colores.error.copy(alpha = 0.65f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onLimpiarErrorAuth()
                                mostrarSheetAjustes = false
                                mostrarDialogoEliminarCuenta = true
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(LoreIcons.Advertencia, null, tint = colores.error, modifier = Modifier.size(20.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = loreTexto("Eliminar cuenta permanentemente", "Delete account permanently"),
                                style = MaterialTheme.typography.titleSmall,
                                color = colores.error
                            )
                            Text(
                                text = loreTexto("Borra tu progreso y libera tu @usuario", "Deletes your progress and releases your @username"),
                                style = MaterialTheme.typography.bodySmall,
                                color = colores.error.copy(alpha = 0.85f)
                            )
                        }
                        Icon(LoreIcons.FlechaDerecha, null, tint = colores.error, modifier = Modifier.size(18.dp))
                    }
                }
            }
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
                            IconButton(onClick = { onLimpiarMensaje(); onVolver() }) {
                                Icon(LoreIcons.Volver, loreTexto("Volver", "Back"), tint = colores.primario)
                            }
                        },
                        title = {
                            Text(
                                text = loreTexto("Santuario del Héroe", "Hero's Sanctuary"),
                                style = MaterialTheme.typography.titleLarge,
                                color = colores.textoPrincipal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        actions = {
                            IconButton(onClick = { mostrarEditarPerfil = true }) {
                                Icon(LoreIcons.Editar, loreTexto("Editar perfil", "Edit profile"), tint = colores.primario)
                            }
                            IconButton(onClick = { mostrarSheetAjustes = true }) {
                                Icon(LoreIcons.Preferencias, loreTexto("Ajustes y privacidad", "Settings & privacy"), tint = colores.primario)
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
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Cabecera Hero del Santuario con Marco Animado Pro
                Card(
                    modifier = Modifier.fillMaxWidth().graphicsLayer { alpha = alfaEntrada; translationY = desplazamientoEntrada },
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = colores.primarioHero),
                    border = BorderStroke(bordeDestacado, colores.acentoOro),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.clickable(enabled = !authState.cargando) {
                                    if (authState.avatarParaMostrar != null) {
                                        mostrarOpcionesFoto = true
                                    } else {
                                        selectorFotoRapida.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    }
                                }
                            ) {
                                MarcoAvatarPro(
                                    avatarModel = authState.avatarParaMostrar,
                                    iniciales = privados.iniciales,
                                    tamano = 64.dp,
                                    marco = marcoEfectivo,
                                    colorBordeClasico = colores.acentoOro,
                                    fondoIniciales = colores.acentoOro.copy(alpha = 0.24f),
                                    colorIniciales = colores.sobrePrimarioHero
                                )
                                if (authState.cargando) {
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.45f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(
                                            color = colores.acentoOro,
                                            strokeWidth = 2.5.dp,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier.align(Alignment.BottomEnd).size(22.dp).clip(CircleShape).background(colores.acentoOro),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(LoreIcons.AgregarFoto, loreTexto("Cambiar foto", "Change photo"), tint = colores.sobreAcentoOro, modifier = Modifier.size(13.dp))
                                    }
                                }
                            }

                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = privados.nombreSaludo,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = colores.sobrePrimarioHero,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (estadoSuscripcion.esPro) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = colores.acentoOro
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.WorkspacePremium,
                                                    contentDescription = "Lore Pro",
                                                    tint = colores.sobreAcentoOro,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = "PRO",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = colores.sobreAcentoOro
                                                )
                                            }
                                        }
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (privados.nombreUsuario.isNotBlank()) {
                                        Text(
                                            text = "@${privados.nombreUsuario}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colores.acentoOro,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = colores.acentoOro.copy(alpha = 0.20f),
                                        border = BorderStroke(1.dp, colores.acentoOro.copy(alpha = 0.7f))
                                    ) {
                                        Text(
                                            text = uiState.tituloHeroe,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colores.acentoOro,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }

                                val lineaAcademica = listOf(privados.carrera, privados.institucion).filter { it.isNotBlank() }.joinToString(" · ")
                                if (lineaAcademica.isNotBlank()) {
                                    Text(
                                        text = lineaAcademica,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colores.sobrePrimarioHero.copy(alpha = 0.85f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = loreTexto("Nivel ${uiState.nivelActual} • ${uiState.xpTotal} XP", "Level ${uiState.nivelActual} • ${uiState.xpTotal} XP"),
                                    style = MaterialTheme.typography.labelLarge.conNumerosTabulares(),
                                    color = colores.sobrePrimarioHero
                                )
                                Text(
                                    text = "${uiState.xpEnNivelActual}/${uiState.xpParaSiguienteNivel} XP",
                                    style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                                    color = colores.acentoOro
                                )
                            }
                            BarraProgresoLore(
                                progreso = progresoNivelAnimado,
                                alto = 8.dp,
                                colorIndicador = colores.acentoOro,
                                colorRiel = colores.sobrePrimarioHero.copy(alpha = 0.22f)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val textoRacha = loreTexto("Racha: ", "Streak: ") +
                                        lorePlural(uiState.rachaDias, "día", "días", "day", "days")
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = LoreIcons.Racha,
                                        contentDescription = null,
                                        tint = if (uiState.rachaDias > 0) colores.acentoOro else colores.sobrePrimarioHero.copy(alpha = 0.65f),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = textoRacha,
                                        style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                                        color = colores.sobrePrimarioHero.copy(alpha = 0.90f)
                                    )
                                }
                                Text(
                                    text = loreTexto("Misiones: ${uiState.totalCompletadas}/${uiState.misiones.size}", "Quests: ${uiState.totalCompletadas}/${uiState.misiones.size}"),
                                    style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                                    color = colores.sobrePrimarioHero.copy(alpha = 0.90f)
                                )
                            }
                        }
                    }
                }

                // Inventario de recursos
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TarjetaRecurso(loreTexto("Llaves", "Keys"), "${uiState.llaves}", LoreIcons.Llave, colores.acentoOro, reducirAnimaciones, Modifier.weight(1f))
                    TarjetaRecurso(loreTexto("Monedas", "Coins"), "${uiState.monedas}", LoreIcons.Moneda, colores.acentoOro, reducirAnimaciones, Modifier.weight(1f))
                    TarjetaRecurso(loreTexto("Escudos", "Shields"), "${uiState.escudosRacha}", LoreIcons.Gremio, colores.primario, reducirAnimaciones, Modifier.weight(1f))
                }

                // Tarjeta de Membresía Lore Pro (estado actual o invitación a planes)
                TarjetaMembresiaLorePro(
                    estado = estadoSuscripcion,
                    onClick = onIrALorePro
                )

                AnimatedVisibility(
                    visible = mensajeAvisoActual != null,
                    enter = if (reducirAnimaciones) EnterTransition.None else fadeIn(tween(220)) + expandVertically(tween(240)),
                    exit = if (reducirAnimaciones) ExitTransition.None else fadeOut(tween(180)) + shrinkVertically(tween(200))
                ) {
                    AvisoEstadoLore(mensaje = mensajeAvisoActual ?: ultimoMensajeRecompensa, esError = false)
                }

                AnimatedVisibility(
                    visible = authState.mensajeError != null && !mostrarDialogoEliminarCuenta && !mostrarCambiarUsuario,
                    enter = if (reducirAnimaciones) EnterTransition.None else fadeIn(tween(220)) + expandVertically(tween(240)),
                    exit = if (reducirAnimaciones) ExitTransition.None else fadeOut(tween(180)) + shrinkVertically(tween(200))
                ) {
                    AvisoEstadoLore(mensaje = authState.mensajeError.orEmpty(), esError = true)
                }

                SelectorPestanasSantuario(pestanaActiva = pestanaActiva, onSeleccionar = { pestanaActiva = it })

                when (pestanaActiva) {
                    PestanaSantuario.BOTIN_TIENDA -> {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = colores.superficie),
                            border = BorderStroke(
                                if (uiState.llaves > 0) bordeDestacado else bordeSutil,
                                if (uiState.llaves > 0) colores.acentoOro else colores.borde
                            )
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(LoreIcons.Cofre, null, tint = colores.primario)
                                        Text(loreTexto("Cofre del Gremio", "Guild Chest"), style = MaterialTheme.typography.titleMedium, color = colores.textoPrincipal)
                                    }
                                    Surface(shape = RoundedCornerShape(8.dp), color = colores.acentoOroSuave) {
                                        Text(
                                            text = loreTexto("Abiertos: ${uiState.cofresAbiertos}", "Opened: ${uiState.cofresAbiertos}"),
                                            style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                                            color = colores.textoPrincipal,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Text(
                                    loreTexto("Usa tus llaves para obtener XP extra, monedas o nuevos títulos.", "Use your keys to earn bonus XP, coins, or new titles."),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colores.textoSecundario
                                )
                                Button(
                                    onClick = { ejecutarConCooldown(onAbrirCofre) },
                                    enabled = uiState.llaves > 0,
                                    interactionSource = interaccionCofre,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colores.acentoOro,
                                        contentColor = colores.sobreAcentoOro,
                                        disabledContainerColor = colores.superficieSutil,
                                        disabledContentColor = colores.textoSecundario.copy(alpha = 0.65f)
                                    ),
                                    modifier = Modifier.fillMaxWidth().scale(escalaBtnCofre)
                                ) {
                                    Icon(LoreIcons.Llave, null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (uiState.llaves > 0) loreTexto("Abrir Cofre · 1 Llave", "Open Chest · 1 Key")
                                        else loreTexto("Sin llaves disponibles", "No keys available"),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = colores.superficie),
                            border = BorderStroke(bordeSutil, colores.borde)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                                        Icon(LoreIcons.Taberna, null, tint = colores.primario)
                                        Text(loreTexto("Tienda del Gremio", "Guild Shop"), style = MaterialTheme.typography.titleMedium, color = colores.textoPrincipal)
                                    }
                                    Surface(shape = RoundedCornerShape(8.dp), color = colores.primarioSuave) {
                                        Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Icon(LoreIcons.Renovar, null, tint = colores.primario, modifier = Modifier.size(13.dp))
                                            Text(textoRenovacionTienda, style = MaterialTheme.typography.labelSmall.conNumerosTabulares(), color = colores.primario)
                                        }
                                    }
                                }

                                ofertasTienda.forEachIndexed { indice, oferta ->
                                    FilaTienda(
                                        nombre = loreTexto(oferta.nombreEs, oferta.nombreEn),
                                        detalle = loreTexto(oferta.detalleEs, oferta.detalleEn),
                                        costo = oferta.costo,
                                        monedasUsuario = uiState.monedas,
                                        onComprar = { ejecutarConCooldown { onComprarOfertaTienda(oferta) } }
                                    )
                                    if (indice < ofertasTienda.lastIndex) HorizontalDivider(color = colores.borde)
                                }
                            }
                        }
                    }

                    PestanaSantuario.MI_FICHA -> {
                        SelectorCosmeticosProCard(
                            temaActivo = preferencias.temaVisual,
                            marcoActivo = marcoEfectivo,
                            miAvatarModel = authState.avatarParaMostrar,
                            misIniciales = privados.iniciales,
                            onSeleccionarTema = onCambiarTemaVisual,
                            onSeleccionarMarco = onCambiarMarcoAvatar,
                            onAbrirPaywall = onAbrirPaywall
                        )

                        PanelAnaliticaProCard(
                            misiones = uiState.misiones,
                            cronicas = cronicasGrimorio,
                            onAbrirPaywall = onAbrirPaywall
                        )

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = colores.superficie),
                            border = BorderStroke(bordeSutil, colores.borde)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(LoreIcons.Estrellas, null, tint = colores.primario)
                                    Text(loreTexto("Atributos Académicos", "Academic Attributes"), style = MaterialTheme.typography.titleMedium, color = colores.textoPrincipal)
                                }

                                if (listaAtributos.isEmpty()) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(LoreIcons.Bloqueado, null, tint = colores.textoSecundario, modifier = Modifier.size(28.dp))
                                        Text(loreTexto("Sin atributos académicos aún", "No academic attributes yet"), style = MaterialTheme.typography.titleSmall, color = colores.textoPrincipal, textAlign = TextAlign.Center)
                                        Text(
                                            loreTexto("Completa misiones para subir el nivel de tus asignaturas.", "Complete quests to level up your subjects."),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colores.textoSecundario,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                } else {
                                    listaAtributos.forEach { atributo ->
                                        AtributoBarra(atributo.nombre, atributo.nivel, atributo.progreso, reducirAnimaciones)
                                    }
                                }
                            }
                        }

                        val publico = authState.perfilPublico
                        val ubicacionPublica = listOf(publico.ciudad, publico.pais).filter { it.isNotBlank() }.joinToString(", ")
                        val estudiosPublicos = listOf(publico.carrera, publico.institucion).filter { it.isNotBlank() }.joinToString(" · ")

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = colores.superficie),
                            border = BorderStroke(bordeSutil, colores.borde)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(LoreIcons.Social, null, tint = colores.primario)
                                        Text(loreTexto("Tu Ficha en El Gremio", "Your Guild Card"), style = MaterialTheme.typography.titleMedium, color = colores.textoPrincipal)
                                    }
                                    Surface(shape = RoundedCornerShape(8.dp), color = colores.primarioSuave) {
                                        Text(
                                            text = lorePlural(authState.amigos.size, "amigo", "amigos", "friend", "friends"),
                                            style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                                            color = colores.primario,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }

                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    color = colores.superficieSutil,
                                    border = BorderStroke(bordeSutil, colores.borde)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = loreTexto("Visible como: ${publico.etiquetaPrincipal}", "Visible as: ${publico.etiquetaPrincipal}"),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = colores.textoPrincipal
                                        )
                                        if (ubicacionPublica.isNotBlank()) {
                                            Text(ubicacionPublica, style = MaterialTheme.typography.bodySmall, color = colores.textoSecundario)
                                        }
                                        if (estudiosPublicos.isNotBlank()) {
                                            Text(estudiosPublicos, style = MaterialTheme.typography.bodySmall, color = colores.textoSecundario)
                                        }
                                        if (ubicacionPublica.isBlank() && estudiosPublicos.isBlank()) {
                                            Text(
                                                loreTexto("Ubicación y estudios ocultos según tu privacidad.", "Location and studies hidden by your privacy settings."),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colores.textoSecundario
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            mostrarPanelPrivacidad = true
                                            mostrarSheetAjustes = true
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(bordeDestacado, colores.primario),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(LoreIcons.Seguridad, null, tint = colores.primario, modifier = Modifier.size(17.dp))
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = loreTexto("Visibilidad", "Visibility"),
                                            color = colores.primario,
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Button(
                                        onClick = onIrAGremio,
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = colores.primarioHero,
                                            contentColor = colores.sobrePrimarioHero
                                        ),
                                        border = BorderStroke(1.dp, colores.acentoOro),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(LoreIcons.Social, null, modifier = Modifier.size(17.dp))
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = loreTexto("El Gremio", "The Guild"),
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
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
}

@Composable
private fun TarjetaMembresiaLorePro(
    estado: EstadoSuscripcionLore,
    onClick: () -> Unit
) {
    val colores = LocalLoreColors.current
    val bordeDestacado = colores.bordeDestacadoDp.dp
    val nombrePlan = estado.planActivo?.let { loreTexto(it.tituloEs, it.tituloEn) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (estado.esPro) colores.acentoOroSuave else colores.superficie
        ),
        border = BorderStroke(
            width = bordeDestacado,
            color = if (estado.esPro) colores.acentoOro else colores.acentoOro.copy(alpha = 0.7f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (estado.esPro) 2.dp else 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (estado.esPro) colores.acentoOro else colores.acentoOroSuave,
                border = BorderStroke(1.dp, colores.acentoOro)
            ) {
                Icon(
                    imageVector = Icons.Rounded.WorkspacePremium,
                    contentDescription = "Lore Pro",
                    tint = if (estado.esPro) colores.sobreAcentoOro else colores.acentoOro,
                    modifier = Modifier.padding(8.dp).size(22.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = if (estado.esPro) {
                        if (!nombrePlan.isNullOrBlank()) {
                            loreTexto("Lore Pro Activo · $nombrePlan", "Lore Pro Active · $nombrePlan")
                        } else {
                            loreTexto("Lore Pro Activo", "Lore Pro Active")
                        }
                    } else {
                        loreTexto("Mejora a Lore Pro", "Upgrade to Lore Pro")
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colores.textoPrincipal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (estado.esPro) {
                        loreTexto(
                            "OCR y Oráculo ilimitados · +25% XP, temas y marcos activos",
                            "Unlimited OCR & Oracle · +25% XP, Pro themes & frames active"
                        )
                    } else {
                        loreTexto(
                            "OCR y Oráculo ilimitados, +25% XP, temas y marcos Pro",
                            "Unlimited OCR & Oracle, +25% XP, Pro themes & frames"
                        )
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = colores.textoSecundario,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                shape = RoundedCornerShape(9.dp),
                color = if (estado.esPro) colores.primarioHero else colores.acentoOro
            ) {
                Text(
                    text = if (estado.esPro) {
                        loreTexto("Gestionar", "Manage")
                    } else {
                        loreTexto("Ver planes", "Plans")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (estado.esPro) colores.sobrePrimarioHero else colores.sobreAcentoOro,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun DialogoCambiarUsuario(
    usuarioActual: String,
    authState: AuthUiState,
    esIngles: Boolean,
    onVerificarUsuario: (String) -> Unit,
    onResetearDisponibilidad: () -> Unit,
    onLimpiarError: () -> Unit,
    onConfirmar: (String) -> Unit,
    onCerrar: () -> Unit
) {
    val colores = LocalLoreColors.current
    val bordeSutil = colores.bordeSutilDp.dp
    val bordeDestacado = colores.bordeDestacadoDp.dp
    val focusManager = LocalFocusManager.current

    var nuevoUsuario by remember { mutableStateOf(usuarioActual) }
    var usuarioEnviado by remember { mutableStateOf<String?>(null) }

    val limpio = AuthViewModel.limpiarNombreUsuario(nuevoUsuario)
    val faltantes = remember(nuevoUsuario, esIngles) {
        AuthViewModel.obtenerFaltantesUsuario(nuevoUsuario, esIngles)
    }
    val cambioReal = limpio != usuarioActual && limpio.isNotBlank()

    LaunchedEffect(authState.datosPrivados.nombreUsuario, authState.cargando) {
        val esperado = usuarioEnviado
        if (esperado != null && !authState.cargando && authState.datosPrivados.nombreUsuario == esperado) {
            onCerrar()
        }
    }

    Dialog(
        onDismissRequest = onCerrar,
        properties = DialogProperties(
            dismissOnBackPress = !authState.cargando,
            dismissOnClickOutside = !authState.cargando
        )
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = colores.superficieElevada),
            border = BorderStroke(bordeDestacado, colores.acentoOro)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(LoreIcons.Perfil, null, tint = colores.primario)
                    Text(
                        text = loreTexto("Cambiar @usuario", "Change @username"),
                        style = MaterialTheme.typography.titleLarge,
                        color = colores.textoPrincipal
                    )
                }

                Text(
                    text = loreTexto(
                        "Esto solo cambia tu identificador @usuario. Tu nombre real y tu configuración de visibilidad no se verán afectados.",
                        "This only changes your @username handle. Your real name and visibility settings remain unchanged."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = colores.textoSecundario
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = nuevoUsuario,
                        onValueChange = {
                            nuevoUsuario = it.take(21)
                            usuarioEnviado = null
                            onLimpiarError()
                            onResetearDisponibilidad()
                        },
                        enabled = !authState.cargando,
                        label = { Text(loreTexto("Nuevo usuario", "New username")) },
                        prefix = { Text("@", color = colores.primario) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                        shape = RoundedCornerShape(12.dp),
                        colors = loreTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )

                    OutlinedButton(
                        onClick = {
                            focusManager.clearFocus()
                            onVerificarUsuario(nuevoUsuario)
                        },
                        enabled = faltantes.isEmpty() && cambioReal && !authState.verificandoUsuario && !authState.cargando,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(bordeSutil, colores.primario),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier.height(56.dp)
                    ) {
                        if (authState.verificandoUsuario) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = colores.primario)
                        } else {
                            Text(loreTexto("Probar", "Check"), style = MaterialTheme.typography.labelMedium, color = colores.primario)
                        }
                    }
                }

                if (faltantes.isNotEmpty() && nuevoUsuario.isNotBlank()) {
                    Text(
                        text = faltantes.joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall,
                        color = colores.error
                    )
                } else if (authState.usuarioDisponible == true && cambioReal) {
                    AvisoEstadoLore(
                        mensaje = loreTexto("@$limpio está disponible.", "@$limpio is available."),
                        esError = false
                    )
                }

                if (authState.mensajeError != null) {
                    AvisoEstadoLore(mensaje = authState.mensajeError, esError = true)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onCerrar, enabled = !authState.cargando) {
                        Text(loreTexto("Cancelar", "Cancel"), color = colores.textoSecundario)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            focusManager.clearFocus()
                            usuarioEnviado = limpio
                            onConfirmar(nuevoUsuario)
                        },
                        enabled = faltantes.isEmpty() && cambioReal && !authState.cargando && authState.usuarioDisponible != false,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colores.primarioHero,
                            contentColor = colores.sobrePrimarioHero
                        ),
                        border = BorderStroke(1.dp, colores.acentoOro)
                    ) {
                        if (authState.cargando) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = colores.acentoOro)
                        } else {
                            Text(loreTexto("Guardar", "Save"), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilaAccionAjuste(
    icono: ImageVector,
    titulo: String,
    colorIcono: Color,
    colorTitulo: Color = LocalLoreColors.current.textoPrincipal,
    badge: String? = null,
    onClick: () -> Unit
) {
    val colores = LocalLoreColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icono, null, tint = colorIcono, modifier = Modifier.size(20.dp))
        Text(
            text = titulo,
            style = MaterialTheme.typography.titleSmall,
            color = colorTitulo,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (!badge.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = colores.acentoOroSuave,
                border = BorderStroke(1.dp, colores.acentoOro)
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = colores.textoPrincipal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
        }
        Icon(LoreIcons.FlechaDerecha, null, tint = colores.textoSecundario, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun DialogoEliminarCuenta(
    authState: AuthUiState,
    esIngles: Boolean,
    onConfirmar: (String?, String?) -> Unit,
    onErrorGoogle: (String) -> Unit,
    onLimpiarError: () -> Unit,
    onCerrar: () -> Unit
) {
    val colores = LocalLoreColors.current
    val bordeSutil = colores.bordeSutilDp.dp
    val bordeDestacado = colores.bordeDestacadoDp.dp
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()

    val esGoogle = authState.proveedorAuth == "google"
    val palabraConfirmacion = if (esIngles) "DELETE" else "ELIMINAR"

    var contrasena by remember { mutableStateOf("") }
    var mostrarContrasena by remember { mutableStateOf(false) }
    var textoConfirmacion by remember { mutableStateOf("") }

    val confirmacionLista = if (esGoogle) {
        textoConfirmacion.trim().equals(palabraConfirmacion, ignoreCase = true)
    } else {
        contrasena.length >= 8
    }

    Dialog(
        onDismissRequest = onCerrar,
        properties = DialogProperties(
            dismissOnBackPress = !authState.eliminandoCuenta,
            dismissOnClickOutside = !authState.eliminandoCuenta
        )
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = colores.superficieElevada),
            border = BorderStroke(bordeDestacado, colores.error)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(colores.errorSuave),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(LoreIcons.Advertencia, null, tint = colores.error, modifier = Modifier.size(22.dp))
                    }
                    Text(
                        text = loreTexto("Eliminar cuenta", "Delete account"),
                        style = MaterialTheme.typography.titleLarge,
                        color = colores.error
                    )
                }

                Text(
                    text = loreTexto(
                        "Esta acción es permanente y no se puede deshacer. Se borrarán tu perfil, misiones, XP, progreso del Tablero Medieval, crónicas del Grimorio, tus hazañas del Gremio y se liberará tu @usuario.",
                        "This action is permanent and cannot be undone. Your profile, quests, XP, Medieval Board progress, Study Grimoire chronicles, and Guild feats will be deleted, and your @username will be released."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = colores.textoSecundario
                )

                if (esGoogle) {
                    Text(
                        text = loreTexto(
                            "Escribe $palabraConfirmacion y luego confirma tu identidad con Google para eliminar tu cuenta:",
                            "Type $palabraConfirmacion and then confirm your identity with Google to delete your account:"
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = colores.textoPrincipal
                    )

                    OutlinedTextField(
                        value = textoConfirmacion,
                        onValueChange = {
                            textoConfirmacion = it
                            onLimpiarError()
                        },
                        enabled = !authState.eliminandoCuenta,
                        label = { Text(loreTexto("Escribe $palabraConfirmacion", "Type $palabraConfirmacion")) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Characters,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                        shape = RoundedCornerShape(12.dp),
                        colors = loreTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Text(
                        text = loreTexto(
                            "Por seguridad, ingresa tu contraseña actual para confirmar la eliminación:",
                            "For security, enter your current password to confirm deletion:"
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = colores.textoPrincipal
                    )

                    OutlinedTextField(
                        value = contrasena,
                        onValueChange = {
                            contrasena = it
                            onLimpiarError()
                        },
                        enabled = !authState.eliminandoCuenta,
                        label = { Text(loreTexto("Contraseña actual", "Current password")) },
                        leadingIcon = { Icon(LoreIcons.Contrasena, null, tint = colores.error) },
                        trailingIcon = {
                            IconButton(onClick = { mostrarContrasena = !mostrarContrasena }) {
                                Icon(
                                    imageVector = if (mostrarContrasena) LoreIcons.OcultarContrasena else LoreIcons.VerContrasena,
                                    contentDescription = null,
                                    tint = colores.textoSecundario
                                )
                            }
                        },
                        visualTransformation = if (mostrarContrasena) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                        shape = RoundedCornerShape(12.dp),
                        colors = loreTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (authState.mensajeError != null) {
                    AvisoEstadoLore(mensaje = authState.mensajeError, esError = true)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onCerrar,
                        enabled = !authState.eliminandoCuenta,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(bordeSutil, colores.borde),
                        modifier = Modifier.weight(0.9f).height(46.dp)
                    ) {
                        Text(loreTexto("Cancelar", "Cancel"), color = colores.textoPrincipal)
                    }

                    Button(
                        onClick = {
                            focusManager.clearFocus()
                            onLimpiarError()
                            if (esGoogle) {
                                scope.launch {
                                    lanzarInicioConGoogle(
                                        context = context,
                                        esIngles = esIngles,
                                        onTokenObtenido = { idToken -> onConfirmar(null, idToken) },
                                        onError = onErrorGoogle
                                    )
                                }
                            } else {
                                onConfirmar(contrasena, null)
                            }
                        },
                        enabled = confirmacionLista && !authState.eliminandoCuenta,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colores.error,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.weight(1.25f).height(46.dp)
                    ) {
                        if (authState.eliminandoCuenta) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Text(
                                text = if (esGoogle) {
                                    loreTexto("Confirmar con Google", "Confirm with Google")
                                } else {
                                    loreTexto("Eliminar cuenta", "Delete account")
                                },
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectorPestanasSantuario(
    pestanaActiva: PestanaSantuario,
    onSeleccionar: (PestanaSantuario) -> Unit
) {
    val colores = LocalLoreColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = colores.superficie,
        border = BorderStroke(colores.bordeSutilDp.dp, colores.borde)
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            BotonPestanaSantuario(
                titulo = loreTexto("Botín y Tienda", "Loot & Shop"),
                icono = LoreIcons.Taberna,
                activa = pestanaActiva == PestanaSantuario.BOTIN_TIENDA,
                onClick = { onSeleccionar(PestanaSantuario.BOTIN_TIENDA) },
                modifier = Modifier.weight(1f)
            )
            BotonPestanaSantuario(
                titulo = loreTexto("Mi Ficha", "My Sheet"),
                icono = LoreIcons.Perfil,
                activa = pestanaActiva == PestanaSantuario.MI_FICHA,
                onClick = { onSeleccionar(PestanaSantuario.MI_FICHA) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun BotonPestanaSantuario(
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
        color = if (activa) colores.primarioHero else Color.Transparent,
        border = if (activa) BorderStroke(1.dp, colores.acentoOro) else null
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icono, null, tint = if (activa) colores.acentoOro else colores.textoSecundario, modifier = Modifier.size(17.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = titulo,
                style = MaterialTheme.typography.labelLarge,
                color = if (activa) colores.sobrePrimarioHero else colores.textoPrincipal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DialogoEditarPerfil(
    datosActuales: DatosPrivadosUsuario,
    avatarActual: Any?,
    onGuardar: (DatosRegistroLore, Uri?, Boolean) -> Unit,
    onCerrar: () -> Unit
) {
    val colores = LocalLoreColors.current
    val bordeDestacado = colores.bordeDestacadoDp.dp
    val esIngles = LocalLoreIdioma.current == IdiomaLore.INGLES
    val focusManager = LocalFocusManager.current

    var nombre by remember { mutableStateOf(datosActuales.nombre) }
    var apellido by remember { mutableStateOf(datosActuales.apellido) }
    var fechaNacimiento by remember { mutableStateOf(datosActuales.fechaNacimiento) }
    var edadTexto by remember { mutableStateOf(if (datosActuales.edad > 0) "${datosActuales.edad}" else "") }
    var pais by remember { mutableStateOf(datosActuales.pais) }
    var ciudad by remember { mutableStateOf(datosActuales.ciudad) }
    var carrera by remember { mutableStateOf(datosActuales.carrera) }
    var institucion by remember { mutableStateOf(datosActuales.institucion) }
    var nuevaFoto by remember { mutableStateOf<Uri?>(null) }
    var eliminarFoto by remember { mutableStateOf(false) }
    var errorValidacion by remember { mutableStateOf<String?>(null) }
    var mostrarCalendarioNacimiento by remember { mutableStateOf(false) }

    val selectorFoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            nuevaFoto = uri
            eliminarFoto = false
        }
    }

    val previewAvatar = if (eliminarFoto) null else (nuevaFoto ?: avatarActual)

    if (mostrarCalendarioNacimiento) {
        val estadoPicker = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { mostrarCalendarioNacimiento = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        estadoPicker.selectedDateMillis?.let { millis ->
                            val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = millis }
                            val texto = String.format(Locale.US, "%02d-%02d-%04d", cal.get(Calendar.DAY_OF_MONTH), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.YEAR))
                            fechaNacimiento = texto
                            CatalogoTiendaGremio.calcularEdadDesdeFecha(texto)?.let { edadTexto = "$it" }
                            errorValidacion = null
                        }
                        mostrarCalendarioNacimiento = false
                    }
                ) {
                    Text(loreTexto("Aceptar", "Accept"), style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarCalendarioNacimiento = false }) { Text(loreTexto("Cancelar", "Cancel")) }
            }
        ) {
            DatePicker(state = estadoPicker)
        }
    }

    Dialog(onDismissRequest = onCerrar) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = colores.superficieElevada),
            border = BorderStroke(bordeDestacado, colores.primario)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(loreTexto("Editar Perfil", "Edit Profile"), style = MaterialTheme.typography.titleLarge, color = colores.textoPrincipal)

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(modifier = Modifier.clickable { selectorFoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                        AvatarCircularLore(previewAvatar, datosActuales.iniciales, 72.dp, colores.acentoOro, colores.primarioSuave, colores.primario)
                        Box(
                            modifier = Modifier.align(Alignment.BottomEnd).size(24.dp).clip(CircleShape).background(colores.primarioHero),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(LoreIcons.AgregarFoto, loreTexto("Elegir foto", "Pick photo"), tint = colores.sobrePrimarioHero, modifier = Modifier.size(14.dp))
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        TextButton(
                            onClick = { selectorFoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(loreTexto("Cambiar foto", "Change photo"), style = MaterialTheme.typography.labelMedium, color = colores.primario)
                        }
                        if (previewAvatar != null) {
                            TextButton(
                                onClick = {
                                    nuevaFoto = null
                                    eliminarFoto = true
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(loreTexto("Quitar foto", "Remove photo"), style = MaterialTheme.typography.labelMedium, color = colores.error)
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = nombre,
                    onValueChange = { nombre = it; errorValidacion = null },
                    label = { Text(loreTexto("Nombre *", "First name *")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                    shape = RoundedCornerShape(12.dp),
                    colors = loreTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = apellido,
                    onValueChange = { apellido = it; errorValidacion = null },
                    label = { Text(loreTexto("Apellido *", "Last name *")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                    shape = RoundedCornerShape(12.dp),
                    colors = loreTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = fechaNacimiento,
                        onValueChange = {
                            fechaNacimiento = it
                            errorValidacion = null
                            CatalogoTiendaGremio.calcularEdadDesdeFecha(it)?.let { edadCalc -> edadTexto = "$edadCalc" }
                        },
                        label = { Text(loreTexto("Nacimiento *", "Birth date *")) },
                        placeholder = { Text("dd-mm-aaaa") },
                        trailingIcon = {
                            IconButton(onClick = { mostrarCalendarioNacimiento = true }) {
                                Icon(LoreIcons.Cumpleanos, loreTexto("Elegir fecha", "Pick date"), tint = colores.primario)
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Next) }),
                        shape = RoundedCornerShape(12.dp),
                        colors = loreTextFieldColors(),
                        modifier = Modifier.weight(1.45f)
                    )
                    OutlinedTextField(
                        value = edadTexto,
                        onValueChange = { edadTexto = it.filter { c -> c.isDigit() }.take(3); errorValidacion = null },
                        label = { Text(loreTexto("Edad *", "Age *")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = loreTextFieldColors(),
                        modifier = Modifier.weight(0.75f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pais,
                        onValueChange = { pais = it; errorValidacion = null },
                        label = { Text(loreTexto("País *", "Country *")) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Next) }),
                        shape = RoundedCornerShape(12.dp),
                        colors = loreTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = ciudad,
                        onValueChange = { ciudad = it; errorValidacion = null },
                        label = { Text(loreTexto("Ciudad *", "City *")) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                        shape = RoundedCornerShape(12.dp),
                        colors = loreTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = carrera,
                    onValueChange = { carrera = it; errorValidacion = null },
                    label = { Text(loreTexto("Carrera *", "Major *")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                    shape = RoundedCornerShape(12.dp),
                    colors = loreTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = institucion,
                    onValueChange = { institucion = it; errorValidacion = null },
                    label = { Text(loreTexto("Institución *", "Institution *")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    shape = RoundedCornerShape(12.dp),
                    colors = loreTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorValidacion != null) {
                    AvisoEstadoLore(mensaje = errorValidacion!!, esError = true)
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onCerrar) { Text(loreTexto("Cancelar", "Cancel")) }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            focusManager.clearFocus()
                            val edadFinal = edadTexto.toIntOrNull()
                                ?: CatalogoTiendaGremio.calcularEdadDesdeFecha(fechaNacimiento)
                                ?: datosActuales.edad

                            val error = when {
                                nombre.trim().length < 2 -> if (esIngles) "Enter your first name." else "Ingresa tu nombre."
                                apellido.trim().length < 2 -> if (esIngles) "Enter your last name." else "Ingresa tu apellido."
                                fechaNacimiento.trim().length < 8 -> if (esIngles) "Enter a valid birth date (dd-mm-yyyy)." else "Ingresa tu fecha de nacimiento (dd-mm-aaaa)."
                                edadFinal !in 5..110 -> if (esIngles) "Enter a valid age." else "Ingresa una edad válida."
                                pais.trim().length < 2 -> if (esIngles) "Enter your country." else "Ingresa tu país."
                                ciudad.trim().length < 2 -> if (esIngles) "Enter your city." else "Ingresa tu ciudad."
                                carrera.trim().length < 2 -> if (esIngles) "Enter your major." else "Ingresa tu carrera."
                                institucion.trim().length < 2 -> if (esIngles) "Enter your institution." else "Ingresa tu institución."
                                else -> null
                            }

                            if (error != null) {
                                errorValidacion = error
                                return@Button
                            }

                            onGuardar(
                                DatosRegistroLore(
                                    nombreUsuario = datosActuales.nombreUsuario,
                                    nombre = nombre.trim(),
                                    apellido = apellido.trim(),
                                    fechaNacimiento = fechaNacimiento.trim(),
                                    edad = edadFinal,
                                    pais = pais.trim(),
                                    ciudad = ciudad.trim(),
                                    carrera = carrera.trim(),
                                    institucion = institucion.trim(),
                                    privacidad = datosActuales.privacidad
                                ),
                                nuevaFoto,
                                eliminarFoto
                            )
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colores.primarioHero,
                            contentColor = colores.sobrePrimarioHero
                        )
                    ) {
                        Icon(LoreIcons.Guardar, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(loreTexto("Guardar", "Save"), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun PanelAccesibilidadLore(
    preferencias: PreferenciasLore,
    onCambiarModoNocturno: (Boolean) -> Unit,
    onCambiarAltoContraste: (Boolean) -> Unit,
    onCambiarReducirAnimaciones: (Boolean) -> Unit,
    onCambiarSonidosActivos: (Boolean) -> Unit,
    onCambiarVibracionActiva: (Boolean) -> Unit,
    onCambiarEscalaTexto: (EscalaTextoLore) -> Unit,
    onCambiarIdioma: (IdiomaLore) -> Unit,
    onRestablecerPreferencias: () -> Unit
) {
    val colores = LocalLoreColors.current
    val bordeSutil = colores.bordeSutilDp.dp
    val bordeDestacado = colores.bordeDestacadoDp.dp
    val feedback = LocalLoreFeedback.current

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colores.superficie),
        border = BorderStroke(bordeSutil, colores.borde)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    Icon(LoreIcons.Preferencias, null, tint = colores.primario)
                    Text(loreTexto("Accesibilidad y Preferencias", "Accessibility & Preferences"), style = MaterialTheme.typography.titleMedium, color = colores.textoPrincipal)
                }
                IconButton(onClick = onRestablecerPreferencias) {
                    Icon(LoreIcons.Reintentar, loreTexto("Restablecer preferencias", "Reset preferences"), tint = colores.textoSecundario)
                }
            }

            FilaInterruptorPreferencia(LoreIcons.ModoNocturno, loreTexto("Modo Nocturno", "Night Mode"), activo = preferencias.modoNocturno, onCambio = onCambiarModoNocturno)
            HorizontalDivider(color = colores.borde)

            FilaInterruptorPreferencia(
                LoreIcons.AltoContraste,
                loreTexto("Alto contraste", "High Contrast"),
                loreTexto("Refuerza bordes y legibilidad de textos", "Sharpens borders and strengthens text readability"),
                preferencias.altoContraste,
                onCambiarAltoContraste
            )
            HorizontalDivider(color = colores.borde)

            FilaInterruptorPreferencia(
                LoreIcons.Accesibilidad,
                loreTexto("Reducir animaciones", "Reduce Motion"),
                loreTexto("Minimiza movimientos, sacudidas y transiciones visuales", "Minimizes screen motion, shakes, and transitions"),
                preferencias.reducirAnimaciones,
                onCambiarReducirAnimaciones
            )
            HorizontalDivider(color = colores.borde)

            FilaInterruptorPreferencia(
                LoreIcons.SonidoActivo,
                loreTexto("Sonidos de la app", "App Sounds"),
                loreTexto("Efectos al lanzar dados, combatir jefes y abrir cofres", "Sound effects for rolling dice, boss fights, and chests"),
                preferencias.sonidosActivos
            ) { activo ->
                onCambiarSonidosActivos(activo)
                if (activo) feedback.reproducirSonido(EfectoSonidoLore.CLIC_BOTON)
            }
            HorizontalDivider(color = colores.borde)

            FilaInterruptorPreferencia(
                LoreIcons.Vibracion,
                loreTexto("Vibración", "Vibration"),
                loreTexto("Respuesta táctil en golpes, victorias y recompensas", "Tactile feedback on hits, victories, and rewards"),
                preferencias.vibracionActiva
            ) { activo ->
                onCambiarVibracionActiva(activo)
                if (activo) feedback.vibrar(PatronHapticoLore.LIGERO)
            }
            HorizontalDivider(color = colores.borde)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(LoreIcons.TamanoTexto, null, tint = colores.primario, modifier = Modifier.size(20.dp))
                    Text(loreTexto("Tamaño de texto", "Text Size"), style = MaterialTheme.typography.titleSmall, color = colores.textoPrincipal)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EscalaTextoLore.entries.forEach { escala ->
                        val seleccionada = preferencias.escalaTexto == escala
                        val etiquetaPorcentaje = "${(escala.factor * 100f).roundToInt()}%"
                        FilterChip(
                            selected = seleccionada,
                            onClick = { onCambiarEscalaTexto(escala) },
                            label = {
                                Text(
                                    text = etiquetaPorcentaje,
                                    style = MaterialTheme.typography.labelMedium.conNumerosTabulares(),
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = colores.superficieSutil,
                                labelColor = colores.textoPrincipal,
                                selectedContainerColor = colores.primarioHero,
                                selectedLabelColor = colores.sobrePrimarioHero
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = seleccionada,
                                borderColor = colores.borde,
                                selectedBorderColor = colores.acentoOro,
                                borderWidth = bordeSutil,
                                selectedBorderWidth = bordeDestacado
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            HorizontalDivider(color = colores.borde)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(LoreIcons.Idioma, null, tint = colores.primario, modifier = Modifier.size(20.dp))
                    Text(loreTexto("Idioma de la interfaz", "Interface Language"), style = MaterialTheme.typography.titleSmall, color = colores.textoPrincipal)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IdiomaLore.entries.forEach { idioma ->
                        val seleccionado = preferencias.idioma == idioma
                        FilterChip(
                            selected = seleccionado,
                            onClick = { onCambiarIdioma(idioma) },
                            label = { Text(idioma.etiquetaNativa, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = colores.superficieSutil,
                                labelColor = colores.textoPrincipal,
                                selectedContainerColor = colores.primarioHero,
                                selectedLabelColor = colores.sobrePrimarioHero
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = seleccionado,
                                borderColor = colores.borde,
                                selectedBorderColor = colores.acentoOro,
                                borderWidth = bordeSutil,
                                selectedBorderWidth = bordeDestacado
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FilaInterruptorPreferencia(
    icono: ImageVector,
    titulo: String,
    subtitulo: String = "",
    activo: Boolean,
    onCambio: (Boolean) -> Unit
) {
    val colores = LocalLoreColors.current
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(icono, null, tint = colores.primario, modifier = Modifier.size(22.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(titulo, style = MaterialTheme.typography.titleSmall, color = colores.textoPrincipal)
            if (subtitulo.isNotBlank()) Text(subtitulo, style = MaterialTheme.typography.bodySmall, color = colores.textoSecundario)
        }
        Switch(
            checked = activo,
            onCheckedChange = onCambio,
            colors = SwitchDefaults.colors(checkedThumbColor = colores.sobrePrimario, checkedTrackColor = colores.primario, uncheckedBorderColor = colores.borde)
        )
    }
}

@Composable
private fun TarjetaRecurso(
    titulo: String,
    valor: String,
    icono: ImageVector,
    colorIcono: Color,
    reducirAnimaciones: Boolean,
    modifier: Modifier = Modifier
) {
    val colores = LocalLoreColors.current
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = colores.superficie),
        border = BorderStroke(colores.bordeSutilDp.dp, colores.borde)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(icono, null, tint = colorIcono, modifier = Modifier.size(20.dp))
            AnimatedContent(
                targetState = valor,
                transitionSpec = {
                    if (reducirAnimaciones) EnterTransition.None togetherWith ExitTransition.None
                    else (fadeIn(tween(200)) + slideInVertically(tween(200)) { it / 3 }) togetherWith
                            (fadeOut(tween(130)) + slideOutVertically(tween(130)) { -it / 3 })
                },
                label = "recursoAnim_$titulo"
            ) { cantidad ->
                Text(
                    text = cantidad,
                    style = MaterialTheme.typography.titleLarge.conNumerosTabulares(),
                    color = colores.textoPrincipal
                )
            }
            Text(titulo, style = MaterialTheme.typography.labelSmall, color = colores.textoSecundario)
        }
    }
}

@Composable
private fun FilaTienda(
    nombre: String,
    detalle: String,
    costo: Int,
    monedasUsuario: Int,
    onComprar: () -> Unit
) {
    val colores = LocalLoreColors.current
    val puedeComprar = monedasUsuario >= costo

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(nombre, style = MaterialTheme.typography.titleSmall, color = colores.textoPrincipal)
            Text(detalle, style = MaterialTheme.typography.bodySmall, color = colores.textoSecundario)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Button(
            onClick = onComprar,
            enabled = puedeComprar,
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = colores.primarioHero,
                contentColor = colores.sobrePrimarioHero,
                disabledContainerColor = colores.superficieSutil,
                disabledContentColor = colores.textoSecundario.copy(alpha = 0.6f)
            ),
            border = if (puedeComprar) BorderStroke(1.dp, colores.acentoOro) else BorderStroke(colores.bordeSutilDp.dp, colores.borde),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Icon(
                imageVector = LoreIcons.Moneda,
                contentDescription = loreTexto("Monedas", "Coins"),
                tint = if (puedeComprar) colores.acentoOro else colores.textoSecundario.copy(alpha = 0.55f),
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "$costo",
                style = MaterialTheme.typography.labelLarge.conNumerosTabulares()
            )
        }
    }
}

@Composable
private fun AtributoBarra(nombre: String, nivel: Int, progreso: Float, reducirAnimaciones: Boolean) {
    val colores = LocalLoreColors.current
    var barraVisible by remember(nombre) { mutableStateOf(reducirAnimaciones) }
    LaunchedEffect(nombre) { barraVisible = true }

    val progresoAnimado by animateFloatAsState(
        targetValue = if (barraVisible || reducirAnimaciones) progreso.coerceIn(0f, 1f) else 0f,
        animationSpec = if (reducirAnimaciones) snap() else tween(600, easing = FastOutSlowInEasing),
        label = "atributoProgreso_$nombre"
    )

    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(nombre, style = MaterialTheme.typography.bodyMedium, color = colores.textoPrincipal)
            Text(
                text = "NV. $nivel",
                style = MaterialTheme.typography.labelLarge.conNumerosTabulares(),
                color = colores.primario
            )
        }
        BarraProgresoLore(
            progreso = progresoAnimado,
            alto = 8.dp,
            colorIndicador = colores.primario,
            colorRiel = colores.primarioSuave
        )
    }
}
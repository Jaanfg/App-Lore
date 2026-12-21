package com.jaanfg.lore.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.jaanfg.lore.audio.EfectoSonidoLore
import com.jaanfg.lore.audio.LocalLoreFeedback
import com.jaanfg.lore.audio.PatronHapticoLore
import com.jaanfg.lore.model.ConfiguracionOraculo
import com.jaanfg.lore.model.ContextoOraculoUsuario
import com.jaanfg.lore.model.ContextoPaywallPro
import com.jaanfg.lore.model.CronicaGrimorio
import com.jaanfg.lore.model.MisionSugeridaOraculo
import com.jaanfg.lore.model.ProveedorOraculo
import com.jaanfg.lore.ui.theme.*
import com.jaanfg.lore.viewmodel.OraculoUiState

private enum class PestanaOraculo {
    MISIONES_IA,
    COMBATE_IA
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OraculoScreen(
    uiState: OraculoUiState,
    contextoUsuario: ContextoOraculoUsuario,
    cronicasDisponibles: List<CronicaGrimorio>,
    onGuardarConfiguracion: (ConfiguracionOraculo) -> Unit,
    onGenerarMisiones: () -> Unit,
    onAlternarMisionSugerida: (String) -> Unit,
    onAgregarMisionesAlTablero: (List<MisionSugeridaOraculo>) -> Unit,
    onIniciarCombate: (CronicaGrimorio) -> Unit,
    onResponderPregunta: (Int) -> Unit,
    onAvanzarPregunta: () -> Unit,
    onReiniciarCombate: () -> Unit,
    onAbrirPaywall: (ContextoPaywallPro) -> Unit = {},
    onIrALorePro: () -> Unit = {},
    onLimpiarMensajes: () -> Unit,
    onVolver: () -> Unit
) {
    val colores = LocalLoreColors.current
    val planLore = LocalLorePlan.current
    val esProActivo = uiState.esUsuarioPro || planLore.esPro
    val puedeConsultarAhora = esProActivo || uiState.puedeConsultarHoy
    val bordeSutil = colores.bordeSutilDp.dp
    val bordeDestacado = colores.bordeDestacadoDp.dp
    val feedback = LocalLoreFeedback.current

    var pestanaActiva by remember { mutableStateOf(PestanaOraculo.MISIONES_IA) }
    var mostrarConfiguracion by remember { mutableStateOf(false) }

    if (mostrarConfiguracion) {
        DialogoConfiguracionOraculo(
            configActual = uiState.configuracion,
            onGuardar = { nueva ->
                onGuardarConfiguracion(nueva)
                mostrarConfiguracion = false
            },
            onCerrar = { mostrarConfiguracion = false }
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
                                Icon(LoreIcons.MagiaIa, null, tint = colores.acentoOro, modifier = Modifier.size(22.dp))
                                Text(
                                    text = loreTexto("Oráculo del Grimorio", "Grimoire Oracle"),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = colores.textoPrincipal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        },
                        actions = {
                            IconButton(onClick = { mostrarConfiguracion = true }) {
                                Icon(
                                    imageVector = LoreIcons.Ajustes,
                                    contentDescription = loreTexto("Configurar motor IA", "Configure AI engine"),
                                    tint = colores.primario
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
                // Cabecera de estado del motor + cuota diaria / Lore Pro ilimitado
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = colores.primarioHero),
                    border = BorderStroke(bordeDestacado, colores.acentoOro)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colores.acentoOro.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, colores.acentoOro)
                            ) {
                                Icon(
                                    imageVector = if (esProActivo) Icons.Rounded.WorkspacePremium else LoreIcons.MagiaIa,
                                    contentDescription = null,
                                    tint = colores.acentoOro,
                                    modifier = Modifier.padding(8.dp).size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = loreTexto(
                                        uiState.configuracion.proveedor.tituloEs,
                                        uiState.configuracion.proveedor.tituloEn
                                    ),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colores.sobrePrimarioHero,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val subEstado = when {
                                    esProActivo -> loreTexto(
                                        "Lore Pro · Consultas ilimitadas",
                                        "Lore Pro · Unlimited queries"
                                    )
                                    uiState.configuracion.proveedor == ProveedorOraculo.CLOUD_PROXY -> loreTexto(
                                        "Consultas hoy: ${uiState.consultasRestantesHoy}/${uiState.limiteDiarioGratis} · Se recargan cada día",
                                        "Daily queries left: ${uiState.consultasRestantesHoy}/${uiState.limiteDiarioGratis}"
                                    )
                                    else -> loreTexto(
                                        "Sin límite diario (ejecución directa)",
                                        "Unlimited daily usage (direct mode)"
                                    )
                                }
                                Text(
                                    text = subEstado,
                                    style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                                    color = colores.acentoOro
                                )
                            }
                            OutlinedButton(
                                onClick = { mostrarConfiguracion = true },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, colores.acentoOro.copy(alpha = 0.8f)),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = loreTexto("Motor", "Engine"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colores.sobrePrimarioHero
                                )
                            }
                        }

                        if (!esProActivo &&
                            uiState.configuracion.proveedor == ProveedorOraculo.CLOUD_PROXY &&
                            uiState.consultasRestantesHoy == 0
                        ) {
                            Button(
                                onClick = {
                                    onAbrirPaywall(ContextoPaywallPro.LIMITE_ORACULO_IA)
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colores.acentoOro,
                                    contentColor = colores.sobreAcentoOro
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.WorkspacePremium, null, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = loreTexto("Desbloquear Oráculo Ilimitado (Lore Pro)", "Unlock Unlimited Oracle (Lore Pro)"),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Selector de pestañas: Misiones IA vs Combate de Preguntas
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(13.dp),
                    color = colores.superficieSutil,
                    border = BorderStroke(bordeSutil, colores.borde)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(
                            Triple(PestanaOraculo.MISIONES_IA, loreTexto("Misiones IA", "AI Quests"), LoreIcons.Misiones),
                            Triple(PestanaOraculo.COMBATE_IA, loreTexto("Combate IA", "AI Quiz Duel"), LoreIcons.EspadaRaid)
                        ).forEach { (tab, etiqueta, icono) ->
                            val seleccionada = pestanaActiva == tab
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (seleccionada) colores.primarioHero else Color.Transparent)
                                    .then(
                                        if (seleccionada) Modifier.border(1.dp, colores.acentoOro, RoundedCornerShape(10.dp))
                                        else Modifier
                                    )
                                    .clickable { pestanaActiva = tab }
                                    .padding(vertical = 9.dp, horizontal = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = icono,
                                    contentDescription = null,
                                    tint = if (seleccionada) colores.acentoOro else colores.textoSecundario,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = etiqueta,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (seleccionada) FontWeight.Bold else FontWeight.Medium,
                                    color = if (seleccionada) colores.sobrePrimarioHero else colores.textoSecundario,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                if (uiState.mensajeFeedback != null) {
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
                                text = uiState.mensajeFeedback,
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

                if (uiState.mensajeError != null) {
                    AvisoEstadoLore(mensaje = uiState.mensajeError, esError = true)
                    if (!esProActivo && uiState.consultasRestantesHoy == 0) {
                        TextButton(
                            onClick = { onIrALorePro() },
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text(
                                text = loreTexto("Ver planes Lore Pro", "View Lore Pro plans"),
                                color = colores.primario
                            )
                        }
                    }
                }

                when (pestanaActiva) {
                    PestanaOraculo.MISIONES_IA -> {
                        SeccionMisionesOraculo(
                            uiState = uiState,
                            puedeConsultarAhora = puedeConsultarAhora,
                            contextoUsuario = contextoUsuario,
                            onGenerarMisiones = {
                                if (!puedeConsultarAhora) {
                                    onAbrirPaywall(ContextoPaywallPro.LIMITE_ORACULO_IA)
                                } else {
                                    feedback.feedbackEvento(EfectoSonidoLore.CLIC_BOTON, PatronHapticoLore.LIGERO, 0.7f)
                                    onGenerarMisiones()
                                }
                            },
                            onAlternarSeleccion = onAlternarMisionSugerida,
                            onAgregarSeleccionadas = { lista ->
                                feedback.feedbackEvento(EfectoSonidoLore.VICTORIA, PatronHapticoLore.EXITO, 0.8f)
                                onAgregarMisionesAlTablero(lista)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    PestanaOraculo.COMBATE_IA -> {
                        SeccionCombatePreguntasOraculo(
                            uiState = uiState,
                            esProActivo = esProActivo,
                            puedeConsultarAhora = puedeConsultarAhora,
                            cronicasDisponibles = cronicasDisponibles,
                            onIniciarCombate = { cronica ->
                                if (!puedeConsultarAhora) {
                                    onAbrirPaywall(ContextoPaywallPro.LIMITE_ORACULO_IA)
                                } else {
                                    feedback.feedbackEvento(EfectoSonidoLore.GOLPE_JEFE, PatronHapticoLore.IMPACTO, 0.7f)
                                    onIniciarCombate(cronica)
                                }
                            },
                            onResponder = { idx ->
                                val pregunta = uiState.preguntasCombate.getOrNull(uiState.indicePreguntaActual)
                                if (pregunta != null && idx == pregunta.indiceCorrecto) {
                                    feedback.feedbackEvento(EfectoSonidoLore.VICTORIA, PatronHapticoLore.EXITO, 0.75f)
                                } else {
                                    feedback.feedbackEvento(EfectoSonidoLore.DERROTA, PatronHapticoLore.ERROR, 0.75f)
                                }
                                onResponderPregunta(idx)
                            },
                            onAvanzar = {
                                feedback.vibrar(PatronHapticoLore.LIGERO)
                                onAvanzarPregunta()
                            },
                            onReiniciar = onReiniciarCombate,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SeccionMisionesOraculo(
    uiState: OraculoUiState,
    puedeConsultarAhora: Boolean,
    contextoUsuario: ContextoOraculoUsuario,
    onGenerarMisiones: () -> Unit,
    onAlternarSeleccion: (String) -> Unit,
    onAgregarSeleccionadas: (List<MisionSugeridaOraculo>) -> Unit,
    modifier: Modifier = Modifier
) {
    val colores = LocalLoreColors.current
    val bordeSutil = colores.bordeSutilDp.dp
    val bordeDestacado = colores.bordeDestacadoDp.dp
    val seleccionadas = uiState.misionesSugeridas.filter { it.seleccionada }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = colores.superficie),
            border = BorderStroke(bordeSutil, colores.borde)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = loreTexto("Contexto actual del Oráculo", "Current Oracle Context"),
                    style = MaterialTheme.typography.titleSmall,
                    color = colores.textoPrincipal
                )
                val resumenCarrera = contextoUsuario.carrera.ifBlank { loreTexto("Perfil universal", "Universal profile") }
                val resumenRamos = if (contextoUsuario.asignaturasCursando.isNotEmpty()) {
                    contextoUsuario.asignaturasCursando.take(4).joinToString(", ")
                } else {
                    loreTexto("Sin ramos cargados aún", "No subjects added yet")
                }
                val resumenLugar = contextoUsuario.lugarActual.ifBlank { loreTexto("Sin ubicación fija", "No fixed spot") }

                Text(
                    text = loreTexto(
                        "Carrera: $resumenCarrera · Nivel ${contextoUsuario.nivelActual}\nAsignaturas: $resumenRamos\nLugar GPS: $resumenLugar",
                        "Major: $resumenCarrera · Level ${contextoUsuario.nivelActual}\nSubjects: $resumenRamos\nGPS Spot: $resumenLugar"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = colores.textoSecundario
                )

                Button(
                    onClick = onGenerarMisiones,
                    enabled = !uiState.generandoMisiones,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colores.acentoOro,
                        contentColor = colores.sobreAcentoOro
                    ),
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    if (uiState.generandoMisiones) {
                        CircularProgressIndicator(
                            color = colores.sobreAcentoOro,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(loreTexto("Consultando al Oráculo...", "Consulting Oracle..."), style = MaterialTheme.typography.labelLarge)
                    } else if (!puedeConsultarAhora) {
                        Icon(Icons.Rounded.WorkspacePremium, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(loreTexto("Desbloquear consultas ilimitadas", "Unlock unlimited queries"), style = MaterialTheme.typography.labelLarge)
                    } else {
                        Icon(LoreIcons.MagiaIa, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(loreTexto("Generar misiones progresivas", "Generate progressive quests"), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        if (uiState.avisoFuente != null && uiState.misionesSugeridas.isNotEmpty()) {
            Text(
                text = uiState.avisoFuente,
                style = MaterialTheme.typography.labelSmall,
                color = colores.primario
            )
        }

        if (uiState.misionesSugeridas.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 24.dp)
                ) {
                    Icon(LoreIcons.Estrellas, null, tint = colores.acentoOro, modifier = Modifier.size(36.dp))
                    Text(
                        text = loreTexto("Misiones adaptadas a tu semestre", "Quests tailored to your semester"),
                        style = MaterialTheme.typography.titleSmall,
                        color = colores.textoPrincipal,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = loreTexto(
                            "El Oráculo analiza tus asignaturas, próximas entregas y ubicación para proponer una ruta progresiva de estudio.",
                            "The Oracle analyzes your subjects, upcoming deadlines, and location to suggest a progressive study path."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = colores.textoSecundario,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 8.dp)
            ) {
                items(uiState.misionesSugeridas, key = { it.idTemporal }) { mision ->
                    val colorMetal = when {
                        mision.dificultad.contains("Oro", ignoreCase = true) -> colores.rangoOro
                        mision.dificultad.contains("Plata", ignoreCase = true) -> colores.rangoPlata
                        else -> colores.rangoBronce
                    }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onAlternarSeleccion(mision.idTemporal) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (mision.seleccionada) colores.superficie else colores.superficieSutil.copy(alpha = 0.65f),
                        border = BorderStroke(
                            width = if (mision.seleccionada) 1.5.dp else bordeSutil,
                            color = if (mision.seleccionada) colores.primario.copy(alpha = 0.7f) else colores.borde
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Checkbox(
                                checked = mision.seleccionada,
                                onCheckedChange = { onAlternarSeleccion(mision.idTemporal) }
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = mision.titulo,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colores.textoPrincipal
                                )
                                Text(
                                    text = "${mision.asignatura} · ${mision.fechaEntrega} · ${mision.dificultad.substringBefore(" ")}",
                                    style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                                    fontWeight = FontWeight.Bold,
                                    color = colorMetal
                                )
                                Text(
                                    text = mision.descripcion,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colores.textoSecundario
                                )
                                if (mision.motivoContexto.isNotBlank()) {
                                    Text(
                                        text = mision.motivoContexto,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colores.primario
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Button(
                onClick = { onAgregarSeleccionadas(seleccionadas) },
                enabled = seleccionadas.isNotEmpty(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colores.primarioHero,
                    contentColor = colores.sobrePrimarioHero
                ),
                border = if (seleccionadas.isNotEmpty()) BorderStroke(bordeDestacado, colores.acentoOro) else null,
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Icon(LoreIcons.Agregar, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = loreTexto(
                        "Enviar ${lorePlural(seleccionadas.size, "misión", "misiones", "quest", "quests")} al Tablero",
                        "Send ${lorePlural(seleccionadas.size, "misión", "misiones", "quest", "quests")} to Board"
                    ),
                    style = MaterialTheme.typography.labelLarge.conNumerosTabulares()
                )
            }
        }
    }
}

@Composable
private fun SeccionCombatePreguntasOraculo(
    uiState: OraculoUiState,
    esProActivo: Boolean,
    puedeConsultarAhora: Boolean,
    cronicasDisponibles: List<CronicaGrimorio>,
    onIniciarCombate: (CronicaGrimorio) -> Unit,
    onResponder: (Int) -> Unit,
    onAvanzar: () -> Unit,
    onReiniciar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colores = LocalLoreColors.current
    val bordeSutil = colores.bordeSutilDp.dp
    val bordeDestacado = colores.bordeDestacadoDp.dp

    when {
        uiState.generandoPreguntas -> {
            Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(color = colores.primario)
                    Text(
                        text = loreTexto("Preparando preguntas desde tu material...", "Preparing quiz from your study material..."),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colores.textoPrincipal,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        uiState.combateTerminado -> {
            val total = uiState.preguntasCombate.size.coerceAtLeast(1)
            val bono = if (esProActivo) 1.25f else 1f
            val xpGanada = (uiState.aciertosCombate * 35 * bono).toInt()
            val monedasGanadas = (uiState.aciertosCombate * 12 * bono).toInt()

            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = colores.superficie),
                    border = BorderStroke(bordeDestacado, colores.acentoOro)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(colores.acentoOroSuave),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(LoreIcons.Trofeo, null, tint = colores.acentoOro, modifier = Modifier.size(40.dp))
                        }
                        Text(
                            text = loreTexto("Combate Completado", "Quiz Duel Complete"),
                            style = MaterialTheme.typography.headlineSmall,
                            color = colores.textoPrincipal
                        )
                        Text(
                            text = uiState.cronicaCombateTitulo,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colores.textoSecundario,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = loreTexto(
                                "${uiState.aciertosCombate} de $total respuestas correctas",
                                "${uiState.aciertosCombate} of $total correct answers"
                            ),
                            style = MaterialTheme.typography.titleMedium.conNumerosTabulares(),
                            color = colores.primario
                        )
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colores.exitoSuave,
                            border = BorderStroke(1.dp, colores.exito)
                        ) {
                            Text(
                                text = loreTexto(
                                    "Recompensa acreditada: +$xpGanada XP · +$monedasGanadas monedas",
                                    "Reward credited: +$xpGanada XP · +$monedasGanadas coins"
                                ),
                                style = MaterialTheme.typography.labelLarge.conNumerosTabulares(),
                                color = colores.exito,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                        Button(
                            onClick = onReiniciar,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colores.primarioHero,
                                contentColor = colores.sobrePrimarioHero
                            ),
                            border = BorderStroke(1.dp, colores.acentoOro),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text(loreTexto("Elegir otro material", "Choose another chronicle"), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        uiState.combateEnCurso && uiState.preguntasCombate.isNotEmpty() -> {
            val pregunta = uiState.preguntasCombate[uiState.indicePreguntaActual]
            val total = uiState.preguntasCombate.size
            val progreso = (uiState.indicePreguntaActual + 1).toFloat() / total.toFloat()
            val respondida = uiState.opcionSeleccionada != null

            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = loreTexto(
                            "Pregunta ${uiState.indicePreguntaActual + 1} de $total",
                            "Question ${uiState.indicePreguntaActual + 1} of $total"
                        ),
                        style = MaterialTheme.typography.labelLarge.conNumerosTabulares(),
                        color = colores.primario
                    )
                    Text(
                        text = loreTexto("Aciertos: ${uiState.aciertosCombate}", "Score: ${uiState.aciertosCombate}"),
                        style = MaterialTheme.typography.labelLarge.conNumerosTabulares(),
                        color = colores.acentoOro
                    )
                }

                BarraProgresoLore(
                    progreso = progreso,
                    alto = 7.dp,
                    colorIndicador = colores.acentoOro,
                    colorRiel = colores.primarioSuave
                )

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = colores.superficie),
                    border = BorderStroke(bordeSutil, colores.borde)
                ) {
                    Text(
                        text = pregunta.pregunta,
                        style = MaterialTheme.typography.titleMedium,
                        color = colores.textoPrincipal,
                        modifier = Modifier.padding(16.dp)
                    )
                }

                pregunta.opciones.forEachIndexed { idx, opcion ->
                    val esCorrecta = idx == pregunta.indiceCorrecto
                    val fueElegida = idx == uiState.opcionSeleccionada

                    val fondo = when {
                        !respondida -> colores.superficie
                        esCorrecta -> colores.exitoSuave
                        fueElegida -> colores.errorSuave
                        else -> colores.superficieSutil.copy(alpha = 0.65f)
                    }
                    val colorBorde = when {
                        !respondida -> colores.borde
                        esCorrecta -> colores.exito
                        fueElegida -> colores.error
                        else -> colores.borde
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(13.dp))
                            .clickable(enabled = !respondida) { onResponder(idx) },
                        shape = RoundedCornerShape(13.dp),
                        color = fondo,
                        border = BorderStroke(if (respondida && (esCorrecta || fueElegida)) 1.8.dp else bordeSutil, colorBorde)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val letra = ('A' + idx).toString()
                            Surface(
                                shape = CircleShape,
                                color = if (respondida && esCorrecta) colores.exito else colores.primarioSuave
                            ) {
                                Text(
                                    text = letra,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (respondida && esCorrecta) Color.White else colores.primario,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                text = opcion,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colores.textoPrincipal,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                if (respondida) {
                    val acerto = uiState.opcionSeleccionada == pregunta.indiceCorrecto
                    AvisoEstadoLore(
                        mensaje = pregunta.explicacion,
                        esError = !acerto
                    )

                    Button(
                        onClick = onAvanzar,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colores.primarioHero,
                            contentColor = colores.sobrePrimarioHero
                        ),
                        border = BorderStroke(bordeDestacado, colores.acentoOro),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text(
                            text = if (uiState.indicePreguntaActual + 1 < total) {
                                loreTexto("Siguiente pregunta", "Next question")
                            } else {
                                loreTexto("Reclamar recompensa", "Claim reward")
                            },
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                TextButton(
                    onClick = onReiniciar,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(loreTexto("Salir del combate", "Exit duel"), color = colores.textoSecundario)
                }
            }
        }

        else -> {
            Column(
                modifier = modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = loreTexto(
                        "Elige una crónica, apunte OCR o PDF/EPUB del Grimorio para iniciar un Combate de Preguntas:",
                        "Pick a Grimoire chronicle, OCR note, or PDF/EPUB to start a Quiz Duel:"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = colores.textoSecundario
                )

                if (cronicasDisponibles.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = colores.superficie),
                            border = BorderStroke(bordeSutil, colores.borde)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(LoreIcons.Grimorio, null, tint = colores.acentoOro, modifier = Modifier.size(34.dp))
                                Text(
                                    text = loreTexto("Sin material en el Grimorio", "No Grimoire material yet"),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colores.textoPrincipal
                                )
                                Text(
                                    text = loreTexto(
                                        "Crea una crónica, escanea una pizarra con OCR o sube un PDF/EPUB para combatir con preguntas reales de tu estudio.",
                                        "Create a chronicle, scan a whiteboard with OCR, or upload a PDF/EPUB to duel with questions from your material."
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colores.textoSecundario,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(cronicasDisponibles, key = { it.id }) { cronica ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onIniciarCombate(cronica) },
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = colores.superficie),
                                border = BorderStroke(bordeSutil, colores.borde)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (cronica.tieneDocumentoAdjunto) {
                                        PortadaDocumentoLocal(
                                            rutaLocal = cronica.documentoRutaLocal,
                                            tipo = cronica.documentoTipo,
                                            urlRespaldo = cronica.urlPortadaLibro,
                                            ancho = 40.dp,
                                            alto = 54.dp
                                        )
                                    } else {
                                        Surface(shape = RoundedCornerShape(10.dp), color = colores.primarioSuave) {
                                            Icon(
                                                imageVector = LoreIcons.Notas,
                                                contentDescription = null,
                                                tint = colores.primario,
                                                modifier = Modifier.padding(10.dp).size(20.dp)
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = cronica.titulo.ifBlank { cronica.documentoNombre },
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colores.textoPrincipal,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val detalle = listOf(
                                            cronica.asignatura.ifBlank { loreTexto("Lectura libre", "Free reading") },
                                            cronica.documentoTipo.takeIf { it.isNotBlank() }
                                        ).filterNotNull().joinToString(" · ")
                                        Text(
                                            text = detalle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colores.textoSecundario,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    FilledTonalButton(
                                        onClick = { onIniciarCombate(cronica) },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = colores.acentoOroSuave,
                                            contentColor = colores.textoPrincipal
                                        ),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (puedeConsultarAhora) LoreIcons.EspadaRaid else Icons.Rounded.WorkspacePremium,
                                            contentDescription = null,
                                            tint = colores.acentoOro,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (puedeConsultarAhora) {
                                                loreTexto("Combatir", "Duel")
                                            } else {
                                                loreTexto("Pro", "Pro")
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold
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
private fun DialogoConfiguracionOraculo(
    configActual: ConfiguracionOraculo,
    onGuardar: (ConfiguracionOraculo) -> Unit,
    onCerrar: () -> Unit
) {
    val colores = LocalLoreColors.current
    val bordeSutil = colores.bordeSutilDp.dp
    val bordeDestacado = colores.bordeDestacadoDp.dp

    var proveedor by remember { mutableStateOf(configActual.proveedor) }
    var urlProxy by remember { mutableStateOf(configActual.urlProxy) }
    var urlOllama by remember { mutableStateOf(configActual.urlOllama) }
    var modeloOllama by remember { mutableStateOf(configActual.modeloOllama) }

    Dialog(onDismissRequest = onCerrar) {
        Card(
            modifier = Modifier.fillMaxWidth().imePadding(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = colores.superficieElevada),
            border = BorderStroke(bordeDestacado, colores.acentoOro)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(LoreIcons.Ajustes, null, tint = colores.primario)
                    Text(
                        text = loreTexto("Motor del Oráculo IA", "Oracle AI Engine"),
                        style = MaterialTheme.typography.titleLarge,
                        color = colores.textoPrincipal
                    )
                }

                ProveedorOraculo.entries.forEach { opcion ->
                    val activo = proveedor == opcion
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { proveedor = opcion },
                        shape = RoundedCornerShape(12.dp),
                        color = if (activo) colores.primarioSuave else colores.superficieSutil,
                        border = BorderStroke(
                            width = if (activo) bordeDestacado else bordeSutil,
                            color = if (activo) colores.primario else colores.borde
                        )
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = loreTexto(opcion.tituloEs, opcion.tituloEn),
                                style = MaterialTheme.typography.titleSmall,
                                color = if (activo) colores.primario else colores.textoPrincipal
                            )
                            Text(
                                text = loreTexto(opcion.descripcionEs, opcion.descripcionEn),
                                style = MaterialTheme.typography.labelSmall,
                                color = colores.textoSecundario
                            )
                        }
                    }
                }

                if (proveedor == ProveedorOraculo.CLOUD_PROXY) {
                    OutlinedTextField(
                        value = urlProxy,
                        onValueChange = { urlProxy = it },
                        label = { Text(loreTexto("Endpoint del servidor Lore IA", "Lore AI server endpoint")) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = loreTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (proveedor == ProveedorOraculo.OLLAMA_LOCAL) {
                    OutlinedTextField(
                        value = urlOllama,
                        onValueChange = { urlOllama = it },
                        label = { Text(loreTexto("URL Ollama (ej. http://192.168.x.x:11434/api/chat)", "Ollama URL")) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = loreTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = modeloOllama,
                        onValueChange = { modeloOllama = it },
                        label = { Text(loreTexto("Modelo Ollama", "Ollama model")) },
                        placeholder = { Text("llama3.2:3b") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = loreTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onCerrar) {
                        Text(loreTexto("Cancelar", "Cancel"), color = colores.textoSecundario)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            onGuardar(
                                ConfiguracionOraculo(
                                    proveedor = proveedor,
                                    urlProxy = urlProxy.trim().ifBlank { ConfiguracionOraculo().urlProxy },
                                    urlOllama = urlOllama.trim().ifBlank { ConfiguracionOraculo().urlOllama },
                                    modeloOllama = modeloOllama.trim().ifBlank { ConfiguracionOraculo().modeloOllama }
                                )
                            )
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colores.primarioHero,
                            contentColor = colores.sobrePrimarioHero
                        ),
                        border = BorderStroke(1.dp, colores.acentoOro)
                    ) {
                        Text(loreTexto("Guardar", "Save"), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
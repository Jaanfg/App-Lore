package com.jaanfg.lore.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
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
import com.jaanfg.lore.model.IdiomaLore
import com.jaanfg.lore.model.MisionSugeridaOraculo
import com.jaanfg.lore.model.ProveedorOraculo
import com.jaanfg.lore.ui.theme.*
import com.jaanfg.lore.viewmodel.OraculoUiState

private enum class PestanaOraculo {
    MISIONES_IA,
    COMBATE_IA
}

private enum class ModoPracticaOraculo {
    DUELO_QUIZ,
    FLASHCARDS
}

private data class ChipEnfoqueOraculo(
    val etiquetaEs: String,
    val etiquetaEn: String,
    val promptEs: String,
    val promptEn: String
)

private val ChipsEnfoqueRapido = listOf(
    ChipEnfoqueOraculo("Certamen pronto", "Upcoming exam", "Preparar certamen o solemne esta semana", "Prepare for upcoming exam this week"),
    ChipEnfoqueOraculo("Repaso semanal", "Weekly review", "Repaso estructurado de la materia de esta semana", "Structured review of this week's lectures"),
    ChipEnfoqueOraculo("Proyecto / Informe", "Project / Report", "Avanzar informe, taller o proyecto pendiente", "Advance pending report or project"),
    ChipEnfoqueOraculo("Recuperar ramo", "Catch up", "Recuperar contenidos atrasados y subir notas", "Catch up on missed topics and raise grades")
)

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
    onVolver: () -> Unit,
    onActualizarEnfoque: (String) -> Unit = {},
    onIrAGrimorioNuevo: () -> Unit = {},
    pestanaInicialCombate: Boolean = false
) {
    val colores = LocalLoreColors.current
    val planLore = LocalLorePlan.current
    val esIngles = LocalLoreIdioma.current == IdiomaLore.INGLES
    val esProActivo = uiState.esUsuarioPro || planLore.esPro
    val puedeConsultarAhora = esProActivo || uiState.puedeConsultarHoy
    val bordeSutil = colores.bordeSutilDp.dp
    val bordeDestacado = colores.bordeDestacadoDp.dp
    val feedback = LocalLoreFeedback.current

    var pestanaActiva by remember(pestanaInicialCombate) {
        mutableStateOf(
            if (pestanaInicialCombate) PestanaOraculo.COMBATE_IA else PestanaOraculo.MISIONES_IA
        )
    }
    var modoPractica by remember { mutableStateOf(ModoPracticaOraculo.DUELO_QUIZ) }
    var mostrarConfiguracion by remember { mutableStateOf(false) }
    var enfoqueLocal by remember(uiState.enfoquePrompt) { mutableStateOf(uiState.enfoquePrompt) }

    LaunchedEffect(uiState.generandoPreguntas, uiState.combateEnCurso) {
        if (uiState.generandoPreguntas || uiState.combateEnCurso) {
            pestanaActiva = PestanaOraculo.COMBATE_IA
        }
    }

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
                                Icon(LoreIcons.Volver, loreTexto("Volver", "Back"), tint = colores.oraculoInicio)
                            }
                        },
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(LoreIcons.MagiaIa, null, tint = colores.oraculoInicio, modifier = Modifier.size(22.dp))
                                Text(
                                    text = loreTexto("Oráculo IA", "AI Oracle"),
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
                                    contentDescription = loreTexto("Motor IA", "AI Engine"),
                                    tint = colores.oraculoInicio
                                )
                            }
                        }
                    )
                    HorizontalDivider(thickness = bordeSutil, color = colores.borde.copy(alpha = 0.7f))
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
                // Hero Expressive (28 dp) en Amatista -> Cian con cuota clara de alto contraste
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(LoreRadios.Hero))
                        .background(
                            Brush.linearGradient(
                                listOf(colores.oraculoInicio, colores.oraculoFin)
                            )
                        )
                        .border(1.4.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(LoreRadios.Hero))
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.20f)
                            ) {
                                Icon(
                                    imageVector = if (esProActivo) Icons.Rounded.WorkspacePremium else LoreIcons.MagiaIa,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.padding(10.dp).size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = loreTexto(
                                        uiState.configuracion.proveedor.tituloEs,
                                        uiState.configuracion.proveedor.tituloEn
                                    ),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (esProActivo) {
                                        loreTexto("Acceso prioritario e ilimitado", "Priority unlimited access")
                                    } else if (uiState.configuracion.proveedor == ProveedorOraculo.CLOUD_PROXY) {
                                        loreTexto("Se recarga automáticamente cada día", "Refreshes automatically every day")
                                    } else {
                                        loreTexto("Ejecución directa sin cuota", "Direct mode · no quota")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.88f)
                                )
                            }
                        }

                        // Píldora de cuota de alto contraste + botón Pro limpio
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White
                            ) {
                                Text(
                                    text = when {
                                        esProActivo -> loreTexto("✦ Lore Pro · Ilimitado", "✦ Lore Pro · Unlimited")
                                        uiState.configuracion.proveedor == ProveedorOraculo.CLOUD_PROXY -> loreTexto(
                                            "${uiState.consultasRestantesHoy}/${uiState.limiteDiarioGratis} consultas hoy",
                                            "${uiState.consultasRestantesHoy}/${uiState.limiteDiarioGratis} queries today"
                                        )
                                        else -> loreTexto("⚡ Sin límite local", "⚡ Offline unlimited")
                                    },
                                    style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = LoreTintaNoche,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }

                            if (!esProActivo && uiState.configuracion.proveedor == ProveedorOraculo.CLOUD_PROXY) {
                                Surface(
                                    onClick = { onAbrirPaywall(ContextoPaywallPro.LIMITE_ORACULO_IA) },
                                    shape = CircleShape,
                                    color = LoreOroElectrico
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.WorkspacePremium,
                                            contentDescription = null,
                                            tint = LoreTintaNoche,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = loreTexto("Ilimitado Pro", "Unlimited Pro"),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = LoreTintaNoche
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Connected Button Group: Misiones IA | Combate IA
                LoreConnectedButtonGroup(
                    opciones = PestanaOraculo.entries,
                    seleccionada = pestanaActiva,
                    etiqueta = { tab ->
                        when (tab) {
                            PestanaOraculo.MISIONES_IA -> if (esIngles) "AI Quests" else "Misiones IA"
                            PestanaOraculo.COMBATE_IA -> if (esIngles) "AI Practice" else "Combate IA"
                        }
                    },
                    icono = { tab ->
                        when (tab) {
                            PestanaOraculo.MISIONES_IA -> LoreIcons.Misiones
                            PestanaOraculo.COMBATE_IA -> LoreIcons.EspadaRaid
                        }
                    },
                    onSeleccionar = {
                        feedback.vibrar(PatronHapticoLore.LIGERO)
                        pestanaActiva = it
                    },
                    colorActivoFondo = colores.oraculoInicio,
                    colorActivoTexto = Color.White
                )

                if (uiState.mensajeFeedback != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(LoreRadios.Campo),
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
                                color = colores.oraculoInicio
                            )
                        }
                    }
                }

                when (pestanaActiva) {
                    PestanaOraculo.MISIONES_IA -> {
                        SeccionMisionesOraculo(
                            uiState = uiState,
                            enfoqueTexto = enfoqueLocal,
                            onEnfoqueCambio = {
                                enfoqueLocal = it
                                onActualizarEnfoque(it)
                            },
                            puedeConsultarAhora = puedeConsultarAhora,
                            contextoUsuario = contextoUsuario,
                            onGenerarMisiones = {
                                if (!puedeConsultarAhora) {
                                    onAbrirPaywall(ContextoPaywallPro.LIMITE_ORACULO_IA)
                                } else {
                                    onActualizarEnfoque(enfoqueLocal)
                                    feedback.feedbackEvento(EfectoSonidoLore.CLIC_BOTON, PatronHapticoLore.LIGERO, 0.7f)
                                    onGenerarMisiones()
                                }
                            },
                            onAlternarSeleccion = onAlternarMisionSugerida,
                            onAgregarSeleccionadas = { lista ->
                                feedback.feedbackEvento(EfectoSonidoLore.VICTORIA, PatronHapticoLore.EXITO, 0.8f)
                                onAgregarMisionesAlTablero(lista)
                            },
                            esIngles = esIngles,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    PestanaOraculo.COMBATE_IA -> {
                        SeccionCombatePreguntasOraculo(
                            uiState = uiState,
                            modoPractica = modoPractica,
                            onCambiarModoPractica = {
                                feedback.vibrar(PatronHapticoLore.LIGERO)
                                modoPractica = it
                            },
                            esProActivo = esProActivo,
                            puedeConsultarAhora = puedeConsultarAhora,
                            cronicasDisponibles = cronicasDisponibles,
                            onIrAGrimorioNuevo = onIrAGrimorioNuevo,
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
                            onResolverFlashcard = { sabida ->
                                val pregunta = uiState.preguntasCombate.getOrNull(uiState.indicePreguntaActual)
                                if (pregunta != null) {
                                    if (sabida) {
                                        feedback.feedbackEvento(EfectoSonidoLore.VICTORIA, PatronHapticoLore.EXITO, 0.65f)
                                        onResponderPregunta(pregunta.indiceCorrecto)
                                    } else {
                                        feedback.vibrar(PatronHapticoLore.LIGERO)
                                        val idxIncorrecto = (pregunta.indiceCorrecto + 1) % pregunta.opciones.size.coerceAtLeast(1)
                                        onResponderPregunta(idxIncorrecto)
                                    }
                                    onAvanzarPregunta()
                                }
                            },
                            onReiniciar = onReiniciarCombate,
                            esIngles = esIngles,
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
    enfoqueTexto: String,
    onEnfoqueCambio: (String) -> Unit,
    puedeConsultarAhora: Boolean,
    contextoUsuario: ContextoOraculoUsuario,
    onGenerarMisiones: () -> Unit,
    onAlternarSeleccion: (String) -> Unit,
    onAgregarSeleccionadas: (List<MisionSugeridaOraculo>) -> Unit,
    esIngles: Boolean,
    modifier: Modifier = Modifier
) {
    val colores = LocalLoreColors.current
    val bordeSutil = colores.bordeSutilDp.dp
    val focusManager = LocalFocusManager.current
    val seleccionadas = uiState.misionesSugeridas.filter { it.seleccionada }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Tarjeta de prompt guiado en 1 toque
        LoreExpressiveCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = enfoqueTexto,
                    onValueChange = onEnfoqueCambio,
                    label = {
                        Text(
                            loreTexto(
                                "¿Qué evaluaciones o temas se te vienen?",
                                "What exams or topics are coming up?"
                            )
                        )
                    },
                    placeholder = {
                        Text(
                            loreTexto(
                                "Ej: Certamen de SQL el viernes...",
                                "E.g.: SQL midterm this Friday..."
                            )
                        )
                    },
                    trailingIcon = if (enfoqueTexto.isNotBlank()) {
                        {
                            IconButton(onClick = { onEnfoqueCambio("") }) {
                                Icon(LoreIcons.Cerrar, null, tint = colores.textoSecundario)
                            }
                        }
                    } else null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    shape = RoundedCornerShape(LoreRadios.Campo),
                    colors = loreTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(ChipsEnfoqueRapido, key = { it.etiquetaEs }) { chip ->
                        val textoPrompt = if (esIngles) chip.promptEn else chip.promptEs
                        val activo = enfoqueTexto.equals(textoPrompt, ignoreCase = true)
                        Surface(
                            onClick = { onEnfoqueCambio(if (activo) "" else textoPrompt) },
                            shape = CircleShape,
                            color = if (activo) colores.oraculoInicio else colores.oraculoSuave,
                            border = BorderStroke(
                                1.dp,
                                if (activo) colores.oraculoInicio else colores.oraculoInicio.copy(alpha = 0.25f)
                            )
                        ) {
                            Text(
                                text = if (esIngles) chip.etiquetaEn else chip.etiquetaEs,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (activo) Color.White else colores.oraculoInicio,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                // Resumen compacto de contexto
                val ramosResumen = if (contextoUsuario.asignaturasCursando.isNotEmpty()) {
                    contextoUsuario.asignaturasCursando.take(3).joinToString(", ")
                } else {
                    contextoUsuario.carrera.ifBlank { loreTexto("Perfil general", "General profile") }
                }
                Text(
                    text = loreTexto(
                        "Contexto: $ramosResumen · Nivel ${contextoUsuario.nivelActual}",
                        "Context: $ramosResumen · Level ${contextoUsuario.nivelActual}"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = colores.textoSecundario,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                LoreExpressivePrimaryButton(
                    texto = when {
                        uiState.generandoMisiones -> loreTexto("Consultando al Oráculo...", "Consulting Oracle...")
                        !puedeConsultarAhora -> loreTexto("Desbloquear consultas ilimitadas", "Unlock unlimited queries")
                        else -> loreTexto("Generar misiones progresivas", "Generate progressive quests")
                    },
                    icono = if (puedeConsultarAhora) LoreIcons.MagiaIa else Icons.Rounded.WorkspacePremium,
                    enabled = !uiState.generandoMisiones,
                    cargando = uiState.generandoMisiones,
                    colorInicio = colores.oraculoInicio,
                    colorFin = colores.oraculoFin,
                    colorContenido = Color.White,
                    colorBordeDestacado = null,
                    altura = 48.dp,
                    onClick = {
                        focusManager.clearFocus()
                        onGenerarMisiones()
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Píldora discreta y positiva de motor usado
        if (uiState.avisoFuente != null && uiState.misionesSugeridas.isNotEmpty()) {
            LoreDomainBadge(
                texto = uiState.avisoFuente,
                icono = if (uiState.usoModoLocalUltimo) Icons.Rounded.Bolt else LoreIcons.MagiaIa,
                colorFondo = if (uiState.usoModoLocalUltimo) colores.acentoOroSuave else colores.oraculoSuave,
                colorContenido = if (uiState.usoModoLocalUltimo) colores.textoPrincipal else colores.oraculoInicio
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
                    Surface(shape = CircleShape, color = colores.oraculoSuave) {
                        Icon(LoreIcons.Estrellas, null, tint = colores.oraculoInicio, modifier = Modifier.padding(14.dp).size(30.dp))
                    }
                    Text(
                        text = loreTexto("Plan de estudio a tu medida", "Study plan tailored to you"),
                        style = MaterialTheme.typography.titleMedium,
                        color = colores.textoPrincipal,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = loreTexto(
                            "Cuéntale arriba qué prueba o trabajo se te viene y el Oráculo armará 4 misiones paso a paso.",
                            "Tell the Oracle what exam or assignment is coming up to generate 4 step-by-step quests."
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
                            .clip(RoundedCornerShape(LoreRadios.Tarjeta))
                            .clickable { onAlternarSeleccion(mision.idTemporal) },
                        shape = RoundedCornerShape(LoreRadios.Tarjeta),
                        color = if (mision.seleccionada) colores.superficie else colores.superficieSutil.copy(alpha = 0.65f),
                        border = BorderStroke(
                            width = if (mision.seleccionada) 1.5.dp else bordeSutil,
                            color = if (mision.seleccionada) colores.oraculoInicio.copy(alpha = 0.65f) else colores.borde.copy(alpha = 0.6f)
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
                                    fontWeight = FontWeight.ExtraBold,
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
                                        color = colores.oraculoInicio
                                    )
                                }
                            }
                        }
                    }
                }
            }

            LoreExpressivePrimaryButton(
                texto = loreTexto(
                    "Agregar ${lorePlural(seleccionadas.size, "misión", "misiones", "quest", "quests")}",
                    "Add ${lorePlural(seleccionadas.size, "misión", "misiones", "quest", "quests")}"
                ),
                icono = LoreIcons.Agregar,
                enabled = seleccionadas.isNotEmpty(),
                onClick = { onAgregarSeleccionadas(seleccionadas) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun SeccionCombatePreguntasOraculo(
    uiState: OraculoUiState,
    modoPractica: ModoPracticaOraculo,
    onCambiarModoPractica: (ModoPracticaOraculo) -> Unit,
    esProActivo: Boolean,
    puedeConsultarAhora: Boolean,
    cronicasDisponibles: List<CronicaGrimorio>,
    onIrAGrimorioNuevo: () -> Unit,
    onIniciarCombate: (CronicaGrimorio) -> Unit,
    onResponder: (Int) -> Unit,
    onAvanzar: () -> Unit,
    onResolverFlashcard: (Boolean) -> Unit,
    onReiniciar: () -> Unit,
    esIngles: Boolean,
    modifier: Modifier = Modifier
) {
    val colores = LocalLoreColors.current
    val bordeSutil = colores.bordeSutilDp.dp
    val reducirAnimaciones = LocalLorePreferencias.current.reducirAnimaciones

    when {
        uiState.generandoPreguntas -> {
            Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(color = colores.oraculoInicio)
                    Text(
                        text = if (modoPractica == ModoPracticaOraculo.FLASHCARDS) {
                            loreTexto("Creando flashcards desde tu material...", "Building flashcards from your notes...")
                        } else {
                            loreTexto("Preparando preguntas desde tu material...", "Preparing quiz from your study material...")
                        },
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
                LoreExpressiveCard(
                    modifier = Modifier.fillMaxWidth(),
                    radio = LoreRadios.Hero,
                    destacada = true,
                    colorBordeDestacado = colores.acentoOro,
                    elevacion = 3.dp
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                                .background(colores.acentoOroSuave),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(LoreIcons.Trofeo, null, tint = colores.acentoOro, modifier = Modifier.size(42.dp))
                        }
                        Text(
                            text = if (modoPractica == ModoPracticaOraculo.FLASHCARDS) {
                                loreTexto("Sesión de Flashcards Lista", "Flashcard Session Complete")
                            } else {
                                loreTexto("Combate Completado", "Quiz Duel Complete")
                            },
                            style = MaterialTheme.typography.headlineSmall,
                            color = colores.textoPrincipal,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = uiState.cronicaCombateTitulo,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colores.textoSecundario,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (modoPractica == ModoPracticaOraculo.FLASHCARDS) {
                                loreTexto(
                                    "${uiState.aciertosCombate} de $total tarjetas dominadas",
                                    "${uiState.aciertosCombate} of $total cards mastered"
                                )
                            } else {
                                loreTexto(
                                    "${uiState.aciertosCombate} de $total respuestas correctas",
                                    "${uiState.aciertosCombate} of $total correct answers"
                                )
                            },
                            style = MaterialTheme.typography.titleMedium.conNumerosTabulares(),
                            color = colores.oraculoInicio
                        )
                        Surface(
                            shape = CircleShape,
                            color = colores.exitoSuave,
                            border = BorderStroke(1.dp, colores.exito)
                        ) {
                            Text(
                                text = loreTexto(
                                    "+$xpGanada XP · +$monedasGanadas monedas",
                                    "+$xpGanada XP · +$monedasGanadas coins"
                                ),
                                style = MaterialTheme.typography.labelLarge.conNumerosTabulares(),
                                fontWeight = FontWeight.ExtraBold,
                                color = colores.exito,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                        LoreExpressivePrimaryButton(
                            texto = loreTexto("Elegir otro material", "Choose another chronicle"),
                            colorInicio = colores.oraculoInicio,
                            colorFin = colores.oraculoFin,
                            colorContenido = Color.White,
                            colorBordeDestacado = null,
                            onClick = onReiniciar,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        uiState.combateEnCurso && uiState.preguntasCombate.isNotEmpty() -> {
            val pregunta = uiState.preguntasCombate[uiState.indicePreguntaActual]
            val total = uiState.preguntasCombate.size
            val progreso = (uiState.indicePreguntaActual + 1).toFloat() / total.toFloat()

            if (modoPractica == ModoPracticaOraculo.FLASHCARDS) {
                var volteada by remember(uiState.indicePreguntaActual) { mutableStateOf(false) }
                val rotacionY by animateFloatAsState(
                    targetValue = if (volteada) 180f else 0f,
                    animationSpec = if (reducirAnimaciones) snap() else tween(420, easing = FastOutSlowInEasing),
                    label = "flipFlashcard"
                )
                val mostrarReverso = rotacionY > 90f
                val respuestaCorrecta = pregunta.opciones.getOrElse(pregunta.indiceCorrecto) { "" }

                Column(
                    modifier = modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = loreTexto(
                                "Tarjeta ${uiState.indicePreguntaActual + 1} de $total",
                                "Card ${uiState.indicePreguntaActual + 1} of $total"
                            ),
                            style = MaterialTheme.typography.labelLarge.conNumerosTabulares(),
                            color = colores.oraculoInicio
                        )
                        Text(
                            text = loreTexto("Dominadas: ${uiState.aciertosCombate}", "Mastered: ${uiState.aciertosCombate}"),
                            style = MaterialTheme.typography.labelLarge.conNumerosTabulares(),
                            color = colores.grimorio
                        )
                    }

                    BarraProgresoLore(
                        progreso = progreso,
                        alto = 7.dp,
                        colorIndicador = colores.oraculoInicio,
                        colorRiel = colores.oraculoSuave
                    )

                    // Flashcard 3D interactiva
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 250.dp)
                            .graphicsLayer {
                                rotationY = rotacionY
                                cameraDistance = 12f * density
                            }
                            .clip(RoundedCornerShape(LoreRadios.Hero))
                            .background(
                                if (mostrarReverso) {
                                    Brush.linearGradient(listOf(colores.oraculoInicio, colores.oraculoFin))
                                } else {
                                    Brush.linearGradient(listOf(colores.superficie, colores.superficieElevada))
                                }
                            )
                            .border(
                                width = 1.6.dp,
                                color = if (mostrarReverso) Color.White.copy(alpha = 0.35f) else colores.oraculoInicio.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(LoreRadios.Hero)
                            )
                            .clickable { volteada = !volteada }
                            .padding(22.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    rotationY = if (mostrarReverso) 180f else 0f
                                },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (mostrarReverso) Color.White.copy(alpha = 0.22f) else colores.oraculoSuave
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Flip,
                                        contentDescription = null,
                                        tint = if (mostrarReverso) Color.White else colores.oraculoInicio,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = if (mostrarReverso) {
                                            loreTexto("RESPUESTA", "ANSWER")
                                        } else {
                                            loreTexto("PREGUNTA · TOCA PARA VOLTEAR", "QUESTION · TAP TO FLIP")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (mostrarReverso) Color.White else colores.oraculoInicio
                                    )
                                }
                            }

                            if (!mostrarReverso) {
                                Text(
                                    text = pregunta.pregunta,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = colores.textoPrincipal,
                                    textAlign = TextAlign.Center
                                )
                            } else {
                                Text(
                                    text = respuestaCorrecta,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    textAlign = TextAlign.Center
                                )
                                if (pregunta.explicacion.isNotBlank()) {
                                    HorizontalDivider(color = Color.White.copy(alpha = 0.25f))
                                    Text(
                                        text = pregunta.explicacion,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.92f),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    if (volteada) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            LoreExpressiveTonalButton(
                                texto = loreTexto("Repasar luego", "Review again"),
                                colorFondo = colores.rachaLlamaSuave,
                                colorContenido = colores.rachaLlama,
                                colorBorde = colores.rachaLlama.copy(alpha = 0.55f),
                                onClick = { onResolverFlashcard(false) },
                                modifier = Modifier.weight(1f)
                            )
                            LoreExpressivePrimaryButton(
                                texto = loreTexto("Me la sé ✓", "Got it ✓"),
                                colorInicio = colores.grimorio,
                                colorFin = colores.primarioHeroFin,
                                colorContenido = Color.White,
                                colorBordeDestacado = null,
                                onClick = { onResolverFlashcard(true) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        LoreExpressiveTonalButton(
                            texto = loreTexto("Mostrar respuesta", "Show answer"),
                            colorFondo = colores.oraculoSuave,
                            colorContenido = colores.oraculoInicio,
                            colorBorde = colores.oraculoInicio.copy(alpha = 0.45f),
                            leadingContent = {
                                Icon(Icons.Rounded.Flip, null, tint = colores.oraculoInicio, modifier = Modifier.size(18.dp))
                            },
                            onClick = { volteada = true },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    TextButton(
                        onClick = onReiniciar,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text(loreTexto("Salir de flashcards", "Exit flashcards"), color = colores.textoSecundario)
                    }
                }
            } else {
                // Modo Duelo Quiz opción múltiple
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
                            color = colores.oraculoInicio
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
                        colorRiel = colores.oraculoSuave
                    )

                    LoreExpressiveCard(modifier = Modifier.fillMaxWidth()) {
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
                            !respondida -> colores.borde.copy(alpha = 0.7f)
                            esCorrecta -> colores.exito
                            fueElegida -> colores.error
                            else -> colores.borde.copy(alpha = 0.5f)
                        }

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(LoreRadios.Campo))
                                .clickable(enabled = !respondida) { onResponder(idx) },
                            shape = RoundedCornerShape(LoreRadios.Campo),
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
                                    color = if (respondida && esCorrecta) colores.exito else colores.oraculoSuave
                                ) {
                                    Text(
                                        text = letra,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (respondida && esCorrecta) Color.White else colores.oraculoInicio,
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

                        LoreExpressivePrimaryButton(
                            texto = if (uiState.indicePreguntaActual + 1 < total) {
                                loreTexto("Siguiente pregunta", "Next question")
                            } else {
                                loreTexto("Reclamar recompensa", "Claim reward")
                            },
                            colorInicio = colores.oraculoInicio,
                            colorFin = colores.oraculoFin,
                            colorContenido = Color.White,
                            colorBordeDestacado = null,
                            onClick = onAvanzar,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    TextButton(
                        onClick = onReiniciar,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text(loreTexto("Salir del combate", "Exit duel"), color = colores.textoSecundario)
                    }
                }
            }
        }

        else -> {
            Column(
                modifier = modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Selector de formato de práctica: Duelo Quiz vs Flashcards 3D
                LoreConnectedButtonGroup(
                    opciones = ModoPracticaOraculo.entries,
                    seleccionada = modoPractica,
                    etiqueta = { modo ->
                        when (modo) {
                            ModoPracticaOraculo.DUELO_QUIZ -> if (esIngles) "Quiz Duel" else "Duelo Quiz"
                            ModoPracticaOraculo.FLASHCARDS -> if (esIngles) "3D Flashcards" else "Flashcards 3D"
                        }
                    },
                    icono = { modo ->
                        when (modo) {
                            ModoPracticaOraculo.DUELO_QUIZ -> LoreIcons.EspadaRaid
                            ModoPracticaOraculo.FLASHCARDS -> Icons.Rounded.Style
                        }
                    },
                    onSeleccionar = onCambiarModoPractica,
                    colorActivoFondo = colores.primarioHero,
                    colorActivoTexto = colores.sobrePrimarioHero
                )

                if (cronicasDisponibles.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        LoreExpressiveCard(
                            modifier = Modifier.fillMaxWidth(),
                            radio = LoreRadios.Hero,
                            elevacion = 2.dp
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(shape = CircleShape, color = colores.grimorioSuave) {
                                    Icon(LoreIcons.Grimorio, null, tint = colores.grimorio, modifier = Modifier.padding(14.dp).size(32.dp))
                                }
                                Text(
                                    text = loreTexto("Aún no hay apuntes para practicar", "No study notes to practice yet"),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colores.textoPrincipal,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = loreTexto(
                                        "Sube un PDF, escanea una pizarra con OCR o escribe un resumen en tu Grimorio para generar duelos y flashcards.",
                                        "Upload a PDF, scan a whiteboard with OCR, or write notes in your Grimoire to unlock duels and flashcards."
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colores.textoSecundario,
                                    textAlign = TextAlign.Center
                                )
                                LoreExpressivePrimaryButton(
                                    texto = loreTexto("Escanear apuntes o subir PDF", "Scan notes or upload PDF"),
                                    icono = Icons.Rounded.DocumentScanner,
                                    colorInicio = colores.grimorio,
                                    colorFin = colores.primarioHeroFin,
                                    colorContenido = Color.White,
                                    colorBordeDestacado = null,
                                    onClick = onIrAGrimorioNuevo,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = loreTexto(
                            "Elige un apunte o PDF del Grimorio para iniciar:",
                            "Pick a Grimoire note or PDF to start:"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = colores.textoSecundario
                    )

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(cronicasDisponibles, key = { it.id }) { cronica ->
                            val interaccion = remember { MutableInteractionSource() }
                            LoreExpressiveCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .loreSpringPress(interaccion, escalaPresionado = 0.98f)
                                    .clip(RoundedCornerShape(LoreRadios.Tarjeta))
                                    .clickable(interactionSource = interaccion, indication = ripple()) {
                                        onIniciarCombate(cronica)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(13.dp),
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
                                        Surface(shape = CircleShape, color = colores.oraculoSuave) {
                                            Icon(
                                                imageVector = LoreIcons.Notas,
                                                contentDescription = null,
                                                tint = colores.oraculoInicio,
                                                modifier = Modifier.padding(10.dp).size(20.dp)
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = cronica.titulo.ifBlank { cronica.documentoNombre },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.ExtraBold,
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
                                        shape = CircleShape,
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = colores.oraculoSuave,
                                            contentColor = colores.oraculoInicio
                                        ),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Icon(
                                            imageVector = when {
                                                !puedeConsultarAhora -> Icons.Rounded.WorkspacePremium
                                                modoPractica == ModoPracticaOraculo.FLASHCARDS -> Icons.Rounded.Style
                                                else -> LoreIcons.EspadaRaid
                                            },
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = when {
                                                !puedeConsultarAhora -> "Pro"
                                                modoPractica == ModoPracticaOraculo.FLASHCARDS -> loreTexto("Tarjetas", "Cards")
                                                else -> loreTexto("Combatir", "Duel")
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.ExtraBold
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
    var mostrarOpcionesDev by remember { mutableStateOf(configActual.proveedor == ProveedorOraculo.OLLAMA_LOCAL) }

    val opcionesPrincipales = listOf(ProveedorOraculo.CLOUD_PROXY, ProveedorOraculo.SOLO_LOCAL)

    Dialog(onDismissRequest = onCerrar) {
        Card(
            modifier = Modifier.fillMaxWidth().imePadding(),
            shape = RoundedCornerShape(LoreRadios.Hero),
            colors = CardDefaults.cardColors(containerColor = colores.superficieElevada),
            border = BorderStroke(bordeDestacado, colores.oraculoInicio)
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(LoreIcons.Ajustes, null, tint = colores.oraculoInicio)
                    Text(
                        text = loreTexto("Modo del Oráculo IA", "AI Oracle Mode"),
                        style = MaterialTheme.typography.titleLarge,
                        color = colores.textoPrincipal
                    )
                }

                // Opciones limpias para estudiantes
                opcionesPrincipales.forEach { opcion ->
                    val activo = proveedor == opcion
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(LoreRadios.Campo))
                            .clickable { proveedor = opcion },
                        shape = RoundedCornerShape(LoreRadios.Campo),
                        color = if (activo) colores.oraculoSuave else colores.superficieSutil,
                        border = BorderStroke(
                            width = if (activo) 1.8.dp else bordeSutil,
                            color = if (activo) colores.oraculoInicio else colores.borde.copy(alpha = 0.7f)
                        )
                    ) {
                        Column(modifier = Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = loreTexto(opcion.tituloEs, opcion.tituloEn),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (activo) colores.oraculoInicio else colores.textoPrincipal
                            )
                            Text(
                                text = loreTexto(opcion.descripcionEs, opcion.descripcionEn),
                                style = MaterialTheme.typography.labelSmall,
                                color = colores.textoSecundario
                            )
                        }
                    }
                }

                // Desplegable discreto para Opciones de Desarrollador (Endpoint y Ollama LAN)
                Surface(
                    onClick = { mostrarOpcionesDev = !mostrarOpcionesDev },
                    shape = RoundedCornerShape(LoreRadios.Campo),
                    color = colores.superficieSutil,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Code, null, tint = colores.textoSecundario, modifier = Modifier.size(18.dp))
                            Text(
                                text = loreTexto("Opciones de desarrollador", "Developer options"),
                                style = MaterialTheme.typography.labelMedium,
                                color = colores.textoSecundario
                            )
                        }
                        Icon(
                            imageVector = if (mostrarOpcionesDev) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = colores.textoSecundario
                        )
                    }
                }

                AnimatedVisibility(visible = mostrarOpcionesDev) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        val activoOllama = proveedor == ProveedorOraculo.OLLAMA_LOCAL
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(LoreRadios.Campo))
                                .clickable { proveedor = ProveedorOraculo.OLLAMA_LOCAL },
                            shape = RoundedCornerShape(LoreRadios.Campo),
                            color = if (activoOllama) colores.primarioSuave else colores.superficie,
                            border = BorderStroke(
                                width = if (activoOllama) 1.8.dp else bordeSutil,
                                color = if (activoOllama) colores.primario else colores.borde
                            )
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = loreTexto(ProveedorOraculo.OLLAMA_LOCAL.tituloEs, ProveedorOraculo.OLLAMA_LOCAL.tituloEn),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (activoOllama) colores.primario else colores.textoPrincipal
                                )
                                Text(
                                    text = loreTexto(ProveedorOraculo.OLLAMA_LOCAL.descripcionEs, ProveedorOraculo.OLLAMA_LOCAL.descripcionEn),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colores.textoSecundario
                                )
                            }
                        }

                        if (proveedor == ProveedorOraculo.CLOUD_PROXY) {
                            OutlinedTextField(
                                value = urlProxy,
                                onValueChange = { urlProxy = it },
                                label = { Text(loreTexto("Endpoint servidor (avanzado)", "Server endpoint (advanced)")) },
                                singleLine = true,
                                shape = RoundedCornerShape(LoreRadios.Campo),
                                colors = loreTextFieldColors(),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        if (proveedor == ProveedorOraculo.OLLAMA_LOCAL) {
                            OutlinedTextField(
                                value = urlOllama,
                                onValueChange = { urlOllama = it },
                                label = { Text(loreTexto("URL Ollama LAN", "Ollama LAN URL")) },
                                singleLine = true,
                                shape = RoundedCornerShape(LoreRadios.Campo),
                                colors = loreTextFieldColors(),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = modeloOllama,
                                onValueChange = { modeloOllama = it },
                                label = { Text(loreTexto("Modelo Ollama", "Ollama model")) },
                                placeholder = { Text("llama3.2:3b") },
                                singleLine = true,
                                shape = RoundedCornerShape(LoreRadios.Campo),
                                colors = loreTextFieldColors(),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onCerrar) {
                        Text(loreTexto("Cancelar", "Cancel"), color = colores.textoSecundario)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    LoreExpressivePrimaryButton(
                        texto = loreTexto("Guardar", "Save"),
                        colorInicio = colores.oraculoInicio,
                        colorFin = colores.oraculoFin,
                        colorContenido = Color.White,
                        colorBordeDestacado = null,
                        altura = 44.dp,
                        onClick = {
                            onGuardar(
                                ConfiguracionOraculo(
                                    proveedor = proveedor,
                                    urlProxy = urlProxy.trim().ifBlank { ConfiguracionOraculo().urlProxy },
                                    urlOllama = urlOllama.trim().ifBlank { ConfiguracionOraculo().urlOllama },
                                    modeloOllama = modeloOllama.trim().ifBlank { ConfiguracionOraculo().modeloOllama }
                                )
                            )
                        }
                    )
                }
            }
        }
    }
}
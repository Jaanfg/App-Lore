package com.javierrfg.lore.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.javierrfg.lore.audio.EfectoSonidoLore
import com.javierrfg.lore.audio.LocalLoreFeedback
import com.javierrfg.lore.audio.PatronHapticoLore
import com.javierrfg.lore.data.Item
import com.javierrfg.lore.model.IdiomaLore
import com.javierrfg.lore.ui.theme.*
import kotlinx.coroutines.delay
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetalleScreen(
    itemId: Int,
    mision: Item?,
    xpDisponibleUsuario: Int,
    onVictoriaJefe: (Item, Int) -> Unit,
    onApuestaPerdida: (Int) -> Unit,
    onCompletarSinBatalla: (Item) -> Unit,
    onReabrirMision: (Item) -> Unit,
    onEditarMision: (Int) -> Unit,
    onEliminarMision: (Item) -> Unit,
    onVolver: () -> Unit
) {
    val colores = LocalLoreColors.current
    val grosorBorde = colores.bordeGrosorDp.dp
    val preferencias = LocalLorePreferencias.current
    val esIngles = preferencias.idioma == IdiomaLore.INGLES
    val esInglesActual by rememberUpdatedState(esIngles)
    val reducirAnimaciones = preferencias.reducirAnimaciones
    val feedback = LocalLoreFeedback.current
    val feedbackActual by rememberUpdatedState(feedback)

    var mostrarDialogoEliminar by remember { mutableStateOf(false) }

    // Parametros del Jefe segun dificultad
    val hpMaximo = remember(mision?.dificultad) {
        when {
            mision?.dificultad?.contains("Oro", ignoreCase = true) == true -> 300
            mision?.dificultad?.contains("Plata", ignoreCase = true) == true -> 200
            else -> 100
        }
    }

    val monedasBotin = remember(mision?.dificultad) {
        when {
            mision?.dificultad?.contains("Oro", ignoreCase = true) == true -> 100
            mision?.dificultad?.contains("Plata", ignoreCase = true) == true -> 60
            else -> 30
        }
    }

    // Opciones de duracion y apuesta
    val opcionesDuracion = listOf(
        loreTexto("10 seg (Demo)", "10 sec (Demo)") to 10,
        "15 min" to 15 * 60,
        "25 min" to 25 * 60
    )
    val opcionesApuesta = listOf(0, 50, 100)

    var duracionSeleccionadaSeg by remember { mutableStateOf(10) }
    var segundosRestantes by remember { mutableStateOf(10) }
    var hpActual by remember(hpMaximo) { mutableStateOf(hpMaximo) }
    var apuestaSeleccionada by remember { mutableStateOf(0) }
    var batallaActiva by remember { mutableStateOf(false) }
    var mensajeContraataque by remember { mutableStateOf<String?>(null) }
    var ultimoMensajeContraataque by remember { mutableStateOf("") }

    val sacudidaArenaX = remember { Animatable(0f) }

    val progresoHpObjetivo = (hpActual.toFloat() / hpMaximo.toFloat()).coerceIn(0f, 1f)
    val progresoHpAnimado by animateFloatAsState(
        targetValue = progresoHpObjetivo,
        animationSpec = if (reducirAnimaciones) snap() else tween(450, easing = FastOutSlowInEasing),
        label = "progresoHpJefe"
    )

    val colorBordeArena by animateColorAsState(
        targetValue = when {
            mensajeContraataque != null -> colores.error
            batallaActiva -> colores.acentoOro
            else -> colores.primario
        },
        animationSpec = if (reducirAnimaciones) snap() else tween(280),
        label = "colorBordeArena"
    )

    val interaccionBatalla = remember { MutableInteractionSource() }
    val batallaPresionada by interaccionBatalla.collectIsPressedAsState()
    val escalaBtnBatalla by animateFloatAsState(
        targetValue = if (batallaPresionada && !reducirAnimaciones) 0.96f else 1f,
        animationSpec = if (reducirAnimaciones) {
            snap()
        } else {
            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
        },
        label = "escalaBtnBatalla"
    )

    LaunchedEffect(mensajeContraataque, reducirAnimaciones) {
        if (mensajeContraataque != null) {
            ultimoMensajeContraataque = mensajeContraataque ?: ""
            if (!reducirAnimaciones) {
                repeat(3) {
                    sacudidaArenaX.animateTo(8f, animationSpec = tween(55))
                    sacudidaArenaX.animateTo(-8f, animationSpec = tween(55))
                }
                sacudidaArenaX.animateTo(0f, animationSpec = tween(50))
            } else {
                sacudidaArenaX.snapTo(0f)
            }
        }
    }

    // Si el usuario sale de la app durante la batalla, el jefe contraataca
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE && batallaActiva) {
                batallaActiva = false
                feedbackActual.feedbackEvento(EfectoSonidoLore.DERROTA, PatronHapticoLore.ERROR)

                val recuperacion = (hpMaximo * 0.25f).toInt()
                hpActual = (hpActual + recuperacion).coerceAtMost(hpMaximo)
                segundosRestantes = ((hpActual.toFloat() / hpMaximo.toFloat()) * duracionSeleccionadaSeg)
                    .toInt()
                    .coerceAtLeast(1)

                if (apuestaSeleccionada > 0) {
                    val montoPerdido = apuestaSeleccionada
                    apuestaSeleccionada = 0
                    onApuestaPerdida(montoPerdido)
                    mensajeContraataque = if (esInglesActual) {
                        "You left the app. The boss counterattacked, recovering +$recuperacion HP, and you lost your $montoPerdido XP wager."
                    } else {
                        "Saliste de la aplicación. El jefe contraatacó recuperando +$recuperacion HP y perdiste tu apuesta de $montoPerdido XP."
                    }
                } else {
                    mensajeContraataque = if (esInglesActual) {
                        "You left the app. The boss counterattacked and recovered +$recuperacion HP."
                    } else {
                        "Saliste de la aplicación. El jefe contraatacó y recuperó +$recuperacion HP."
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Inflige daño constante cada segundo de enfoque
    LaunchedEffect(batallaActiva) {
        while (batallaActiva && segundosRestantes > 0) {
            delay(1000L)
            segundosRestantes--
            hpActual = ((segundosRestantes.toFloat() / duracionSeleccionadaSeg.toFloat()) * hpMaximo)
                .toInt()
                .coerceAtLeast(0)
        }
        if (batallaActiva && segundosRestantes == 0 && mision != null && !mision.completada) {
            batallaActiva = false
            hpActual = 0
            feedback.feedbackEvento(EfectoSonidoLore.GOLPE_JEFE, PatronHapticoLore.IMPACTO)
            onVictoriaJefe(mision, apuestaSeleccionada)
        }
    }

    if (mostrarDialogoEliminar && mision != null) {
        AlertDialog(
            onDismissRequest = { mostrarDialogoEliminar = false },
            containerColor = colores.superficie,
            titleContentColor = colores.textoPrincipal,
            textContentColor = colores.textoSecundario,
            title = {
                Text(
                    text = loreTexto("Eliminar Misión", "Delete Quest"),
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Text(
                    text = loreTexto(
                        "¿Seguro que deseas eliminar \"${mision.titulo}\" de la base de datos? Esta acción no se puede deshacer.",
                        "Are you sure you want to delete \"${mision.titulo}\" from the database? This action cannot be undone."
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        mostrarDialogoEliminar = false
                        feedback.vibrar(PatronHapticoLore.ERROR)
                        onEliminarMision(mision)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colores.error,
                        contentColor = colores.fondo
                    )
                ) {
                    Text(
                        text = loreTexto("Eliminar", "Delete"),
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { mostrarDialogoEliminar = false },
                    border = BorderStroke(grosorBorde, colores.borde)
                ) {
                    Text(
                        text = loreTexto("Cancelar", "Cancel"),
                        color = colores.textoPrincipal
                    )
                }
            }
        )
    }

    Scaffold(
        containerColor = colores.fondo,
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = colores.superficie,
                        titleContentColor = colores.textoPrincipal
                    ),
                    navigationIcon = {
                        IconButton(onClick = onVolver) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = loreTexto("Volver", "Back"),
                                tint = colores.primario
                            )
                        }
                    },
                    title = {
                        Text(
                            text = loreTexto("Detalle de Misión #$itemId", "Quest Detail #$itemId"),
                            fontWeight = FontWeight.ExtraBold,
                            color = colores.textoPrincipal
                        )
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
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (mision != null) {
                // Tarjeta de datos de la mision
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = colores.superficie),
                    border = BorderStroke(grosorBorde, colores.borde),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "ID #${mision.id} • ${mision.asignatura.uppercase()}",
                                style = MaterialTheme.typography.labelMedium,
                                color = colores.primario,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = colores.acentoOroSuave,
                                border = BorderStroke(1.dp, colores.acentoOro.copy(alpha = 0.6f))
                            ) {
                                Text(
                                    text = "+${mision.recompensaXp} XP",
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colores.textoPrincipal,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = mision.titulo,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = colores.textoPrincipal
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(color = colores.borde)
                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = loreTexto(
                                "Dificultad: ${mision.dificultad}",
                                "Difficulty: ${mision.dificultad}"
                            ),
                            color = colores.textoPrincipal
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = loreTexto(
                                "Fecha límite: ${mision.fechaEntrega}",
                                "Due date: ${mision.fechaEntrega}"
                            ),
                            color = colores.textoPrincipal
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (mision.completada) {
                                loreTexto("Estado actual: Completada", "Current status: Completed")
                            } else {
                                loreTexto("Estado actual: Pendiente", "Current status: Pending")
                            },
                            fontWeight = FontWeight.SemiBold,
                            color = if (mision.completada) colores.exito else colores.primario
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = loreTexto("Descripción del encargo:", "Quest description:"),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = colores.textoPrincipal
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = mision.descripcion,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colores.textoSecundario
                        )
                    }
                }

                AnimatedContent(
                    targetState = mision.completada,
                    transitionSpec = {
                        if (reducirAnimaciones) {
                            EnterTransition.None togetherWith ExitTransition.None
                        } else {
                            fadeIn(tween(260)) togetherWith fadeOut(tween(180))
                        }
                    },
                    label = "estadoMisionDetalle"
                ) { estaCompletada ->
                    if (!estaCompletada) {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            // Arena de Batalla contra Jefe + Apuesta de Honor
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .offset(x = sacudidaArenaX.value.dp),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = colores.superficie),
                                border = BorderStroke(
                                    width = if (batallaActiva) (grosorBorde + 0.6.dp) else grosorBorde,
                                    color = colorBordeArena
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        IconoEscudoBatalla(
                                            batallaActiva = batallaActiva,
                                            reducirAnimaciones = reducirAnimaciones,
                                            tint = if (batallaActiva) colores.acentoOro else colores.primario
                                        )
                                        Text(
                                            text = loreTexto("Batalla contra el Jefe", "Boss Battle"),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = colores.textoPrincipal
                                        )
                                    }

                                    Text(
                                        text = loreTexto(
                                            "Mantente enfocado sin salir de Lore para reducir la vida del jefe a cero. Botín por victoria: +${mision.recompensaXp} XP, 1 Llave de Cofre y +$monedasBotin Monedas.",
                                            "Stay focused without leaving Lore to drop the boss's HP to zero. Victory loot: +${mision.recompensaXp} XP, 1 Chest Key, and +$monedasBotin Coins."
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colores.textoSecundario
                                    )

                                    // Barra de HP del Jefe
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = loreTexto("HP del Jefe", "Boss HP"),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = colores.error
                                        )
                                        Text(
                                            text = "$hpActual / $hpMaximo HP",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = colores.textoPrincipal
                                        )
                                    }

                                    LinearProgressIndicator(
                                        progress = { progresoHpAnimado },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(14.dp)
                                            .clip(RoundedCornerShape(8.dp)),
                                        color = colores.error,
                                        trackColor = colores.errorSuave
                                    )

                                    val minutos = segundosRestantes / 60
                                    val segs = segundosRestantes % 60
                                    Box(
                                        modifier = Modifier.fillMaxWidth(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = String.format(Locale.getDefault(), "%02d:%02d", minutos, segs),
                                            style = MaterialTheme.typography.headlineMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (batallaActiva) colores.acentoOro else colores.primario
                                        )
                                    }

                                    // Selector de duracion
                                    Text(
                                        text = loreTexto("Duración de la sesión:", "Session duration:"),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colores.textoPrincipal
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        opcionesDuracion.forEach { (etiqueta, segundos) ->
                                            val seleccionada = duracionSeleccionadaSeg == segundos
                                            FilterChip(
                                                selected = seleccionada,
                                                enabled = !batallaActiva,
                                                onClick = {
                                                    duracionSeleccionadaSeg = segundos
                                                    segundosRestantes = segundos
                                                    hpActual = hpMaximo
                                                    mensajeContraataque = null
                                                    feedback.feedbackEvento(
                                                        EfectoSonidoLore.CLIC_BOTON,
                                                        PatronHapticoLore.LIGERO,
                                                        0.55f
                                                    )
                                                },
                                                label = {
                                                    Text(
                                                        text = etiqueta,
                                                        style = MaterialTheme.typography.labelSmall
                                                    )
                                                },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    containerColor = colores.fondo,
                                                    labelColor = colores.textoPrincipal,
                                                    selectedContainerColor = colores.primario,
                                                    selectedLabelColor = colores.sobrePrimario
                                                ),
                                                border = FilterChipDefaults.filterChipBorder(
                                                    enabled = !batallaActiva,
                                                    selected = seleccionada,
                                                    borderColor = colores.borde,
                                                    selectedBorderColor = colores.acentoOro,
                                                    borderWidth = grosorBorde,
                                                    selectedBorderWidth = grosorBorde
                                                ),
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }

                                    // Selector de Apuesta de Honor
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Bolt,
                                            contentDescription = null,
                                            tint = colores.acentoOro,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = loreTexto(
                                                "Apuesta de Honor (gana el doble o piérdelo al salir):",
                                                "Honor Wager (win double or lose it if you leave):"
                                            ),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colores.textoPrincipal
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        opcionesApuesta.forEach { monto ->
                                            val puedeApostar = monto == 0 || xpDisponibleUsuario >= monto
                                            val seleccionada = apuestaSeleccionada == monto
                                            FilterChip(
                                                selected = seleccionada,
                                                enabled = !batallaActiva && puedeApostar,
                                                onClick = {
                                                    apuestaSeleccionada = monto
                                                    feedback.feedbackEvento(
                                                        EfectoSonidoLore.CLIC_BOTON,
                                                        PatronHapticoLore.LIGERO,
                                                        0.55f
                                                    )
                                                },
                                                label = {
                                                    Text(
                                                        text = if (monto == 0) {
                                                            loreTexto("Sin apuesta", "No wager")
                                                        } else {
                                                            "$monto XP"
                                                        },
                                                        style = MaterialTheme.typography.labelSmall
                                                    )
                                                },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    containerColor = colores.fondo,
                                                    labelColor = colores.textoPrincipal,
                                                    selectedContainerColor = colores.acentoOro,
                                                    selectedLabelColor = colores.sobreAcentoOro
                                                ),
                                                border = FilterChipDefaults.filterChipBorder(
                                                    enabled = !batallaActiva && puedeApostar,
                                                    selected = seleccionada,
                                                    borderColor = colores.borde,
                                                    selectedBorderColor = colores.primario,
                                                    borderWidth = grosorBorde,
                                                    selectedBorderWidth = grosorBorde
                                                ),
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }

                                    if (xpDisponibleUsuario < 50) {
                                        Text(
                                            text = loreTexto(
                                                "Tienes $xpDisponibleUsuario XP. Completa una misión para desbloquear apuestas de 50 o 100 XP.",
                                                "You have $xpDisponibleUsuario XP. Complete a quest to unlock 50 or 100 XP wagers."
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colores.textoSecundario
                                        )
                                    }

                                    AnimatedVisibility(
                                        visible = mensajeContraataque != null,
                                        enter = if (reducirAnimaciones) EnterTransition.None else fadeIn(tween(200)) + expandVertically(tween(220)),
                                        exit = if (reducirAnimaciones) ExitTransition.None else fadeOut(tween(160)) + shrinkVertically(tween(180))
                                    ) {
                                        Surface(
                                            color = colores.errorSuave,
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(grosorBorde, colores.error),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(10.dp),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Warning,
                                                    contentDescription = null,
                                                    tint = colores.error,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Text(
                                                    text = mensajeContraataque ?: ultimoMensajeContraataque,
                                                    color = colores.error,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Button(
                                            onClick = {
                                                val vaAIniciar = !batallaActiva
                                                mensajeContraataque = null
                                                batallaActiva = vaAIniciar
                                                if (vaAIniciar) {
                                                    feedback.feedbackEvento(
                                                        EfectoSonidoLore.GOLPE_JEFE,
                                                        PatronHapticoLore.IMPACTO,
                                                        0.7f
                                                    )
                                                } else {
                                                    feedback.feedbackEvento(
                                                        EfectoSonidoLore.CLIC_BOTON,
                                                        PatronHapticoLore.LIGERO,
                                                        0.6f
                                                    )
                                                }
                                            },
                                            interactionSource = interaccionBatalla,
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (batallaActiva) colores.acentoOro else colores.primario,
                                                contentColor = if (batallaActiva) colores.sobreAcentoOro else colores.sobrePrimario
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .scale(escalaBtnBatalla)
                                        ) {
                                            Icon(
                                                imageVector = if (batallaActiva) Icons.Default.Pause else Icons.Default.PlayArrow,
                                                contentDescription = null
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (batallaActiva) {
                                                    loreTexto("Pausar Batalla", "Pause Battle")
                                                } else {
                                                    loreTexto("Iniciar Batalla", "Start Battle")
                                                },
                                                fontWeight = FontWeight.Bold
                                            )
                                        }

                                        OutlinedButton(
                                            onClick = {
                                                batallaActiva = false
                                                mensajeContraataque = null
                                                segundosRestantes = duracionSeleccionadaSeg
                                                hpActual = hpMaximo
                                                feedback.vibrar(PatronHapticoLore.LIGERO)
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(grosorBorde, colores.borde),
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                containerColor = colores.fondo,
                                                contentColor = colores.primario
                                            )
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Refresh,
                                                contentDescription = loreTexto("Reiniciar", "Reset")
                                            )
                                        }
                                    }
                                }
                            }

                            // Opcion secundaria sin batalla
                            OutlinedButton(
                                onClick = {
                                    batallaActiva = false
                                    feedback.feedbackEvento(EfectoSonidoLore.CLIC_BOTON, PatronHapticoLore.EXITO)
                                    onCompletarSinBatalla(mision)
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(grosorBorde, colores.borde),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = colores.superficie,
                                    contentColor = colores.textoPrincipal
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = colores.primario
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = loreTexto(
                                        "Completar sin Batalla (40% XP, sin llave ni monedas)",
                                        "Complete without Battle (40% XP, no key or coins)"
                                    )
                                )
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            // Resumen de victoria o completado
                            Card(
                                colors = CardDefaults.cardColors(containerColor = colores.exitoSuave),
                                border = BorderStroke(grosorBorde, colores.exito),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = if (mision.jefeDerrotado) {
                                            loreTexto(
                                                "Jefe derrotado: +${mision.xpOtorgada} XP acreditados",
                                                "Boss defeated: +${mision.xpOtorgada} XP awarded"
                                            )
                                        } else {
                                            loreTexto(
                                                "Misión completada sin batalla: +${mision.xpOtorgada} XP acreditados",
                                                "Quest completed without battle: +${mision.xpOtorgada} XP awarded"
                                            )
                                        },
                                        color = colores.exito,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (mision.jefeDerrotado) {
                                            loreTexto(
                                                "Botín recibido: 1 Llave de Cofre y +$monedasBotin Monedas. Abre tu cofre en el Santuario del Héroe.",
                                                "Loot received: 1 Chest Key and +$monedasBotin Coins. Open your chest in the Hero's Sanctuary."
                                            )
                                        } else {
                                            loreTexto(
                                                "No se otorgaron llaves ni monedas por omitir la batalla de enfoque.",
                                                "No keys or coins were awarded for skipping the focus battle."
                                            )
                                        },
                                        color = colores.textoPrincipal,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }

                            Button(
                                onClick = { onReabrirMision(mision) },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colores.textoSecundario,
                                    contentColor = colores.fondo
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Text(
                                    text = loreTexto("Marcar como Pendiente", "Mark as Pending"),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Acciones CRUD de editar y eliminar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onEditarMision(mision.id) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = colores.superficie
                        ),
                        border = BorderStroke(grosorBorde, colores.primario),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, tint = colores.primario)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = loreTexto("Editar", "Edit"),
                            color = colores.primario,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = { mostrarDialogoEliminar = true },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = colores.superficie
                        ),
                        border = BorderStroke(grosorBorde, colores.error),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, tint = colores.error)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = loreTexto("Eliminar", "Delete"),
                            color = colores.error,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            } else {
                Text(
                    text = loreTexto(
                        "No se encontró la misión con ID $itemId.",
                        "Quest with ID $itemId was not found."
                    ),
                    color = colores.textoSecundario
                )
            }

            OutlinedButton(
                onClick = onVolver,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(grosorBorde, colores.borde),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = colores.superficie,
                    contentColor = colores.textoPrincipal
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = loreTexto("Regresar al Listado", "Back to Quests"),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun IconoEscudoBatalla(
    batallaActiva: Boolean,
    reducirAnimaciones: Boolean,
    tint: Color
) {
    if (batallaActiva && !reducirAnimaciones) {
        val transicion = rememberInfiniteTransition(label = "pulsoEscudoBatalla")
        val escala by transicion.animateFloat(
            initialValue = 1f,
            targetValue = 1.14f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 750, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "escalaEscudoBatalla"
        )
        Icon(
            imageVector = Icons.Default.Shield,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.scale(escala)
        )
    } else {
        Icon(
            imageVector = Icons.Default.Shield,
            contentDescription = null,
            tint = tint
        )
    }
}
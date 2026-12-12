package com.javierrfg.lore.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.javierrfg.lore.R
import com.javierrfg.lore.ui.theme.*
import com.javierrfg.lore.viewmodel.AppUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InicioScreen(
    uiState: AppUiState,
    correoUsuario: String,
    totalCronicasNube: Int,
    dadosDisponiblesTablero: Int,
    onIrATablero: () -> Unit,
    onIrAGrimorio: () -> Unit,
    onIrAListado: () -> Unit,
    onIrAFormulario: () -> Unit,
    onIrACalendario: () -> Unit,
    onIrAPerfil: () -> Unit,
    onIrARecompensas: () -> Unit,
    onCerrarSesion: () -> Unit
) {
    val colores = LocalLoreColors.current
    val grosorBorde = colores.bordeGrosorDp.dp
    val reducirAnimaciones = LocalLorePreferencias.current.reducirAnimaciones

    var contenidoVisible by remember { mutableStateOf(reducirAnimaciones) }
    LaunchedEffect(Unit) {
        contenidoVisible = true
    }

    val alfaEntrada by animateFloatAsState(
        targetValue = if (contenidoVisible || reducirAnimaciones) 1f else 0f,
        animationSpec = if (reducirAnimaciones) snap() else tween(340, easing = FastOutSlowInEasing),
        label = "alfaEntradaInicio"
    )
    val desplazamientoEntrada by animateFloatAsState(
        targetValue = if (contenidoVisible || reducirAnimaciones) 0f else 18f,
        animationSpec = if (reducirAnimaciones) snap() else tween(360, easing = FastOutSlowInEasing),
        label = "desplazamientoEntradaInicio"
    )
    val progresoXpAnimado by animateFloatAsState(
        targetValue = if (contenidoVisible || reducirAnimaciones) uiState.progresoNivel.coerceIn(0f, 1f) else 0f,
        animationSpec = if (reducirAnimaciones) snap() else tween(700, easing = FastOutSlowInEasing),
        label = "progresoXpInicio"
    )

    val interaccionTablero = remember { MutableInteractionSource() }
    val tableroPresionado by interaccionTablero.collectIsPressedAsState()
    val escalaTablero by animateFloatAsState(
        targetValue = if (tableroPresionado && !reducirAnimaciones) 0.97f else 1f,
        animationSpec = if (reducirAnimaciones) {
            snap()
        } else {
            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
        },
        label = "escalaBtnTablero"
    )

    val interaccionGrimorio = remember { MutableInteractionSource() }
    val grimorioPresionado by interaccionGrimorio.collectIsPressedAsState()
    val escalaGrimorio by animateFloatAsState(
        targetValue = if (grimorioPresionado && !reducirAnimaciones) 0.97f else 1f,
        animationSpec = if (reducirAnimaciones) {
            snap()
        } else {
            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
        },
        label = "escalaBtnGrimorio"
    )

    FondoPergaminoLore {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                Column {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = colores.superficie
                        ),
                        title = {
                            Image(
                                painter = painterResource(id = R.drawable.logo_lore),
                                contentDescription = "Lore",
                                modifier = Modifier.height(34.dp),
                                contentScale = ContentScale.Fit
                            )
                        },
                        actions = {
                            IconButton(onClick = onCerrarSesion) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                    contentDescription = loreTexto("Cerrar sesión", "Sign out"),
                                    tint = colores.error
                                )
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
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Tarjeta de bienvenida
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            alpha = alfaEntrada
                            translationY = desplazamientoEntrada
                        },
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = colores.primario),
                    border = BorderStroke(grosorBorde, colores.acentoOro),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = loreTexto("Bienvenido, Aventurero", "Welcome, Adventurer"),
                            style = MaterialTheme.typography.headlineSmall,
                            color = colores.sobrePrimario,
                            fontWeight = FontWeight.ExtraBold
                        )
                        if (correoUsuario.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = loreTexto(
                                    "Sesión activa: $correoUsuario",
                                    "Active session: $correoUsuario"
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = colores.acentoOro
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = loreTexto(
                                "Organiza tus entregas, registra tus crónicas de estudio en la nube y avanza por el tablero medieval.",
                                "Organize your assignments, log your study chronicles in the cloud, and advance across the medieval board."
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colores.sobrePrimario.copy(alpha = 0.92f)
                        )
                    }
                }

                // Tarjeta de Nivel y Barra de Experiencia
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            alpha = alfaEntrada
                            translationY = desplazamientoEntrada * 1.15f
                        },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = colores.superficie),
                    border = BorderStroke(grosorBorde, colores.borde),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = loreTexto("Nivel Actual", "Current Level"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colores.textoSecundario
                                )
                                Text(
                                    text = loreTexto(
                                        "Nivel ${uiState.nivelActual} - ${uiState.tituloHeroe}",
                                        "Level ${uiState.nivelActual} - ${uiState.tituloHeroe}"
                                    ),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = colores.textoPrincipal
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colores.acentoOroSuave,
                                border = BorderStroke(1.dp, colores.acentoOro)
                            ) {
                                AnimatedContent(
                                    targetState = uiState.xpTotal,
                                    transitionSpec = {
                                        if (reducirAnimaciones) {
                                            EnterTransition.None togetherWith ExitTransition.None
                                        } else {
                                            (fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 3 }) togetherWith
                                                    (fadeOut(tween(140)) + slideOutVertically(tween(140)) { -it / 3 })
                                        }
                                    },
                                    label = "xpTotalInicioAnim"
                                ) { xp ->
                                    Text(
                                        text = "$xp XP",
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colores.textoPrincipal,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        LinearProgressIndicator(
                            progress = { progresoXpAnimado },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(8.dp)),
                            color = colores.acentoOro,
                            trackColor = colores.borde
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = loreTexto(
                                "${uiState.xpEnNivelActual} / ${uiState.xpParaSiguienteNivel} XP para el siguiente nivel",
                                "${uiState.xpEnNivelActual} / ${uiState.xpParaSiguienteNivel} XP to next level"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = colores.textoSecundario
                        )
                    }
                }

                // Resumen rapido
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TarjetaMetricaInicio(
                        valor = "${uiState.totalPendientes}",
                        etiqueta = loreTexto("Pendientes", "Pending"),
                        colorValor = colores.primario,
                        reducirAnimaciones = reducirAnimaciones,
                        modifier = Modifier.weight(1f)
                    )
                    TarjetaMetricaInicio(
                        valor = "${uiState.totalCompletadas}",
                        etiqueta = loreTexto("Completadas", "Completed"),
                        colorValor = colores.exito,
                        reducirAnimaciones = reducirAnimaciones,
                        modifier = Modifier.weight(1f)
                    )
                    TarjetaMetricaInicio(
                        valor = "$totalCronicasNube",
                        etiqueta = loreTexto("Crónicas", "Chronicles"),
                        colorValor = colores.acentoOro,
                        reducirAnimaciones = reducirAnimaciones,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Tablero Medieval
                Button(
                    onClick = onIrATablero,
                    interactionSource = interaccionTablero,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colores.primario,
                        contentColor = colores.sobrePrimario
                    ),
                    border = BorderStroke(grosorBorde, colores.acentoOro),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .scale(escalaTablero)
                ) {
                    Icon(Icons.Default.Map, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = loreTexto(
                            "Tablero Medieval ($dadosDisponiblesTablero dados)",
                            "Medieval Board ($dadosDisponiblesTablero dice)"
                        ),
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                // Grimorio de Estudio
                Button(
                    onClick = onIrAGrimorio,
                    interactionSource = interaccionGrimorio,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colores.acentoOro,
                        contentColor = colores.sobreAcentoOro
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .scale(escalaGrimorio)
                ) {
                    Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = loreTexto(
                            "Grimorio de Estudio (Nube y GPS)",
                            "Study Grimoire (Cloud & GPS)"
                        ),
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                // Accesos principales
                Button(
                    onClick = onIrAListado,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colores.superficie,
                        contentColor = colores.primario
                    ),
                    border = BorderStroke(grosorBorde, colores.primario),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.List, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = loreTexto("Tablero de Misiones Activas", "Active Quests Board"),
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onIrAFormulario,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = colores.superficie,
                        contentColor = colores.textoPrincipal
                    ),
                    border = BorderStroke(grosorBorde, colores.acentoOro),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Icon(Icons.Default.AddCircle, contentDescription = null, tint = colores.acentoOro)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = loreTexto("Crear Nueva Misión", "Create New Quest"),
                        fontWeight = FontWeight.Bold,
                        color = colores.textoPrincipal
                    )
                }

                OutlinedButton(
                    onClick = onIrACalendario,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = colores.superficie,
                        contentColor = colores.primario
                    ),
                    border = BorderStroke(grosorBorde, colores.borde),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = colores.primario)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = loreTexto("Calendario de Misiones", "Quests Calendar"),
                        color = colores.textoPrincipal,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onIrAPerfil,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = colores.superficie,
                        contentColor = colores.primario
                    ),
                    border = BorderStroke(grosorBorde, colores.borde),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Icon(Icons.Default.Person, contentDescription = null, tint = colores.primario)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = loreTexto("Santuario del Héroe", "Hero's Sanctuary"),
                        color = colores.textoPrincipal,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onIrARecompensas,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = colores.superficie,
                        contentColor = colores.textoPrincipal
                    ),
                    border = BorderStroke(grosorBorde, colores.acentoOro),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = colores.acentoOro)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = loreTexto("Recompensas y Logros", "Rewards & Trophies"),
                        color = colores.textoPrincipal,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun TarjetaMetricaInicio(
    valor: String,
    etiqueta: String,
    colorValor: Color,
    reducirAnimaciones: Boolean,
    modifier: Modifier = Modifier
) {
    val colores = LocalLoreColors.current

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = colores.superficie),
        border = BorderStroke(colores.bordeGrosorDp.dp, colores.borde)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AnimatedContent(
                targetState = valor,
                transitionSpec = {
                    if (reducirAnimaciones) {
                        EnterTransition.None togetherWith ExitTransition.None
                    } else {
                        (fadeIn(tween(200)) + slideInVertically(tween(200)) { it / 3 }) togetherWith
                                (fadeOut(tween(130)) + slideOutVertically(tween(130)) { -it / 3 })
                    }
                },
                label = "metricaInicioAnim"
            ) { numero ->
                Text(
                    text = numero,
                    style = MaterialTheme.typography.headlineSmall,
                    color = colorValor,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Text(
                text = etiqueta,
                style = MaterialTheme.typography.labelSmall,
                color = colores.textoSecundario,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
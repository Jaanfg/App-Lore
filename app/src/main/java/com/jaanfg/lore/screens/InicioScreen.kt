package com.jaanfg.lore.screens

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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jaanfg.lore.R
import com.jaanfg.lore.audio.EfectoSonidoLore
import com.jaanfg.lore.audio.LocalLoreFeedback
import com.jaanfg.lore.audio.PatronHapticoLore
import com.jaanfg.lore.data.Item
import com.jaanfg.lore.model.CronicaGrimorio
import com.jaanfg.lore.model.IdiomaLore
import com.jaanfg.lore.ui.theme.*
import com.jaanfg.lore.util.CofreDomingoHelper
import com.jaanfg.lore.util.EstadoCofreDomingo
import com.jaanfg.lore.viewmodel.AppUiState
import kotlin.math.roundToInt

private val InicialesSemanaEs = listOf("L", "M", "M", "J", "V", "S", "D")
private val InicialesSemanaEn = listOf("M", "T", "W", "T", "F", "S", "S")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InicioScreen(
    uiState: AppUiState,
    nombreSaludo: String,
    inicialesUsuario: String,
    avatarUsuario: Any?,
    totalCronicasGuardadas: Int,
    dadosDisponiblesTablero: Int,
    ultimaLectura: CronicaGrimorio? = null,
    totalAsignaturasCursando: Int = 0,
    estadoCofreDomingo: EstadoCofreDomingo = EstadoCofreDomingo(),
    onReclamarCofreDomingo: () -> Unit = {},
    onIrATablero: () -> Unit,
    onIrAGrimorio: () -> Unit,
    onIrAListado: () -> Unit,
    onIrACalendario: () -> Unit,
    onIrAPerfil: () -> Unit,
    onIrARecompensas: () -> Unit,
    onIrAAsignaturas: () -> Unit = {},
    onIrAOraculo: () -> Unit = {},
    onIrAReinoSaber: () -> Unit = {},
    onAbrirMision: (Int) -> Unit,
    onAbrirLectura: (String) -> Unit = {},
    onCrearMision: () -> Unit
) {
    val colores = LocalLoreColors.current
    val bordeSutil = colores.bordeSutilDp.dp
    val bordeDestacado = colores.bordeDestacadoDp.dp
    val reducirAnimaciones = LocalLorePreferencias.current.reducirAnimaciones
    val esIngles = LocalLoreIdioma.current == IdiomaLore.INGLES
    val feedback = LocalLoreFeedback.current

    var contenidoVisible by remember { mutableStateOf(reducirAnimaciones) }
    LaunchedEffect(Unit) { contenidoVisible = true }

    val alfaEntrada by animateFloatAsState(
        targetValue = if (contenidoVisible || reducirAnimaciones) 1f else 0f,
        animationSpec = if (reducirAnimaciones) snap() else tween(320, easing = FastOutSlowInEasing),
        label = "alfaEntradaInicio"
    )
    val desplazamientoEntrada by animateFloatAsState(
        targetValue = if (contenidoVisible || reducirAnimaciones) 0f else 16f,
        animationSpec = if (reducirAnimaciones) snap() else tween(340, easing = FastOutSlowInEasing),
        label = "desplazamientoEntradaInicio"
    )
    val progresoXpAnimado by animateFloatAsState(
        targetValue = if (contenidoVisible || reducirAnimaciones) uiState.progresoNivel.coerceIn(0f, 1f) else 0f,
        animationSpec = if (reducirAnimaciones) snap() else tween(680, easing = FastOutSlowInEasing),
        label = "progresoXpInicio"
    )

    val proximaMision = remember(uiState.misiones) {
        uiState.misiones.firstOrNull { !it.completada }
    }
    val logrosObtenidos = remember(uiState.logros) {
        uiState.logros.count { it.obtenido }
    }
    val saludoVisible = nombreSaludo.trim().ifBlank { loreTexto("Aventurero", "Adventurer") }
    val horasRestantesHoy = remember(uiState.rachaDias, uiState.rachaAseguradaHoy) {
        CofreDomingoHelper.horasHastaMedianoche()
    }

    FondoPergaminoLore {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                Column {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = colores.superficie),
                        title = {
                            if (colores.esModoNocturno) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = colores.superficieElevada,
                                    border = BorderStroke(1.dp, colores.acentoOro.copy(alpha = 0.28f))
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.logo_lore),
                                        contentDescription = "Lore",
                                        modifier = Modifier
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                            .height(30.dp),
                                        contentScale = ContentScale.Fit
                                    )
                                }
                            } else {
                                Image(
                                    painter = painterResource(id = R.drawable.logo_lore),
                                    contentDescription = "Lore",
                                    modifier = Modifier.height(34.dp),
                                    contentScale = ContentScale.Fit
                                )
                            }
                        },
                        actions = {
                            FilledTonalIconButton(
                                onClick = onCrearMision,
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = colores.primarioSuave,
                                    contentColor = colores.primario
                                )
                            ) {
                                Icon(
                                    imageVector = LoreIcons.Agregar,
                                    contentDescription = loreTexto("Nueva misión", "New quest")
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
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
                // Hero Card Unificada: Bienvenida + Santuario + Nivel + XP + Racha
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { alpha = alfaEntrada; translationY = desplazamientoEntrada }
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(onClick = onIrAPerfil),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = colores.primarioHero),
                    border = BorderStroke(bordeDestacado, colores.acentoOro),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AvatarCircularLore(
                                avatarModel = avatarUsuario,
                                iniciales = inicialesUsuario,
                                tamano = 54.dp,
                                colorBorde = colores.acentoOro,
                                fondoIniciales = colores.acentoOro.copy(alpha = 0.24f),
                                colorIniciales = colores.sobrePrimarioHero
                            )

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = loreTexto("Bienvenido,", "Welcome,"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colores.acentoOro
                                )
                                Text(
                                    text = saludoVisible,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = colores.sobrePrimarioHero,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = uiState.tituloHeroe,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colores.sobrePrimarioHero.copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colores.acentoOro.copy(alpha = 0.20f),
                                border = BorderStroke(1.dp, colores.acentoOro.copy(alpha = 0.8f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = loreTexto("Santuario", "Sanctuary"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colores.sobrePrimarioHero
                                    )
                                    Icon(
                                        imageVector = LoreIcons.FlechaDerecha,
                                        contentDescription = loreTexto("Abrir Santuario", "Open Sanctuary"),
                                        tint = colores.acentoOro,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        HorizontalDivider(
                            thickness = 1.dp,
                            color = colores.sobrePrimarioHero.copy(alpha = 0.14f)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = LoreIcons.InsigniaNivel,
                                    contentDescription = null,
                                    tint = colores.acentoOro,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = loreTexto("Nivel ${uiState.nivelActual}", "Level ${uiState.nivelActual}"),
                                    style = MaterialTheme.typography.labelLarge.conNumerosTabulares(),
                                    color = colores.sobrePrimarioHero
                                )
                                Text(
                                    text = "•",
                                    color = colores.sobrePrimarioHero.copy(alpha = 0.5f)
                                )
                                AnimatedContent(
                                    targetState = uiState.xpTotal,
                                    transitionSpec = {
                                        if (reducirAnimaciones) EnterTransition.None togetherWith ExitTransition.None
                                        else (fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 3 }) togetherWith
                                                (fadeOut(tween(140)) + slideOutVertically(tween(140)) { -it / 3 })
                                    },
                                    label = "xpTotalHeroAnim"
                                ) { xp ->
                                    Text(
                                        text = "$xp XP",
                                        style = MaterialTheme.typography.labelMedium.conNumerosTabulares(),
                                        color = colores.acentoOro
                                    )
                                }
                            }

                            PildoraRachaHero(
                                rachaDias = uiState.rachaDias,
                                aseguradaHoy = uiState.rachaAseguradaHoy
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            BarraProgresoLore(
                                progreso = progresoXpAnimado,
                                alto = 8.dp,
                                colorIndicador = colores.acentoOro,
                                colorRiel = colores.sobrePrimarioHero.copy(alpha = 0.22f)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = loreTexto(
                                        "${uiState.xpEnNivelActual}/${uiState.xpParaSiguienteNivel} XP para Nivel ${uiState.nivelActual + 1}",
                                        "${uiState.xpEnNivelActual}/${uiState.xpParaSiguienteNivel} XP to Level ${uiState.nivelActual + 1}"
                                    ),
                                    style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                                    color = colores.sobrePrimarioHero.copy(alpha = 0.85f)
                                )
                                Text(
                                    text = loreTexto(
                                        "${uiState.monedas} mon · ${uiState.llaves} llav",
                                        "${uiState.monedas} coins · ${uiState.llaves} keys"
                                    ),
                                    style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                                    color = colores.acentoOro
                                )
                            }
                        }
                    }
                }

                // Alerta FOMO cuando la racha está activa pero aún no se asegura hoy
                if (uiState.rachaDias > 0 && !uiState.rachaAseguradaHoy) {
                    BannerAlertaRachaEnRiesgo(
                        rachaDias = uiState.rachaDias,
                        horasRestantes = horasRestantesHoy,
                        onAccion = {
                            if (proximaMision != null) {
                                onAbrirMision(proximaMision.id)
                            } else {
                                onCrearMision()
                            }
                        }
                    )
                }

                // Tarjeta semanal del Cofre del Domingo (5 de 7 días)
                TarjetaCofreDomingo(
                    estado = estadoCofreDomingo,
                    esIngles = esIngles,
                    reducirAnimaciones = reducirAnimaciones,
                    onReclamar = {
                        feedback.feedbackEvento(EfectoSonidoLore.COFRE_ABRIR, PatronHapticoLore.EXITO)
                        onReclamarCofreDomingo()
                    }
                )

                // Tarjeta contextual: Continuar donde quedaste
                TarjetaContinuarInicio(
                    proximaMision = proximaMision,
                    ultimaLectura = ultimaLectura,
                    dadosDisponibles = dadosDisponiblesTablero,
                    reducirAnimaciones = reducirAnimaciones,
                    onAbrirMision = onAbrirMision,
                    onAbrirLectura = onAbrirLectura,
                    onIrATablero = onIrATablero,
                    onCrearMision = onCrearMision
                )

                // Acceso rápido para retomar el último PDF/EPUB cuando la tarjeta principal muestra una misión
                if (proximaMision != null && ultimaLectura != null) {
                    TarjetaRetomarLecturaCompacta(
                        lectura = ultimaLectura,
                        onAbrirLectura = { onAbrirLectura(ultimaLectura.id) }
                    )
                }

                // Resumen rápido interactivo
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TarjetaMetricaInicio(
                        icono = LoreIcons.Pendientes,
                        valor = "${uiState.totalPendientes}",
                        etiqueta = loreTexto("Pendientes", "Pending"),
                        colorValor = colores.primario,
                        fondoIcono = colores.primarioSuave,
                        reducirAnimaciones = reducirAnimaciones,
                        onClick = onIrAListado,
                        modifier = Modifier.weight(1f)
                    )
                    TarjetaMetricaInicio(
                        icono = LoreIcons.Completado,
                        valor = "${uiState.totalCompletadas}",
                        etiqueta = loreTexto("Completadas", "Completed"),
                        colorValor = colores.exito,
                        fondoIcono = colores.exitoSuave,
                        reducirAnimaciones = reducirAnimaciones,
                        onClick = onIrAListado,
                        modifier = Modifier.weight(1f)
                    )
                    TarjetaMetricaInicio(
                        icono = LoreIcons.Grimorio,
                        valor = "$totalCronicasGuardadas",
                        etiqueta = loreTexto("Crónicas", "Chronicles"),
                        colorValor = colores.acentoOro,
                        fondoIcono = colores.acentoOroSuave,
                        reducirAnimaciones = reducirAnimaciones,
                        onClick = onIrAGrimorio,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Grilla 2x2: Asignaturas + Oráculo IA
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TarjetaAccesoCompacto(
                        icono = LoreIcons.Asignatura,
                        titulo = loreTexto("Asignaturas", "Subjects"),
                        subtitulo = if (totalAsignaturasCursando > 0) {
                            lorePlural(totalAsignaturasCursando, "en curso", "en curso", "active", "active")
                        } else {
                            loreTexto("Syllabus PDF", "PDF Syllabus")
                        },
                        colorIcono = colores.primario,
                        fondoIcono = colores.primarioSuave,
                        onClick = onIrAAsignaturas,
                        modifier = Modifier.weight(1f)
                    )
                    TarjetaAccesoCompacto(
                        icono = LoreIcons.MagiaIa,
                        titulo = loreTexto("Oráculo IA", "AI Oracle"),
                        subtitulo = loreTexto("Misiones y Duelo", "Quests & Quiz"),
                        colorIcono = colores.acentoOro,
                        fondoIcono = colores.acentoOroSuave,
                        onClick = onIrAOraculo,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Grilla 2x2: Calendario + Logros
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TarjetaAccesoCompacto(
                        icono = LoreIcons.Calendario,
                        titulo = loreTexto("Calendario", "Calendar"),
                        subtitulo = if (uiState.totalPendientes > 0) {
                            lorePlural(uiState.totalPendientes, "entrega", "entregas", "due item", "due items")
                        } else {
                            loreTexto("Sin entregas", "No deadlines")
                        },
                        colorIcono = colores.primario,
                        fondoIcono = colores.primarioSuave,
                        onClick = onIrACalendario,
                        modifier = Modifier.weight(1f)
                    )
                    TarjetaAccesoCompacto(
                        icono = LoreIcons.Trofeo,
                        titulo = loreTexto("Logros", "Achievements"),
                        subtitulo = loreTexto(
                            "$logrosObtenidos/${uiState.logros.size} trofeos",
                            "$logrosObtenidos/${uiState.logros.size} trophies"
                        ),
                        colorIcono = colores.acentoOro,
                        fondoIcono = colores.acentoOroSuave,
                        onClick = onIrARecompensas,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Acceso a Liga Semanal, Jefe Mundial y Lore Wrapped
                TarjetaAccesoCompacto(
                    icono = LoreIcons.Social,
                    titulo = loreTexto("Liga Semanal y Jefe Mundial", "Weekly League & World Boss"),
                    subtitulo = loreTexto(
                        "Ranking de amigos · Toque de racha · Wrapped 9:16",
                        "Friends ranking · Streak nudge · Wrapped 9:16"
                    ),
                    colorIcono = colores.acentoOro,
                    fondoIcono = colores.acentoOroSuave,
                    onClick = onIrAReinoSaber,
                    modifier = Modifier.fillMaxWidth()
                )

                // Aviso compacto de dados listos en el Tablero
                if ((proximaMision != null || ultimaLectura != null) && dadosDisponiblesTablero > 0) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onIrATablero),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = colores.superficie),
                        border = BorderStroke(bordeSutil, colores.acentoOro.copy(alpha = 0.7f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colores.acentoOroSuave
                            ) {
                                Icon(
                                    imageVector = LoreIcons.Dados,
                                    contentDescription = null,
                                    tint = colores.acentoOro,
                                    modifier = Modifier.padding(7.dp).size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = loreTexto("Dados listos en el Tablero", "Dice ready on the Board"),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colores.textoPrincipal
                                )
                                Text(
                                    text = loreTexto(
                                        "Tienes ${lorePlural(dadosDisponiblesTablero, "dado disponible", "dados disponibles", "die available", "dice available")} para avanzar.",
                                        "You have ${lorePlural(dadosDisponiblesTablero, "dado disponible", "dados disponibles", "die available", "dice available")} to move forward."
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colores.textoSecundario
                                )
                            }
                            Icon(
                                imageVector = LoreIcons.FlechaDerecha,
                                contentDescription = null,
                                tint = colores.acentoOro,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BannerAlertaRachaEnRiesgo(
    rachaDias: Int,
    horasRestantes: Int,
    onAccion: () -> Unit
) {
    val colores = LocalLoreColors.current
    val diasTexto = lorePlural(rachaDias, "día", "días", "day", "days")
    val horasTexto = lorePlural(horasRestantes, "hora", "horas", "hour", "hours")

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onAccion),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = colores.errorSuave),
        border = BorderStroke(colores.bordeDestacadoDp.dp, colores.error)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = colores.error.copy(alpha = 0.16f)
            ) {
                Icon(
                    imageVector = LoreIcons.Racha,
                    contentDescription = null,
                    tint = colores.error,
                    modifier = Modifier.padding(8.dp).size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = loreTexto(
                        "Salva tu racha de $diasTexto",
                        "Save your $diasTexto streak"
                    ),
                    style = MaterialTheme.typography.titleSmall.conNumerosTabulares(),
                    fontWeight = FontWeight.Bold,
                    color = colores.error
                )
                Text(
                    text = loreTexto(
                        "Quedan $horasTexto para medianoche. Completa 1 misión hoy.",
                        "$horasTexto left until midnight. Complete 1 quest today."
                    ),
                    style = MaterialTheme.typography.bodySmall.conNumerosTabulares(),
                    color = colores.textoPrincipal
                )
            }
            Icon(
                imageVector = LoreIcons.FlechaDerecha,
                contentDescription = null,
                tint = colores.error,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun TarjetaCofreDomingo(
    estado: EstadoCofreDomingo,
    esIngles: Boolean,
    reducirAnimaciones: Boolean,
    onReclamar: () -> Unit
) {
    val colores = LocalLoreColors.current
    val bordeSutil = colores.bordeSutilDp.dp
    val bordeDestacado = colores.bordeDestacadoDp.dp
    val iniciales = if (esIngles) InicialesSemanaEn else InicialesSemanaEs

    val progresoAnimado by animateFloatAsState(
        targetValue = estado.progreso,
        animationSpec = if (reducirAnimaciones) snap() else tween(500, easing = FastOutSlowInEasing),
        label = "progresoCofreDomingo"
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colores.superficie),
        border = BorderStroke(
            width = if (estado.puedeReclamar) bordeDestacado else bordeSutil,
            color = when {
                estado.puedeReclamar -> colores.acentoOro
                estado.yaReclamadoEstaSemana -> colores.exito.copy(alpha = 0.7f)
                else -> colores.borde
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (estado.puedeReclamar) 3.dp else 1.dp)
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (estado.puedeReclamar) colores.acentoOroSuave else colores.primarioSuave
                    ) {
                        Icon(
                            imageVector = LoreIcons.Cofre,
                            contentDescription = null,
                            tint = if (estado.puedeReclamar) colores.acentoOro else colores.primario,
                            modifier = Modifier.padding(7.dp).size(19.dp)
                        )
                    }
                    Column {
                        Text(
                            text = loreTexto("Cofre del Domingo", "Sunday Chest"),
                            style = MaterialTheme.typography.titleSmall,
                            color = colores.textoPrincipal
                        )
                        Text(
                            text = when {
                                estado.yaReclamadoEstaSemana -> loreTexto(
                                    "Reclamado esta semana",
                                    "Claimed this week"
                                )
                                estado.puedeReclamar -> loreTexto(
                                    "¡Meta lograda! Botín semanal listo",
                                    "Goal reached! Weekly loot ready"
                                )
                                else -> loreTexto(
                                    "Completa ${lorePlural(estado.diasFaltantes, "día más", "días más", "more day", "more days")} esta semana",
                                    "Complete ${lorePlural(estado.diasFaltantes, "día más", "días más", "more day", "more days")} this week"
                                )
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (estado.yaReclamadoEstaSemana) colores.exito else colores.textoSecundario
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (estado.desbloqueado) colores.acentoOroSuave else colores.superficieSutil,
                    border = BorderStroke(
                        1.dp,
                        if (estado.desbloqueado) colores.acentoOro else colores.borde
                    )
                ) {
                    Text(
                        text = "${estado.diasCumplidos.coerceAtMost(estado.metaDias)}/${estado.metaDias}",
                        style = MaterialTheme.typography.labelMedium.conNumerosTabulares(),
                        fontWeight = FontWeight.ExtraBold,
                        color = if (estado.desbloqueado) colores.textoPrincipal else colores.primario,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                iniciales.forEachIndexed { indice, letra ->
                    val cumplido = estado.diasActivosSemana.getOrElse(indice) { false }
                    val esHoy = indice == estado.indiceDiaHoy

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        cumplido -> colores.acentoOro
                                        esHoy -> colores.primarioSuave
                                        else -> colores.superficieSutil
                                    }
                                )
                                .border(
                                    width = if (esHoy && !cumplido) 1.8.dp else 1.dp,
                                    color = when {
                                        cumplido -> colores.acentoOro
                                        esHoy -> colores.primario
                                        else -> colores.borde
                                    },
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (cumplido) {
                                Icon(
                                    imageVector = LoreIcons.Completado,
                                    contentDescription = null,
                                    tint = colores.sobreAcentoOro,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else {
                                Text(
                                    text = letra,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (esHoy) FontWeight.ExtraBold else FontWeight.Medium,
                                    color = if (esHoy) colores.primario else colores.textoSecundario
                                )
                            }
                        }
                        Text(
                            text = letra,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (esHoy) FontWeight.Bold else FontWeight.Normal,
                            color = if (esHoy) colores.primario else colores.textoSecundario
                        )
                    }
                }
            }

            BarraProgresoLore(
                progreso = progresoAnimado,
                alto = 6.dp,
                colorIndicador = if (estado.yaReclamadoEstaSemana) colores.exito else colores.acentoOro,
                colorRiel = colores.primarioSuave
            )

            if (estado.puedeReclamar) {
                Button(
                    onClick = onReclamar,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colores.acentoOro,
                        contentColor = colores.sobreAcentoOro
                    ),
                    modifier = Modifier.fillMaxWidth().height(44.dp)
                ) {
                    Icon(LoreIcons.Cofre, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = loreTexto(
                            "Reclamar Cofre (+200 XP · +1 Llave · +1 Escudo)",
                            "Claim Chest (+200 XP · +1 Key · +1 Shield)"
                        ),
                        style = MaterialTheme.typography.labelMedium.conNumerosTabulares(),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else if (!estado.yaReclamadoEstaSemana) {
                Text(
                    text = loreTexto(
                        "Botín al cumplir 5 días: +200 XP · +100 monedas · +1 Llave · +1 Escudo.",
                        "5-day reward: +200 XP · +100 coins · +1 Key · +1 Shield."
                    ),
                    style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                    color = colores.textoSecundario
                )
            }
        }
    }
}

@Composable
private fun PildoraRachaHero(
    rachaDias: Int,
    aseguradaHoy: Boolean
) {
    val colores = LocalLoreColors.current
    val fondo = when {
        rachaDias > 0 && aseguradaHoy -> colores.acentoOro.copy(alpha = 0.26f)
        rachaDias > 0 -> colores.error.copy(alpha = 0.28f)
        else -> colores.sobrePrimarioHero.copy(alpha = 0.14f)
    }
    val colorBorde = when {
        rachaDias > 0 && aseguradaHoy -> colores.acentoOro
        rachaDias > 0 -> colores.acentoOro.copy(alpha = 0.85f)
        else -> colores.sobrePrimarioHero.copy(alpha = 0.30f)
    }
    val texto = when {
        rachaDias > 0 && aseguradaHoy -> lorePlural(rachaDias, "día", "días", "day", "days")
        rachaDias > 0 -> loreTexto("$rachaDias d · Hoy", "$rachaDias d · Today")
        else -> loreTexto("Sin racha", "No streak")
    }

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = fondo,
        border = BorderStroke(1.dp, colorBorde)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = LoreIcons.Racha,
                contentDescription = loreTexto("Racha de estudio", "Study streak"),
                tint = if (rachaDias > 0) colores.acentoOro else colores.sobrePrimarioHero.copy(alpha = 0.7f),
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = texto,
                style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                color = colores.sobrePrimarioHero,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun TarjetaContinuarInicio(
    proximaMision: Item?,
    ultimaLectura: CronicaGrimorio?,
    dadosDisponibles: Int,
    reducirAnimaciones: Boolean,
    onAbrirMision: (Int) -> Unit,
    onAbrirLectura: (String) -> Unit,
    onIrATablero: () -> Unit,
    onCrearMision: () -> Unit
) {
    val colores = LocalLoreColors.current
    val interaccion = remember { MutableInteractionSource() }
    val presionado by interaccion.collectIsPressedAsState()
    val escala by animateFloatAsState(
        targetValue = if (presionado && !reducirAnimaciones) 0.98f else 1f,
        animationSpec = if (reducirAnimaciones) snap() else spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium),
        label = "escalaContinuarInicio"
    )

    val mostrarPortadaLectura = proximaMision == null && ultimaLectura != null
    val etiquetaSuperior: String
    val tituloPrincipal: String
    val subtitulo: String
    val textoBoton: String
    val icono: ImageVector
    val accion: () -> Unit

    when {
        proximaMision != null -> {
            etiquetaSuperior = loreTexto("CONTINUAR DONDE QUEDASTE", "PICK UP WHERE YOU LEFT OFF")
            tituloPrincipal = proximaMision.titulo
            subtitulo = listOf(
                proximaMision.asignatura.takeIf { it.isNotBlank() },
                proximaMision.fechaEntrega.takeIf { it.isNotBlank() }?.let { loreTexto("Entrega $it", "Due $it") },
                "+${proximaMision.recompensaXp} XP"
            ).filterNotNull().joinToString(" · ")
            textoBoton = loreTexto("Abrir misión", "Open quest")
            icono = LoreIcons.Iniciar
            accion = { onAbrirMision(proximaMision.id) }
        }
        ultimaLectura != null -> {
            etiquetaSuperior = loreTexto("CONTINUAR DONDE QUEDASTE", "PICK UP WHERE YOU LEFT OFF")
            tituloPrincipal = ultimaLectura.titulo.ifBlank { ultimaLectura.documentoNombre }
            subtitulo = listOf(
                ultimaLectura.documentoTipo.uppercase(),
                ultimaLectura.asignatura.takeIf { it.isNotBlank() },
                etiquetaProgresoLectura(ultimaLectura)
            ).filterNotNull().joinToString(" · ")
            textoBoton = loreTexto("Retomar lectura", "Resume reading")
            icono = LoreIcons.Libro
            accion = { onAbrirLectura(ultimaLectura.id) }
        }
        dadosDisponibles > 0 -> {
            etiquetaSuperior = loreTexto("CONTINUAR DONDE QUEDASTE", "PICK UP WHERE YOU LEFT OFF")
            tituloPrincipal = loreTexto("Avanza en el Tablero Medieval", "Advance on the Medieval Board")
            subtitulo = loreTexto(
                "Tienes ${lorePlural(dadosDisponibles, "dado listo", "dados listos", "die ready", "dice ready")} para lanzar.",
                "You have ${lorePlural(dadosDisponibles, "dado listo", "dados listos", "die ready", "dice ready")} to roll."
            )
            textoBoton = loreTexto("Ir al Tablero", "Open Board")
            icono = LoreIcons.Dados
            accion = onIrATablero
        }
        else -> {
            etiquetaSuperior = loreTexto("COMIENZA TU JORNADA", "START YOUR SESSION")
            tituloPrincipal = loreTexto("Crea tu primera misión", "Create your first quest")
            subtitulo = loreTexto(
                "Anota una entrega o tema de estudio para ganar XP y encender tu racha.",
                "Add an assignment or study topic to earn XP and start your streak."
            )
            textoBoton = loreTexto("Crear misión", "New quest")
            icono = LoreIcons.Agregar
            accion = onCrearMision
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .scale(escala)
            .clip(RoundedCornerShape(16.dp))
            .clickable(interactionSource = interaccion, indication = null, onClick = accion),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colores.superficie),
        border = BorderStroke(colores.bordeDestacadoDp.dp, colores.primario.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = etiquetaSuperior,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = colores.primario
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (mostrarPortadaLectura && ultimaLectura != null) {
                    PortadaDocumentoLocal(
                        rutaLocal = ultimaLectura.documentoRutaLocal,
                        tipo = ultimaLectura.documentoTipo,
                        urlRespaldo = ultimaLectura.urlPortadaLibro,
                        ancho = 42.dp,
                        alto = 58.dp
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colores.acentoOroSuave,
                        border = BorderStroke(1.dp, colores.acentoOro.copy(alpha = 0.6f))
                    ) {
                        Icon(
                            imageVector = icono,
                            contentDescription = null,
                            tint = colores.acentoOro,
                            modifier = Modifier.padding(10.dp).size(22.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = tituloPrincipal,
                        style = MaterialTheme.typography.titleMedium,
                        color = colores.textoPrincipal,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitulo,
                        style = MaterialTheme.typography.bodySmall,
                        color = colores.textoSecundario,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Button(
                onClick = accion,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colores.acentoOro,
                    contentColor = colores.sobreAcentoOro
                ),
                modifier = Modifier.fillMaxWidth().height(44.dp)
            ) {
                Text(text = textoBoton, style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.width(6.dp))
                Icon(LoreIcons.FlechaDerecha, null, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun TarjetaRetomarLecturaCompacta(
    lectura: CronicaGrimorio,
    onAbrirLectura: () -> Unit
) {
    val colores = LocalLoreColors.current
    val progreso = lectura.porcentajeLectura.coerceIn(0f, 1f)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onAbrirLectura),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = colores.superficie),
        border = BorderStroke(colores.bordeSutilDp.dp, colores.borde)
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
                PortadaDocumentoLocal(
                    rutaLocal = lectura.documentoRutaLocal,
                    tipo = lectura.documentoTipo,
                    urlRespaldo = lectura.urlPortadaLibro,
                    ancho = 38.dp,
                    alto = 52.dp
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = loreTexto("Retomar lectura", "Resume reading"),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = colores.primario
                    )
                    Text(
                        text = lectura.titulo.ifBlank { lectura.documentoNombre },
                        style = MaterialTheme.typography.titleSmall,
                        color = colores.textoPrincipal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${lectura.documentoTipo.uppercase()} · ${etiquetaProgresoLectura(lectura)}",
                        style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                        color = colores.textoSecundario,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = LoreIcons.FlechaDerecha,
                    contentDescription = null,
                    tint = colores.primario,
                    modifier = Modifier.size(20.dp)
                )
            }
            if (lectura.progresoLecturaTotal > 0) {
                BarraProgresoLore(
                    progreso = progreso,
                    alto = 5.dp,
                    colorIndicador = colores.primario,
                    colorRiel = colores.primarioSuave
                )
            }
        }
    }
}

@Composable
private fun etiquetaProgresoLectura(lectura: CronicaGrimorio): String {
    if (lectura.progresoLecturaTotal <= 0) {
        return loreTexto("Listo para leer", "Ready to read")
    }
    val actual = (lectura.progresoLecturaActual + 1).coerceIn(1, lectura.progresoLecturaTotal)
    val porcentaje = (lectura.porcentajeLectura * 100f).roundToInt()
    return loreTexto(
        "Hoja $actual/${lectura.progresoLecturaTotal} ($porcentaje%)",
        "Page $actual/${lectura.progresoLecturaTotal} ($porcentaje%)"
    )
}

@Composable
private fun TarjetaMetricaInicio(
    icono: ImageVector,
    valor: String,
    etiqueta: String,
    colorValor: Color,
    fondoIcono: Color,
    reducirAnimaciones: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colores = LocalLoreColors.current
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = colores.superficie),
        border = BorderStroke(colores.bordeSutilDp.dp, colores.borde)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 11.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Surface(shape = RoundedCornerShape(10.dp), color = fondoIcono) {
                Icon(icono, null, tint = colorValor, modifier = Modifier.padding(6.dp).size(18.dp))
            }
            AnimatedContent(
                targetState = valor,
                transitionSpec = {
                    if (reducirAnimaciones) EnterTransition.None togetherWith ExitTransition.None
                    else (fadeIn(tween(200)) + slideInVertically(tween(200)) { it / 3 }) togetherWith
                            (fadeOut(tween(130)) + slideOutVertically(tween(130)) { -it / 3 })
                },
                label = "metricaInicioAnim"
            ) { numero ->
                Text(
                    text = numero,
                    style = MaterialTheme.typography.titleLarge.conNumerosTabulares(),
                    color = colorValor
                )
            }
            Text(
                text = etiqueta,
                style = MaterialTheme.typography.labelSmall,
                color = colores.textoSecundario,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TarjetaAccesoCompacto(
    icono: ImageVector,
    titulo: String,
    subtitulo: String,
    colorIcono: Color,
    fondoIcono: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colores = LocalLoreColors.current
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = colores.superficie),
        border = BorderStroke(colores.bordeSutilDp.dp, colores.borde)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(shape = RoundedCornerShape(10.dp), color = fondoIcono) {
                Icon(icono, null, tint = colorIcono, modifier = Modifier.padding(7.dp).size(20.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = titulo,
                    style = MaterialTheme.typography.titleSmall,
                    color = colores.textoPrincipal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitulo,
                    style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                    color = colores.textoSecundario,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
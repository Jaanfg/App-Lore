package com.jaanfg.lore.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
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
import androidx.compose.ui.graphics.Brush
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
    onCrearMision: () -> Unit,
    companerosEnVivoCount: Int = 0,
    sedeCatedraConfigurada: Boolean = false,
    selloCatedraHoyPendiente: Boolean = false,
    onIrAAtlas: () -> Unit = {},
    onIrAEnVivo: () -> Unit = onIrAReinoSaber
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
        animationSpec = if (reducirAnimaciones) snap() else tween(300, easing = FastOutSlowInEasing),
        label = "alfaEntradaInicio"
    )
    val desplazamientoEntrada by animateFloatAsState(
        targetValue = if (contenidoVisible || reducirAnimaciones) 0f else 18f,
        animationSpec = if (reducirAnimaciones) snap() else tween(320, easing = FastOutSlowInEasing),
        label = "desplazamientoEntradaInicio"
    )
    val progresoXpAnimado by animateFloatAsState(
        targetValue = if (contenidoVisible || reducirAnimaciones) uiState.progresoNivel.coerceIn(0f, 1f) else 0f,
        animationSpec = if (reducirAnimaciones) snap() else tween(650, easing = FastOutSlowInEasing),
        label = "progresoXpInicio"
    )

    val proximaMision = remember(uiState.misiones) {
        uiState.misiones.firstOrNull { !it.completada }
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
                                    shape = RoundedCornerShape(12.dp),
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
                                onClick = {
                                    feedback.vibrar(PatronHapticoLore.LIGERO)
                                    onIrAAtlas()
                                },
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = colores.grimorioSuave,
                                    contentColor = colores.grimorio
                                )
                            ) {
                                Icon(
                                    imageVector = LoreIcons.Ubicacion,
                                    contentDescription = loreTexto("Atlas Vivo", "Live Atlas")
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            FilledTonalIconButton(
                                onClick = {
                                    feedback.vibrar(PatronHapticoLore.LIGERO)
                                    onCrearMision()
                                },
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
                    HorizontalDivider(thickness = bordeSutil, color = colores.borde.copy(alpha = 0.7f))
                }
            }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Cintillo FOMO en vivo cuando hay amigos estudiando
                if (companerosEnVivoCount > 0) {
                    CintilloGremioEnVivo(
                        cantidad = companerosEnVivoCount,
                        reducirAnimaciones = reducirAnimaciones,
                        onClick = onIrAEnVivo
                    )
                }

                // Hero Card Expressive (28 dp) con degradado Púrpura -> Índigo y Racha Coral Llama
                val interaccionHero = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { alpha = alfaEntrada; translationY = desplazamientoEntrada }
                        .loreSpringPress(interaccionHero, escalaPresionado = 0.985f)
                        .clip(RoundedCornerShape(LoreRadios.Hero))
                        .background(
                            Brush.linearGradient(
                                listOf(colores.primarioHero, colores.primarioHeroFin)
                            )
                        )
                        .border(
                            width = bordeDestacado,
                            color = colores.acentoOro.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(LoreRadios.Hero)
                        )
                        .clickable(
                            interactionSource = interaccionHero,
                            indication = ripple(color = colores.sobrePrimarioHero),
                            onClick = onIrAPerfil
                        )
                        .padding(18.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AvatarCircularLore(
                                avatarModel = avatarUsuario,
                                iniciales = inicialesUsuario,
                                tamano = 56.dp,
                                colorBorde = colores.acentoOro,
                                fondoIniciales = colores.acentoOro.copy(alpha = 0.24f),
                                colorIniciales = colores.sobrePrimarioHero
                            )

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = loreTexto("Hola, $saludoVisible", "Hi, $saludoVisible"),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = colores.sobrePrimarioHero,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = uiState.tituloHeroe,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colores.sobrePrimarioHero.copy(alpha = 0.86f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = colores.sobrePrimarioHero.copy(alpha = 0.14f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = loreTexto("Perfil", "Profile"),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colores.acentoOro
                                            )
                                            Icon(
                                                imageVector = LoreIcons.FlechaDerecha,
                                                contentDescription = loreTexto("Abrir Santuario", "Open Sanctuary"),
                                                tint = colores.acentoOro,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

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
                                    modifier = Modifier.size(19.dp)
                                )
                                Text(
                                    text = loreTexto("Nivel ${uiState.nivelActual}", "Level ${uiState.nivelActual}"),
                                    style = MaterialTheme.typography.titleSmall.conNumerosTabulares(),
                                    color = colores.sobrePrimarioHero
                                )
                                Text(
                                    text = "•",
                                    color = colores.sobrePrimarioHero.copy(alpha = 0.45f)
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
                                        style = MaterialTheme.typography.labelLarge.conNumerosTabulares(),
                                        color = colores.acentoOro
                                    )
                                }
                            }

                            PildoraRachaHeroExpressive(
                                rachaDias = uiState.rachaDias,
                                aseguradaHoy = uiState.rachaAseguradaHoy,
                                reducirAnimaciones = reducirAnimaciones
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            BarraProgresoLore(
                                progreso = progresoXpAnimado,
                                alto = 9.dp,
                                colorIndicador = colores.acentoOro,
                                colorRiel = colores.sobrePrimarioHero.copy(alpha = 0.22f),
                                degradadoIndicador = Brush.horizontalGradient(
                                    listOf(colores.acentoOro, LoreOroElectrico)
                                )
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
                                    fontWeight = FontWeight.Bold,
                                    color = colores.acentoOro
                                )
                            }
                        }
                    }
                }

                // Alerta FOMO Coral Llama cuando la racha está en riesgo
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

                // Bloque Inteligente: Tu Día Hoy (Misión próxima / Sello de Cátedra / Lectura / Dados)
                TarjetaTuDiaHoy(
                    proximaMision = proximaMision,
                    ultimaLectura = ultimaLectura,
                    dadosDisponibles = dadosDisponiblesTablero,
                    sedeCatedraConfigurada = sedeCatedraConfigurada,
                    selloCatedraHoyPendiente = selloCatedraHoyPendiente,
                    onAbrirMision = onAbrirMision,
                    onAbrirLectura = onAbrirLectura,
                    onIrATablero = onIrATablero,
                    onIrAAtlas = onIrAAtlas,
                    onCrearMision = onCrearMision
                )

                // Acceso rápido para retomar lectura si Tu Día Hoy está mostrando una misión
                if (proximaMision != null && ultimaLectura != null) {
                    TarjetaRetomarLecturaCompacta(
                        lectura = ultimaLectura,
                        onAbrirLectura = { onAbrirLectura(ultimaLectura.id) }
                    )
                }

                // Resumen rápido interactivo (3 KPIs expresivos)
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
                        colorValor = colores.grimorio,
                        fondoIcono = colores.grimorioSuave,
                        reducirAnimaciones = reducirAnimaciones,
                        onClick = onIrAGrimorio,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Cofre del Domingo con micro-chips visuales de botín
                TarjetaCofreDomingo(
                    estado = estadoCofreDomingo,
                    esIngles = esIngles,
                    reducirAnimaciones = reducirAnimaciones,
                    onReclamar = {
                        feedback.feedbackEvento(EfectoSonidoLore.COFRE_ABRIR, PatronHapticoLore.EXITO)
                        onReclamarCofreDomingo()
                    }
                )

                // Grilla 2x2 de Módulos Especializados (solo los que NO están en la Bottom Bar)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = loreTexto("Herramientas del Semestre", "Semester Tools"),
                        style = MaterialTheme.typography.titleMedium,
                        color = colores.textoPrincipal,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TarjetaDominioExpressive(
                            icono = LoreIcons.MagiaIa,
                            titulo = loreTexto("Oráculo IA", "AI Oracle"),
                            subtitulo = loreTexto("Misiones y Duelo", "Quests & Duel"),
                            colorAcento = colores.oraculoInicio,
                            colorContenedor = colores.oraculoSuave,
                            onClick = onIrAOraculo,
                            modifier = Modifier.weight(1f)
                        )
                        TarjetaDominioExpressive(
                            icono = LoreIcons.Asignatura,
                            titulo = loreTexto("Asignaturas", "Subjects"),
                            subtitulo = if (totalAsignaturasCursando > 0) {
                                lorePlural(totalAsignaturasCursando, "en curso", "en curso", "active", "active")
                            } else {
                                loreTexto("Notas y Syllabus", "Grades & Syllabus")
                            },
                            colorAcento = colores.grimorio,
                            colorContenedor = colores.grimorioSuave,
                            onClick = onIrAAsignaturas,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TarjetaDominioExpressive(
                            icono = LoreIcons.Calendario,
                            titulo = loreTexto("Calendario", "Calendar"),
                            subtitulo = if (uiState.totalPendientes > 0) {
                                lorePlural(uiState.totalPendientes, "entrega", "entregas", "due item", "due items")
                            } else {
                                loreTexto("Agenda libre", "Clear schedule")
                            },
                            colorAcento = colores.info,
                            colorContenedor = colores.infoSuave,
                            onClick = onIrACalendario,
                            modifier = Modifier.weight(1f)
                        )
                        TarjetaDominioExpressive(
                            icono = LoreIcons.EspadaRaid,
                            titulo = loreTexto("Reino del Saber", "Knowledge Realm"),
                            subtitulo = loreTexto("Liga · Jefe · Wrapped", "League · Boss · Wrapped"),
                            colorAcento = colores.combate,
                            colorContenedor = colores.combateSuave,
                            onClick = onIrAReinoSaber,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Aviso compacto de dados disponibles si Tu Día Hoy no era el Tablero
                if ((proximaMision != null || ultimaLectura != null || (sedeCatedraConfigurada && selloCatedraHoyPendiente)) &&
                    dadosDisponiblesTablero > 0
                ) {
                    val interaccionDados = remember { MutableInteractionSource() }
                    LoreExpressiveCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .loreSpringPress(interaccionDados, escalaPresionado = 0.98f)
                            .clip(RoundedCornerShape(LoreRadios.Tarjeta))
                            .clickable(
                                interactionSource = interaccionDados,
                                indication = ripple(),
                                onClick = onIrATablero
                            ),
                        colorFondo = colores.acentoOroSuave.copy(alpha = if (colores.esModoNocturno) 0.55f else 0.72f),
                        destacada = true,
                        colorBordeDestacado = colores.acentoOro.copy(alpha = 0.75f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = colores.acentoOro
                            ) {
                                Icon(
                                    imageVector = LoreIcons.Dados,
                                    contentDescription = null,
                                    tint = colores.sobreAcentoOro,
                                    modifier = Modifier.padding(8.dp).size(20.dp)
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
                                        "Tienes ${lorePlural(dadosDisponiblesTablero, "dado disponible", "dados disponibles", "die available", "dice available")} para lanzar.",
                                        "You have ${lorePlural(dadosDisponiblesTablero, "dado disponible", "dados disponibles", "die available", "dice available")} to roll."
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colores.textoSecundario
                                )
                            }
                            Icon(
                                imageVector = LoreIcons.FlechaDerecha,
                                contentDescription = null,
                                tint = colores.primario,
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
private fun CintilloGremioEnVivo(
    cantidad: Int,
    reducirAnimaciones: Boolean,
    onClick: () -> Unit
) {
    val colores = LocalLoreColors.current
    val pulso = rememberInfiniteTransition(label = "pulsoVivo")
    val escalaPunto by pulso.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(750),
            repeatMode = RepeatMode.Reverse
        ),
        label = "escalaPuntoVivo"
    )

    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = colores.grimorioSuave,
        border = BorderStroke(1.2.dp, colores.grimorio.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .scale(if (reducirAnimaciones) 1f else escalaPunto)
                    .clip(CircleShape)
                    .background(colores.grimorio)
            )
            Text(
                text = loreTexto(
                    "${lorePlural(cantidad, "compañero", "compañeros", "friend", "friends")} del Gremio estudiando ahora",
                    "${lorePlural(cantidad, "compañero", "compañeros", "friend", "friends")} studying live right now"
                ),
                style = MaterialTheme.typography.labelMedium.conNumerosTabulares(),
                fontWeight = FontWeight.ExtraBold,
                color = colores.textoPrincipal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = loreTexto("Unirme", "Join"),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = colores.grimorio
            )
            Icon(
                imageVector = LoreIcons.FlechaDerecha,
                contentDescription = null,
                tint = colores.grimorio,
                modifier = Modifier.size(16.dp)
            )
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
    val interaccion = remember { MutableInteractionSource() }

    LoreExpressiveCard(
        modifier = Modifier
            .fillMaxWidth()
            .loreSpringPress(interaccion, escalaPresionado = 0.98f)
            .clip(RoundedCornerShape(LoreRadios.Tarjeta))
            .clickable(interactionSource = interaccion, indication = ripple(), onClick = onAccion),
        colorFondo = colores.rachaLlamaSuave,
        destacada = true,
        colorBordeDestacado = colores.rachaLlama
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 15.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = colores.rachaLlama
            ) {
                Icon(
                    imageVector = LoreIcons.Racha,
                    contentDescription = null,
                    tint = colores.sobreRachaLlama,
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
                    fontWeight = FontWeight.ExtraBold,
                    color = colores.rachaLlama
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
                tint = colores.rachaLlama,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun PildoraRachaHeroExpressive(
    rachaDias: Int,
    aseguradaHoy: Boolean,
    reducirAnimaciones: Boolean
) {
    val colores = LocalLoreColors.current
    val pulso = rememberInfiniteTransition(label = "pulsoRacha")
    val escalaLlama by pulso.animateFloat(
        initialValue = 1f,
        targetValue = 1.16f,
        animationSpec = infiniteRepeatable(
            animation = tween(650),
            repeatMode = RepeatMode.Reverse
        ),
        label = "escalaLlama"
    )

    val fondo = when {
        rachaDias > 0 && aseguradaHoy -> colores.rachaLlama
        rachaDias > 0 -> colores.combate
        else -> colores.rachaLlama.copy(alpha = 0.88f)
    }
    val textoColor = colores.sobreRachaLlama
    val texto = when {
        rachaDias > 0 && aseguradaHoy -> lorePlural(rachaDias, "día", "días", "day", "days")
        rachaDias > 0 -> loreTexto("$rachaDias d · Hoy", "$rachaDias d · Today")
        else -> loreTexto("Activa hoy", "Start streak")
    }

    Surface(
        shape = CircleShape,
        color = fondo,
        border = BorderStroke(1.dp, colores.acentoOro.copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = LoreIcons.Racha,
                contentDescription = loreTexto("Racha de estudio", "Study streak"),
                tint = textoColor,
                modifier = Modifier
                    .size(16.dp)
                    .scale(if (!reducirAnimaciones && (rachaDias == 0 || !aseguradaHoy)) escalaLlama else 1f)
            )
            Text(
                text = texto,
                style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                color = textoColor,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
private fun TarjetaTuDiaHoy(
    proximaMision: Item?,
    ultimaLectura: CronicaGrimorio?,
    dadosDisponibles: Int,
    sedeCatedraConfigurada: Boolean,
    selloCatedraHoyPendiente: Boolean,
    onAbrirMision: (Int) -> Unit,
    onAbrirLectura: (String) -> Unit,
    onIrATablero: () -> Unit,
    onIrAAtlas: () -> Unit,
    onCrearMision: () -> Unit
) {
    val colores = LocalLoreColors.current
    val interaccion = remember { MutableInteractionSource() }

    val mostrarPortadaLectura = proximaMision == null && ultimaLectura != null && !(sedeCatedraConfigurada && selloCatedraHoyPendiente)
    val badgeTexto: String
    val badgeFondo: Color
    val badgeContenido: Color
    val tituloPrincipal: String
    val subtitulo: String
    val textoBoton: String
    val icono: ImageVector
    val accion: () -> Unit
    val colorInicioBtn: Color
    val colorFinBtn: Color
    val colorTextoBtn: Color

    when {
        proximaMision != null -> {
            badgeTexto = loreTexto("TU DÍA HOY · PRÓXIMA ENTREGA", "TODAY · NEXT DEADLINE")
            badgeFondo = colores.rachaLlamaSuave
            badgeContenido = colores.rachaLlama
            tituloPrincipal = proximaMision.titulo
            subtitulo = listOf(
                proximaMision.asignatura.takeIf { it.isNotBlank() },
                proximaMision.fechaEntrega.takeIf { it.isNotBlank() }?.let { loreTexto("Entrega $it", "Due $it") },
                "+${proximaMision.recompensaXp} XP"
            ).filterNotNull().joinToString(" · ")
            textoBoton = loreTexto("Abrir misión", "Open quest")
            icono = LoreIcons.Iniciar
            accion = { onAbrirMision(proximaMision.id) }
            colorInicioBtn = colores.primarioHero
            colorFinBtn = colores.primarioHeroFin
            colorTextoBtn = colores.sobrePrimarioHero
        }
        sedeCatedraConfigurada && selloCatedraHoyPendiente -> {
            badgeTexto = loreTexto("TU DÍA HOY · CAMPUS", "TODAY · CAMPUS")
            badgeFondo = colores.grimorioSuave
            badgeContenido = colores.grimorio
            tituloPrincipal = loreTexto("Sella tu asistencia de hoy", "Seal today's attendance")
            subtitulo = loreTexto(
                "Registra tu Sello de Cátedra en el Atlas Vivo para sumar XP y +1 Dado.",
                "Claim your Class Seal on the Live Atlas to earn XP and +1 Die."
            )
            textoBoton = loreTexto("Sellar Cátedra (+1 Dado)", "Seal Attendance (+1 Die)")
            icono = LoreIcons.Ubicacion
            accion = onIrAAtlas
            colorInicioBtn = colores.grimorio
            colorFinBtn = colores.primarioHeroFin
            colorTextoBtn = Color.White
        }
        ultimaLectura != null -> {
            badgeTexto = loreTexto("TU DÍA HOY · LECTURA", "TODAY · READING")
            badgeFondo = colores.grimorioSuave
            badgeContenido = colores.grimorio
            tituloPrincipal = ultimaLectura.titulo.ifBlank { ultimaLectura.documentoNombre }
            subtitulo = listOf(
                ultimaLectura.documentoTipo.uppercase(),
                ultimaLectura.asignatura.takeIf { it.isNotBlank() },
                etiquetaProgresoLectura(ultimaLectura)
            ).filterNotNull().joinToString(" · ")
            textoBoton = loreTexto("Retomar lectura", "Resume reading")
            icono = LoreIcons.Libro
            accion = { onAbrirLectura(ultimaLectura.id) }
            colorInicioBtn = colores.grimorio
            colorFinBtn = colores.primarioHeroFin
            colorTextoBtn = Color.White
        }
        dadosDisponibles > 0 -> {
            badgeTexto = loreTexto("TU DÍA HOY · TABLERO", "TODAY · BOARD")
            badgeFondo = colores.acentoOroSuave
            badgeContenido = colores.textoPrincipal
            tituloPrincipal = loreTexto("Avanza en el Tablero Medieval", "Advance on the Medieval Board")
            subtitulo = loreTexto(
                "Tienes ${lorePlural(dadosDisponibles, "dado listo", "dados listos", "die ready", "dice ready")} para lanzar y reclamar cofres.",
                "You have ${lorePlural(dadosDisponibles, "dado listo", "dados listos", "die ready", "dice ready")} to roll and claim chests."
            )
            textoBoton = loreTexto("Lanzar dados", "Roll dice")
            icono = LoreIcons.Dados
            accion = onIrATablero
            colorInicioBtn = colores.acentoOro
            colorFinBtn = LoreOroElectrico
            colorTextoBtn = colores.sobreAcentoOro
        }
        else -> {
            badgeTexto = loreTexto("TU DÍA HOY", "YOUR DAY TODAY")
            badgeFondo = colores.primarioSuave
            badgeContenido = colores.primario
            tituloPrincipal = loreTexto("Agenda tu próxima evaluación", "Schedule your next exam")
            subtitulo = loreTexto(
                "Crea una misión o escanea tu syllabus para ganar XP y encender tu racha.",
                "Create a quest or scan your syllabus to earn XP and spark your streak."
            )
            textoBoton = loreTexto("Crear primera misión", "Create first quest")
            icono = LoreIcons.Agregar
            accion = onCrearMision
            colorInicioBtn = colores.primarioHero
            colorFinBtn = colores.primarioHeroFin
            colorTextoBtn = colores.sobrePrimarioHero
        }
    }

    LoreExpressiveCard(
        modifier = Modifier
            .fillMaxWidth()
            .loreSpringPress(interaccion, escalaPresionado = 0.985f)
            .clip(RoundedCornerShape(LoreRadios.Tarjeta))
            .clickable(interactionSource = interaccion, indication = ripple(), onClick = accion),
        radio = LoreRadios.Tarjeta,
        colorFondo = colores.superficie,
        destacada = proximaMision != null,
        colorBordeDestacado = colores.primario.copy(alpha = 0.35f),
        elevacion = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LoreDomainBadge(
                    texto = badgeTexto,
                    colorFondo = badgeFondo,
                    colorContenido = badgeContenido
                )

                if (proximaMision != null && sedeCatedraConfigurada && selloCatedraHoyPendiente) {
                    Surface(
                        onClick = onIrAAtlas,
                        shape = CircleShape,
                        color = colores.grimorioSuave,
                        border = BorderStroke(1.dp, colores.grimorio.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = LoreIcons.Ubicacion,
                                contentDescription = null,
                                tint = colores.grimorio,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = loreTexto("Sellar hoy", "Seal today"),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = colores.grimorio
                            )
                        }
                    }
                }
            }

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
                        ancho = 44.dp,
                        alto = 60.dp
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(LoreRadios.Campo),
                        color = badgeFondo,
                        border = BorderStroke(1.dp, badgeContenido.copy(alpha = 0.35f))
                    ) {
                        Icon(
                            imageVector = icono,
                            contentDescription = null,
                            tint = badgeContenido,
                            modifier = Modifier.padding(11.dp).size(22.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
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

            LoreExpressivePrimaryButton(
                texto = textoBoton,
                icono = LoreIcons.FlechaDerecha,
                colorInicio = colorInicioBtn,
                colorFin = colorFinBtn,
                colorContenido = colorTextoBtn,
                colorBordeDestacado = null,
                altura = 46.dp,
                onClick = accion,
                modifier = Modifier.fillMaxWidth()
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
    val iniciales = if (esIngles) InicialesSemanaEn else InicialesSemanaEs

    val progresoAnimado by animateFloatAsState(
        targetValue = estado.progreso,
        animationSpec = if (reducirAnimaciones) snap() else tween(500, easing = FastOutSlowInEasing),
        label = "progresoCofreDomingo"
    )
    val pulsoCofre = rememberInfiniteTransition(label = "pulsoCofre")
    val escalaCofre by pulsoCofre.animateFloat(
        initialValue = 1f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(600),
            repeatMode = RepeatMode.Reverse
        ),
        label = "escalaCofreDomingo"
    )

    LoreExpressiveCard(
        modifier = Modifier.fillMaxWidth(),
        radio = LoreRadios.Tarjeta,
        colorFondo = colores.superficie,
        destacada = estado.puedeReclamar,
        colorBordeDestacado = colores.acentoOro,
        elevacion = if (estado.puedeReclamar) 3.dp else 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (estado.puedeReclamar) colores.acentoOro else colores.primarioSuave
                    ) {
                        Icon(
                            imageVector = LoreIcons.Cofre,
                            contentDescription = null,
                            tint = if (estado.puedeReclamar) colores.sobreAcentoOro else colores.primario,
                            modifier = Modifier
                                .padding(8.dp)
                                .size(20.dp)
                                .scale(if (estado.puedeReclamar && !reducirAnimaciones) escalaCofre else 1f)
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
                    shape = CircleShape,
                    color = if (estado.desbloqueado) colores.acentoOro else colores.primarioSuave
                ) {
                    Text(
                        text = "${estado.diasCumplidos.coerceAtMost(estado.metaDias)}/${estado.metaDias}",
                        style = MaterialTheme.typography.labelMedium.conNumerosTabulares(),
                        fontWeight = FontWeight.ExtraBold,
                        color = if (estado.desbloqueado) colores.sobreAcentoOro else colores.primario,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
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
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        cumplido -> colores.acentoOro
                                        esHoy -> colores.primarioSuave
                                        else -> colores.superficieSutil
                                    }
                                )
                                .border(
                                    width = if (esHoy && !cumplido) 2.dp else 1.dp,
                                    color = when {
                                        cumplido -> colores.acentoOro
                                        esHoy -> colores.primario
                                        else -> colores.borde.copy(alpha = 0.7f)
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
                                    modifier = Modifier.size(17.dp)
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
                            fontWeight = if (esHoy) FontWeight.ExtraBold else FontWeight.Normal,
                            color = if (esHoy) colores.primario else colores.textoSecundario
                        )
                    }
                }
            }

            BarraProgresoLore(
                progreso = progresoAnimado,
                alto = 7.dp,
                colorIndicador = if (estado.yaReclamadoEstaSemana) colores.exito else colores.acentoOro,
                colorRiel = colores.primarioSuave
            )

            if (estado.puedeReclamar) {
                LoreExpressivePrimaryButton(
                    texto = loreTexto("Reclamar Cofre Semanal", "Claim Weekly Chest"),
                    icono = LoreIcons.Cofre,
                    colorInicio = colores.acentoOro,
                    colorFin = LoreOroElectrico,
                    colorContenido = colores.sobreAcentoOro,
                    colorBordeDestacado = null,
                    altura = 48.dp,
                    onClick = onReclamar,
                    modifier = Modifier.fillMaxWidth()
                )
            } else if (!estado.yaReclamadoEstaSemana) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MicroChipBotin(LoreIcons.Xp, "+200 XP", colores.primario, colores.primarioSuave, Modifier.weight(1f))
                    MicroChipBotin(LoreIcons.Moneda, "100", colores.acentoOro, colores.acentoOroSuave, Modifier.weight(0.85f))
                    MicroChipBotin(LoreIcons.Llave, "1", colores.acentoOro, colores.acentoOroSuave, Modifier.weight(0.72f))
                    MicroChipBotin(LoreIcons.Gremio, "1", colores.grimorio, colores.grimorioSuave, Modifier.weight(0.72f))
                }
            }
        }
    }
}

@Composable
private fun MicroChipBotin(
    icono: ImageVector,
    texto: String,
    colorIcono: Color,
    colorFondo: Color,
    modifier: Modifier = Modifier
) {
    val colores = LocalLoreColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(LoreRadios.Chip),
        color = colorFondo
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icono, null, tint = colorIcono, modifier = Modifier.size(13.dp))
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = texto,
                style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                fontWeight = FontWeight.ExtraBold,
                color = colores.textoPrincipal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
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
    val interaccion = remember { MutableInteractionSource() }

    LoreExpressiveCard(
        modifier = Modifier
            .fillMaxWidth()
            .loreSpringPress(interaccion, escalaPresionado = 0.98f)
            .clip(RoundedCornerShape(LoreRadios.Tarjeta))
            .clickable(interactionSource = interaccion, indication = ripple(), onClick = onAbrirLectura),
        radio = LoreRadios.Tarjeta,
        colorFondo = colores.superficie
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
                        fontWeight = FontWeight.ExtraBold,
                        color = colores.grimorio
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
                    tint = colores.grimorio,
                    modifier = Modifier.size(20.dp)
                )
            }
            if (lectura.progresoLecturaTotal > 0) {
                BarraProgresoLore(
                    progreso = progreso,
                    alto = 5.dp,
                    colorIndicador = colores.grimorio,
                    colorRiel = colores.grimorioSuave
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
    val interaccion = remember { MutableInteractionSource() }

    LoreExpressiveCard(
        modifier = modifier
            .loreSpringPress(interaccion, escalaPresionado = 0.96f)
            .clip(RoundedCornerShape(LoreRadios.Tarjeta))
            .clickable(interactionSource = interaccion, indication = ripple(), onClick = onClick),
        radio = LoreRadios.Tarjeta,
        colorFondo = colores.superficie
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Surface(shape = CircleShape, color = fondoIcono) {
                Icon(icono, null, tint = colorValor, modifier = Modifier.padding(7.dp).size(18.dp))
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
                    style = MaterialTheme.typography.headlineSmall.conNumerosTabulares(),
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
private fun TarjetaDominioExpressive(
    icono: ImageVector,
    titulo: String,
    subtitulo: String,
    colorAcento: Color,
    colorContenedor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colores = LocalLoreColors.current
    val interaccion = remember { MutableInteractionSource() }

    LoreExpressiveCard(
        modifier = modifier
            .loreSpringPress(interaccion, escalaPresionado = 0.96f)
            .clip(RoundedCornerShape(LoreRadios.Tarjeta))
            .clickable(interactionSource = interaccion, indication = ripple(), onClick = onClick),
        radio = LoreRadios.Tarjeta,
        colorFondo = colorContenedor.copy(alpha = if (colores.esModoNocturno) 0.55f else 0.72f),
        destacada = colores.esAltoContraste,
        colorBordeDestacado = colorAcento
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
                Surface(
                    shape = CircleShape,
                    color = colorAcento.copy(alpha = if (colores.esModoNocturno) 0.24f else 0.16f)
                ) {
                    Icon(
                        imageVector = icono,
                        contentDescription = null,
                        tint = colorAcento,
                        modifier = Modifier.padding(8.dp).size(20.dp)
                    )
                }
                Icon(
                    imageVector = LoreIcons.FlechaDerecha,
                    contentDescription = null,
                    tint = colorAcento.copy(alpha = 0.85f),
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = titulo,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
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
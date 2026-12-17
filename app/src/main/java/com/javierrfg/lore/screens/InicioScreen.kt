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
import androidx.compose.foundation.background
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
import androidx.compose.ui.unit.sp
import com.javierrfg.lore.R
import com.javierrfg.lore.ui.theme.*
import com.javierrfg.lore.viewmodel.AppUiState

private val RojoNotificacionInicio = Color(0xFFE53935)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InicioScreen(
    uiState: AppUiState,
    nombreSaludo: String,
    inicialesUsuario: String,
    avatarUsuario: Any?,
    totalCronicasNube: Int,
    dadosDisponiblesTablero: Int,
    cantidadAmigos: Int,
    notificacionesGremio: Int = 0,
    onIrATablero: () -> Unit,
    onIrAGrimorio: () -> Unit,
    onIrAGremio: () -> Unit,
    onIrAListado: () -> Unit,
    onIrACalendario: () -> Unit,
    onIrAPerfil: () -> Unit,
    onIrARecompensas: () -> Unit,
    onCerrarSesion: () -> Unit
) {
    val colores = LocalLoreColors.current
    val grosorBorde = colores.bordeGrosorDp.dp
    val reducirAnimaciones = LocalLorePreferencias.current.reducirAnimaciones

    var contenidoVisible by remember { mutableStateOf(reducirAnimaciones) }
    LaunchedEffect(Unit) { contenidoVisible = true }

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
        animationSpec = if (reducirAnimaciones) snap() else spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium),
        label = "escalaBtnTablero"
    )

    val interaccionGrimorio = remember { MutableInteractionSource() }
    val grimorioPresionado by interaccionGrimorio.collectIsPressedAsState()
    val escalaGrimorio by animateFloatAsState(
        targetValue = if (grimorioPresionado && !reducirAnimaciones) 0.97f else 1f,
        animationSpec = if (reducirAnimaciones) snap() else spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium),
        label = "escalaBtnGrimorio"
    )

    val saludoVisible = nombreSaludo.trim().ifBlank { loreTexto("Aventurero", "Adventurer") }

    FondoPergaminoLore {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                Column {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = colores.superficie),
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
                                Icon(LoreIcons.CerrarSesion, loreTexto("Cerrar sesión", "Sign out"), tint = colores.error)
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
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Tarjeta de bienvenida tocable -> abre el Santuario del Héroe
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { alpha = alfaEntrada; translationY = desplazamientoEntrada }
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onIrAPerfil),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = colores.primario),
                    border = BorderStroke(grosorBorde, colores.acentoOro),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AvatarCircularLore(
                            avatarModel = avatarUsuario,
                            iniciales = inicialesUsuario,
                            tamano = 52.dp,
                            colorBorde = colores.acentoOro,
                            fondoIniciales = colores.acentoOro.copy(alpha = 0.25f),
                            colorIniciales = colores.sobrePrimario
                        )

                        Column(modifier = Modifier.weight(1f)) {
                            Text(loreTexto("Bienvenido,", "Welcome,"), style = MaterialTheme.typography.labelMedium, color = colores.acentoOro)
                            Text(saludoVisible, style = MaterialTheme.typography.headlineSmall, color = colores.sobrePrimario, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colores.acentoOro.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, colores.acentoOro)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(loreTexto("Santuario", "Sanctuary"), style = MaterialTheme.typography.labelMedium, color = colores.sobrePrimario)
                                Icon(LoreIcons.FlechaDerecha, loreTexto("Abrir Santuario del Héroe", "Open Hero's Sanctuary"), tint = colores.acentoOro, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                // Tarjeta de Nivel y Barra de Experiencia
                Card(
                    modifier = Modifier.fillMaxWidth().graphicsLayer { alpha = alfaEntrada; translationY = desplazamientoEntrada * 1.15f },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = colores.superficie),
                    border = BorderStroke(grosorBorde, colores.borde),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Surface(shape = RoundedCornerShape(12.dp), color = colores.primarioSuave, border = BorderStroke(1.dp, colores.primario.copy(alpha = 0.25f))) {
                                    Icon(LoreIcons.InsigniaNivel, null, tint = colores.primario, modifier = Modifier.padding(8.dp).size(22.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(loreTexto("Nivel Actual", "Current Level"), style = MaterialTheme.typography.labelSmall, color = colores.textoSecundario)
                                    Text(
                                        text = loreTexto("Nivel ${uiState.nivelActual} · ${uiState.tituloHeroe}", "Level ${uiState.nivelActual} · ${uiState.tituloHeroe}"),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colores.textoPrincipal,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Surface(shape = RoundedCornerShape(12.dp), color = colores.acentoOroSuave, border = BorderStroke(1.dp, colores.acentoOro)) {
                                Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Icon(LoreIcons.Xp, null, tint = colores.acentoOro, modifier = Modifier.size(16.dp))
                                    AnimatedContent(
                                        targetState = uiState.xpTotal,
                                        transitionSpec = {
                                            if (reducirAnimaciones) EnterTransition.None togetherWith ExitTransition.None
                                            else (fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 3 }) togetherWith (fadeOut(tween(140)) + slideOutVertically(tween(140)) { -it / 3 })
                                        },
                                        label = "xpTotalInicioAnim"
                                    ) { xp ->
                                        Text("$xp XP", style = MaterialTheme.typography.labelLarge, color = colores.textoPrincipal)
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        LinearProgressIndicator(
                            progress = { progresoXpAnimado },
                            modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(8.dp)),
                            color = colores.acentoOro,
                            trackColor = colores.borde
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = textoConNegrita(
                                loreTexto("**${uiState.xpEnNivelActual} / ${uiState.xpParaSiguienteNivel} XP** para el siguiente nivel", "**${uiState.xpEnNivelActual} / ${uiState.xpParaSiguienteNivel} XP** to next level"),
                                colores.textoPrincipal
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = colores.textoSecundario
                        )
                    }
                }

                // Resumen rápido
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TarjetaMetricaInicio(LoreIcons.Pendientes, "${uiState.totalPendientes}", loreTexto("Pendientes", "Pending"), colores.primario, colores.primarioSuave, reducirAnimaciones, Modifier.weight(1f))
                    TarjetaMetricaInicio(LoreIcons.Completado, "${uiState.totalCompletadas}", loreTexto("Completadas", "Completed"), colores.exito, colores.exitoSuave, reducirAnimaciones, Modifier.weight(1f))
                    TarjetaMetricaInicio(LoreIcons.Grimorio, "$totalCronicasNube", loreTexto("Crónicas", "Chronicles"), colores.acentoOro, colores.acentoOroSuave, reducirAnimaciones, Modifier.weight(1f))
                }

                // Tablero Medieval
                Button(
                    onClick = onIrATablero,
                    interactionSource = interaccionTablero,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colores.primario, contentColor = colores.sobrePrimario),
                    border = BorderStroke(grosorBorde, colores.acentoOro),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    modifier = Modifier.fillMaxWidth().height(58.dp).scale(escalaTablero)
                ) {
                    Icon(LoreIcons.Tablero, null, modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(loreTexto("Tablero Medieval", "Medieval Board"), style = MaterialTheme.typography.titleMedium, color = colores.sobrePrimario, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Surface(shape = RoundedCornerShape(10.dp), color = colores.acentoOro.copy(alpha = 0.22f), border = BorderStroke(1.dp, colores.acentoOro)) {
                        Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(LoreIcons.Dados, null, tint = colores.acentoOro, modifier = Modifier.size(15.dp))
                            Text(loreTexto("$dadosDisponiblesTablero dados", "$dadosDisponiblesTablero dice"), style = MaterialTheme.typography.labelMedium, color = colores.sobrePrimario)
                        }
                    }
                }

                // Grimorio de Estudio
                Button(
                    onClick = onIrAGrimorio,
                    interactionSource = interaccionGrimorio,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colores.acentoOro, contentColor = colores.sobreAcentoOro),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    modifier = Modifier.fillMaxWidth().height(56.dp).scale(escalaGrimorio)
                ) {
                    Icon(LoreIcons.Grimorio, null, modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(loreTexto("Grimorio de Estudio", "Study Grimoire"), style = MaterialTheme.typography.titleMedium, color = colores.sobreAcentoOro, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Icon(LoreIcons.FlechaDerecha, null, tint = colores.sobreAcentoOro, modifier = Modifier.size(22.dp))
                }

                // El Gremio (Tablón de Hazañas, Chat y Amigos)
                BotonMenuInicio(
                    icono = LoreIcons.Social,
                    titulo = loreTexto("El Gremio", "The Guild"),
                    badge = if (cantidadAmigos > 0) loreTexto("$cantidadAmigos amigos", "$cantidadAmigos friends") else null,
                    contadorRojo = notificacionesGremio,
                    colorIcono = colores.primario,
                    fondoIcono = colores.primarioSuave,
                    colorBorde = if (notificacionesGremio > 0) RojoNotificacionInicio else colores.acentoOro,
                    onClick = onIrAGremio
                )

                // Tablero de Misiones
                BotonMenuInicio(
                    icono = LoreIcons.ListadoMisiones,
                    titulo = loreTexto("Tablero de Misiones", "Quests Board"),
                    colorIcono = colores.primario,
                    fondoIcono = colores.primarioSuave,
                    colorBorde = colores.primario,
                    onClick = onIrAListado
                )

                // Calendario
                BotonMenuInicio(
                    icono = LoreIcons.Calendario,
                    titulo = loreTexto("Calendario", "Calendar"),
                    colorIcono = colores.primario,
                    fondoIcono = colores.primarioSuave,
                    colorBorde = colores.borde,
                    onClick = onIrACalendario
                )

                // Logros
                BotonMenuInicio(
                    icono = LoreIcons.Trofeo,
                    titulo = loreTexto("Logros", "Achievements"),
                    colorIcono = colores.acentoOro,
                    fondoIcono = colores.acentoOroSuave,
                    colorBorde = colores.acentoOro,
                    onClick = onIrARecompensas
                )
            }
        }
    }
}

@Composable
private fun TarjetaMetricaInicio(
    icono: ImageVector,
    valor: String,
    etiqueta: String,
    colorValor: Color,
    fondoIcono: Color,
    reducirAnimaciones: Boolean,
    modifier: Modifier = Modifier
) {
    val colores = LocalLoreColors.current
    Card(modifier = modifier, shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = colores.superficie), border = BorderStroke(colores.bordeGrosorDp.dp, colores.borde)) {
        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Surface(shape = RoundedCornerShape(10.dp), color = fondoIcono) {
                Icon(icono, null, tint = colorValor, modifier = Modifier.padding(6.dp).size(18.dp))
            }
            AnimatedContent(
                targetState = valor,
                transitionSpec = {
                    if (reducirAnimaciones) EnterTransition.None togetherWith ExitTransition.None
                    else (fadeIn(tween(200)) + slideInVertically(tween(200)) { it / 3 }) togetherWith (fadeOut(tween(130)) + slideOutVertically(tween(130)) { -it / 3 })
                },
                label = "metricaInicioAnim"
            ) { numero ->
                Text(numero, style = MaterialTheme.typography.headlineSmall, color = colorValor)
            }
            Text(etiqueta, style = MaterialTheme.typography.labelSmall, color = colores.textoSecundario, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun BotonMenuInicio(
    icono: ImageVector,
    titulo: String,
    badge: String? = null,
    contadorRojo: Int = 0,
    colorIcono: Color,
    fondoIcono: Color,
    colorBorde: Color,
    onClick: () -> Unit
) {
    val colores = LocalLoreColors.current
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = colores.superficie, contentColor = colores.textoPrincipal),
        border = BorderStroke(colores.bordeGrosorDp.dp, colorBorde),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        modifier = Modifier.fillMaxWidth().height(56.dp)
    ) {
        Surface(shape = RoundedCornerShape(10.dp), color = fondoIcono) {
            Icon(icono, null, tint = colorIcono, modifier = Modifier.padding(6.dp).size(20.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(titulo, style = MaterialTheme.typography.titleSmall, color = colores.textoPrincipal, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (!badge.isNullOrBlank()) {
            Surface(shape = RoundedCornerShape(8.dp), color = colores.primarioSuave) {
                Text(badge, style = MaterialTheme.typography.labelSmall, color = colores.primario, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
            }
            Spacer(modifier = Modifier.width(6.dp))
        }
        if (contadorRojo > 0) {
            val textoContador = if (contadorRojo > 99) "99+" else contadorRojo.toString()
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 22.dp, minHeight = 22.dp)
                    .clip(CircleShape)
                    .background(RojoNotificacionInicio)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = textoContador,
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
        }
        Icon(LoreIcons.FlechaDerecha, null, tint = colores.textoSecundario, modifier = Modifier.size(20.dp))
    }
}
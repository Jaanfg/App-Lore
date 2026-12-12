package com.javierrfg.lore.screens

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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.javierrfg.lore.audio.EfectoSonidoLore
import com.javierrfg.lore.audio.LocalLoreFeedback
import com.javierrfg.lore.audio.PatronHapticoLore
import com.javierrfg.lore.model.EscalaTextoLore
import com.javierrfg.lore.model.IdiomaLore
import com.javierrfg.lore.model.PreferenciasLore
import com.javierrfg.lore.ui.theme.*
import com.javierrfg.lore.viewmodel.AppUiState

private data class AtributoAcademico(
    val nombre: String,
    val nivel: Int,
    val progreso: Float
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PerfilScreen(
    uiState: AppUiState,
    correoUsuario: String,
    preferencias: PreferenciasLore,
    onCambiarModoNocturno: (Boolean) -> Unit,
    onCambiarAltoContraste: (Boolean) -> Unit,
    onCambiarReducirAnimaciones: (Boolean) -> Unit,
    onCambiarSonidosActivos: (Boolean) -> Unit = {},
    onCambiarVibracionActiva: (Boolean) -> Unit = {},
    onCambiarEscalaTexto: (EscalaTextoLore) -> Unit,
    onCambiarIdioma: (IdiomaLore) -> Unit,
    onRestablecerPreferencias: () -> Unit,
    onAbrirCofre: () -> Unit,
    onComprarEscudo: () -> Unit,
    onComprarTitulo: () -> Unit,
    onLimpiarMensaje: () -> Unit,
    onCerrarSesion: () -> Unit,
    onVolver: () -> Unit
) {
    val colores = LocalLoreColors.current
    val grosorBorde = colores.bordeGrosorDp.dp
    val reducirAnimaciones = preferencias.reducirAnimaciones
    val esPerfilJavier = correoUsuario.trim().startsWith("javier@lore", ignoreCase = true)
    val jefesDerrotados = uiState.misiones.count { it.jefeDerrotado }

    var contenidoVisible by remember { mutableStateOf(reducirAnimaciones) }
    LaunchedEffect(Unit) {
        contenidoVisible = true
    }

    var ultimoMensajeRecompensa by remember { mutableStateOf("") }
    LaunchedEffect(uiState.mensajeRecompensa) {
        if (uiState.mensajeRecompensa != null) {
            ultimoMensajeRecompensa = uiState.mensajeRecompensa
        }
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
        animationSpec = if (reducirAnimaciones) {
            snap()
        } else {
            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
        },
        label = "escalaBtnCofre"
    )

    val mapaAtributos = linkedMapOf<String, Pair<String, Int>>()

    if (esPerfilJavier) {
        mapaAtributos["lógica y algoritmos"] = "Lógica y Algoritmos" to 5
        mapaAtributos["diseño de interfaces (ui)"] = "Diseño de Interfaces (UI)" to 4
        mapaAtributos["base de datos"] = "Base de Datos" to 4
    }

    uiState.misiones
        .filter { it.completada && it.asignatura.isNotBlank() }
        .groupBy { it.asignatura.trim().lowercase() }
        .forEach { (clave, misionesDeAsignatura) ->
            val nombreVisible = misionesDeAsignatura.first().asignatura.trim()
            val xpAsignatura = misionesDeAsignatura.sumOf {
                if (it.xpOtorgada > 0) it.xpOtorgada else it.recompensaXp
            }
            val nivelesGanados = (xpAsignatura / 300) + 1
            val existente = mapaAtributos[clave]
            if (existente != null) {
                mapaAtributos[clave] = existente.first to (existente.second + nivelesGanados)
            } else {
                mapaAtributos[clave] = nombreVisible to nivelesGanados
            }
        }

    val puntosConcentracion = uiState.rachaDias + uiState.cofresAbiertos + jefesDerrotados
    val nivelConcentracion = if (esPerfilJavier) 4 + puntosConcentracion else puntosConcentracion

    val listaAtributos = buildList {
        mapaAtributos.values.forEach { (nombre, nivel) ->
            add(
                AtributoAcademico(
                    nombre = nombre,
                    nivel = nivel,
                    progreso = (nivel / 10f).coerceIn(0.1f, 1f)
                )
            )
        }
        if (nivelConcentracion > 0) {
            add(
                AtributoAcademico(
                    nombre = loreTexto("Concentración y Enfoque", "Focus & Concentration"),
                    nivel = nivelConcentracion,
                    progreso = (nivelConcentracion / 10f).coerceIn(0.1f, 1f)
                )
            )
        }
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
                        IconButton(onClick = {
                            onLimpiarMensaje()
                            onVolver()
                        }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = loreTexto("Volver", "Back"),
                                tint = colores.primario
                            )
                        }
                    },
                    title = {
                        Text(
                            text = loreTexto("Santuario del Héroe", "Hero's Sanctuary"),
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
            // Cabecera del Heroe
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = alfaEntrada
                        translationY = desplazamientoEntrada
                    },
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = colores.primario),
                border = BorderStroke(2.dp, colores.acentoOro)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = uiState.tituloHeroe,
                        style = MaterialTheme.typography.titleLarge,
                        color = colores.sobrePrimario,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = correoUsuario.ifBlank { loreTexto("Usuario autenticado", "Signed-in user") },
                        style = MaterialTheme.typography.bodySmall,
                        color = colores.acentoOro
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = loreTexto(
                            "Nivel ${uiState.nivelActual} • ${uiState.xpTotal} XP Acumulados",
                            "Level ${uiState.nivelActual} • ${uiState.xpTotal} Total XP"
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        color = colores.sobrePrimario,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = loreTexto(
                            "Misiones completadas: ${uiState.totalCompletadas} de ${uiState.misiones.size}",
                            "Completed quests: ${uiState.totalCompletadas} of ${uiState.misiones.size}"
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colores.sobrePrimario.copy(alpha = 0.92f)
                    )
                    Text(
                        text = loreTexto(
                            "Racha automática: ${uiState.rachaDias} días consecutivos",
                            "Auto streak: ${uiState.rachaDias} consecutive days"
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colores.sobrePrimario.copy(alpha = 0.92f)
                    )
                }
            }

            // Recursos del inventario
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TarjetaRecurso(
                    titulo = loreTexto("Llaves", "Keys"),
                    valor = "${uiState.llaves}",
                    icono = Icons.Default.Key,
                    colorIcono = colores.acentoOro,
                    reducirAnimaciones = reducirAnimaciones,
                    modifier = Modifier.weight(1f)
                )
                TarjetaRecurso(
                    titulo = loreTexto("Monedas", "Coins"),
                    valor = "${uiState.monedas}",
                    icono = Icons.Default.MonetizationOn,
                    colorIcono = colores.acentoOro,
                    reducirAnimaciones = reducirAnimaciones,
                    modifier = Modifier.weight(1f)
                )
                TarjetaRecurso(
                    titulo = loreTexto("Escudos", "Shields"),
                    valor = "${uiState.escudosRacha}",
                    icono = Icons.Default.Shield,
                    colorIcono = colores.primario,
                    reducirAnimaciones = reducirAnimaciones,
                    modifier = Modifier.weight(1f)
                )
            }

            // Panel de Accesibilidad, Tema Nocturno, Audio, Haptica e Idioma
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

            AnimatedVisibility(
                visible = uiState.mensajeRecompensa != null,
                enter = if (reducirAnimaciones) EnterTransition.None else fadeIn(tween(220)) + expandVertically(tween(240)),
                exit = if (reducirAnimaciones) ExitTransition.None else fadeOut(tween(180)) + shrinkVertically(tween(200))
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = colores.exitoSuave),
                    border = BorderStroke(grosorBorde, colores.exito),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = uiState.mensajeRecompensa ?: ultimoMensajeRecompensa,
                        modifier = Modifier.padding(14.dp),
                        color = colores.exito,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Cofre del Gremio
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = colores.superficie),
                border = BorderStroke(grosorBorde, colores.borde)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CardGiftcard,
                            contentDescription = null,
                            tint = colores.primario
                        )
                        Text(
                            text = loreTexto("Cofre del Gremio", "Guild Chest"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = colores.textoPrincipal
                        )
                    }
                    Text(
                        text = loreTexto(
                            "Derrota jefes en tus misiones para obtener llaves. Cada cofre entrega experiencia extra, monedas o nuevos títulos para tu perfil. Cofres abiertos: ${uiState.cofresAbiertos}.",
                            "Defeat mission bosses to earn keys. Each chest grants bonus XP, coins, or new titles for your profile. Chests opened: ${uiState.cofresAbiertos}."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = colores.textoSecundario
                    )
                    Button(
                        onClick = onAbrirCofre,
                        enabled = uiState.llaves > 0,
                        interactionSource = interaccionCofre,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colores.acentoOro,
                            contentColor = colores.sobreAcentoOro
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .scale(escalaBtnCofre)
                    ) {
                        Text(
                            text = if (uiState.llaves > 0) {
                                loreTexto("Abrir Cofre (Usa 1 Llave)", "Open Chest (Uses 1 Key)")
                            } else {
                                loreTexto("Sin llaves disponibles", "No keys available")
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Tienda del Gremio
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = colores.superficie),
                border = BorderStroke(grosorBorde, colores.borde)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Storefront,
                            contentDescription = null,
                            tint = colores.primario
                        )
                        Text(
                            text = loreTexto("Tienda del Gremio", "Guild Shop"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = colores.textoPrincipal
                        )
                    }

                    FilaTienda(
                        nombre = loreTexto("Escudo de Racha", "Streak Shield"),
                        detalle = loreTexto(
                            "Respalda tu racha de días consecutivos",
                            "Protects your consecutive day streak"
                        ),
                        costo = 350,
                        monedasUsuario = uiState.monedas,
                        onComprar = onComprarEscudo
                    )
                    HorizontalDivider(color = colores.borde)
                    FilaTienda(
                        nombre = loreTexto("Título: Maestro del Gremio", "Title: Guild Master"),
                        detalle = loreTexto(
                            "Equipa rango de élite en tu perfil",
                            "Equip an elite rank on your profile"
                        ),
                        costo = 600,
                        monedasUsuario = uiState.monedas,
                        onComprar = onComprarTitulo
                    )
                }
            }

            // Atributos Academicos
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = colores.superficie),
                border = BorderStroke(grosorBorde, colores.borde)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = loreTexto("Atributos Académicos", "Academic Attributes"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = colores.textoPrincipal
                    )

                    if (listaAtributos.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = colores.textoSecundario,
                                modifier = Modifier.size(28.dp)
                            )
                            Text(
                                text = loreTexto(
                                    "No tienes atributos académicos aún",
                                    "No academic attributes yet"
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = colores.textoPrincipal,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = loreTexto(
                                    "Completa misiones para desbloquear atributos personalizados según tus propias asignaturas.",
                                    "Complete quests to unlock custom attributes based on your own courses."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = colores.textoSecundario,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        listaAtributos.forEach { atributo ->
                            AtributoBarra(
                                nombre = atributo.nombre,
                                nivel = atributo.nivel,
                                progreso = atributo.progreso,
                                reducirAnimaciones = reducirAnimaciones
                            )
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onCerrarSesion,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(grosorBorde, colores.error),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, tint = colores.error)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = loreTexto("Cerrar Sesión", "Sign Out"),
                    color = colores.error,
                    fontWeight = FontWeight.Bold
                )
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
    val grosorBorde = colores.bordeGrosorDp.dp
    val feedback = LocalLoreFeedback.current

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colores.superficie),
        border = BorderStroke(grosorBorde, colores.acentoOro)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                        imageVector = Icons.Default.Tune,
                        contentDescription = null,
                        tint = colores.primario
                    )
                    Text(
                        text = loreTexto("Accesibilidad y Preferencias", "Accessibility & Preferences"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = colores.textoPrincipal
                    )
                }

                IconButton(onClick = onRestablecerPreferencias) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = loreTexto("Restablecer preferencias", "Reset preferences"),
                        tint = colores.textoSecundario
                    )
                }
            }

            FilaInterruptorPreferencia(
                icono = Icons.Default.DarkMode,
                titulo = loreTexto("Modo Nocturno", "Night Mode"),
                activo = preferencias.modoNocturno,
                onCambio = onCambiarModoNocturno
            )

            HorizontalDivider(color = colores.borde)

            FilaInterruptorPreferencia(
                icono = Icons.Default.Contrast,
                titulo = loreTexto("Alto contraste", "High Contrast"),
                subtitulo = loreTexto(
                    "Refuerza bordes y legibilidad de textos",
                    "Sharpens borders and strengthens text readability"
                ),
                activo = preferencias.altoContraste,
                onCambio = onCambiarAltoContraste
            )

            HorizontalDivider(color = colores.borde)

            FilaInterruptorPreferencia(
                icono = Icons.Default.VisibilityOff,
                titulo = loreTexto("Reducir animaciones", "Reduce Motion"),
                subtitulo = loreTexto(
                    "Minimiza movimientos, sacudidas y transiciones visuales",
                    "Minimizes screen motion, shakes, and transitions"
                ),
                activo = preferencias.reducirAnimaciones,
                onCambio = onCambiarReducirAnimaciones
            )

            HorizontalDivider(color = colores.borde)

            FilaInterruptorPreferencia(
                icono = Icons.AutoMirrored.Filled.VolumeUp,
                titulo = loreTexto("Sonidos de la app", "App Sounds"),
                subtitulo = loreTexto(
                    "Efectos al lanzar dados, combatir jefes y abrir cofres",
                    "Sound effects for rolling dice, boss fights, and chests"
                ),
                activo = preferencias.sonidosActivos,
                onCambio = { activo ->
                    onCambiarSonidosActivos(activo)
                    if (activo) feedback.reproducirSonido(EfectoSonidoLore.CLIC_BOTON)
                }
            )

            HorizontalDivider(color = colores.borde)

            FilaInterruptorPreferencia(
                icono = Icons.Default.Vibration,
                titulo = loreTexto("Vibración / Háptica", "Vibration / Haptics"),
                subtitulo = loreTexto(
                    "Respuesta táctil en golpes, victorias y recompensas",
                    "Tactile feedback on hits, victories, and rewards"
                ),
                activo = preferencias.vibracionActiva,
                onCambio = { activo ->
                    onCambiarVibracionActiva(activo)
                    if (activo) feedback.vibrar(PatronHapticoLore.LIGERO)
                }
            )

            HorizontalDivider(color = colores.borde)

            // Selector de tamaño de texto
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.TextFields,
                        contentDescription = null,
                        tint = colores.primario,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = loreTexto("Tamaño de texto", "Text Size"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colores.textoPrincipal
                    )
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(EscalaTextoLore.entries) { escala ->
                        val seleccionada = preferencias.escalaTexto == escala
                        FilterChip(
                            selected = seleccionada,
                            onClick = { onCambiarEscalaTexto(escala) },
                            label = {
                                Text(
                                    text = escala.etiqueta(preferencias.idioma),
                                    fontWeight = if (seleccionada) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colores.primario,
                                selectedLabelColor = colores.sobrePrimario
                            )
                        )
                    }
                }
            }

            HorizontalDivider(color = colores.borde)

            // Selector de idioma
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Language,
                        contentDescription = null,
                        tint = colores.primario,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = loreTexto("Idioma de la interfaz", "Interface Language"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colores.textoPrincipal
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IdiomaLore.entries.forEach { idioma ->
                        val seleccionado = preferencias.idioma == idioma
                        FilterChip(
                            selected = seleccionado,
                            onClick = { onCambiarIdioma(idioma) },
                            label = {
                                Text(
                                    text = idioma.etiquetaNativa,
                                    fontWeight = if (seleccionado) FontWeight.Bold else FontWeight.Medium,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colores.primario,
                                selectedLabelColor = colores.sobrePrimario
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

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icono,
            contentDescription = null,
            tint = colores.primario,
            modifier = Modifier.size(22.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = titulo,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = colores.textoPrincipal
            )
            if (subtitulo.isNotBlank()) {
                Text(
                    text = subtitulo,
                    style = MaterialTheme.typography.bodySmall,
                    color = colores.textoSecundario
                )
            }
        }
        Switch(
            checked = activo,
            onCheckedChange = onCambio,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colores.sobrePrimario,
                checkedTrackColor = colores.primario,
                uncheckedBorderColor = colores.borde
            )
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
        border = BorderStroke(colores.bordeGrosorDp.dp, colores.borde)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(imageVector = icono, contentDescription = null, tint = colorIcono)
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
                label = "recursoAnim_$titulo"
            ) { cantidad ->
                Text(
                    text = cantidad,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = colores.textoPrincipal
                )
            }
            Text(
                text = titulo,
                style = MaterialTheme.typography.labelSmall,
                color = colores.textoSecundario
            )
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
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = nombre, fontWeight = FontWeight.Bold, color = colores.textoPrincipal)
            Text(text = detalle, style = MaterialTheme.typography.bodySmall, color = colores.textoSecundario)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Button(
            onClick = onComprar,
            enabled = monedasUsuario >= costo,
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = colores.primario,
                contentColor = colores.sobrePrimario
            ),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.MonetizationOn,
                contentDescription = loreTexto("Monedas", "Coins"),
                tint = colores.acentoOro,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text("$costo", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun AtributoBarra(
    nombre: String,
    nivel: Int,
    progreso: Float,
    reducirAnimaciones: Boolean
) {
    val colores = LocalLoreColors.current
    var barraVisible by remember(nombre) { mutableStateOf(reducirAnimaciones) }
    LaunchedEffect(nombre) {
        barraVisible = true
    }

    val progresoAnimado by animateFloatAsState(
        targetValue = if (barraVisible || reducirAnimaciones) progreso.coerceIn(0f, 1f) else 0f,
        animationSpec = if (reducirAnimaciones) snap() else tween(600, easing = FastOutSlowInEasing),
        label = "atributoProgreso_$nombre"
    )

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = nombre, style = MaterialTheme.typography.bodyMedium, color = colores.textoPrincipal)
            Text(
                text = "NV. $nivel",
                style = MaterialTheme.typography.labelLarge,
                color = colores.primario,
                fontWeight = FontWeight.Bold
            )
        }
        LinearProgressIndicator(
            progress = { progresoAnimado },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(6.dp)),
            color = colores.primario,
            trackColor = colores.primarioSuave
        )
    }
}
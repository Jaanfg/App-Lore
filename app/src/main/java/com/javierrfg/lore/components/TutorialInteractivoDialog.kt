package com.javierrfg.lore.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.javierrfg.lore.audio.EfectoSonidoLore
import com.javierrfg.lore.audio.LocalLoreFeedback
import com.javierrfg.lore.audio.PatronHapticoLore
import com.javierrfg.lore.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun TutorialInteractivoDialog(
    yaCompletado: Boolean,
    reducirAnimaciones: Boolean,
    onSaltar: () -> Unit,
    onCompletar: () -> Unit
) {
    val colores = LocalLoreColors.current
    val grosorBorde = colores.bordeGrosorDp.dp
    val feedback = LocalLoreFeedback.current
    val scope = rememberCoroutineScope()

    var pasoActual by remember { mutableIntStateOf(0) }
    val totalPasos = 4

    // Estado interactivo de cada paso
    var misionAceptada by remember { mutableStateOf(false) }
    var hpJefe by remember { mutableIntStateOf(100) }
    var lanzandoDado by remember { mutableStateOf(false) }
    var valorDado by remember { mutableIntStateOf(1) }
    var posicionFicha by remember { mutableIntStateOf(0) }
    var dadoCompletado by remember { mutableStateOf(false) }

    val jefeDerrotado = hpJefe <= 0
    val puedeAvanzar = when (pasoActual) {
        0 -> misionAceptada
        1 -> jefeDerrotado
        2 -> dadoCompletado
        else -> true
    }

    Dialog(
        onDismissRequest = onSaltar,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 24.dp),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = colores.superficie),
            border = BorderStroke(grosorBorde + 0.5.dp, colores.acentoOro),
            elevation = CardDefaults.cardElevation(defaultElevation = 12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Cabecera: indicador de paso + botón Saltar siempre accesible
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = colores.primarioSuave,
                        border = BorderStroke(1.dp, colores.primario.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = loreTexto(
                                "Guía Rápida • ${pasoActual + 1}/$totalPasos",
                                "Quick Guide • ${pasoActual + 1}/$totalPasos"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = colores.primario,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    TextButton(
                        onClick = {
                            feedback.feedbackEvento(EfectoSonidoLore.CLIC_BOTON, PatronHapticoLore.LIGERO, 0.55f)
                            onSaltar()
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = loreTexto("Saltar", "Skip"),
                            style = MaterialTheme.typography.labelLarge,
                            color = colores.textoSecundario
                        )
                    }
                }

                // Puntos de progreso
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    repeat(totalPasos) { indice ->
                        val activo = indice <= pasoActual
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(5.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (activo) colores.acentoOro else colores.borde)
                        )
                    }
                }

                // Contenido animado del paso actual
                AnimatedContent(
                    targetState = pasoActual,
                    transitionSpec = {
                        if (reducirAnimaciones) {
                            EnterTransition.None togetherWith ExitTransition.None
                        } else {
                            fadeIn(tween(220)) togetherWith fadeOut(tween(150))
                        }
                    },
                    label = "pasoTutorialContenido"
                ) { paso ->
                    when (paso) {
                        0 -> PasoTutorialMision(
                            misionAceptada = misionAceptada,
                            onAceptar = {
                                misionAceptada = true
                                feedback.feedbackEvento(EfectoSonidoLore.VICTORIA, PatronHapticoLore.EXITO, 0.7f)
                            }
                        )

                        1 -> PasoTutorialBatalla(
                            hpJefe = hpJefe,
                            reducirAnimaciones = reducirAnimaciones,
                            onAtacar = {
                                val nuevoHp = (hpJefe - 50).coerceAtLeast(0)
                                hpJefe = nuevoHp
                                if (nuevoHp == 0) {
                                    feedback.feedbackEvento(EfectoSonidoLore.VICTORIA, PatronHapticoLore.EXITO)
                                } else {
                                    feedback.feedbackEvento(EfectoSonidoLore.GOLPE_JEFE, PatronHapticoLore.IMPACTO)
                                }
                            }
                        )

                        2 -> PasoTutorialTablero(
                            lanzando = lanzandoDado,
                            valorDado = valorDado,
                            posicionFicha = posicionFicha,
                            completado = dadoCompletado,
                            onLanzarPrueba = {
                                if (lanzandoDado || dadoCompletado) return@PasoTutorialTablero
                                scope.launch {
                                    lanzandoDado = true
                                    feedback.feedbackEvento(EfectoSonidoLore.DADO_LANZAR, PatronHapticoLore.LIGERO)
                                    if (!reducirAnimaciones) {
                                        val secuencia = listOf(2, 5, 4, 6, 3)
                                        for (cara in secuencia) {
                                            valorDado = cara
                                            delay(65L)
                                        }
                                    } else {
                                        valorDado = 3
                                    }
                                    lanzandoDado = false
                                    for (casilla in 1..3) {
                                        if (!reducirAnimaciones) delay(160L)
                                        posicionFicha = casilla
                                        feedback.vibrar(PatronHapticoLore.LIGERO)
                                    }
                                    dadoCompletado = true
                                    feedback.feedbackEvento(EfectoSonidoLore.COFRE_ABRIR, PatronHapticoLore.EXITO, 0.8f)
                                }
                            }
                        )

                        else -> PasoTutorialCierre(yaCompletado = yaCompletado)
                    }
                }

                HorizontalDivider(color = colores.borde)

                // Controles inferiores
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (pasoActual > 0) {
                        OutlinedButton(
                            onClick = {
                                feedback.vibrar(PatronHapticoLore.LIGERO)
                                pasoActual--
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(grosorBorde, colores.borde),
                            modifier = Modifier.weight(0.85f).height(46.dp)
                        ) {
                            Text(
                                text = loreTexto("Anterior", "Back"),
                                style = MaterialTheme.typography.labelLarge,
                                color = colores.textoPrincipal
                            )
                        }
                    }

                    Button(
                        onClick = {
                            if (pasoActual < totalPasos - 1) {
                                feedback.feedbackEvento(EfectoSonidoLore.CLIC_BOTON, PatronHapticoLore.LIGERO, 0.6f)
                                pasoActual++
                            } else {
                                feedback.feedbackEvento(EfectoSonidoLore.VICTORIA, PatronHapticoLore.EXITO)
                                onCompletar()
                            }
                        },
                        enabled = puedeAvanzar,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (pasoActual == totalPasos - 1) colores.acentoOro else colores.primario,
                            contentColor = if (pasoActual == totalPasos - 1) colores.sobreAcentoOro else colores.sobrePrimario
                        ),
                        modifier = Modifier.weight(1.25f).height(46.dp)
                    ) {
                        Text(
                            text = when {
                                pasoActual < totalPasos - 1 -> loreTexto("Siguiente", "Next")
                                yaCompletado -> loreTexto("Terminar", "Finish")
                                else -> loreTexto("Terminar y reclamar", "Finish & Claim")
                            },
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PasoTutorialMision(
    misionAceptada: Boolean,
    onAceptar: () -> Unit
) {
    val colores = LocalLoreColors.current
    val grosorBorde = colores.bordeGrosorDp.dp

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(60.dp)
                .clip(CircleShape)
                .background(colores.primarioSuave),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = LoreIcons.ListadoMisiones,
                contentDescription = null,
                tint = colores.primario,
                modifier = Modifier.size(30.dp)
            )
        }

        Text(
            text = loreTexto("1. Convierte tus tareas en Misiones", "1. Turn Tasks into Quests"),
            style = MaterialTheme.typography.titleLarge,
            color = colores.textoPrincipal,
            textAlign = TextAlign.Center
        )

        Text(
            text = loreTexto(
                "Registra pruebas, trabajos o lecturas con fecha límite y dificultad (Bronce, Plata u Oro) para ganar XP.",
                "Log exams, assignments, or readings with a due date and difficulty (Bronze, Silver, or Gold) to earn XP."
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = colores.textoSecundario,
            textAlign = TextAlign.Center
        )

        // Tarjeta interactiva de ejemplo
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = colores.fondo,
            border = BorderStroke(grosorBorde, if (misionAceptada) colores.exito else colores.borde)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(shape = RoundedCornerShape(6.dp), color = colores.primarioSuave) {
                        Text(
                            text = loreTexto("EJEMPLO • ESTUDIO", "SAMPLE • STUDY"),
                            style = MaterialTheme.typography.labelSmall,
                            color = colores.primario,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Surface(shape = RoundedCornerShape(6.dp), color = colores.acentoOroSuave) {
                        Text(
                            text = "+150 XP",
                            style = MaterialTheme.typography.labelMedium,
                            color = colores.textoPrincipal,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                Text(
                    text = loreTexto("Repasar guía de la semana", "Review weekly study guide"),
                    style = MaterialTheme.typography.titleSmall,
                    color = colores.textoPrincipal
                )

                if (misionAceptada) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = colores.exitoSuave,
                        border = BorderStroke(1.dp, colores.exito)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(LoreIcons.Completado, null, tint = colores.exito, modifier = Modifier.size(18.dp))
                            Text(
                                text = loreTexto(
                                    "¡Encargo aceptado! Te avisaremos antes de vencer.",
                                    "Quest accepted! We'll remind you before it's due."
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = colores.exito
                            )
                        }
                    }
                } else {
                    Button(
                        onClick = onAceptar,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colores.primario,
                            contentColor = colores.sobrePrimario
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(LoreIcons.Agregar, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = loreTexto("Aceptar encargo de prueba", "Accept sample quest"),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PasoTutorialBatalla(
    hpJefe: Int,
    reducirAnimaciones: Boolean,
    onAtacar: () -> Unit
) {
    val colores = LocalLoreColors.current
    val grosorBorde = colores.bordeGrosorDp.dp
    val derrotado = hpJefe <= 0
    val progresoHp by animateFloatAsState(
        targetValue = (hpJefe / 100f).coerceIn(0f, 1f),
        animationSpec = if (reducirAnimaciones) snap() else tween(280),
        label = "hpTutorialJefe"
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(60.dp)
                .clip(CircleShape)
                .background(colores.errorSuave),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = LoreIcons.Gremio,
                contentDescription = null,
                tint = colores.error,
                modifier = Modifier.size(30.dp)
            )
        }

        Text(
            text = loreTexto("2. Derrota Jefes enfocándote", "2. Defeat Bosses with Focus"),
            style = MaterialTheme.typography.titleLarge,
            color = colores.textoPrincipal,
            textAlign = TextAlign.Center
        )

        Text(
            text = loreTexto(
                "Dentro de cada misión puedes iniciar una Batalla de Enfoque sin salir de Lore para bajar la vida del jefe y ganar botín completo.",
                "Inside each quest, start a Focus Battle without leaving Lore to drain the boss's HP and earn full loot."
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = colores.textoSecundario,
            textAlign = TextAlign.Center
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = colores.fondo,
            border = BorderStroke(grosorBorde, if (derrotado) colores.exito else colores.error)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = loreTexto("Jefe de la Distracción", "Boss of Distraction"),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (derrotado) colores.exito else colores.error
                    )
                    Text(
                        text = "$hpJefe / 100 HP",
                        style = MaterialTheme.typography.labelLarge,
                        color = colores.textoPrincipal
                    )
                }

                LinearProgressIndicator(
                    progress = { progresoHp },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    color = if (derrotado) colores.exito else colores.error,
                    trackColor = colores.errorSuave
                )

                if (derrotado) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = colores.exitoSuave,
                        border = BorderStroke(1.dp, colores.exito)
                    ) {
                        Text(
                            text = loreTexto(
                                "¡Jefe derrotado! Botín: +150 XP, 1 Llave, Monedas y Dados.",
                                "Boss defeated! Loot: +150 XP, 1 Key, Coins, and Dice."
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = colores.exito,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                } else {
                    Button(
                        onClick = onAtacar,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colores.error,
                            contentColor = colores.fondo
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(LoreIcons.Iniciar, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (hpJefe == 100) {
                                loreTexto("Atacar al Jefe (1/2)", "Strike Boss (1/2)")
                            } else {
                                loreTexto("Golpe final (2/2)", "Final Strike (2/2)")
                            },
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PasoTutorialTablero(
    lanzando: Boolean,
    valorDado: Int,
    posicionFicha: Int,
    completado: Boolean,
    onLanzarPrueba: () -> Unit
) {
    val colores = LocalLoreColors.current
    val grosorBorde = colores.bordeGrosorDp.dp

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(60.dp)
                .clip(CircleShape)
                .background(colores.acentoOroSuave),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = LoreIcons.Tablero,
                contentDescription = null,
                tint = colores.acentoOro,
                modifier = Modifier.size(30.dp)
            )
        }

        Text(
            text = loreTexto("3. Avanza en el Tablero Medieval", "3. Advance on the Medieval Board"),
            style = MaterialTheme.typography.titleLarge,
            color = colores.textoPrincipal,
            textAlign = TextAlign.Center
        )

        Text(
            text = loreTexto(
                "Los dados que ganas estudiando mueven tu ficha por 4 biomas con cofres, tabernas, duelos y un Jefe final de Ciudadela.",
                "Dice earned from studying move your pawn across 4 biomes with chests, taverns, duels, and a final Citadel Boss."
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = colores.textoSecundario,
            textAlign = TextAlign.Center
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = colores.fondo,
            border = BorderStroke(grosorBorde, if (completado) colores.acentoOro else colores.borde)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val etiquetas = listOf(
                        loreTexto("Inicio", "Start"),
                        loreTexto("Camino", "Road"),
                        loreTexto("Bosque", "Woods"),
                        loreTexto("Cofre", "Chest")
                    )
                    etiquetas.forEachIndexed { indice, texto ->
                        val estaAqui = posicionFicha == indice
                        val esCofre = indice == 3
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    when {
                                        estaAqui -> colores.primario
                                        esCofre -> colores.acentoOroSuave
                                        else -> colores.superficie
                                    }
                                )
                                .border(
                                    width = if (estaAqui) 2.dp else 1.dp,
                                    color = if (estaAqui || esCofre) colores.acentoOro else colores.borde,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = when {
                                    estaAqui -> LoreIcons.Perfil
                                    esCofre -> LoreIcons.Cofre
                                    else -> LoreIcons.Explorar
                                },
                                contentDescription = null,
                                tint = when {
                                    estaAqui -> colores.acentoOro
                                    esCofre -> colores.acentoOro
                                    else -> colores.textoSecundario
                                },
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = texto,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (estaAqui) colores.sobrePrimario else colores.textoPrincipal,
                                maxLines = 1
                            )
                        }
                    }
                }

                if (completado) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = colores.acentoOroSuave,
                        border = BorderStroke(1.dp, colores.acentoOro)
                    ) {
                        Text(
                            text = loreTexto(
                                "¡Salió un $valorDado! Llegaste al Cofre del Gremio.",
                                "You rolled a $valorDado! You reached the Guild Chest."
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = colores.textoPrincipal,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                } else {
                    Button(
                        onClick = onLanzarPrueba,
                        enabled = !lanzando,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colores.primario,
                            contentColor = colores.sobrePrimario
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(LoreIcons.Dados, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (lanzando) {
                                loreTexto("Lanzando... ($valorDado)", "Rolling... ($valorDado)")
                            } else {
                                loreTexto("Lanzar dado de prueba", "Roll practice die")
                            },
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PasoTutorialCierre(yaCompletado: Boolean) {
    val colores = LocalLoreColors.current
    val grosorBorde = colores.bordeGrosorDp.dp

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(60.dp)
                .clip(CircleShape)
                .background(colores.acentoOroSuave),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = LoreIcons.Trofeo,
                contentDescription = null,
                tint = colores.acentoOro,
                modifier = Modifier.size(32.dp)
            )
        }

        Text(
            text = loreTexto("4. Grimorio, Gremio y tu Premio", "4. Grimoire, Guild & Your Reward"),
            style = MaterialTheme.typography.titleLarge,
            color = colores.textoPrincipal,
            textAlign = TextAlign.Center
        )

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilaResumenTutorial(
                icono = LoreIcons.Grimorio,
                titulo = loreTexto("Grimorio de Estudio", "Study Grimoire"),
                detalle = loreTexto(
                    "Guarda crónicas de estudio con libros y tu lugar de estudio.",
                    "Save study chronicles with books and your study location."
                )
            )
            FilaResumenTutorial(
                icono = LoreIcons.Social,
                titulo = loreTexto("El Gremio", "The Guild"),
                detalle = loreTexto(
                    "Agrega amigos, celebra hazañas y conversa por chat.",
                    "Add friends, cheer achievements, and chat."
                )
            )
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = colores.acentoOroSuave,
            border = BorderStroke(grosorBorde, colores.acentoOro)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (yaCompletado) {
                        loreTexto("RECOMPENSA YA RECLAMADA", "REWARD ALREADY CLAIMED")
                    } else {
                        loreTexto("RECOMPENSA DE BIENVENIDA", "WELCOME REWARD")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = colores.primario
                )
                Text(
                    text = if (yaCompletado) {
                        loreTexto(
                            "Ya desbloqueaste el Trofeo de Bronce \"Tutorial Completado\" y tu Dado de bienvenida.",
                            "You already unlocked the \"Tutorial Completed\" Bronze Trophy and your Welcome Die."
                        )
                    } else {
                        loreTexto(
                            "Trofeo de Bronce \"Tutorial Completado\" + 1 Dado de bienvenida para el Tablero Medieval.",
                            "\"Tutorial Completed\" Bronze Trophy + 1 Welcome Die for the Medieval Board."
                        )
                    },
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = colores.textoPrincipal,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun FilaResumenTutorial(
    icono: ImageVector,
    titulo: String,
    detalle: String
) {
    val colores = LocalLoreColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = colores.fondo,
        border = BorderStroke(1.dp, colores.borde)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(shape = RoundedCornerShape(10.dp), color = colores.primarioSuave) {
                Icon(
                    imageVector = icono,
                    contentDescription = null,
                    tint = colores.primario,
                    modifier = Modifier.padding(7.dp).size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(titulo, style = MaterialTheme.typography.titleSmall, color = colores.textoPrincipal)
                Text(detalle, style = MaterialTheme.typography.bodySmall, color = colores.textoSecundario)
            }
        }
    }
}
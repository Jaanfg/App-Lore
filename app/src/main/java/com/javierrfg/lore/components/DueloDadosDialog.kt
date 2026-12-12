package com.javierrfg.lore.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.javierrfg.lore.audio.EfectoSonidoLore
import com.javierrfg.lore.audio.LocalLoreFeedback
import com.javierrfg.lore.audio.PatronHapticoLore
import com.javierrfg.lore.model.EventoTablero
import com.javierrfg.lore.model.IdiomaLore
import com.javierrfg.lore.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

@Composable
fun DueloDadosDialog(
    evento: EventoTablero.MinijuegoDuelo,
    onResultado: (ganoJugador: Boolean) -> Unit
) {
    val colores = LocalLoreColors.current
    val grosorBorde = colores.bordeGrosorDp.dp
    val preferencias = LocalLorePreferencias.current
    val esInglesActual by rememberUpdatedState(preferencias.idioma == IdiomaLore.INGLES)
    val reducirAnimacionesActual by rememberUpdatedState(preferencias.reducirAnimaciones)
    val feedback = LocalLoreFeedback.current

    val scope = rememberCoroutineScope()
    val sacudida = remember { Animatable(0f) }

    var victoriasJugador by remember { mutableIntStateOf(0) }
    var victoriasRival by remember { mutableIntStateOf(0) }
    var dadoJugador by remember { mutableIntStateOf(0) }
    var dadoRival by remember { mutableIntStateOf(0) }
    var lanzando by remember { mutableStateOf(false) }
    var mensajeRonda by remember { mutableStateOf<String?>(null) }

    val dueloTerminado = victoriasJugador >= 2 || victoriasRival >= 2
    val ganoJugador = victoriasJugador >= 2

    fun lanzarRonda() {
        if (lanzando || dueloTerminado) return
        scope.launch {
            lanzando = true
            mensajeRonda = if (esInglesActual) "Rolling dice..." else "Lanzando dados..."
            feedback.feedbackEvento(EfectoSonidoLore.DADO_LANZAR, PatronHapticoLore.LIGERO)

            if (reducirAnimacionesActual) {
                sacudida.snapTo(0f)
                delay(120L)
            } else {
                repeat(5) {
                    dadoJugador = Random.nextInt(1, 7)
                    dadoRival = Random.nextInt(1, 7)
                    sacudida.animateTo(8f, tween(45))
                    sacudida.animateTo(-8f, tween(45))
                }
                sacudida.animateTo(0f, tween(40))
                delay(80L)
            }

            val tiroJugador = Random.nextInt(1, 7)
            val tiroRival = Random.nextInt(1, 7)
            dadoJugador = tiroJugador
            dadoRival = tiroRival

            when {
                tiroJugador > tiroRival -> {
                    victoriasJugador++
                    mensajeRonda = if (esInglesActual) {
                        "You won the round ($tiroJugador vs. $tiroRival)."
                    } else {
                        "Ganaste la ronda ($tiroJugador contra $tiroRival)."
                    }
                    if (victoriasJugador >= 2) {
                        feedback.feedbackEvento(EfectoSonidoLore.VICTORIA, PatronHapticoLore.EXITO)
                    } else {
                        feedback.feedbackEvento(EfectoSonidoLore.GOLPE_JEFE, PatronHapticoLore.IMPACTO, 0.75f)
                    }
                }
                tiroRival > tiroJugador -> {
                    victoriasRival++
                    mensajeRonda = if (esInglesActual) {
                        "${evento.nombreRival} won the round ($tiroRival vs. $tiroJugador)."
                    } else {
                        "${evento.nombreRival} ganó la ronda ($tiroRival contra $tiroJugador)."
                    }
                    if (victoriasRival >= 2) {
                        feedback.feedbackEvento(EfectoSonidoLore.DERROTA, PatronHapticoLore.ERROR)
                    } else {
                        feedback.feedbackEvento(EfectoSonidoLore.DERROTA, PatronHapticoLore.ERROR, 0.65f)
                    }
                }
                else -> {
                    mensajeRonda = if (esInglesActual) {
                        "Tied at $tiroJugador. Roll again without losing your turn."
                    } else {
                        "Empate en $tiroJugador. Vuelve a lanzar sin perder turno."
                    }
                    feedback.vibrar(PatronHapticoLore.LIGERO)
                }
            }
            lanzando = false
        }
    }

    Dialog(
        onDismissRequest = { /* Bloqueado hasta terminar el duelo */ },
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false
        )
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = colores.superficie),
            border = BorderStroke(
                width = grosorBorde + 0.5.dp,
                color = if (evento.esDueloEspecial) colores.acentoOro else colores.error
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (evento.esDueloEspecial) colores.acentoOroSuave else colores.errorSuave,
                    border = BorderStroke(
                        1.dp,
                        if (evento.esDueloEspecial) colores.acentoOro else colores.error
                    )
                ) {
                    Text(
                        text = if (evento.esDueloEspecial) {
                            loreTexto(
                                "DUELO DE ARENA • +${evento.monedasEnJuego} MONEDAS Y +1 DADO",
                                "ARENA DUEL • +${evento.monedasEnJuego} COINS & +1 DIE"
                            )
                        } else {
                            loreTexto(
                                "EMBOSCADA • ${evento.monedasEnJuego} MONEDAS EN JUEGO",
                                "AMBUSH • ${evento.monedasEnJuego} COINS AT STAKE"
                            )
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (evento.esDueloEspecial) colores.textoPrincipal else colores.error,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        textAlign = TextAlign.Center
                    )
                }

                Text(
                    text = evento.titulo,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = colores.textoPrincipal,
                    textAlign = TextAlign.Center
                )

                // Marcador al mejor de 3 rondas
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CajaDadoDuelo(
                        etiqueta = loreTexto("Tú", "You"),
                        valor = dadoJugador,
                        victorias = victoriasJugador,
                        colorAcento = colores.primario,
                        desplazamientoX = sacudida.value,
                        modifier = Modifier.weight(1f)
                    )
                    CajaDadoDuelo(
                        etiqueta = evento.nombreRival,
                        valor = dadoRival,
                        victorias = victoriasRival,
                        colorAcento = colores.error,
                        desplazamientoX = -sacudida.value,
                        modifier = Modifier.weight(1f)
                    )
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = when {
                        dueloTerminado && ganoJugador -> colores.exitoSuave
                        dueloTerminado && !ganoJugador -> colores.errorSuave
                        else -> colores.primarioSuave
                    },
                    border = BorderStroke(grosorBorde, colores.borde)
                ) {
                    Text(
                        text = when {
                            dueloTerminado && ganoJugador -> loreTexto(
                                "¡Victoria! Superaste a ${evento.nombreRival} ($victoriasJugador - $victoriasRival).",
                                "Victory! You defeated ${evento.nombreRival} ($victoriasJugador - $victoriasRival)."
                            )
                            dueloTerminado && !ganoJugador -> loreTexto(
                                "${evento.nombreRival} ganó el duelo ($victoriasRival - $victoriasJugador).",
                                "${evento.nombreRival} won the duel ($victoriasRival - $victoriasJugador)."
                            )
                            else -> mensajeRonda ?: loreTexto(
                                "Gana 2 rondas antes que el rival para llevarte el botín.",
                                "Win 2 rounds before your rival to claim the loot."
                            )
                        },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = colores.textoPrincipal,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                if (!dueloTerminado) {
                    Button(
                        onClick = { lanzarRonda() },
                        enabled = !lanzando,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colores.primario,
                            contentColor = colores.sobrePrimario
                        ),
                        border = BorderStroke(grosorBorde, colores.acentoOro),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Icon(Icons.Default.Casino, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (lanzando) {
                                loreTexto("Lanzando...", "Rolling...")
                            } else {
                                loreTexto("Lanzar Dado de Duelo", "Roll Duel Die")
                            },
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                } else {
                    Button(
                        onClick = {
                            feedback.feedbackEvento(EfectoSonidoLore.CLIC_BOTON, PatronHapticoLore.LIGERO, 0.6f)
                            onResultado(ganoJugador)
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (ganoJugador) colores.acentoOro else colores.primario,
                            contentColor = if (ganoJugador) colores.sobreAcentoOro else colores.sobrePrimario
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Icon(
                            imageVector = if (ganoJugador) Icons.Default.EmojiEvents else Icons.Default.Shield,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (ganoJugador) {
                                loreTexto("Reclamar Recompensa", "Claim Reward")
                            } else {
                                loreTexto("Continuar Campaña", "Continue Campaign")
                            },
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CajaDadoDuelo(
    etiqueta: String,
    valor: Int,
    victorias: Int,
    colorAcento: Color,
    desplazamientoX: Float,
    modifier: Modifier = Modifier
) {
    val colores = LocalLoreColors.current
    val grosorBorde = colores.bordeGrosorDp.dp

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = colores.fondo,
        border = BorderStroke(grosorBorde, colorAcento.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = etiqueta,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = colores.textoPrincipal,
                maxLines = 1,
                textAlign = TextAlign.Center
            )

            Box(
                modifier = Modifier
                    .size(58.dp)
                    .offset(x = desplazamientoX.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colorAcento.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (valor == 0) "?" else "$valor",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = colorAcento
                )
            }

            // Puntos de rondas ganadas (meta: 2)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(2) { indice ->
                    val ganado = indice < victorias
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (ganado) colorAcento else colores.borde)
                    )
                }
            }
        }
    }
}
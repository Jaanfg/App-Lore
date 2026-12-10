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
import com.javierrfg.lore.model.EventoTablero
import com.javierrfg.lore.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

@Composable
fun DueloDadosDialog(
    evento: EventoTablero.MinijuegoDuelo,
    onResultado: (ganoJugador: Boolean) -> Unit
) {
    val scope = rememberCoroutineScope()
    val sacudida = remember { Animatable(0f) }

    var victoriasJugador by remember { mutableIntStateOf(0) }
    var victoriasRival by remember { mutableIntStateOf(0) }
    var dadoJugador by remember { mutableIntStateOf(0) }
    var dadoRival by remember { mutableIntStateOf(0) }
    var lanzando by remember { mutableStateOf(false) }
    var mensajeRonda by remember {
        mutableStateOf("Gana 2 rondas antes que el rival para llevarte el botín.")
    }

    val dueloTerminado = victoriasJugador >= 2 || victoriasRival >= 2
    val ganoJugador = victoriasJugador >= 2

    fun lanzarRonda() {
        if (lanzando || dueloTerminado) return
        scope.launch {
            lanzando = true
            mensajeRonda = "Lanzando dados..."

            repeat(5) {
                dadoJugador = Random.nextInt(1, 7)
                dadoRival = Random.nextInt(1, 7)
                sacudida.animateTo(8f, tween(45))
                sacudida.animateTo(-8f, tween(45))
            }
            sacudida.animateTo(0f, tween(40))
            delay(80L)

            val tiroJugador = Random.nextInt(1, 7)
            val tiroRival = Random.nextInt(1, 7)
            dadoJugador = tiroJugador
            dadoRival = tiroRival

            when {
                tiroJugador > tiroRival -> {
                    victoriasJugador++
                    mensajeRonda = "Ganaste la ronda ($tiroJugador contra $tiroRival)."
                }
                tiroRival > tiroJugador -> {
                    victoriasRival++
                    mensajeRonda = "${evento.nombreRival} ganó la ronda ($tiroRival contra $tiroJugador)."
                }
                else -> {
                    mensajeRonda = "Empate en $tiroJugador. Vuelve a lanzar sin perder turno."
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
            colors = CardDefaults.cardColors(containerColor = LoreMarfil),
            border = BorderStroke(
                width = 2.dp,
                color = if (evento.esDueloEspecial) LoreOroMedieval else StatusError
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
                    color = if (evento.esDueloEspecial) StudyAmberSoft else StatusErrorSoft,
                    border = BorderStroke(
                        1.dp,
                        if (evento.esDueloEspecial) LoreOroMedieval else StatusError.copy(alpha = 0.5f)
                    )
                ) {
                    Text(
                        text = if (evento.esDueloEspecial) "DUELO DE ARENA • +${evento.monedasEnJuego} MONEDAS Y +1 DADO"
                        else "EMBOSCADA • ${evento.monedasEnJuego} MONEDAS EN JUEGO",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (evento.esDueloEspecial) LoreTintaNoche else StatusError,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        textAlign = TextAlign.Center
                    )
                }

                Text(
                    text = evento.titulo,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = LoreTintaNoche,
                    textAlign = TextAlign.Center
                )

                // Marcador al mejor de 3 rondas
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CajaDadoDuelo(
                        etiqueta = "Tú",
                        valor = dadoJugador,
                        victorias = victoriasJugador,
                        colorAcento = LorePurpuraReal,
                        desplazamientoX = sacudida.value,
                        modifier = Modifier.weight(1f)
                    )
                    CajaDadoDuelo(
                        etiqueta = evento.nombreRival,
                        valor = dadoRival,
                        victorias = victoriasRival,
                        colorAcento = StatusError,
                        desplazamientoX = -sacudida.value,
                        modifier = Modifier.weight(1f)
                    )
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = when {
                        dueloTerminado && ganoJugador -> StatusSuccess.copy(alpha = 0.14f)
                        dueloTerminado && !ganoJugador -> StatusErrorSoft
                        else -> StudyPurpleSoft
                    },
                    border = BorderStroke(1.dp, LoreBordePiedra)
                ) {
                    Text(
                        text = when {
                            dueloTerminado && ganoJugador ->
                                "¡Victoria! Superaste a ${evento.nombreRival} ($victoriasJugador - $victoriasRival)."
                            dueloTerminado && !ganoJugador ->
                                "${evento.nombreRival} ganó el duelo ($victoriasRival - $victoriasJugador)."
                            else -> mensajeRonda
                        },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = LoreTintaNoche,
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
                            containerColor = LorePurpuraReal,
                            contentColor = Color.White
                        ),
                        border = BorderStroke(1.5.dp, LoreOroMedieval),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Icon(Icons.Default.Casino, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (lanzando) "Lanzando..." else "Lanzar Dado de Duelo",
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                } else {
                    Button(
                        onClick = { onResultado(ganoJugador) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (ganoJugador) LoreOroMedieval else LorePurpuraReal,
                            contentColor = if (ganoJugador) LoreTintaNoche else Color.White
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
                            text = if (ganoJugador) "Reclamar Recompensa" else "Continuar Campaña",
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
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.5.dp, colorAcento.copy(alpha = 0.55f))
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
                color = LoreTintaNoche,
                maxLines = 1,
                textAlign = TextAlign.Center
            )

            Box(
                modifier = Modifier
                    .size(58.dp)
                    .offset(x = desplazamientoX.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colorAcento.copy(alpha = 0.14f)),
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
                            .background(if (ganado) colorAcento else LoreBordePiedra)
                    )
                }
            }
        }
    }
}
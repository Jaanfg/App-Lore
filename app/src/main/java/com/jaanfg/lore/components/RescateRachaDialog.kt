package com.jaanfg.lore.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.jaanfg.lore.audio.EfectoSonidoLore
import com.jaanfg.lore.audio.LocalLoreFeedback
import com.jaanfg.lore.audio.PatronHapticoLore
import com.jaanfg.lore.model.ContextoPaywallPro
import com.jaanfg.lore.ui.theme.*
import com.jaanfg.lore.util.EstadoRescateRacha

@Composable
fun RescateRachaDialog(
    estadoRescate: EstadoRescateRacha,
    esPro: Boolean,
    escudosDisponibles: Int,
    onRescatarAhora: () -> Unit,
    onAbrirPaywallRescate: (ContextoPaywallPro) -> Unit,
    onDescartar: () -> Unit
) {
    val colores = LocalLoreColors.current
    val feedback = LocalLoreFeedback.current
    val bordeDestacado = colores.bordeDestacadoDp.dp
    val puedeRescatarDirecto = esPro || escudosDisponibles > 0

    Dialog(onDismissRequest = onDescartar) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = colores.superficieElevada),
            border = BorderStroke(bordeDestacado, colores.acentoOro),
            elevation = CardDefaults.cardElevation(defaultElevation = 12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = colores.errorSuave,
                    border = BorderStroke(1.dp, colores.error)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null,
                            tint = colores.error,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = loreTexto(
                                "VENTANA 24 H · ${estadoRescate.horasRestantesVentana}H RESTANTES",
                                "24H WINDOW · ${estadoRescate.horasRestantesVentana}H LEFT"
                            ),
                            style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                            fontWeight = FontWeight.ExtraBold,
                            color = colores.error
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(colores.acentoOroSuave),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        tint = Color(0xFFFF7043),
                        modifier = Modifier.size(48.dp)
                    )
                }

                Text(
                    text = loreTexto(
                        "¡Salva tu racha de ${estadoRescate.rachaPerdidaDias} días!",
                        "Save your ${estadoRescate.rachaPerdidaDias}-day streak!"
                    ),
                    style = MaterialTheme.typography.titleLarge.conNumerosTabulares(),
                    color = colores.textoPrincipal,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = loreTexto(
                        "Ayer (${estadoRescate.fechaAyerFaltante}) no registraste misiones completadas. Tienes hasta medianoche para rescatar tu constancia antes de que vuelva a 0.",
                        "Yesterday (${estadoRescate.fechaAyerFaltante}) had no completed quests. You have until midnight to rescue your streak before it resets to 0."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = colores.textoSecundario,
                    textAlign = TextAlign.Center
                )

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = colores.primarioSuave,
                    border = BorderStroke(1.dp, colores.primario.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (esPro) Icons.Rounded.WorkspacePremium else Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = if (esPro) colores.acentoOro else colores.primario,
                            modifier = Modifier.size(19.dp)
                        )
                        Text(
                            text = when {
                                esPro -> loreTexto(
                                    "Lore Pro activo: rescate inmediato disponible.",
                                    "Lore Pro active: instant rescue available."
                                )
                                escudosDisponibles > 0 -> loreTexto(
                                    "Tienes $escudosDisponibles Escudo(s) de Racha en tu inventario.",
                                    "You have $escudosDisponibles Streak Shield(s) in your inventory."
                                )
                                else -> loreTexto(
                                    "Sin escudos en inventario. Activa Lore Pro para recibir +2 Escudos/mes y rescate 24 hrs.",
                                    "No shields left. Activate Lore Pro for +2 monthly Shields and 24h rescue."
                                )
                            },
                            style = MaterialTheme.typography.labelMedium.conNumerosTabulares(),
                            color = colores.textoPrincipal,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Button(
                    onClick = {
                        if (puedeRescatarDirecto) {
                            feedback.feedbackEvento(EfectoSonidoLore.VICTORIA, PatronHapticoLore.EXITO)
                            onRescatarAhora()
                        } else {
                            feedback.vibrar(PatronHapticoLore.IMPACTO)
                            onAbrirPaywallRescate(ContextoPaywallPro.RESCATE_RACHA)
                        }
                    },
                    shape = RoundedCornerShape(13.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colores.acentoOro,
                        contentColor = colores.sobreAcentoOro
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Icon(
                        imageVector = if (puedeRescatarDirecto) Icons.Rounded.Shield else Icons.Rounded.WorkspacePremium,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when {
                            esPro -> loreTexto("Rescatar racha con Lore Pro", "Rescue streak with Lore Pro")
                            escudosDisponibles > 0 -> loreTexto("Usar 1 Escudo de Racha", "Use 1 Streak Shield")
                            else -> loreTexto("Activar Lore Pro y rescatar", "Unlock Lore Pro & Rescue")
                        },
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                TextButton(onClick = onDescartar) {
                    Text(
                        text = loreTexto("Ahora no (dejar reiniciar)", "Not now (let it reset)"),
                        style = MaterialTheme.typography.labelMedium,
                        color = colores.textoSecundario
                    )
                }
            }
        }
    }
}
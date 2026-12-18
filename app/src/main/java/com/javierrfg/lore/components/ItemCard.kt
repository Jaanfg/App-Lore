package com.javierrfg.lore.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.javierrfg.lore.data.Item
import com.javierrfg.lore.notifications.FechasMisionesHelper
import com.javierrfg.lore.ui.theme.*

@Composable
fun ItemCard(
    mision: Item,
    onVerDetalleClick: (Int) -> Unit
) {
    val colores = LocalLoreColors.current
    val bordeSutil = colores.bordeSutilDp.dp
    val bordeDestacado = colores.bordeDestacadoDp.dp

    val estaAtrasada = remember(mision.completada, mision.fechaEntrega) {
        !mision.completada && FechasMisionesHelper.estaAtrasada(mision.fechaEntrega)
    }

    val colorRango = when {
        mision.dificultad.contains("Oro", ignoreCase = true) -> colores.rangoOro
        mision.dificultad.contains("Plata", ignoreCase = true) -> colores.rangoPlata
        else -> colores.rangoBronce
    }

    val colorContenedor = when {
        mision.completada -> colores.exitoSuave.copy(alpha = if (colores.esModoNocturno) 0.55f else 0.6f)
        else -> colores.superficie
    }

    val colorBorde = when {
        mision.completada -> colores.exito
        estaAtrasada -> colores.error.copy(alpha = 0.85f)
        else -> colores.borde
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable { onVerDetalleClick(mision.id) },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colorContenedor),
        border = BorderStroke(
            width = if (estaAtrasada || mision.completada) bordeDestacado else bordeSutil,
            color = colorBorde
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (mision.completada) 0.dp else 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colores.primarioSuave,
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = LoreIcons.Asignatura,
                            contentDescription = null,
                            tint = colores.primario,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = mision.asignatura.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = colores.primario,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colores.acentoOroSuave,
                    border = BorderStroke(1.dp, colores.acentoOro.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = LoreIcons.Xp,
                            contentDescription = null,
                            tint = colores.acentoOro,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "+${mision.recompensaXp} XP",
                            style = MaterialTheme.typography.labelMedium.conNumerosTabulares(),
                            color = colores.textoPrincipal
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = mision.titulo,
                style = MaterialTheme.typography.titleMedium,
                color = colores.textoPrincipal,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(colorRango.copy(alpha = 0.16f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = mision.dificultad,
                        style = MaterialTheme.typography.labelSmall,
                        color = colorRango,
                        maxLines = 1
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = LoreIcons.Reloj,
                        contentDescription = null,
                        tint = if (estaAtrasada) colores.error else colores.textoSecundario,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = mision.fechaEntrega,
                        style = MaterialTheme.typography.bodySmall.conNumerosTabulares(),
                        fontWeight = if (estaAtrasada) FontWeight.Bold else FontWeight.Medium,
                        color = if (estaAtrasada) colores.error else colores.textoSecundario,
                        maxLines = 1
                    )
                }

                if (estaAtrasada) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = colores.errorSuave,
                        border = BorderStroke(1.dp, colores.error.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = loreTexto("Atrasada", "Overdue"),
                            style = MaterialTheme.typography.labelSmall,
                            color = colores.error,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (mision.completada) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = LoreIcons.Completado,
                            contentDescription = loreTexto("Misión completada", "Completed quest"),
                            tint = colores.exito,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = loreTexto("Completada", "Completed"),
                            style = MaterialTheme.typography.labelMedium,
                            color = colores.exito
                        )
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (estaAtrasada) LoreIcons.Advertencia else LoreIcons.EspadaRaid,
                            contentDescription = loreTexto("En progreso", "In progress"),
                            tint = if (estaAtrasada) colores.error else colores.primario,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (estaAtrasada) {
                                loreTexto("Pendiente urgente", "Urgent pending")
                            } else {
                                loreTexto("Jefe esperando", "Boss waiting")
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (estaAtrasada) colores.error else colores.textoSecundario
                        )
                    }
                }

                Button(
                    onClick = { onVerDetalleClick(mision.id) },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colores.primarioHero,
                        contentColor = colores.sobrePrimarioHero
                    ),
                    border = BorderStroke(1.dp, colores.acentoOro.copy(alpha = 0.85f)),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = if (mision.completada) {
                            loreTexto("Ver Misión", "View Quest")
                        } else {
                            loreTexto("Combatir", "Battle")
                        },
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}
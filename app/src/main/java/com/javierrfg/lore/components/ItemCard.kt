package com.javierrfg.lore.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.javierrfg.lore.data.Item
import com.javierrfg.lore.ui.theme.*

@Composable
fun ItemCard(
    mision: Item,
    onVerDetalleClick: (Int) -> Unit
) {
    val colores = LocalLoreColors.current
    val grosorBorde = colores.bordeGrosorDp.dp
    val esNocturno = LocalLorePreferencias.current.modoNocturno

    val colorRango = when {
        mision.dificultad.contains("Oro", ignoreCase = true) -> colores.acentoOro
        mision.dificultad.contains("Plata", ignoreCase = true) -> {
            if (esNocturno) Color(0xFFCBD5E1) else RankSilver
        }
        else -> {
            if (esNocturno) Color(0xFFE09F5A) else RankBronze
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (mision.completada) {
                colores.exitoSuave.copy(alpha = 0.55f)
            } else {
                colores.superficie
            }
        ),
        border = BorderStroke(
            width = grosorBorde,
            color = if (mision.completada) colores.exito else colores.borde
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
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
                            style = MaterialTheme.typography.labelMedium,
                            color = colores.textoPrincipal
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = mision.titulo,
                style = MaterialTheme.typography.titleMedium,
                color = colores.textoPrincipal
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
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
                        color = colorRango
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = LoreIcons.Reloj,
                        contentDescription = null,
                        tint = colores.textoSecundario,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = mision.fechaEntrega,
                        style = MaterialTheme.typography.bodySmall,
                        color = colores.textoSecundario
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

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
                            imageVector = LoreIcons.Reloj,
                            contentDescription = loreTexto("En progreso", "In progress"),
                            tint = colores.primario,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = loreTexto("En progreso", "In progress"),
                            style = MaterialTheme.typography.labelMedium,
                            color = colores.textoSecundario
                        )
                    }
                }

                Button(
                    onClick = { onVerDetalleClick(mision.id) },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colores.primario,
                        contentColor = colores.sobrePrimario
                    )
                ) {
                    Text(
                        text = loreTexto("Ver Misión", "View Quest"),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}